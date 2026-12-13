package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CenterBranding
import com.example.ui.AuthFormState
import com.example.ui.AuthViewModel
import com.example.ui.components.CenterLogoImage

private enum class AuthSubScreen {
  LOGIN,
  REGISTER,
  FORGOT_PASSWORD,
}

@Composable
fun AuthScreenRoot(
  authState: AuthFormState,
  branding: CenterBranding,
  authViewModel: AuthViewModel,
) {
  var currentSubScreen by remember { mutableStateOf(AuthSubScreen.LOGIN) }

  if (currentSubScreen != AuthSubScreen.LOGIN) {
    BackHandler {
      if (currentSubScreen == AuthSubScreen.FORGOT_PASSWORD) {
        authViewModel.resetForgotFlow()
      }
      currentSubScreen = AuthSubScreen.LOGIN
    }
  }

  Surface(
    modifier = Modifier.fillMaxSize(),
    color = MaterialTheme.colorScheme.background,
  ) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .navigationBarsPadding()
        .imePadding(),
    ) {
      val isWide = maxWidth >= 720.dp

      if (isWide) {
        Row(modifier = Modifier.fillMaxSize()) {
          Column(
            modifier = Modifier
              .weight(0.45f)
              .fillMaxHeight()
              .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
              .verticalScroll(rememberScrollState())
              .padding(28.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            AuthHeroSection(branding = branding, compact = false)
            Spacer(Modifier.height(24.dp))
            FirebaseAuthStatusCard()
          }

          Box(
            modifier = Modifier
              .weight(0.55f)
              .fillMaxHeight()
              .verticalScroll(rememberScrollState())
              .padding(32.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()) {
              when (currentSubScreen) {
                AuthSubScreen.LOGIN -> LoginForm(
                  authState = authState,
                  authViewModel = authViewModel,
                  onNavigateRegister = { currentSubScreen = AuthSubScreen.REGISTER },
                  onNavigateForgot = {
                    authViewModel.resetForgotFlow()
                    currentSubScreen = AuthSubScreen.FORGOT_PASSWORD
                  },
                )
                AuthSubScreen.REGISTER -> RegisterForm(
                  authState = authState,
                  authViewModel = authViewModel,
                  onBackToLogin = { currentSubScreen = AuthSubScreen.LOGIN },
                )
                AuthSubScreen.FORGOT_PASSWORD -> ForgotPasswordForm(
                  authState = authState,
                  authViewModel = authViewModel,
                  onBackToLogin = {
                    authViewModel.resetForgotFlow()
                    currentSubScreen = AuthSubScreen.LOGIN
                  },
                )
              }
            }
          }
        }
      } else {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Column(modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
            AuthHeroSection(branding = branding, compact = true)
            Spacer(Modifier.height(16.dp))

            when (currentSubScreen) {
              AuthSubScreen.LOGIN -> {
                LoginForm(
                  authState = authState,
                  authViewModel = authViewModel,
                  onNavigateRegister = { currentSubScreen = AuthSubScreen.REGISTER },
                  onNavigateForgot = {
                    authViewModel.resetForgotFlow()
                    currentSubScreen = AuthSubScreen.FORGOT_PASSWORD
                  },
                )
                Spacer(Modifier.height(16.dp))
                FirebaseAuthStatusCard()
              }
              AuthSubScreen.REGISTER -> RegisterForm(
                authState = authState,
                authViewModel = authViewModel,
                onBackToLogin = { currentSubScreen = AuthSubScreen.LOGIN },
              )
              AuthSubScreen.FORGOT_PASSWORD -> ForgotPasswordForm(
                authState = authState,
                authViewModel = authViewModel,
                onBackToLogin = {
                  authViewModel.resetForgotFlow()
                  currentSubScreen = AuthSubScreen.LOGIN
                },
              )
            }
            Spacer(Modifier.height(24.dp))
          }
        }
      }
    }
  }
}

