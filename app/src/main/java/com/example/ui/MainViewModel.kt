package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BookingStatus
import com.example.data.CenterBranding
import com.example.data.DiagnosticCatalog
import com.example.data.DiagnosticTest
import com.example.data.FirebaseRepository
import com.example.data.LabResultParameter
import com.example.data.ResultFlag
import com.example.data.TestBooking
import com.example.data.TestCategory
import com.example.data.UserAccount
import com.example.data.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppUiState(
  val currentUser: UserAccount? = null,
  val isSessionInitializing: Boolean = true,
  val isSyncingBookings: Boolean = true,
  val syncErrorMessage: String? = null,
  val branding: CenterBranding = CenterBranding(),
  val allTests: List<DiagnosticTest> = DiagnosticCatalog.tests,
  val searchQuery: String = "",
  val selectedCategory: TestCategory = TestCategory.ALL,
  val cartTestIds: Set<String> = emptySet(),
  val bookings: List<TestBooking> = emptyList(),
  val allUsers: List<UserAccount> = emptyList(),
  val darkThemeOverride: Boolean? = null,
  val notificationsEnabled: Boolean = true,
  val fastingRemindersEnabled: Boolean = true,
  val isBusy: Boolean = false,
  val snackbarMessage: String? = null,
) {
  val cartTests: List<DiagnosticTest>
    get() = allTests.filter { it.id in cartTestIds }

  val cartTotal: Int
    get() = cartTests.sumOf { it.priceUsd }

  val filteredTests: List<DiagnosticTest>
    get() = allTests.filter { test ->
      val matchesCategory = selectedCategory == TestCategory.ALL || test.category == selectedCategory
      val query = searchQuery.trim()
      val matchesQuery =
        query.isEmpty() ||
          test.name.contains(query, ignoreCase = true) ||
          test.code.contains(query, ignoreCase = true) ||
          test.description.contains(query, ignoreCase = true) ||
          test.sampleType.contains(query, ignoreCase = true)
      matchesCategory && matchesQuery
    }
}

