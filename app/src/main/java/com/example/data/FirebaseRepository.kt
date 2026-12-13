package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class OperationType(val value: String) {
  CREATE("create"),
  UPDATE("update"),
  DELETE("delete"),
  LIST("list"),
  GET("get"),
  WRITE("write"),
}

fun handleFirestoreError(
  exception: Throwable,
  operationType: OperationType,
  path: String?,
): String {
  val causes = generateSequence(exception) { it.cause }
  val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
    ?: causes.firstOrNull { it !is CancellationException }
    ?: exception

  val auth = Firebase.auth
  val currentUser = auth.currentUser

  val providerInfoList = currentUser?.providerData?.map { provider ->
    JSONObject().apply {
      put("providerId", provider.providerId)
      put("email", provider.email)
    }
  } ?: emptyList()

  val authInfoJson = JSONObject().apply {
    put("userId", currentUser?.uid)
    put("email", currentUser?.email)
    put("emailVerified", currentUser?.isEmailVerified)
    put("tenantId", currentUser?.tenantId)
    put("providerInfo", JSONArray(providerInfoList))
  }

  val errorInfoJson = JSONObject().apply {
    put("error", rootError.message ?: rootError.toString())
    put("operationType", operationType.value)
    put("path", path)
    put("authInfo", authInfoJson)
  }

  val jsonString = errorInfoJson.toString()
  Log.e("FirestoreError", "Firestore Error: $jsonString")
  return jsonString
}

suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
  addOnSuccessListener { result ->
    if (cont.isActive) cont.resume(result)
  }
  addOnFailureListener { exc ->
    if (cont.isActive) cont.resumeWithException(exc)
  }
  addOnCanceledListener {
    if (cont.isActive) cont.cancel()
  }
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
  val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
    trySend(firebaseAuth.currentUser)
  }
  addAuthStateListener(listener)
  awaitClose { removeAuthStateListener(listener) }
}

class FirebaseRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    ),
    Firebase.auth,
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid?.takeIf { it.isNotBlank() }
      ?: error("User must be signed in before accessing Firestore.")

  fun mapAuthError(exception: Throwable): String =
    when (exception) {
      is FirebaseAuthInvalidUserException ->
        "No registered account found for this email. Please tap Register Account."
      is FirebaseAuthInvalidCredentialsException ->
        "Invalid email or password. Please check your credentials and try again."
      is FirebaseAuthUserCollisionException ->
        "An account already exists with this email address. Please sign in instead."
      is FirebaseAuthWeakPasswordException ->
        "Password is too weak. Use at least 6 characters with letters and numbers."
      is FirebaseTooManyRequestsException ->
        "Too many failed attempts. Please wait a moment before trying again."
      is FirebaseNetworkException ->
        "Network error reaching Firebase. Check internet connectivity and retry."
      else -> exception.localizedMessage ?: "Authentication failed. Please try again."
    }

  // --- Firebase Authentication ---

  suspend fun signInWithEmail(email: String, password: String): Result<FirebaseUser> =
    try {
      val result = auth.signInWithEmailAndPassword(email.trim(), password).awaitTask()
      val user = result.user ?: error("Sign-in succeeded but FirebaseUser was null.")
      Result.success(user)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(Exception(mapAuthError(e), e))
    }

  suspend fun registerCustomer(
    fullName: String,
    email: String,
    phone: String,
    address: String,
    age: String,
    gender: String,
    password: String,
  ): Result<FirebaseUser> =
    try {
      val authResult = auth.createUserWithEmailAndPassword(email.trim(), password).awaitTask()
      val user = authResult.user ?: error("Account creation succeeded but FirebaseUser was null.")
      val uid = user.uid
      val profilePayload = mapOf(
        "userId" to uid,
        "fullName" to fullName.trim().take(80),
        "email" to email.trim().take(120),
        "phone" to phone.trim().take(30),
        "address" to address.trim().take(250),
        "age" to age.trim().take(5),
        "gender" to gender,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      db.collection("users").document(uid).set(profilePayload).awaitTask()
      claimOwnerIfUnclaimed(uid)
      Result.success(user)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (e is FirebaseFirestoreException) {
        handleFirestoreError(e, OperationType.CREATE, "users/${auth.currentUser?.uid}")
      }
      Result.failure(Exception(mapAuthError(e), e))
    }

  suspend fun sendPasswordResetEmail(email: String): Result<Unit> =
    try {
      auth.sendPasswordResetEmail(email.trim()).awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(Exception(mapAuthError(e), e))
    }

  // --- User Profile & Role Resolution ---

  suspend fun claimOwnerIfUnclaimed(userId: String): Boolean {
    return try {
      val claimRef = db.collection("app_settings").document("owner_claim")
      val claimSnap = claimRef.get().awaitTask()
      if (claimSnap.exists()) {
        return claimSnap.getString("ownerUid") == userId
      }

      val adminRef = db.collection("admins").document(userId)
      val batch = db.batch()
      batch.set(
        claimRef,
        mapOf(
          "ownerUid" to userId,
          "claimedAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.set(
        adminRef,
        mapOf(
          "enabled" to true,
          "isOwner" to true,
          "role" to "OWNER",
          "grantedBy" to userId,
          "createdAt" to FieldValue.serverTimestamp(),
        ),
      )
      batch.commit().awaitTask()
      true
    } catch (e: CancellationException) {
      throw e
    } catch (e: FirebaseFirestoreException) {
      // Expected if another user claimed owner concurrently
      Log.i("FirebaseRepository", "Owner already claimed (${e.code}); assigning customer role.")
      false
    } catch (e: Exception) {
      Log.w("FirebaseRepository", "Owner claim check skipped", e)
      false
    }
  }

  suspend fun resolveUserRole(userId: String): UserRole =
    try {
      val adminSnap = db.collection("admins").document(userId).get().awaitTask()
      if (adminSnap.exists()) {
        val isOwner = adminSnap.getBoolean("isOwner") == true ||
          adminSnap.getString("role") == "OWNER"
        if (isOwner) UserRole.OWNER else UserRole.ADMIN
      } else {
        if (claimOwnerIfUnclaimed(userId)) {
          UserRole.OWNER
        } else {
          UserRole.CUSTOMER
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, "admins/$userId")
      UserRole.CUSTOMER
    }

  fun observeAllUsers(): Flow<List<UserAccount>> =
    db.collection("users")
      .snapshots()
      .map { snapshot ->
        snapshot.documents.map { doc ->
          val data = doc.data.orEmpty()
          UserAccount(
            id = doc.id,
            fullName = (data["fullName"] as? String).orEmpty().ifBlank { "ASML User" },
            email = (data["email"] as? String).orEmpty(),
            phone = (data["phone"] as? String).orEmpty(),
            address = (data["address"] as? String).orEmpty(),
            age = (data["age"] as? String).orEmpty(),
            gender = (data["gender"] as? String).orEmpty().ifBlank { "Male" },
            password = "",
            role = UserRole.CUSTOMER,
            avatarUri = data["avatarUri"] as? String,
          )
        }
      }

  fun observeAdminFlags(): Flow<Map<String, Boolean>> =
    db.collection("admins")
      .snapshots()
      .map { snapshot ->
        snapshot.documents.associate { doc ->
          val isOwner = doc.getBoolean("isOwner") == true || doc.getString("role") == "OWNER"
          doc.id to isOwner
        }
      }

  suspend fun grantAdminAccess(targetUserId: String): Result<Unit> {
    val path = "admins/$targetUserId"
    return try {
      val ownerUid = requireUserId()
      check(targetUserId != ownerUid) { "Owner already holds full access." }
      db.document(path).set(
        mapOf(
          "enabled" to true,
          "isOwner" to false,
          "role" to "ADMIN",
          "grantedBy" to ownerUid,
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun revokeAdminAccess(targetUserId: String): Result<Unit> {
    val path = "admins/$targetUserId"
    return try {
      val ownerUid = requireUserId()
      check(targetUserId != ownerUid) { "Owner access cannot be revoked." }
      db.document(path).delete().awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteBooking(documentId: String): Result<Unit> {
    val path = "bookings/$documentId"
    return try {
      requireUserId()
      db.document(path).delete().awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  fun observeUserProfile(userId: String, fallbackEmail: String, role: UserRole): Flow<UserAccount> =
    db.collection("users").document(userId)
      .snapshots()
      .map { snap ->
        if (!snap.exists()) {
          UserAccount(
            id = userId,
            fullName = fallbackEmail.substringBefore("@").replaceFirstChar { it.uppercase() }.ifBlank { "ASML User" },
            email = fallbackEmail,
            phone = "",
            address = "",
            age = "",
            gender = "Male",
            password = "",
            role = role,
          )
        } else {
          val data = snap.data.orEmpty()
          UserAccount(
            id = userId,
            fullName = (data["fullName"] as? String).orEmpty().ifBlank { "ASML User" },
            email = (data["email"] as? String).orEmpty().ifBlank { fallbackEmail },
            phone = (data["phone"] as? String).orEmpty(),
            address = (data["address"] as? String).orEmpty(),
            age = (data["age"] as? String).orEmpty(),
            gender = (data["gender"] as? String).orEmpty().ifBlank { "Male" },
            password = "",
            role = role,
            avatarUri = data["avatarUri"] as? String,
          )
        }
      }

  suspend fun ensureUserProfileExists(firebaseUser: FirebaseUser): Result<Unit> {
    val uid = firebaseUser.uid
    val docRef = db.collection("users").document(uid)
    return try {
      val snapshot = docRef.get().awaitTask()
      if (!snapshot.exists()) {
        val email = firebaseUser.email.orEmpty().ifBlank { "user@asml.lab" }
        val displayName = firebaseUser.displayName?.takeIf { it.length >= 2 }
          ?: email.substringBefore("@").replaceFirstChar { it.uppercase() }.padEnd(2, '_')
        val payload = mapOf(
          "userId" to uid,
          "fullName" to displayName.take(80),
          "email" to email.take(120),
          "phone" to "",
          "address" to "",
          "age" to "",
          "gender" to "Male",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(payload).awaitTask()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun updateUserProfile(
    userId: String,
    fullName: String,
    phone: String,
    address: String,
    age: String,
    gender: String,
  ): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Refusing cross-user profile update." }
      db.collection("users").document(userId).update(
        mapOf(
          "fullName" to fullName.trim().take(80),
          "phone" to phone.trim().take(30),
          "address" to address.trim().take(250),
          "age" to age.trim().take(5),
          "gender" to gender,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateUserAvatar(userId: String, avatarUri: String?): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Refusing cross-user avatar update." }
      val value: Any = if (avatarUri.isNullOrBlank()) {
        FieldValue.delete()
      } else {
        avatarUri.take(500)
      }
      db.collection("users").document(userId).update(
        mapOf(
          "avatarUri" to value,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  // --- Shared Centre Branding ---

  fun observeCenterBranding(): Flow<CenterBranding> =
    db.collection("app_settings").document("branding")
      .snapshots()
      .map { snap ->
        if (!snap.exists()) {
          CenterBranding()
        } else {
          val data = snap.data.orEmpty()
          CenterBranding(
            centerName = (data["centerName"] as? String).orEmpty().ifBlank { "ASML Diagnostic Centre" },
            tagline = (data["tagline"] as? String).orEmpty().ifBlank { "Home Sample Collection & Lab Reports" },
            customLogoUri = data["customLogoUri"] as? String,
            presetLogoIndex = (data["presetLogoIndex"] as? Number)?.toInt()?.coerceIn(0, 3) ?: 0,
          )
        }
      }

  suspend fun saveCenterBranding(branding: CenterBranding): Result<Unit> {
    val path = "app_settings/branding"
    return try {
      val uid = requireUserId()
      val payload = mutableMapOf<String, Any>(
        "centerName" to branding.centerName.trim().take(80),
        "tagline" to branding.tagline.trim().take(120),
        "presetLogoIndex" to branding.presetLogoIndex.coerceIn(0, 3),
        "updatedBy" to uid,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      branding.customLogoUri?.takeIf { it.isNotBlank() }?.let { uri ->
        payload["customLogoUri"] = uri.take(500)
      }
      db.document(path).set(payload).awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  // --- Bookings & Reports ---

  fun observeBookings(userId: String, isAdmin: Boolean): Flow<List<TestBooking>> {
    val query = if (isAdmin) {
      db.collection("bookings")
    } else {
      // Aligned 1:1 with firestore.rules allow list: existing().customerId == request.auth.uid
      db.collection("bookings").whereEqualTo("customerId", userId)
    }

    return query.snapshots().map { snapshot ->
      snapshot.documents
        .map { doc -> doc to (doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: Timestamp(0, 0)) }
        .sortedByDescending { it.second }
        .map { (doc, _) -> mapBookingSnapshot(doc) }
    }
  }

  private fun mapBookingSnapshot(doc: DocumentSnapshot): TestBooking {
    val data = doc.data.orEmpty()
    val testIds = (data["testIds"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
    val testNames = (data["testNames"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()

    val resolvedTests = testIds.mapIndexed { idx, id ->
      DiagnosticCatalog.tests.firstOrNull { it.id == id }
        ?: DiagnosticTest(
          id = id,
          code = "LAB",
          name = testNames.getOrElse(idx) { "Diagnostic Panel" },
          category = TestCategory.ALL,
          sampleType = "Blood / Lab",
          fastingRequired = false,
          turnaroundTime = "Same Day",
          priceUsd = 0,
          description = "",
          parameters = emptyList(),
        )
    }

    val statusRaw = (data["status"] as? String).orEmpty()
    val status = enumValues<BookingStatus>().firstOrNull { it.name == statusRaw }
      ?: BookingStatus.PENDING_APPROVAL

    val reportMap = data["report"] as? Map<*, *>
    val report = reportMap?.let { rm ->
      val rawResults = (rm["results"] as? List<*>)?.mapNotNull { entry ->
        val item = entry as? Map<*, *> ?: return@mapNotNull null
        val flagStr = (item["flag"] as? String).orEmpty()
        val flag = enumValues<ResultFlag>().firstOrNull { it.name == flagStr } ?: ResultFlag.NORMAL
        LabResultParameter(
          parameterName = (item["parameterName"] as? String).orEmpty(),
          observedValue = (item["observedValue"] as? String).orEmpty(),
          unit = (item["unit"] as? String).orEmpty(),
          referenceRange = (item["referenceRange"] as? String).orEmpty(),
          flag = flag,
        )
      }.orEmpty()

      DiagnosticReport(
        reportId = (rm["reportId"] as? String).orEmpty(),
        uploadedAt = (rm["uploadedAtText"] as? String).orEmpty(),
        pathologistName = (rm["pathologistName"] as? String).orEmpty(),
        clinicalNotes = (rm["clinicalNotes"] as? String).orEmpty(),
        results = rawResults,
        attachedDocumentName = rm["attachedDocumentName"] as? String,
      )
    }

    return TestBooking(
      bookingId = (data["bookingCode"] as? String).orEmpty().ifBlank { doc.id },
      documentId = doc.id,
      customerId = (data["customerId"] as? String).orEmpty(),
      patientName = (data["patientName"] as? String).orEmpty(),
      patientPhone = (data["patientPhone"] as? String).orEmpty(),
      collectionAddress = (data["collectionAddress"] as? String).orEmpty(),
      prescribedByDoctor = (data["prescribedByDoctor"] as? String).orEmpty(),
      preferredDate = (data["preferredDate"] as? String).orEmpty(),
      preferredSlot = (data["preferredSlot"] as? String).orEmpty(),
      tests = resolvedTests,
      totalAmount = (data["totalAmount"] as? Number)?.toInt() ?: 0,
      status = status,
      phlebotomistName = (data["phlebotomistName"] as? String).orEmpty().ifBlank { "Unassigned" },
      phlebotomistPhone = (data["phlebotomistPhone"] as? String).orEmpty(),
      adminRemark = (data["adminRemark"] as? String).orEmpty(),
      createdAt = (data["createdAtText"] as? String).orEmpty(),
      updatedAt = (data["updatedAtText"] as? String).orEmpty(),
      report = report,
    )
  }

  suspend fun createBooking(
    bookingCode: String,
    patientName: String,
    patientPhone: String,
    collectionAddress: String,
    prescribedByDoctor: String,
    preferredDate: String,
    preferredSlot: String,
    tests: List<DiagnosticTest>,
    timestampText: String,
  ): Result<Unit> {
    val docRef = db.collection("bookings").document()
    return try {
      val uid = requireUserId()
      val payload = mapOf(
        "bookingCode" to bookingCode.take(32),
        "customerId" to uid,
        "patientName" to patientName.trim().take(80),
        "patientPhone" to patientPhone.trim().take(30),
        "collectionAddress" to collectionAddress.trim().take(250),
        "prescribedByDoctor" to prescribedByDoctor.trim().ifEmpty { "Self / Walk-in" }.take(80),
        "preferredDate" to preferredDate.take(40),
        "preferredSlot" to preferredSlot.take(50),
        "testIds" to tests.take(25).map { it.id },
        "testNames" to tests.take(25).map { it.name },
        "totalAmount" to tests.sumOf { it.priceUsd }.coerceIn(0, 100000),
        "status" to BookingStatus.PENDING_APPROVAL.name,
        "phlebotomistName" to "Unassigned",
        "phlebotomistPhone" to "",
        "adminRemark" to "Submitted by patient. Pending Admin review.",
        "createdAtText" to timestampText.take(40),
        "updatedAtText" to timestampText.take(40),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      docRef.set(payload).awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun approveBooking(
    documentId: String,
    phlebotomistName: String,
    phlebotomistPhone: String,
    remark: String,
    updatedAtText: String,
  ): Result<Unit> {
    val path = "bookings/$documentId"
    return try {
      requireUserId()
      db.document(path).update(
        mapOf(
          "status" to BookingStatus.APPROVED.name,
          "phlebotomistName" to phlebotomistName.trim().ifEmpty { "Marcus Chen (Phlebotomist)" }.take(80),
          "phlebotomistPhone" to phlebotomistPhone.trim().ifEmpty { "+1 (555) 901-3342" }.take(30),
          "adminRemark" to remark.trim().ifEmpty { "Approved by Admin. Phlebotomist scheduled." }.take(300),
          "updatedAtText" to updatedAtText.take(40),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateBookingStatus(
    documentId: String,
    status: BookingStatus,
    remark: String,
    updatedAtText: String,
  ): Result<Unit> {
    val path = "bookings/$documentId"
    return try {
      requireUserId()
      db.document(path).update(
        mapOf(
          "status" to status.name,
          "adminRemark" to remark.take(300),
          "updatedAtText" to updatedAtText.take(40),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun uploadReport(
    documentId: String,
    reportId: String,
    uploadedAtText: String,
    pathologistName: String,
    clinicalNotes: String,
    results: List<LabResultParameter>,
    attachedDocumentName: String?,
  ): Result<Unit> {
    val path = "bookings/$documentId"
    return try {
      requireUserId()
      val reportMap = mutableMapOf<String, Any>(
        "reportId" to reportId.take(40),
        "uploadedAtText" to uploadedAtText.take(40),
        "pathologistName" to pathologistName.trim().ifEmpty { "Dr. Elena Vance, MD (Pathology)" }.take(80),
        "clinicalNotes" to clinicalNotes.trim().ifEmpty {
          "All assayed parameters analyzed on calibrated analyzers and verified by Clinical Pathologist."
        }.take(600),
        "results" to results.take(60).map { param ->
          mapOf(
            "parameterName" to param.parameterName,
            "observedValue" to param.observedValue,
            "unit" to param.unit,
            "referenceRange" to param.referenceRange,
            "flag" to param.flag.name,
          )
        },
      )
      attachedDocumentName?.takeIf { it.isNotBlank() }?.let { docName ->
        reportMap["attachedDocumentName"] = docName.take(120)
      }

      db.document(path).update(
        mapOf(
          "status" to BookingStatus.REPORT_READY.name,
          "adminRemark" to "Lab report ($reportId) uploaded and published to patient.",
          "updatedAtText" to uploadedAtText.take(40),
          "report" to reportMap,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).awaitTask()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }
}
