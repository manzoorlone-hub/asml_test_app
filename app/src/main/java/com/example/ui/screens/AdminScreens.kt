package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonPin
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BookingStatus
import com.example.data.LabResultParameter
import com.example.data.ResultFlag
import com.example.data.TestBooking
import com.example.data.UserAccount
import com.example.data.UserRole
import com.example.ui.AppUiState
import com.example.ui.MainViewModel
import com.example.ui.components.BookingStatusChip
import com.example.ui.components.BookingTimelineBar
import com.example.ui.components.UserAvatarImage
import com.example.ui.theme.ClinicalMonoStyle

private enum class AdminFilter(val label: String) {
  ALL("All"),
  PENDING("Pending"),
  ACTIVE("In Progress"),
  READY("Completed"),
}

private enum class AdminSectionTab(val label: String) {
  BOOKINGS("Bookings Queue"),
  USERS("Users & Roles"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
  uiState: AppUiState,
  viewModel: MainViewModel,
) {
  var activeTab by remember { mutableStateOf(AdminSectionTab.BOOKINGS) }
  var selectedFilter by remember { mutableStateOf(AdminFilter.ALL) }
  var approveTarget by remember { mutableStateOf<TestBooking?>(null) }
  var rejectTarget by remember { mutableStateOf<TestBooking?>(null) }
  var uploadTarget by remember { mutableStateOf<TestBooking?>(null) }
  var deleteTarget by remember { mutableStateOf<TestBooking?>(null) }

  val isOwner = uiState.currentUser?.role == UserRole.OWNER
  val pendingCount = uiState.bookings.count { it.status == BookingStatus.PENDING_APPROVAL }
  val activeCount = uiState.bookings.count {
    it.status in listOf(
      BookingStatus.APPROVED,
      BookingStatus.PHLEBOTOMIST_DISPATCHED,
      BookingStatus.SAMPLE_COLLECTED,
      BookingStatus.IN_LAB_TESTING,
    )
  }
  val readyCount = uiState.bookings.count { it.status == BookingStatus.REPORT_READY }

  val filteredBookings = remember(uiState.bookings, selectedFilter) {
    when (selectedFilter) {
      AdminFilter.ALL -> uiState.bookings
      AdminFilter.PENDING -> uiState.bookings.filter { it.status == BookingStatus.PENDING_APPROVAL }
      AdminFilter.ACTIVE -> uiState.bookings.filter {
        it.status in listOf(
          BookingStatus.APPROVED,
          BookingStatus.PHLEBOTOMIST_DISPATCHED,
          BookingStatus.SAMPLE_COLLECTED,
          BookingStatus.IN_LAB_TESTING,
        )
      }
      AdminFilter.READY -> uiState.bookings.filter { it.status == BookingStatus.REPORT_READY }
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = if (isOwner) "ASML Owner Control Panel" else "ASML Lab Admin Panel",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.weight(1f),
            )
            Surface(
              shape = MaterialTheme.shapes.small,
              color = MaterialTheme.colorScheme.primary,
            ) {
              Text(
                text = if (isOwner) "OWNER" else "ADMIN",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              )
            }
          }
          Spacer(Modifier.height(4.dp))
          Text(
            text = if (isOwner) {
              "Full Owner access: manage all patient bookings, publish PDF reports, customize shared branding, and assign Lab Admins."
            } else {
              "Approve home collection requests, update phlebotomist & lab states, and upload PDF reports."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(12.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AdminStatPill("Pending", pendingCount, Modifier.weight(1f))
            AdminStatPill("Active", activeCount, Modifier.weight(1f))
            AdminStatPill("Reports", readyCount, Modifier.weight(1f))
            AdminStatPill("Users", uiState.allUsers.size, Modifier.weight(1f))
          }
        }
      }
    }

