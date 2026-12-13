package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.UserRole
import com.example.ui.AppUiState
import com.example.ui.MainViewModel
import com.example.ui.components.CenterLogoImage
import com.example.ui.components.UserAvatarImage
import com.example.ui.theme.ClinicalMonoStyle

@Composable
fun ProfileAndLogoScreen(
  uiState: AppUiState,
  viewModel: MainViewModel,
) {
  val user = uiState.currentUser ?: return
  var fullName by remember(user.id) { mutableStateOf(user.fullName) }
  var phone by remember(user.id) { mutableStateOf(user.phone) }
  var address by remember(user.id) { mutableStateOf(user.address) }
  var age by remember(user.id) { mutableStateOf(user.age) }
  var gender by remember(user.id) { mutableStateOf(user.gender) }
  var profileError by remember { mutableStateOf<String?>(null) }

  var centerName by remember(uiState.branding.centerName) { mutableStateOf(uiState.branding.centerName) }
  var tagline by remember(uiState.branding.tagline) { mutableStateOf(uiState.branding.tagline) }
  var presetIndex by remember(uiState.branding.presetLogoIndex) { mutableIntStateOf(uiState.branding.presetLogoIndex) }

  val avatarPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    uri?.let { viewModel.updateProfileAvatarUri(it.toString()) }
  }

  val logoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    uri?.let { viewModel.updateCenterLogoUri(it.toString()) }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Text(
        text = "Profile & Changeable Logo",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "Update your personal collection details, profile photo, or customize the ASML Diagnostic Centre logo.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    // Customer Profile Card
    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            UserAvatarImage(avatarUri = user.avatarUri, fullName = user.fullName, size = 72.dp)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(user.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
              Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Spacer(Modifier.height(6.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                  onClick = {
                    avatarPicker.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  },
                  modifier = Modifier.testTag("change_avatar_button"),
                ) {
                  Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Change Photo")
                }
                if (user.avatarUri != null) {
                  TextButton(onClick = { viewModel.updateProfileAvatarUri(null) }) {
                    Text("Reset")
                  }
                }
              }
            }
          }

          AnimatedVisibility(visible = profileError != null) {
            OnScreenErrorBanner(message = profileError.orEmpty())
          }

          OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it; profileError = null },
            label = { Text("Full Name") },
            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = phone,
              onValueChange = { phone = it; profileError = null },
              label = { Text("Phone Number") },
              leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
              singleLine = true,
              modifier = Modifier.weight(1.6f),
            )
            OutlinedTextField(
              value = age,
              onValueChange = { age = it.filter { ch -> ch.isDigit() } },
              label = { Text("Age") },
              singleLine = true,
              modifier = Modifier.weight(0.8f),
            )
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Male", "Female", "Other").forEach { option ->
              FilterChip(
                selected = gender == option,
                onClick = { gender = option },
                label = { Text(option) },
              )
            }
          }

          OutlinedTextField(
            value = address,
            onValueChange = { address = it; profileError = null },
            label = { Text("Default Home Sample Collection Address") },
            leadingIcon = { Icon(Icons.Filled.Home, contentDescription = null) },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
          )

          Button(
            onClick = {
              viewModel.updateUserProfile(fullName, phone, address, age, gender) { err ->
                profileError = err
              }
            },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_profile_button"),
          ) {
            Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Save Profile Changes")
          }
        }
      }
    }

    // Changeable Diagnostic Centre Logo Card
    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            text = "Diagnostic Centre Logo & Branding",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            CenterLogoImage(branding = uiState.branding, size = 68.dp)
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(uiState.branding.centerName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Spacer(Modifier.height(6.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                  onClick = {
                    logoPicker.launch(
                      PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                  },
                  modifier = Modifier.testTag("change_logo_button"),
                ) {
                  Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Upload Logo")
                }
                if (uiState.branding.customLogoUri != null) {
                  TextButton(onClick = { viewModel.updateCenterLogoUri(null) }) {
                    Text("Reset")
                  }
                }
              }
            }
          }

          Text(
            text = "Or choose a built-in lab emblem:",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          val emblemNames = listOf("ASML Crest", "Biotech", "Blood Drop", "Clinical")
          val emblemIcons = listOf(
            Icons.Filled.LocalHospital,
            Icons.Filled.Biotech,
            Icons.Filled.Bloodtype,
            Icons.Filled.MedicalServices,
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(emblemNames) { index, title ->
              val selected = presetIndex == index && uiState.branding.customLogoUri == null
              Surface(
                onClick = {
                  presetIndex = index
                  viewModel.updateCenterBrandingDetails(centerName, tagline, index)
                },
                shape = MaterialTheme.shapes.small,
                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(emblemIcons[index], contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(title, style = MaterialTheme.typography.labelMedium)
                }
              }
            }
          }

          OutlinedTextField(
            value = centerName,
            onValueChange = { centerName = it },
            label = { Text("Centre Display Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = tagline,
            onValueChange = { tagline = it },
            label = { Text("Centre Tagline") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedButton(
            onClick = { viewModel.updateCenterBrandingDetails(centerName, tagline, presetIndex) },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Apply Centre Branding")
          }
        }
      }
    }
  }
}