class MainViewModel(
  private val repository: FirebaseRepository,
  private val firebaseUser: FirebaseUser,
) : ViewModel() {

  private val uid: String = firebaseUser.uid
  private val fallbackEmail: String = firebaseUser.email.orEmpty().ifBlank { "user@asml.lab" }

  private val _uiState = MutableStateFlow(AppUiState())
  val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

  private var profileJob: Job? = null
  private var bookingsJob: Job? = null
  private var brandingJob: Job? = null
  private var teamJob: Job? = null

  init {
    bootstrapSession()
  }

  private fun bootstrapSession() {
    viewModelScope.launch {
      try {
        repository.ensureUserProfileExists(firebaseUser)
        val role = repository.resolveUserRole(uid)

        startProfileListener(role)
        startBrandingListener()
        startBookingsListener(role.hasAdminAccess)
        if (role.hasAdminAccess) {
          startTeamListener()
        }

        _uiState.update { it.copy(isSessionInitializing = false) }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.w(TAG, "Error bootstrapping session", e)
        _uiState.update {
          it.copy(
            isSessionInitializing = false,
            syncErrorMessage = e.localizedMessage ?: "Failed to load account session.",
          )
        }
      }
    }
  }

  private fun startProfileListener(role: UserRole) {
    profileJob?.cancel()
    profileJob = viewModelScope.launch {
      repository.observeUserProfile(uid, fallbackEmail, role)
        .catch { error ->
          val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (fsError == null && error is CancellationException) throw error
          val root = fsError ?: error
          Log.w(TAG, "Error observing profile", root)
          _uiState.update {
            it.copy(snackbarMessage = root.localizedMessage ?: "Failed to sync profile.")
          }
        }
        .collect { user ->
          _uiState.update { it.copy(currentUser = user) }
        }
    }
  }

  private fun startBrandingListener() {
    brandingJob?.cancel()
    brandingJob = viewModelScope.launch {
      repository.observeCenterBranding()
        .catch { error ->
          val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (fsError == null && error is CancellationException) throw error
          Log.w(TAG, "Branding listener notice", fsError ?: error)
        }
        .collect { branding ->
          _uiState.update { it.copy(branding = branding) }
        }
    }
  }

  private fun startBookingsListener(isAdmin: Boolean) {
    bookingsJob?.cancel()
    bookingsJob = viewModelScope.launch {
      repository.observeBookings(uid, isAdmin)
        .catch { error ->
          val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (fsError == null && error is CancellationException) throw error
          val root = fsError ?: error
          Log.w(TAG, "Error observing bookings", root)
          _uiState.update {
            it.copy(
              isSyncingBookings = false,
              syncErrorMessage = root.localizedMessage ?: "Failed to sync bookings from Firestore.",
            )
          }
        }
        .collect { bookings ->
          _uiState.update {
            it.copy(
              bookings = bookings,
              isSyncingBookings = false,
              syncErrorMessage = null,
            )
          }
        }
    }
  }

  private fun startTeamListener() {
    teamJob?.cancel()
    teamJob = viewModelScope.launch {
      combine(repository.observeAllUsers(), repository.observeAdminFlags()) { users, adminFlags ->
        users.map { user ->
          val resolvedRole = when (adminFlags[user.id]) {
            true -> UserRole.OWNER
            false -> UserRole.ADMIN
            null -> UserRole.CUSTOMER
          }
          user.copy(role = resolvedRole)
        }.sortedWith(
          compareBy<UserAccount> {
            when (it.role) {
              UserRole.OWNER -> 0
              UserRole.ADMIN -> 1
              UserRole.CUSTOMER -> 2
            }
          }.thenBy { it.fullName.lowercase() }
        )
      }.catch { error ->
        val fsError = generateSequence(error) { it.cause }
          .filterIsInstance<FirebaseFirestoreException>()
          .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        Log.w(TAG, "Team list sync notice", fsError ?: error)
      }.collect { sortedUsers ->
        _uiState.update { it.copy(allUsers = sortedUsers) }
      }
    }
  }

  private fun currentTimestamp(): String =
    SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())

  fun logout() {
    viewModelScope.launch {
      withContext(NonCancellable) {
        profileJob?.cancel()
        bookingsJob?.cancel()
        brandingJob?.cancel()
        teamJob?.cancel()
        Firebase.auth.signOut()
      }
    }
  }

  // --- Catalog & Cart Actions ---

  fun updateSearchQuery(query: String) {
    _uiState.update { it.copy(searchQuery = query) }
  }

  fun selectCategory(category: TestCategory) {
    _uiState.update { it.copy(selectedCategory = category) }
  }

  fun toggleTestInCart(testId: String) {
    _uiState.update { state ->
      val updated =
        if (testId in state.cartTestIds) state.cartTestIds - testId else state.cartTestIds + testId
      state.copy(cartTestIds = updated)
    }
  }

  fun submitBooking(
    patientName: String,
    patientPhone: String,
    collectionAddress: String,
    prescribedByDoctor: String,
    preferredDate: String,
    preferredSlot: String,
    onDone: (String?) -> Unit,
  ) {
    val state = _uiState.value
    val selectedTests = state.cartTests
    if (selectedTests.isEmpty()) {
      onDone("Please select at least one diagnostic test.")
      return
    }
    if (patientName.trim().length < 2) {
      onDone("Enter patient full name (at least 2 characters).")
      return
    }
    if (patientPhone.trim().length < 7) {
      onDone("Enter valid contact phone number.")
      return
    }
    if (collectionAddress.trim().length < 6) {
      onDone("Enter complete home collection address.")
      return
    }

    val bookingCode = "ASML-${(System.currentTimeMillis() % 9000 + 1000)}"
    val now = currentTimestamp()
    _uiState.update { it.copy(isBusy = true) }

    viewModelScope.launch {
      try {
        val result = repository.createBooking(
          bookingCode = bookingCode,
          patientName = patientName,
          patientPhone = patientPhone,
          collectionAddress = collectionAddress,
          prescribedByDoctor = prescribedByDoctor,
          preferredDate = preferredDate,
          preferredSlot = preferredSlot,
          tests = selectedTests,
          timestampText = now,
        )
        result.onSuccess {
          _uiState.update {
            it.copy(
              isBusy = false,
              cartTestIds = emptySet(),
              snackbarMessage = "Booking $bookingCode saved to Firestore! Sent to Admin Panel.",
            )
          }
          onDone(null)
        }.onFailure { err ->
          _uiState.update { it.copy(isBusy = false) }
          onDone(err.localizedMessage ?: "Failed to submit booking.")
        }
      } catch (e: CancellationException) {
        throw e
      }
    }
  }

  // --- Admin Panel Actions ---

  fun approveBooking(
    booking: TestBooking,
    phlebotomistName: String,
    phlebotomistPhone: String,
    remark: String,
  ) {
    val now = currentTimestamp()
    viewModelScope.launch {
      try {
        val result = repository.approveBooking(
          documentId = booking.documentId,
          phlebotomistName = phlebotomistName,
          phlebotomistPhone = phlebotomistPhone,
          remark = remark,
          updatedAtText = now,
        )
        result.onSuccess {
          _uiState.update {
            it.copy(snackbarMessage = "${booking.bookingId} approved in Firestore!")
          }
        }.onFailure { err ->
          _uiState.update {
            it.copy(snackbarMessage = err.localizedMessage ?: "Permission denied or failed to approve.")
          }
        }
      } catch (e: CancellationException) {
        throw e
      }
    }
  }

  fun rejectBooking(booking: TestBooking, reason: String) {
    val now = currentTimestamp()
    viewModelScope.launch {
      try {
        val result = repository.updateBookingStatus(
          documentId = booking.documentId,
          status = BookingStatus.REJECTED,
          remark = reason.trim().ifEmpty { "Slot unavailable. Please rebook a new time." },
          updatedAtText = now,
        )
        result.onSuccess {
          _uiState.update { it.copy(snackbarMessage = "${booking.bookingId} marked as declined.") }
        }.onFailure { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Failed to decline booking.") }
        }
      } catch (e: CancellationException) {
        throw e
      }
    }
  }

  fun updateBookingStatus(booking: TestBooking, newStatus: BookingStatus) {
    val now = currentTimestamp()
    viewModelScope.launch {
      try {
        val result = repository.updateBookingStatus(
          documentId = booking.documentId,
          status = newStatus,
          remark = newStatus.description,
          updatedAtText = now,
        )
        result.onSuccess {
          _uiState.update {
            it.copy(snackbarMessage = "${booking.bookingId} updated to ${newStatus.shortLabel}")
          }
        }.onFailure { err ->
          _uiState.update {
            it.copy(snackbarMessage = err.localizedMessage ?: "Failed to update booking state.")
          }
        }
      } catch (e: CancellationException) {
        throw e
      }
    }
  }

  fun uploadReport(
    booking: TestBooking,
    pathologistName: String,
    clinicalNotes: String,
    results: List<LabResultParameter>,
    attachedFileName: String? = null,
  ) {
    val now = currentTimestamp()
    val reportId = "RPT-ASML-${(System.currentTimeMillis() % 9000 + 1000)}"
    viewModelScope.launch {
      try {
        val result = repository.uploadReport(
          documentId = booking.documentId,
          reportId = reportId,
          uploadedAtText = now,
          pathologistName = pathologistName,
          clinicalNotes = clinicalNotes,
          results = results,
          attachedDocumentName = attachedFileName,
        )
        result.onSuccess {
          _uiState.update {
            it.copy(snackbarMessage = "Report $reportId published! Customer can now download PDF.")
          }
        }.onFailure { err ->
          _uiState.update {
            it.copy(snackbarMessage = err.localizedMessage ?: "Failed to upload report.")
          }
        }
      } catch (e: CancellationException) {
        throw e
      }
    }
  }

  fun buildDefaultResultsForBooking(booking: TestBooking): List<LabResultParameter> {
    return booking.tests.flatMap { test ->
      test.parameters.map { p ->
        LabResultParameter(
          parameterName = p.name,
          observedValue = p.defaultDemoValue,
          unit = p.unit,
          referenceRange = p.normalRange,
          flag = ResultFlag.NORMAL,
        )
      }
    }
  }

  fun deleteBooking(booking: TestBooking) {
    viewModelScope.launch {
      try {
        repository.deleteBooking(booking.documentId).onSuccess {
          _uiState.update { it.copy(snackbarMessage = "${booking.bookingId} deleted from Firestore.") }
        }.onFailure { err ->
          _uiState.update {
            it.copy(snackbarMessage = err.localizedMessage ?: "Failed to delete booking.")
          }
        }
      } catch (e: CancellationException) {
        throw e
      }
    }
  }

  fun grantAdminAccess(targetUser: UserAccount) {
    if (_uiState.value.currentUser?.role != UserRole.OWNER) {
      showSnackbar("Only the Owner can assign Lab Admin access.")
      return
    }
    viewModelScope.launch {
      try {
        repository.grantAdminAccess(targetUser.id).onSuccess {
          _uiState.update {
            it.copy(snackbarMessage = "${targetUser.fullName} promoted to Lab Admin.")
          }
        }.onFailure { err ->
          _uiState.update {
            it.copy(snackbarMessage = err.localizedMessage ?: "Could not grant Admin access.")
          }
        }
      } catch (e: CancellationException) {
        throw e
      }
    }
  }

  fun revokeAdminAccess(targetUser: UserAccount) {
    if (_uiState.value.currentUser?.role != UserRole.OWNER) {
      showSnackbar("Only the Owner can revoke Lab Admin access.")
      return
    }
    viewModelScope.launch {
      try {
        repository.revokeAdminAccess(targetUser.id).onSuccess {
          _uiState.update {
            it.copy(snackbarMessage = "${targetUser.fullName} changed back to Patient / Customer.")
          }
        }.onFailure { err ->
          _uiState.update {
            it.copy(snackbarMessage = err.localizedMessage ?: "Could not revoke Admin access.")
          }
        }
      } catch (e: CancellationException) {
        throw e
      }
    }
  }

  // --- Profile, Logo & Settings ---

  fun updateUserProfile(
    fullName: String,
    phone: String,
    address: String,
    age: String,
    gender: String,
    onDone: (String?) -> Unit,
  ) {
    if (fullName.trim().length < 2) {
      onDone("Name must be at least 2 characters.")
      return
    }
    if (phone.trim().length < 7) {
      onDone("Enter a valid phone number.")
      return
    }
    if (address.trim().length < 6) {
      onDone("Enter a valid home address.")
      return
    }

    viewModelScope.launch {
      try {
        val result = repository.updateUserProfile(uid, fullName, phone, address, age, gender)
        result.onSuccess {
          _uiState.update { it.copy(snackbarMessage = "Profile synced to Firestore!") }
          onDone(null)
        }.onFailure { err ->
          onDone(err.localizedMessage ?: "Could not save profile.")
        }
      } catch (e: CancellationException) {
        throw e
      }
    }
  }

  fun updateProfileAvatarUri(uriString: String?) {
    viewModelScope.launch {
      try {
        val result = repository.updateUserAvatar(uid, uriString)
        result.onSuccess {
          _uiState.update {
            it.copy(snackbarMessage = if (uriString != null) "Profile photo updated!" else "Profile photo reset.")
          }
        }.onFailure { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Could not update photo.") }
        }
      } catch (e: CancellationException) {
        throw e
      }
    }
  }

  fun updateCenterLogoUri(uriString: String?) {
    val updated = _uiState.value.branding.copy(customLogoUri = uriString)
    _uiState.update { it.copy(branding = updated) }
    if (_uiState.value.currentUser?.role?.hasAdminAccess == true) {
      viewModelScope.launch {
        repository.saveCenterBranding(updated).onSuccess {
          _uiState.update { it.copy(snackbarMessage = "Shared centre logo saved to Firestore!") }
        }.onFailure { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Logo updated locally.") }
        }
      }
    } else {
      _uiState.update { it.copy(snackbarMessage = "Centre logo preview updated on this device.") }
    }
  }

  fun updateCenterBrandingDetails(centerName: String, tagline: String, presetIndex: Int) {
    val current = _uiState.value.branding
    val updated = current.copy(
      centerName = centerName.trim().ifEmpty { "ASML Diagnostic Centre" },
      tagline = tagline.trim().ifEmpty { "Home Sample Collection & Lab Reports" },
      presetLogoIndex = presetIndex,
      customLogoUri = if (presetIndex != current.presetLogoIndex) null else current.customLogoUri,
    )
    _uiState.update { it.copy(branding = updated) }
    if (_uiState.value.currentUser?.role?.hasAdminAccess == true) {
      viewModelScope.launch {
        repository.saveCenterBranding(updated).onSuccess {
          _uiState.update { it.copy(snackbarMessage = "Centre branding synced to Firestore!") }
        }.onFailure { err ->
          _uiState.update { it.copy(snackbarMessage = err.localizedMessage ?: "Branding updated locally.") }
        }
      }
    } else {
      _uiState.update { it.copy(snackbarMessage = "Centre branding preview updated on this device.") }
    }
  }

  fun setDarkTheme(enabled: Boolean?) {
    _uiState.update { it.copy(darkThemeOverride = enabled) }
  }

  fun toggleNotifications(enabled: Boolean) {
    _uiState.update { it.copy(notificationsEnabled = enabled) }
  }

  fun toggleFastingReminders(enabled: Boolean) {
    _uiState.update { it.copy(fastingRemindersEnabled = enabled) }
  }

  fun showSnackbar(message: String) {
    _uiState.update { it.copy(snackbarMessage = message) }
  }

  fun clearSnackbar() {
    _uiState.update { it.copy(snackbarMessage = null) }
  }

  private companion object {
    const val TAG = "MainViewModel"
  }
}