    item {
      PrimaryTabRow(selectedTabIndex = activeTab.ordinal) {
        Tab(
          selected = activeTab == AdminSectionTab.BOOKINGS,
          onClick = { activeTab = AdminSectionTab.BOOKINGS },
          text = { Text("Bookings (${uiState.bookings.size})") },
          icon = { Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(18.dp)) },
          modifier = Modifier.testTag("admin_tab_bookings"),
        )
        Tab(
          selected = activeTab == AdminSectionTab.USERS,
          onClick = { activeTab = AdminSectionTab.USERS },
          text = { Text("Users (${uiState.allUsers.size})") },
          icon = { Icon(Icons.Filled.People, contentDescription = null, modifier = Modifier.size(18.dp)) },
          modifier = Modifier.testTag("admin_tab_users"),
        )
      }
    }

    if (uiState.syncErrorMessage != null) {
      item {
        OnScreenErrorBanner(message = uiState.syncErrorMessage)
      }
    }

    when (activeTab) {
      AdminSectionTab.BOOKINGS -> {
        item {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AdminFilter.entries) { filter ->
              FilterChip(
                selected = selectedFilter == filter,
                onClick = { selectedFilter = filter },
                label = { Text(filter.label) },
              )
            }
          }
        }

        if (filteredBookings.isEmpty()) {
          item {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Icon(Icons.Filled.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Text("No bookings in this queue.", style = MaterialTheme.typography.titleSmall)
              }
            }
          }
        } else {
          items(filteredBookings, key = { it.documentId }) { booking ->
            AdminBookingCard(
              booking = booking,
              onApprove = { approveTarget = booking },
              onReject = { rejectTarget = booking },
              onAdvanceStatus = { next -> viewModel.updateBookingStatus(booking, next) },
              onUploadReport = { uploadTarget = booking },
              onDeleteBooking = { deleteTarget = booking },
            )
          }
        }
      }

      AdminSectionTab.USERS -> {
        item {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.AdminPanelSettings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = if (isOwner) {
                  "First registered user automatically holds Owner access. Subsequent sign-ups join as Patients. Use the buttons below to promote or revoke Lab Admins."
                } else {
                  "The first registered user holds Owner access and can assign or revoke Lab Admin privileges for team members."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }
        }

        if (uiState.allUsers.isEmpty()) {
          item {
            Text(
              text = "Syncing registered accounts...",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(16.dp),
            )
          }
        } else {
          items(uiState.allUsers, key = { it.id }) { account ->
            OwnerUserCard(
              account = account,
              isSelf = account.id == uiState.currentUser?.id,
              viewerIsOwner = isOwner,
              onGrantAdmin = { viewModel.grantAdminAccess(account) },
              onRevokeAdmin = { viewModel.revokeAdminAccess(account) },
            )
          }
        }
      }
    }
  }

  approveTarget?.let { booking ->
    ApproveBookingDialog(
      booking = booking,
      onConfirm = { phlebName, phlebPhone, remark ->
        viewModel.approveBooking(booking, phlebName, phlebPhone, remark)
        approveTarget = null
      },
      onDismiss = { approveTarget = null },
    )
  }

  rejectTarget?.let { booking ->
    RejectBookingDialog(
      booking = booking,
      onConfirm = { reason ->
        viewModel.rejectBooking(booking, reason)
        rejectTarget = null
      },
      onDismiss = { rejectTarget = null },
    )
  }

  deleteTarget?.let { booking ->
    DeleteBookingDialog(
      booking = booking,
      onConfirm = {
        viewModel.deleteBooking(booking)
        deleteTarget = null
      },
      onDismiss = { deleteTarget = null },
    )
  }

  uploadTarget?.let { booking ->
    UploadReportModal(
      booking = booking,
      initialResults = booking.report?.results ?: viewModel.buildDefaultResultsForBooking(booking),
      onPublish = { pathologist, notes, results, attachedFile ->
        viewModel.uploadReport(booking, pathologist, notes, results, attachedFile)
        uploadTarget = null
      },
      onDismiss = { uploadTarget = null },
    )
  }
}

@Composable
private fun AdminStatPill(label: String, count: Int, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = count.toString(),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(label, style = MaterialTheme.typography.labelSmall)
    }
  }
}