@Composable
private fun AuthHeroSection(branding: CenterBranding, compact: Boolean) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(if (compact) 136.dp else 190.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_lab_hero),
          contentDescription = "ASML Diagnostic Laboratory illustration",
          modifier = Modifier.fillMaxSize(),
          contentScale = ContentScale.Crop,
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        )
        Surface(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(12.dp),
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        ) {
          Text(
            text = "Home Collection • PDF Reports",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }

      Row(
        modifier = Modifier.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CenterLogoImage(branding = branding, size = 52.dp)
        Spacer(Modifier.width(14.dp))
        Column {
          Text(
            text = "asml_test",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = branding.centerName,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = branding.tagline,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun LoginForm(
  authState: AuthFormState,
  authViewModel: AuthViewModel,
  onNavigateRegister: () -> Unit,
  onNavigateForgot: () -> Unit,
) {
  var showPassword by remember { mutableStateOf(false) }

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(modifier = Modifier.padding(20.dp)) {
      Text(
        text = "Sign In to Diagnostic Portal",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = "Sign in with your registered email & password to book or manage lab tests.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(Modifier.height(16.dp))

      AnimatedVisibility(visible = authState.loginError != null) {
        OnScreenErrorBanner(
          message = authState.loginError.orEmpty(),
          modifier = Modifier.padding(bottom = 14.dp),
        )
      }

      OutlinedTextField(
        value = authState.loginEmail,
        onValueChange = authViewModel::onLoginEmailChange,
        label = { Text("Email Address") },
        placeholder = { Text("patient@example.com") },
        leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
        isError = authState.loginEmailError != null,
        supportingText = authState.loginEmailError?.let { err -> { Text(err) } },
        enabled = !authState.isLoading,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
          keyboardType = KeyboardType.Email,
          imeAction = ImeAction.Next,
        ),
        modifier = Modifier.fillMaxWidth().testTag("login_email_input"),
      )

      Spacer(Modifier.height(10.dp))

      OutlinedTextField(
        value = authState.loginPassword,
        onValueChange = authViewModel::onLoginPasswordChange,
        label = { Text("Password") },
        placeholder = { Text("Enter your password") },
        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
        trailingIcon = {
          IconButton(onClick = { showPassword = !showPassword }) {
            Icon(
              imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
              contentDescription = if (showPassword) "Hide password" else "Show password",
            )
          }
        },
        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        isError = authState.loginPasswordError != null,
        supportingText = authState.loginPasswordError?.let { err -> { Text(err) } },
        enabled = !authState.isLoading,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
          keyboardType = KeyboardType.Password,
          imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { authViewModel.submitLogin() }),
        modifier = Modifier.fillMaxWidth().testTag("login_password_input"),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        TextButton(
          onClick = onNavigateForgot,
          enabled = !authState.isLoading,
          modifier = Modifier.testTag("forgot_password_button"),
        ) {
          Text("Forgot Password?")
        }
      }

      Spacer(Modifier.height(6.dp))

      Button(
        onClick = { authViewModel.submitLogin() },
        enabled = !authState.isLoading,
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("login_submit_button"),
        shape = MaterialTheme.shapes.small,
      ) {
        if (authState.isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Spacer(Modifier.width(10.dp))
          Text("Signing In...", style = MaterialTheme.typography.labelLarge)
        } else {
          Text("Sign In", style = MaterialTheme.typography.labelLarge)
        }
      }

      Spacer(Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "New patient?",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(
          onClick = onNavigateRegister,
          enabled = !authState.isLoading,
          modifier = Modifier.testTag("register_nav_button"),
        ) {
          Text("Register Account", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun RegisterForm(
  authState: AuthFormState,
  authViewModel: AuthViewModel,
  onBackToLogin: () -> Unit,
) {
  var showPassword by remember { mutableStateOf(false) }

  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(modifier = Modifier.padding(20.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onBackToLogin,
          enabled = !authState.isLoading,
          modifier = Modifier.testTag("register_back_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Login")
        }
        Spacer(Modifier.width(4.dp))
        Column {
          Text(
            text = "Create Patient Account",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Creates your Firebase Auth account and saves profile to Firestore.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(Modifier.height(12.dp))

      AnimatedVisibility(visible = authState.regError != null) {
        OnScreenErrorBanner(
          message = authState.regError.orEmpty(),
          modifier = Modifier.padding(bottom = 12.dp),
        )
      }

      OutlinedTextField(
        value = authState.regFullName,
        onValueChange = { authViewModel.updateRegistrationFields(fullName = it) },
        label = { Text("Full Name") },
        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
        enabled = !authState.isLoading,
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("register_name_input"),
      )
      Spacer(Modifier.height(10.dp))

      OutlinedTextField(
        value = authState.regEmail,
        onValueChange = { authViewModel.updateRegistrationFields(email = it) },
        label = { Text("Email Address") },
        leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
        enabled = !authState.isLoading,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        modifier = Modifier.fillMaxWidth().testTag("register_email_input"),
      )
      Spacer(Modifier.height(10.dp))

      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = authState.regPhone,
          onValueChange = { authViewModel.updateRegistrationFields(phone = it) },
          label = { Text("Phone") },
          leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
          enabled = !authState.isLoading,
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          modifier = Modifier.weight(1.6f).testTag("register_phone_input"),
        )
        OutlinedTextField(
          value = authState.regAge,
          onValueChange = { authViewModel.updateRegistrationFields(age = it.filter { ch -> ch.isDigit() }) },
          label = { Text("Age") },
          enabled = !authState.isLoading,
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.weight(0.9f).testTag("register_age_input"),
        )
      }
      Spacer(Modifier.height(10.dp))

      Text(
        text = "Gender",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Male", "Female", "Other").forEach { option ->
          FilterChip(
            selected = authState.regGender == option,
            onClick = { authViewModel.updateRegistrationFields(gender = option) },
            enabled = !authState.isLoading,
            label = { Text(option) },
          )
        }
      }
      Spacer(Modifier.height(8.dp))

      OutlinedTextField(
        value = authState.regAddress,
        onValueChange = { authViewModel.updateRegistrationFields(address = it) },
        label = { Text("Home Collection Address") },
        leadingIcon = { Icon(Icons.Filled.Home, contentDescription = null) },
        enabled = !authState.isLoading,
        minLines = 2,
        maxLines = 3,
        modifier = Modifier.fillMaxWidth().testTag("register_address_input"),
      )
      Spacer(Modifier.height(10.dp))

      OutlinedTextField(
        value = authState.regPassword,
        onValueChange = { authViewModel.updateRegistrationFields(password = it) },
        label = { Text("Password (min 6 chars)") },
        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
        trailingIcon = {
          IconButton(onClick = { showPassword = !showPassword }) {
            Icon(
              imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
              contentDescription = "Toggle password visibility",
            )
          }
        },
        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        enabled = !authState.isLoading,
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("register_password_input"),
      )
      Spacer(Modifier.height(10.dp))

      OutlinedTextField(
        value = authState.regConfirmPassword,
        onValueChange = { authViewModel.updateRegistrationFields(confirmPassword = it) },
        label = { Text("Confirm Password") },
        leadingIcon = { Icon(Icons.Filled.VerifiedUser, contentDescription = null) },
        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
        enabled = !authState.isLoading,
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("register_confirm_input"),
      )
      Spacer(Modifier.height(16.dp))

      Button(
        onClick = { authViewModel.submitRegistration() },
        enabled = !authState.isLoading,
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("register_submit_button"),
        shape = MaterialTheme.shapes.small,
      ) {
        if (authState.isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Spacer(Modifier.width(10.dp))
          Text("Creating Account...", style = MaterialTheme.typography.labelLarge)
        } else {
          Text("Create Account & Sign In", style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }
}

@Composable
private fun ForgotPasswordForm(
  authState: AuthFormState,
  authViewModel: AuthViewModel,
  onBackToLogin: () -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(modifier = Modifier.padding(20.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onBackToLogin,
          enabled = !authState.isLoading,
          modifier = Modifier.testTag("forgot_back_button"),
        ) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Login")
        }
        Spacer(Modifier.width(4.dp))
        Column {
          Text(
            text = "Reset Your Password",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Firebase will send a password reset link to your registered email.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Spacer(Modifier.height(14.dp))

      AnimatedVisibility(visible = authState.forgotError != null) {
        OnScreenErrorBanner(
          message = authState.forgotError.orEmpty(),
          modifier = Modifier.padding(bottom = 12.dp),
        )
      }

      AnimatedVisibility(visible = authState.forgotSuccessMessage != null) {
        Surface(
          modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
          shape = MaterialTheme.shapes.small,
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Text(
            text = authState.forgotSuccessMessage.orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      OutlinedTextField(
        value = authState.forgotEmail,
        onValueChange = authViewModel::onForgotEmailChange,
        label = { Text("Registered Email") },
        placeholder = { Text("patient@example.com") },
        leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
        enabled = !authState.isLoading,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        modifier = Modifier.fillMaxWidth().testTag("forgot_email_input"),
      )

      Spacer(Modifier.height(14.dp))

      Button(
        onClick = { authViewModel.sendPasswordResetEmail() },
        enabled = !authState.isLoading,
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("forgot_send_code_button"),
        shape = MaterialTheme.shapes.small,
      ) {
        if (authState.isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Spacer(Modifier.width(10.dp))
          Text("Sending Reset Email...")
        } else {
          Text("Send Password Reset Email")
        }
      }
    }
  }
}

@Composable
fun OnScreenErrorBanner(message: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier.fillMaxWidth().testTag("on_screen_error_banner"),
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.errorContainer,
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Icon(
        imageVector = Icons.Filled.ErrorOutline,
        contentDescription = "Error",
        tint = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier.size(20.dp),
      )
      Spacer(Modifier.width(10.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onErrorContainer,
        fontWeight = FontWeight.Medium,
      )
    }
  }
}

@Composable
private fun FirebaseAuthStatusCard() {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
    ),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Icon(
        imageVector = Icons.Filled.CloudDone,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(22.dp),
      )
      Spacer(Modifier.width(10.dp))
      Column {
        Text(
          text = "Connected to Firebase Project: asml-b6b88",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "Email/Password Authentication and Cloud Firestore sync are active. The first registered account automatically receives Owner (Full Access); all subsequent sign-ups join as Patients / Customers.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
