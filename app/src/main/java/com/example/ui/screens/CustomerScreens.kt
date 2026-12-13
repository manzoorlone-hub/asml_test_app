package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalInformation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.BookingStatus
import com.example.data.DiagnosticTest
import com.example.data.TestBooking
import com.example.data.TestCategory
import com.example.ui.AppUiState
import com.example.ui.MainViewModel
import com.example.ui.components.BookingStatusChip
import com.example.ui.components.BookingTimelineBar
import com.example.ui.components.ResultFlagChip
import com.example.ui.theme.ClinicalMonoStyle
import com.example.utils.PdfReportGenerator

@Composable
fun CustomerHomeScreen(
  uiState: AppUiState,
  viewModel: MainViewModel,
  onNavigateToBookings: () -> Unit,
  onNavigateToReports: () -> Unit,
) {
  var showBookingSheet by remember { mutableStateOf(false) }
  var detailTest by remember { mutableStateOf<DiagnosticTest?>(null) }

  val userBookings = remember(uiState.bookings, uiState.currentUser) {
    uiState.bookings.filter { it.customerId == uiState.currentUser?.id }
  }
  val activeCount = userBookings.count {
    it.status != BookingStatus.REPORT_READY && it.status != BookingStatus.REJECTED
  }
  val readyCount = userBookings.count { it.status == BookingStatus.REPORT_READY }

  Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = 12.dp,
        bottom = if (uiState.cartTests.isNotEmpty()) 104.dp else 24.dp,
      ),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Card(
          shape = MaterialTheme.shapes.large,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        ) {
          Column {
            Box(modifier = Modifier.fillMaxWidth().height(132.dp)) {
              Image(
                painter = painterResource(id = R.drawable.img_lab_hero),
                contentDescription = "Home sample collection banner",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
              )
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
              )
              Column(
                modifier = Modifier
                  .align(Alignment.BottomStart)
                  .padding(16.dp),
              ) {
                Text(
                  text = "Hello, ${uiState.currentUser?.fullName?.substringBefore(" ") ?: "Patient"}",
                  style = MaterialTheme.typography.headlineSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
                Text(
                  text = "Book certified phlebotomists for safe doorstep blood & lab sample pickup.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f),
                )
              }
            }

            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              QuickStatTile(
                label = "Active Visits",
                value = activeCount.toString(),
                modifier = Modifier.weight(1f),
                onClick = onNavigateToBookings,
              )
              QuickStatTile(
                label = "PDF Reports",
                value = readyCount.toString(),
                modifier = Modifier.weight(1f),
                onClick = onNavigateToReports,
              )
              QuickStatTile(
                label = "Lab Tests",
                value = uiState.allTests.size.toString(),
                modifier = Modifier.weight(1f),
                onClick = {},
              )
            }
          }
        }
      }

      item {
        OutlinedTextField(
          value = uiState.searchQuery,
          onValueChange = viewModel::updateSearchQuery,
          placeholder = { Text("Search CBC, Lipid Profile, Thyroid, HbA1c...") },
          leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
          trailingIcon = {
            if (uiState.searchQuery.isNotEmpty()) {
              IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                Icon(Icons.Filled.Close, contentDescription = "Clear search")
              }
            }
          },
          singleLine = true,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.fillMaxWidth().testTag("catalog_search_input"),
        )
      }

      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(TestCategory.entries) { category ->
            FilterChip(
              selected = uiState.selectedCategory == category,
              onClick = { viewModel.selectCategory(category) },
              label = { Text(category.displayName) },
            )
          }
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Doctor-Prescribed Diagnostic Tests (${uiState.filteredTests.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      if (uiState.filteredTests.isEmpty()) {
        item {
          Card(
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Icon(
                imageVector = Icons.Filled.Science,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
              )
              Spacer(Modifier.height(8.dp))
              Text("No matching diagnostic tests found.", style = MaterialTheme.typography.titleSmall)
              Text(
                "Try clearing your search or choosing 'All Tests'.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(uiState.filteredTests, key = { it.id }) { test ->
          val isAdded = test.id in uiState.cartTestIds
          DiagnosticTestCard(
            test = test,
            isAdded = isAdded,
            onToggleCart = { viewModel.toggleTestInCart(test.id) },
            onInspect = { detailTest = test },
          )
        }
      }
    }

    // Floating Checkout Bar
    AnimatedVisibility(
      visible = uiState.cartTests.isNotEmpty(),
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(16.dp),
    ) {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primary,
        shadowElevation = 8.dp,
        modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Filled.ShoppingBag,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(Modifier.width(10.dp))
            Column {
              Text(
                text = "${uiState.cartTests.size} test(s) selected",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Total $${uiState.cartTotal} • Free Home Collection",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
              )
            }
          }
          Button(
            onClick = { showBookingSheet = true },
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.surface,
              contentColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier.testTag("proceed_booking_button"),
          ) {
            Text("Book Visit", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }

  detailTest?.let { test ->
    TestDetailModal(
      test = test,
      isAdded = test.id in uiState.cartTestIds,
      onToggle = { viewModel.toggleTestInCart(test.id) },
      onDismiss = { detailTest = null },
    )
  }

  if (showBookingSheet) {
    BookingCheckoutModal(
      uiState = uiState,
      viewModel = viewModel,
      onDismiss = { showBookingSheet = false },
      onBookedSuccess = {
        showBookingSheet = false
        onNavigateToBookings()
      },
    )
  }
}

@Composable
private fun QuickStatTile(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    modifier = modifier,
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun DiagnosticTestCard(
  test: DiagnosticTest,
  isAdded: Boolean,
  onToggleCart: () -> Unit,
  onInspect: () -> Unit,
) {
  Card(
    onClick = onInspect,
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
              text = test.code,
              style = ClinicalMonoStyle,
              color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(8.dp))
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
            ) {
              Text(
                text = test.category.displayName,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
          Spacer(Modifier.height(4.dp))
          Text(
            text = test.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        Spacer(Modifier.width(12.dp))
        Text(
          text = "$${test.priceUsd}",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      Spacer(Modifier.height(6.dp))
      Text(
        text = test.description,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )

      Spacer(Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Sample: ${test.sampleType} • TAT: ${test.turnaroundTime}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (test.fastingRequired) {
            Text(
              text = "${test.fastingHours}h Fasting Required",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.tertiary,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
        Spacer(Modifier.width(8.dp))
        if (isAdded) {
          OutlinedButton(
            onClick = onToggleCart,
            modifier = Modifier.testTag("test_toggle_${test.id}"),
          ) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Added")
          }
        } else {
          Button(
            onClick = onToggleCart,
            modifier = Modifier.testTag("test_toggle_${test.id}"),
          ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Select")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TestDetailModal(
  test: DiagnosticTest,
  isAdded: Boolean,
  onToggle: () -> Unit,
  onDismiss: () -> Unit,
) {
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
      Text(
        text = "${test.code} • ${test.category.displayName}",
        style = ClinicalMonoStyle,
        color = MaterialTheme.colorScheme.primary,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = test.name,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
      )
      Spacer(Modifier.height(8.dp))
      Text(text = test.description, style = MaterialTheme.typography.bodyMedium)
      Spacer(Modifier.height(12.dp))

      Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("Sample Type: ${test.sampleType}", style = MaterialTheme.typography.bodySmall)
          Text("Turnaround Time: ${test.turnaroundTime}", style = MaterialTheme.typography.bodySmall)
          Text(
            if (test.fastingRequired) "Preparation: ${test.fastingHours} hours fasting required (water permitted)"
            else "Preparation: No fasting required",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Spacer(Modifier.height(14.dp))
      Text(
        text = "Included Biomarkers (${test.parameters.size})",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
      )
      Spacer(Modifier.height(6.dp))
      test.parameters.forEach { param ->
        Row(
          modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(param.name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
          Text(
            "${param.normalRange} ${param.unit}",
            style = ClinicalMonoStyle.copy(fontSize = MaterialTheme.typography.bodySmall.fontSize),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
      }

      Spacer(Modifier.height(18.dp))
      Button(
        onClick = {
          onToggle()
          onDismiss()
        },
        modifier = Modifier.fillMaxWidth().height(48.dp),
      ) {
        Text(
          if (isAdded) "Remove from Booking" else "Add to Home Collection ($${test.priceUsd})",
        )
      }
      Spacer(Modifier.height(18.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookingCheckoutModal(
  uiState: AppUiState,
  viewModel: MainViewModel,
  onDismiss: () -> Unit,
  onBookedSuccess: () -> Unit,
) {
  val user = uiState.currentUser
  var patientName by remember { mutableStateOf(user?.fullName ?: "") }
  var patientPhone by remember { mutableStateOf(user?.phone ?: "") }
  var address by remember { mutableStateOf(user?.address ?: "") }
  var doctor by remember { mutableStateOf("") }
  val dates = remember { listOf("Today (13 Dec)", "Tomorrow (14 Dec)", "15 Dec 2026") }
  val slots = remember {
    listOf("06:30 AM - 08:00 AM", "08:30 AM - 10:00 AM", "10:30 AM - 12:30 PM", "04:00 PM - 06:00 PM")
  }
  var selectedDate by remember { mutableStateOf(dates[1]) }
  var selectedSlot by remember { mutableStateOf(slots[0]) }
  var errorMsg by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = "Schedule Home Sample Collection",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "${uiState.cartTests.size} test(s) • Total $${uiState.cartTotal}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
      )

      AnimatedVisibility(visible = errorMsg != null) {
        OnScreenErrorBanner(message = errorMsg.orEmpty())
      }

      OutlinedTextField(
        value = patientName,
        onValueChange = { patientName = it; errorMsg = null },
        label = { Text("Patient Full Name") },
        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = patientPhone,
        onValueChange = { patientPhone = it; errorMsg = null },
        label = { Text("Contact Phone") },
        leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = address,
        onValueChange = { address = it; errorMsg = null },
        label = { Text("Home Collection Address") },
        leadingIcon = { Icon(Icons.Filled.Home, contentDescription = null) },
        minLines = 2,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = doctor,
        onValueChange = { doctor = it },
        label = { Text("Prescribing Doctor (Optional)") },
        placeholder = { Text("e.g., Dr. R. Mehta") },
        leadingIcon = { Icon(Icons.Filled.LocalHospital, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      Text("Preferred Date", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(dates) { d ->
          FilterChip(
            selected = selectedDate == d,
            onClick = { selectedDate = d },
            label = { Text(d) },
            leadingIcon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp)) },
          )
        }
      }

      Text("Phlebotomist Visit Slot", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(slots) { s ->
          FilterChip(
            selected = selectedSlot == s,
            onClick = { selectedSlot = s },
            label = { Text(s) },
            leadingIcon = { Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp)) },
          )
        }
      }

      Spacer(Modifier.height(6.dp))
      Button(
        onClick = {
          viewModel.submitBooking(
            patientName = patientName,
            patientPhone = patientPhone,
            collectionAddress = address,
            prescribedByDoctor = doctor,
            preferredDate = selectedDate,
            preferredSlot = selectedSlot,
            onDone = { err ->
              if (err != null) {
                errorMsg = err
              } else {
                onBookedSuccess()
              }
            },
          )
        },
        enabled = !uiState.isBusy,
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_booking_button"),
      ) {
        Text(
          if (uiState.isBusy) "Submitting to Lab..." else "Confirm Home Collection ($${uiState.cartTotal})",
          fontWeight = FontWeight.Bold,
        )
      }
      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
fun CustomerBookingsScreen(
  uiState: AppUiState,
  viewModel: MainViewModel,
  reportsOnly: Boolean = false,
) {
  val context = LocalContext.current
  var selectedReportBooking by remember { mutableStateOf<TestBooking?>(null) }
  var pendingDownloadBooking by remember { mutableStateOf<TestBooking?>(null) }

  val savePdfLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/pdf"),
  ) { uri ->
    val targetBooking = pendingDownloadBooking
    if (uri != null && targetBooking != null) {
      runCatching {
        context.contentResolver.openOutputStream(uri)?.use { out ->
          PdfReportGenerator.writeReportPdf(targetBooking, out)
        }
      }.onSuccess {
        viewModel.showSnackbar("PDF saved successfully for ${targetBooking.bookingId}!")
      }.onFailure {
        viewModel.showSnackbar("Could not save PDF: ${it.message}")
      }
    }
    pendingDownloadBooking = null
  }

  val bookingsList = remember(uiState.bookings, uiState.currentUser, reportsOnly) {
    val mine = uiState.bookings.filter { it.customerId == uiState.currentUser?.id }
    if (reportsOnly) mine.filter { it.status == BookingStatus.REPORT_READY && it.report != null } else mine
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(
        text = if (reportsOnly) "Diagnostic Lab Reports (PDF)" else "My Diagnostic Bookings",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = if (reportsOnly) {
          "View pathologist-verified results and download official PDF reports."
        } else {
          "Track phlebotomist dispatch, lab testing progress, and uploaded PDF reports."
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    if (uiState.syncErrorMessage != null) {
      item {
        OnScreenErrorBanner(message = uiState.syncErrorMessage)
      }
    }

    if (bookingsList.isEmpty()) {
      item {
        Card(
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = if (reportsOnly) Icons.Filled.PictureAsPdf else Icons.Filled.Biotech,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(40.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
              text = if (reportsOnly) "No uploaded reports yet." else "No diagnostic bookings yet.",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = if (reportsOnly) "Reports appear here as soon as the Lab Admin uploads them."
              else "Select tests from the Home catalog to book doorstep collection.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(bookingsList, key = { it.documentId }) { booking ->
        CustomerBookingCard(
          booking = booking,
          onViewReport = { selectedReportBooking = booking },
          onDownloadPdf = {
            pendingDownloadBooking = booking
            savePdfLauncher.launch("ASML_Report_${booking.bookingId}.pdf")
          },
          onSharePdf = { shareBookingPdf(context, booking, viewModel) },
        )
      }
    }
  }

  selectedReportBooking?.let { booking ->
    ReportPreviewModal(
      booking = booking,
      onDownloadPdf = {
        pendingDownloadBooking = booking
        savePdfLauncher.launch("ASML_Report_${booking.bookingId}.pdf")
      },
      onSharePdf = { shareBookingPdf(context, booking, viewModel) },
      onDismiss = { selectedReportBooking = null },
    )
  }
}

@Composable
private fun CustomerBookingCard(
  booking: TestBooking,
  onViewReport: () -> Unit,
  onDownloadPdf: () -> Unit,
  onSharePdf: () -> Unit,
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
        Column {
          Text(
            text = booking.bookingId,
            style = ClinicalMonoStyle,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${booking.preferredDate} • ${booking.preferredSlot}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        BookingStatusChip(status = booking.status)
      }

      Text(
        text = booking.tests.joinToString(" + ") { it.name },
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )

      BookingTimelineBar(status = booking.status)

      Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Text(
            text = "Phlebotomist: ${booking.phlebotomistName}" +
              if (booking.phlebotomistPhone.isNotBlank()) " (${booking.phlebotomistPhone})" else "",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
          )
          Text(
            text = "Address: ${booking.collectionAddress}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (booking.adminRemark.isNotBlank()) {
            Text(
              text = "Lab Update: ${booking.adminRemark}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      if (booking.status == BookingStatus.REPORT_READY && booking.report != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = onViewReport,
            modifier = Modifier.weight(1f).testTag("view_report_${booking.bookingId}"),
          ) {
            Icon(Icons.Filled.MedicalInformation, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("View Report")
          }
          OutlinedButton(
            onClick = onDownloadPdf,
            modifier = Modifier.weight(1f).testTag("download_pdf_${booking.bookingId}"),
          ) {
            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Save PDF")
          }
          IconButton(onClick = onSharePdf) {
            Icon(Icons.Filled.Share, contentDescription = "Share PDF report")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportPreviewModal(
  booking: TestBooking,
  onDownloadPdf: () -> Unit,
  onSharePdf: () -> Unit,
  onDismiss: () -> Unit,
) {
  val report = booking.report ?: return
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
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Text(
            text = "ASML DIAGNOSTIC REPORT",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimary,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${report.reportId} • ${booking.bookingId}",
            style = ClinicalMonoStyle,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = "Patient: ${booking.patientName} • Uploaded: ${report.uploadedAt}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimary,
          )
        }
      }

      report.attachedDocumentName?.let { docName ->
        Text(
          text = "Attached Lab Document: $docName",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      Text("Assay Results", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

      report.results.forEach { param ->
        Surface(
          shape = MaterialTheme.shapes.small,
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(param.parameterName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
              Text(
                text = "Ref: ${param.referenceRange} ${param.unit}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = "${param.observedValue} ${param.unit}",
                style = ClinicalMonoStyle,
                fontWeight = FontWeight.Bold,
              )
              Spacer(Modifier.height(3.dp))
              ResultFlagChip(flag = param.flag)
            }
          }
        }
      }

      Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("Pathologist Remarks", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
          Text(report.clinicalNotes, style = MaterialTheme.typography.bodySmall)
          Text(
            text = "Verified by: ${report.pathologistName}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onDownloadPdf,
          modifier = Modifier.weight(1f).height(48.dp).testTag("modal_save_pdf_button"),
        ) {
          Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Download PDF")
        }
        OutlinedButton(
          onClick = onSharePdf,
          modifier = Modifier.weight(1f).height(48.dp).testTag("modal_share_pdf_button"),
        ) {
          Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Open / Share")
        }
      }
      Spacer(Modifier.height(16.dp))
    }
  }
}

private fun shareBookingPdf(context: Context, booking: TestBooking, viewModel: MainViewModel) {
  runCatching {
    val file = PdfReportGenerator.generateReportToCache(context, booking)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "application/pdf"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, "ASML Lab Report - ${booking.bookingId}")
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share or View PDF Report"))
  }.onFailure {
    viewModel.showSnackbar("Unable to share PDF: ${it.message}")
  }
}