@Composable
private fun AdminBookingCard(
  booking: TestBooking,
  onApprove: () -> Unit,
  onReject: () -> Unit,
  onAdvanceStatus: (BookingStatus) -> Unit,
  onUploadReport: () -> Unit,
  onDeleteBooking: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${booking.bookingId} • $${booking.totalAmount}",
            style = ClinicalMonoStyle,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = booking.patientName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
          BookingStatusChip(status = booking.status)
          IconButton(
            onClick = onDeleteBooking,
            modifier = Modifier.testTag("admin_delete_${booking.bookingId}"),
          ) {
            Icon(
              imageVector = Icons.Filled.DeleteOutline,
              contentDescription = "Delete booking ${booking.bookingId}",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Text(
        text = booking.tests.joinToString(", ") { it.name },
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
      )

      Text(
        text = "Slot: ${booking.preferredDate} (${booking.preferredSlot})\n" +
          "Address: ${booking.collectionAddress}\n" +
          "Phone: ${booking.patientPhone} • Doctor: ${booking.prescribedByDoctor}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      BookingTimelineBar(status = booking.status)

      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

      when (booking.status) {
        BookingStatus.PENDING_APPROVAL -> {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
              onClick = onApprove,
              modifier = Modifier.weight(1f).testTag("admin_approve_${booking.bookingId}"),
            ) {
              Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Approve")
            }
            OutlinedButton(
              onClick = onReject,
              colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
              modifier = Modifier.weight(1f).testTag("admin_reject_${booking.bookingId}"),
            ) {
              Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Decline")
            }
          }
        }

        BookingStatus.APPROVED,
        BookingStatus.PHLEBOTOMIST_DISPATCHED,
        BookingStatus.SAMPLE_COLLECTED,
        BookingStatus.IN_LAB_TESTING -> {
          val next = booking.status.nextStep()
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              if (next != null && next != BookingStatus.REPORT_READY) {
                Button(
                  onClick = { onAdvanceStatus(next) },
                  modifier = Modifier.weight(1f).testTag("admin_advance_${booking.bookingId}"),
                ) {
                  Icon(
                    imageVector = when (next) {
                      BookingStatus.PHLEBOTOMIST_DISPATCHED -> Icons.AutoMirrored.Filled.DirectionsBike
                      BookingStatus.SAMPLE_COLLECTED -> Icons.Filled.LocalShipping
                      else -> Icons.Filled.Science
                    },
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text("Mark: ${next.shortLabel}")
                }
              }
              Button(
                onClick = onUploadReport,
                colors = if (booking.status == BookingStatus.IN_LAB_TESTING) {
                  ButtonDefaults.buttonColors()
                } else {
                  ButtonDefaults.filledTonalButtonColors()
                },
                modifier = Modifier.weight(1f).testTag("admin_upload_report_${booking.bookingId}"),
              ) {
                Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Upload Report")
              }
            }
          }
        }

        BookingStatus.REPORT_READY -> {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Report ${booking.report?.reportId ?: ""} Published",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
            )
            TextButton(onClick = onUploadReport) {
              Text("Edit Report")
            }
          }
        }

        BookingStatus.REJECTED -> {
          Text(
            text = "Reason: ${booking.adminRemark}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
      }
    }
  }
}