@Composable
fun SettingsScreen(
  uiState: AppUiState,
  viewModel: MainViewModel,
  onNavigateAbout: () -> Unit,
) {
  val context = LocalContext.current

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(
        text = "App Settings",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "Customize theme, sample collection alerts, and view cloud sync status.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Text("Appearance Theme", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = uiState.darkThemeOverride == null,
              onClick = { viewModel.setDarkTheme(null) },
              label = { Text("System") },
            )
            FilterChip(
              selected = uiState.darkThemeOverride == false,
              onClick = { viewModel.setDarkTheme(false) },
              label = { Text("Light") },
            )
            FilterChip(
              selected = uiState.darkThemeOverride == true,
              onClick = { viewModel.setDarkTheme(true) },
              label = { Text("Dark") },
            )
          }

          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(10.dp))
              Column {
                Text("Phlebotomist Arrival Alerts", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text("Notify when sample status changes", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
            Switch(
              checked = uiState.notificationsEnabled,
              onCheckedChange = viewModel::toggleNotifications,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Filled.Restaurant, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(10.dp))
              Column {
                Text("Fasting Preparation Reminders", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text("8–12h alerts for Lipid & Glucose panels", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
            Switch(
              checked = uiState.fastingRemindersEnabled,
              onCheckedChange = viewModel::toggleFastingReminders,
            )
          }
        }
      }
    }

    item {
      val user = uiState.currentUser
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Text("Firebase Cloud Sync", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
          }
          Text(
            text = "Project: asml-b6b88\nRole: ${user?.role?.label ?: "Patient"}\nUID: ${user?.id ?: ""}",
            style = ClinicalMonoStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = "Bookings, profile updates, and diagnostic reports sync in real time with Cloud Firestore. The first registered account automatically claims Owner access (/app_settings/owner_claim & /admins/{uid}); subsequent accounts register as Customers unless promoted by the Owner.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth().clickable { shareAsmlApp(context) }.padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Filled.Share, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column {
              Text("Share asml_test App", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
              Text("Invite patients or colleagues", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
          Row(
            modifier = Modifier.fillMaxWidth().clickable { onNavigateAbout() }.padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column {
              Text("About Centre & Version", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
              Text("v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})", style = ClinicalMonoStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
          }
        }
      }
    }
  }
}

@Composable
fun AboutScreen(uiState: AppUiState) {
  val context = LocalContext.current

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          CenterLogoImage(branding = uiState.branding, size = 80.dp)
          Spacer(Modifier.height(12.dp))
          Text(
            text = stringResource(R.string.app_name),
            style = ClinicalMonoStyle,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = uiState.branding.centerName,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = uiState.branding.tagline,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(12.dp))
          Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Filled.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text(
                text = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                style = ClinicalMonoStyle,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }
    }

    item {
      Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("How ASML Home Diagnostics Works", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
          Text(
            text = "1. Book prescribed blood, lipid, thyroid, diabetes, or full-body panels right from home.\n" +
              "2. Our Lab Admin confirms your time slot and dispatches a certified phlebotomist.\n" +
              "3. Samples travel in temperature-controlled cold-chain kits to ASML Central Lab.\n" +
              "4. Verified pathologists publish your report so you can preview and download the official PDF anytime.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = "Package ID: ${BuildConfig.APPLICATION_ID}",
            style = ClinicalMonoStyle,
            color = MaterialTheme.colorScheme.primary,
          )
          Spacer(Modifier.height(6.dp))
          Button(
            onClick = { shareAsmlApp(context) },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("about_share_app_button"),
          ) {
            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Share asml_test App")
          }
        }
      }
    }
  }
}

fun shareAsmlApp(context: Context) {
  val shareIntent = Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_app_subject))
    putExtra(Intent.EXTRA_TEXT, context.getString(R.string.share_app_body))
  }
  context.startActivity(Intent.createChooser(shareIntent, "Share asml_test"))
}
