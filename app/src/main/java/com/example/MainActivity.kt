package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CenterBranding
import com.example.data.FirebaseRepository
import com.example.data.authStateFlow
import com.example.ui.AsmlAppShell
import com.example.ui.AuthViewModel
import com.example.ui.MainViewModel
import com.example.ui.screens.AuthScreenRoot
import com.example.ui.theme.AsmlTestTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val auth = Firebase.auth
      val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)
      val user = currentUser

      if (user == null) {
        AsmlTestTheme(darkTheme = isSystemInDarkTheme()) {
          key("logged_out") {
            val authViewModel: AuthViewModel = viewModel(
              key = "logged_out",
              factory = viewModelFactory {
                initializer {
                  val app = checkNotNull(this[APPLICATION_KEY])
                  val dbId = app.getString(R.string.firestore_database_id)
                  val db = FirebaseFirestore.getInstance(dbId)
                  AuthViewModel(FirebaseRepository(db, auth))
                }
              },
            )
            val authState by authViewModel.authState.collectAsStateWithLifecycle()
            AuthScreenRoot(
              authState = authState,
              branding = CenterBranding(),
              authViewModel = authViewModel,
            )
          }
        }
      } else {
        key(user.uid) {
          val mainViewModel: MainViewModel = viewModel(
            key = user.uid,
            factory = viewModelFactory {
              initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                MainViewModel(FirebaseRepository(db, auth), user)
              }
            },
          )
          val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
          val useDarkTheme = uiState.darkThemeOverride ?: isSystemInDarkTheme()

          AsmlTestTheme(darkTheme = useDarkTheme) {
            AsmlAppShell(
              uiState = uiState,
              viewModel = mainViewModel,
            )
          }
        }
      }
    }
  }
}