@Composable
private fun ApproveBookingDialog(
  booking: TestBooking,
  onConfirm: (String, String, String) -> Unit,
  onDismiss: () -> Unit,
) {
  val presets = remember {
    listOf(
      "Marcus Chen (Phlebotomist)" to "+1 (555) 901-3342",
      "Priya Nair (Phlebotomist)" to "+1 (555) 774-2219",
      "David Ross (Phlebotomist)" to "+1 (555) 612-8804",
    )
  }
  var phlebName by remember { mutableStateOf(presets[0].first) }
  var phlebPhone by remember { mutableStateOf(presets[0].second) }
  var remark by remember { mutableStateOf("Slot confirmed. Cold-chain kit assigned.") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Approve ${booking.bookingId}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Assign a certified phlebotomist for ${booking.patientName}'s home visit.",
          style = MaterialTheme.typography.bodySmall,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(presets) { (name, phone) ->
            FilterChip(
              selected = phlebName == name,
              onClick = { phlebName = name; phlebPhone = phone },
              label = { Text(name.substringBefore(" (")) },
              leadingIcon = { Icon(Icons.Filled.PersonPin, contentDescription = null, modifier = Modifier.size(16.dp)) },
            )
          }
        }
        OutlinedTextField(
          value = phlebName,
          onValueChange = { phlebName = it },
          label = { Text("Phlebotomist Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = phlebPhone,
          onValueChange = { phlebPhone = it },
          label = { Text("Phlebotomist Phone") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = remark,
          onValueChange = { remark = it },
          label = { Text("Admin Remark") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(onClick = { onConfirm(phlebName, phlebPhone, remark) }) {
        Text("Approve & Assign")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
private fun RejectBookingDialog(
  booking: TestBooking,
  onConfirm: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var reason by remember { mutableStateOf("Requested morning slot is full. Please select another slot.") }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Decline ${booking.bookingId}") },
    text = {
      OutlinedTextField(
        value = reason,
        onValueChange = { reason = it },
        label = { Text("Reason for patient") },
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
      )
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(reason) },
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
      ) {
        Text("Decline Booking")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
private fun DeleteBookingDialog(
  booking: TestBooking,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Delete ${booking.bookingId}?") },
    text = {
      Text("This permanently removes ${booking.patientName}'s booking record from Firestore.")
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
      ) {
        Text("Delete Booking")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
private fun OwnerUserCard(
  account: UserAccount,
  isSelf: Boolean,
  viewerIsOwner: Boolean,
  onGrantAdmin: () -> Unit,
  onRevokeAdmin: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        UserAvatarImage(avatarUri = account.avatarUri, fullName = account.fullName, size = 46.dp)
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = account.fullName + if (isSelf) " (You)" else "",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Text(
            text = account.email,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (account.phone.isNotBlank()) {
            Text(
              text = account.phone,
              style = ClinicalMonoStyle,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        Surface(
          shape = MaterialTheme.shapes.small,
          color = when (account.role) {
            UserRole.OWNER -> MaterialTheme.colorScheme.primary
            UserRole.ADMIN -> MaterialTheme.colorScheme.secondaryContainer
            UserRole.CUSTOMER -> MaterialTheme.colorScheme.surfaceVariant
          },
        ) {
          Text(
            text = when (account.role) {
              UserRole.OWNER -> "OWNER"
              UserRole.ADMIN -> "ADMIN"
              UserRole.CUSTOMER -> "CUSTOMER"
            },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = when (account.role) {
              UserRole.OWNER -> MaterialTheme.colorScheme.onPrimary
              UserRole.ADMIN -> MaterialTheme.colorScheme.onSecondaryContainer
              UserRole.CUSTOMER -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      if (viewerIsOwner && !isSelf && account.role != UserRole.OWNER) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          if (account.role == UserRole.CUSTOMER) {
            FilledTonalButton(
              onClick = onGrantAdmin,
              modifier = Modifier.testTag("grant_admin_${account.id}"),
            ) {
              Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Promote to Lab Admin")
            }
          } else {
            OutlinedButton(
              onClick = onRevokeAdmin,
              colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
              modifier = Modifier.testTag("revoke_admin_${account.id}"),
            ) {
              Text("Revoke Admin Access")
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UploadReportModal(
  booking: TestBooking,
  initialResults: List<LabResultParameter>,
  onPublish: (String, String, List<LabResultParameter>, String?) -> Unit,
  onDismiss: () -> Unit,
) {
  var pathologist by remember { mutableStateOf(booking.report?.pathologistName ?: "Dr. Elena Vance, MD (Pathology)") }
  var notes by remember {
    mutableStateOf(
      booking.report?.clinicalNotes
        ?: "Sample integrity verified. Automated biochemical & hematological assay completed within quality control limits.",
    )
  }
  var attachedFileName by remember { mutableStateOf(booking.report?.attachedDocumentName) }
  val editableResults = remember {
    mutableStateListOf<LabResultParameter>().apply { addAll(initialResults) }
  }

  val attachDocLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    uri?.let {
      attachedFileName = it.lastPathSegment?.substringAfterLast('/') ?: "lab_attachment.pdf"
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Upload Diagnostic Report (${booking.bookingId})",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "Patient: ${booking.patientName} • Enter observed lab values below to generate the customer's downloadable PDF.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      OutlinedTextField(
        value = pathologist,
        onValueChange = { pathologist = it },
        label = { Text("Verifying Pathologist") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      OutlinedButton(
        onClick = { attachDocLauncher.launch(arrayOf("application/pdf", "image/*")) },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(attachedFileName ?: "Optional: Attach External Lab Sheet (PDF/Image)")
      }

      Text("Biomarker Results", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

      editableResults.forEachIndexed { idx, param ->
        Surface(
          shape = MaterialTheme.shapes.small,
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(param.parameterName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
              Text(
                "Ref: ${param.referenceRange} ${param.unit}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            OutlinedTextField(
              value = param.observedValue,
              onValueChange = { newVal ->
                editableResults[idx] = param.copy(observedValue = newVal)
              },
              label = { Text("Observed Value (${param.unit})") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(ResultFlag.entries) { flagOption ->
                FilterChip(
                  selected = param.flag == flagOption,
                  onClick = { editableResults[idx] = param.copy(flag = flagOption) },
                  label = { Text(flagOption.label) },
                )
              }
            }
          }
        }
      }

      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text("Pathologist Clinical Remarks") },
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
      )

      Button(
        onClick = {
          onPublish(pathologist, notes, editableResults.toList(), attachedFileName)
        },
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("publish_report_button"),
      ) {
        Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("Publish Report & Enable Customer PDF", fontWeight = FontWeight.Bold)
      }
      Spacer(Modifier.height(16.dp))
    }
  }
}
