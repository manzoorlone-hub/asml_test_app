package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirebaseRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

object AuthValidator {
  fun isValidEmail(email: String): Boolean =
    email.contains("@") && email.contains(".") && !email.contains(" ")

  fun validateLogin(email: String, password: String): Pair<String?, String?> {
    val trimmed = email.trim()
    val emailErr = when {
      trimmed.isEmpty() -> "Email address is required."
      !isValidEmail(trimmed) -> "Enter a valid email address (e.g., patient@example.com)."
      else -> null
    }
    val passErr = when {
      password.isEmpty() -> "Password cannot be empty."
      password.length < 6 -> "Password must be at least 6 characters."
      else -> null
    }
    return emailErr to passErr
  }

  fun validateRegistration(
    fullName: String,
    email: String,
    phone: String,
    address: String,
    age: String,
    password: String,
    confirmPassword: String,
  ): String? =
    when {
      fullName.trim().length < 2 -> "Please enter your full name (at least 2 characters)."
      !isValidEmail(email.trim()) -> "Please enter a valid email address."
      phone.trim().length < 7 -> "Please enter a valid contact phone number for phlebotomist arrival."
      address.trim().length < 6 -> "Please enter your complete home address for sample collection."
      age.trim().toIntOrNull() == null || age.trim().toInt() !in 1..120 -> "Please enter a valid age (1–120)."
      password.length < 6 -> "Password must be at least 6 characters long."
      password != confirmPassword -> "Passwords do not match. Please re-enter carefully."
      else -> null
    }
}

data class AuthFormState(
  val loginEmail: String = "",
  val loginPassword: String = "",
  val loginError: String? = null,
  val loginEmailError: String? = null,
  val loginPasswordError: String? = null,

  val regFullName: String = "",
  val regEmail: String = "",
  val regPhone: String = "",
  val regAddress: String = "",
  val regAge: String = "",
  val regGender: String = "Male",
  val regPassword: String = "",
  val regConfirmPassword: String = "",
  val regError: String? = null,

  val forgotEmail: String = "",
  val forgotError: String? = null,
  val forgotSuccessMessage: String? = null,
  val isLoading: Boolean = false,
)

class AuthViewModel(
  private val repository: FirebaseRepository,
) : ViewModel() {

  private val _authState = MutableStateFlow(AuthFormState())
  val authState: StateFlow<AuthFormState> = _authState.asStateFlow()

  fun onLoginEmailChange(value: String) {
    _authState.update { it.copy(loginEmail = value, loginEmailError = null, loginError = null) }
  }

  fun onLoginPasswordChange(value: String) {
    _authState.update { it.copy(loginPassword = value, loginPasswordError = null, loginError = null) }
  }

  fun submitLogin() {
    val state = _authState.value
    if (state.isLoading) return

    val (emailErr, passErr) = AuthValidator.validateLogin(state.loginEmail, state.loginPassword)
    if (emailErr != null || passErr != null) {
      _authState.update {
        it.copy(
          loginEmailError = emailErr,
          loginPasswordError = passErr,
          loginError = "Please fix the highlighted fields above.",
        )
      }
      return
    }

    _authState.update { it.copy(isLoading = true, loginError = null) }
    viewModelScope.launch {
      try {
        val result = repository.signInWithEmail(state.loginEmail, state.loginPassword)
        result.onSuccess {
          _authState.value = AuthFormState()
        }.onFailure { err ->
          _authState.update {
            it.copy(
              isLoading = false,
              loginError = err.message ?: "Sign in failed. Please check your email and password.",
            )
          }
        }
      } catch (e: CancellationException) {
        throw e
      }
    }
  }

  fun updateRegistrationFields(
    fullName: String? = null,
    email: String? = null,
    phone: String? = null,
    address: String? = null,
    age: String? = null,
    gender: String? = null,
    password: String? = null,
    confirmPassword: String? = null,
  ) {
    _authState.update { a ->
      a.copy(
        regFullName = fullName ?: a.regFullName,
        regEmail = email ?: a.regEmail,
        regPhone = phone ?: a.regPhone,
        regAddress = address ?: a.regAddress,
        regAge = age ?: a.regAge,
        regGender = gender ?: a.regGender,
        regPassword = password ?: a.regPassword,
        regConfirmPassword = confirmPassword ?: a.regConfirmPassword,
        regError = null,
      )
    }
  }

  fun submitRegistration() {
    val a = _authState.value
    if (a.isLoading) return

    val err = AuthValidator.validateRegistration(
      fullName = a.regFullName,
      email = a.regEmail,
      phone = a.regPhone,
      address = a.regAddress,
      age = a.regAge,
      password = a.regPassword,
      confirmPassword = a.regConfirmPassword,
    )
    if (err != null) {
      _authState.update { it.copy(regError = err) }
      return
    }

    _authState.update { it.copy(isLoading = true, regError = null) }
    viewModelScope.launch {
      try {
        val result = repository.registerCustomer(
          fullName = a.regFullName,
          email = a.regEmail,
          phone = a.regPhone,
          address = a.regAddress,
          age = a.regAge,
          gender = a.regGender,
          password = a.regPassword,
        )
        result.onSuccess {
          _authState.value = AuthFormState()
        }.onFailure { e ->
          _authState.update {
            it.copy(
              isLoading = false,
              regError = e.message ?: "Registration failed. Please try again.",
            )
          }
        }
      } catch (e: CancellationException) {
        throw e
      }
    }
  }

  fun onForgotEmailChange(value: String) {
    _authState.update {
      it.copy(forgotEmail = value, forgotError = null, forgotSuccessMessage = null)
    }
  }

  fun sendPasswordResetEmail() {
    val a = _authState.value
    if (a.isLoading) return

    val email = a.forgotEmail.trim()
    if (!AuthValidator.isValidEmail(email)) {
      _authState.update { it.copy(forgotError = "Enter a valid registered email address.") }
      return
    }

    _authState.update { it.copy(isLoading = true, forgotError = null, forgotSuccessMessage = null) }
    viewModelScope.launch {
      try {
        val result = repository.sendPasswordResetEmail(email)
        result.onSuccess {
          _authState.update {
            it.copy(
              isLoading = false,
              forgotSuccessMessage = "Password reset link sent to $email. Check your inbox (and spam folder) to reset your password.",
            )
          }
        }.onFailure { e ->
          _authState.update {
            it.copy(
              isLoading = false,
              forgotError = e.message ?: "Could not send password reset email.",
            )
          }
        }
      } catch (e: CancellationException) {
        throw e
      }
    }
  }

  fun resetForgotFlow() {
    _authState.update {
      it.copy(
        forgotEmail = "",
        forgotError = null,
        forgotSuccessMessage = null,
        isLoading = false,
      )
    }
  }
}
