package com.example.data

enum class UserRole(val label: String) {
  CUSTOMER("Patient / Customer"),
  ADMIN("Lab Admin"),
  OWNER("Owner • Full Access");

  val hasAdminAccess: Boolean
    get() = this == ADMIN || this == OWNER
}

data class UserAccount(
  val id: String,
  val fullName: String,
  val email: String,
  val phone: String,
  val address: String,
  val age: String,
  val gender: String,
  val password: String,
  val role: UserRole,
  val avatarUri: String? = null,
)

enum class TestCategory(val displayName: String) {
  ALL("All Tests"),
  HEMATOLOGY("Blood & CBC"),
  LIPID_CARDIAC("Lipid & Cardiac"),
  LIVER_KIDNEY("Liver & Kidney"),
  THYROID_VITAMINS("Thyroid & Vitamins"),
  DIABETES("Diabetes"),
  INFECTION_URINE("Infection & Urine"),
  FULL_BODY("Health Packages"),
}

data class TestParameterTemplate(
  val name: String,
  val unit: String,
  val normalRange: String,
  val defaultDemoValue: String,
)

data class DiagnosticTest(
  val id: String,
  val code: String,
  val name: String,
  val category: TestCategory,
  val sampleType: String,
  val fastingRequired: Boolean,
  val fastingHours: Int = 0,
  val turnaroundTime: String,
  val priceUsd: Int,
  val description: String,
  val parameters: List<TestParameterTemplate>,
)

enum class BookingStatus(
  val label: String,
  val shortLabel: String,
  val stepIndex: Int,
  val description: String,
) {
  PENDING_APPROVAL(
    label = "Pending Admin Approval",
    shortLabel = "Pending",
    stepIndex = 0,
    description = "Booking submitted. Waiting for ASML Lab Admin confirmation.",
  ),
  APPROVED(
    label = "Approved • Phlebotomist Assigned",
    shortLabel = "Approved",
    stepIndex = 1,
    description = "Booking approved and certified phlebotomist assigned.",
  ),
  PHLEBOTOMIST_DISPATCHED(
    label = "Phlebotomist En Route",
    shortLabel = "En Route",
    stepIndex = 2,
    description = "Phlebotomist is traveling to your home for sample collection.",
  ),
  SAMPLE_COLLECTED(
    label = "Sample Collected at Home",
    shortLabel = "Collected",
    stepIndex = 3,
    description = "Sample safely sealed and transported in cold-chain to lab.",
  ),
  IN_LAB_TESTING(
    label = "Testing in Laboratory",
    shortLabel = "In Lab",
    stepIndex = 4,
    description = "Automated analyzer processing and pathologist review underway.",
  ),
  REPORT_READY(
    label = "Report Uploaded • PDF Ready",
    shortLabel = "Report Ready",
    stepIndex = 5,
    description = "Verified diagnostic report uploaded. Ready to view and download as PDF.",
  ),
  REJECTED(
    label = "Declined by Admin",
    shortLabel = "Declined",
    stepIndex = -1,
    description = "Booking could not be scheduled. See admin remarks.",
  );

  fun nextStep(): BookingStatus? =
    when (this) {
      PENDING_APPROVAL -> APPROVED
      APPROVED -> PHLEBOTOMIST_DISPATCHED
      PHLEBOTOMIST_DISPATCHED -> SAMPLE_COLLECTED
      SAMPLE_COLLECTED -> IN_LAB_TESTING
      IN_LAB_TESTING -> REPORT_READY
      REPORT_READY, REJECTED -> null
    }
}

enum class ResultFlag(val label: String) {
  NORMAL("Normal"),
  HIGH("High"),
  LOW("Low"),
  BORDERLINE("Borderline"),
}

data class LabResultParameter(
  val parameterName: String,
  val observedValue: String,
  val unit: String,
  val referenceRange: String,
  val flag: ResultFlag = ResultFlag.NORMAL,
)

data class DiagnosticReport(
  val reportId: String,
  val uploadedAt: String,
  val pathologistName: String,
  val clinicalNotes: String,
  val results: List<LabResultParameter>,
  val attachedDocumentName: String? = null,
)

data class TestBooking(
  val bookingId: String,
  val documentId: String = bookingId,
  val customerId: String,
  val patientName: String,
  val patientPhone: String,
  val collectionAddress: String,
  val prescribedByDoctor: String,
  val preferredDate: String,
  val preferredSlot: String,
  val tests: List<DiagnosticTest>,
  val totalAmount: Int,
  val status: BookingStatus,
  val phlebotomistName: String = "Unassigned",
  val phlebotomistPhone: String = "",
  val adminRemark: String = "",
  val createdAt: String,
  val updatedAt: String,
  val report: DiagnosticReport? = null,
)

data class CenterBranding(
  val centerName: String = "ASML Diagnostic Centre",
  val tagline: String = "Home Sample Collection & Lab Reports",
  val customLogoUri: String? = null,
  val presetLogoIndex: Int = 0,
)
