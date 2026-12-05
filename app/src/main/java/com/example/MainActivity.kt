package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.savewise.data.local.AppPreferences
import com.example.savewise.data.remote.SyncWorker
import com.example.savewise.data.repository.SaveWiseRepository
import com.example.savewise.domain.model.ThemePreference
import com.example.savewise.navigation.SaveWiseNavApp
import com.example.savewise.notifications.NotificationHelper
import com.example.savewise.ui.auth.AuthScreen
import com.example.savewise.ui.auth.attemptAutoSignIn
import com.example.savewise.ui.auth.signOutFromSaveWise
import com.example.savewise.ui.onboarding.OnboardingFlowScreen
import com.example.savewise.ui.viewmodel.SaveWiseViewModel
import com.example.savewise.utils.configureAppCheck
import com.example.ui.theme.SaveWiseTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Initialize Firebase App Check first (Debug provider in debug, reCAPTCHA in release).
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        NotificationHelper.ensureChannels(applicationContext)
        SyncWorker.schedulePeriodicSync(applicationContext)

        val repository = SaveWiseRepository(applicationContext)

        setContent {
            val prefs by repository.preferencesManager.preferences.collectAsStateWithLifecycle(
                initialValue = AppPreferences()
            )
            val darkTheme = when (prefs.themePreference) {
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
            }

            SaveWiseTheme(darkTheme = darkTheme) {
                val scope = rememberCoroutineScope()
                val credentialManager = remember { CredentialManager.create(this@MainActivity) }
                var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
                var autoSignInChecked by remember { mutableStateOf(Firebase.auth.currentUser != null) }

                DisposableEffect(Unit) {
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        currentUser = auth.currentUser
                    }
                    Firebase.auth.addAuthStateListener(listener)
                    onDispose { Firebase.auth.removeAuthStateListener(listener) }
                }

                LaunchedEffect(Unit) {
                    if (Firebase.auth.currentUser == null && !prefs.guestModeActive) {
                        attemptAutoSignIn(
                            context = this@MainActivity,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                currentUser = Firebase.auth.currentUser
                                autoSignInChecked = true
                            },
                            onUnauthenticated = {
                                autoSignInChecked = true
                            },
                            scope = scope
                        )
                    } else {
                        autoSignInChecked = true
                    }
                }

                if (!autoSignInChecked) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (currentUser == null && !prefs.guestModeActive) {
                    AuthScreen(
                        language = prefs.language,
                        onToggleLanguage = { lang ->
                            scope.launch { repository.preferencesManager.setLanguage(lang) }
                        },
                        onGoogleAuthSuccess = {
                            val user = Firebase.auth.currentUser
                            currentUser = user
                            scope.launch {
                                repository.preferencesManager.setGuestModeActive(false)
                                if (user != null) {
                                    repository.ensureInitializedForOwner(
                                        ownerScope = user.uid,
                                        defaultName = user.displayName.orEmpty(),
                                        defaultEmail = user.email.orEmpty()
                                    )
                                }
                            }
                        },
                        onContinueAsGuest = {
                            scope.launch { repository.preferencesManager.setGuestModeActive(true) }
                        }
                    )
                } else {
                    val ownerScope = currentUser?.uid ?: "guest"
                    val displayName = currentUser?.displayName.orEmpty()
                    val email = currentUser?.email.orEmpty()

                    key(ownerScope) {
                        val viewModel: SaveWiseViewModel = viewModel(
                            key = ownerScope,
                            factory = viewModelFactory {
                                initializer {
                                    SaveWiseViewModel(
                                        repository = repository,
                                        ownerScope = ownerScope,
                                        defaultDisplayName = displayName,
                                        defaultEmail = email
                                    )
                                }
                            }
                        )
                        val state by viewModel.uiState.collectAsStateWithLifecycle()

                        if (state.isLoading) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        } else if (state.profile != null && !state.profile!!.onboardingCompleted) {
                            OnboardingFlowScreen(
                                initialName = state.profile?.fullName?.ifBlank { displayName } ?: displayName,
                                initialLanguage = state.profile?.language ?: prefs.language,
                                onCompleteSetup = { fullName, salaryPaisa, salaryDay, language, savingsTargetPaisa, openingBalancePaisa ->
                                    viewModel.saveOnboardingProfile(
                                        fullName = fullName,
                                        salaryPaisa = salaryPaisa,
                                        salaryDay = salaryDay,
                                        language = language,
                                        monthlySavingsTargetPaisa = savingsTargetPaisa,
                                        openingBalancePaisa = openingBalancePaisa
                                    )
                                }
                            )
                        } else {
                            SaveWiseNavApp(
                                state = state,
                                viewModel = viewModel,
                                onLinkGoogleSuccess = {
                                    val linkedUser = Firebase.auth.currentUser
                                    if (linkedUser != null) {
                                        scope.launch {
                                            repository.migrateGuestDataToGoogleUser(
                                                uid = linkedUser.uid,
                                                displayName = linkedUser.displayName.orEmpty(),
                                                email = linkedUser.email.orEmpty()
                                            )
                                            repository.preferencesManager.setGuestModeActive(false)
                                            currentUser = linkedUser
                                        }
                                    }
                                },
                                onSignOut = {
                                    if (ownerScope == "guest") {
                                        scope.launch {
                                            repository.preferencesManager.setGuestModeActive(false)
                                        }
                                    } else {
                                        signOutFromSaveWise(credentialManager, scope) {
                                            currentUser = null
                                        }
                                    }
                                },
                                onDeleteAccount = {
                                    viewModel.deleteAllData {
                                        scope.launch {
                                            repository.preferencesManager.setGuestModeActive(false)
                                            repository.preferencesManager.setOnboardingSeen(false)
                                            if (ownerScope != "guest") {
                                                signOutFromSaveWise(credentialManager, scope) {
                                                    currentUser = null
                                                }
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
