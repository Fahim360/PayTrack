package com.example.paytrack

import android.content.Context
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.paytrack.data.AppDatabase
import com.example.paytrack.data.AppLanguage
import com.example.paytrack.data.BiometricAuthHelper
import com.example.paytrack.data.BiometricAvailability
import com.example.paytrack.data.CloudBackupRepository
import com.example.paytrack.data.NetworkMonitor
import com.example.paytrack.data.PayslipRepository
import com.example.paytrack.ui.AuthScreen
import com.example.paytrack.ui.BiometricLockScreen
import com.example.paytrack.ui.PayTrackScreen
import com.example.paytrack.ui.PayslipViewModel
import com.example.paytrack.ui.theme.PayTrackTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val UI_PREFS_NAME = "paytrack_ui_prefs"
private const val KEY_DARK_THEME_OVERRIDE = "dark_theme_override" // -1 = system, 0 = light, 1 = dark
private const val KEY_APP_LANGUAGE = "paytrack_lang_v1" // "en" or "bn"
private const val KEY_PRIVACY_HIDDEN = "paytrack_privacy_hidden"

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val uiPrefs = getSharedPreferences(UI_PREFS_NAME, Context.MODE_PRIVATE)

        setContent {
            val systemDark = isSystemInDarkTheme()
            var darkOverride by remember {
                mutableIntStateOf(uiPrefs.getInt(KEY_DARK_THEME_OVERRIDE, -1))
            }
            var lang by remember {
                mutableStateOf(AppLanguage.fromCode(uiPrefs.getString(KEY_APP_LANGUAGE, "en")))
            }
            var privacyHidden by remember {
                mutableStateOf(uiPrefs.getBoolean(KEY_PRIVACY_HIDDEN, false))
            }
            val effectiveDarkTheme = when (darkOverride) {
                1 -> true
                0 -> false
                else -> systemDark
            }

            PayTrackTheme(darkTheme = effectiveDarkTheme) {
                AppContent(
                    activity = this,
                    isDarkTheme = effectiveDarkTheme,
                    onToggleDarkTheme = {
                        val next = if (effectiveDarkTheme) 0 else 1
                        darkOverride = next
                        uiPrefs.edit().putInt(KEY_DARK_THEME_OVERRIDE, next).apply()
                    },
                    lang = lang,
                    onToggleLanguage = {
                        val next = lang.toggle()
                        lang = next
                        uiPrefs.edit().putString(KEY_APP_LANGUAGE, next.code).apply()
                    },
                    privacyHidden = privacyHidden,
                    onTogglePrivacyHidden = {
                        val next = !privacyHidden
                        privacyHidden = next
                        uiPrefs.edit().putBoolean(KEY_PRIVACY_HIDDEN, next).apply()
                    }
                )
            }
        }
    }
}

@Composable
fun AppContent(
    activity: FragmentActivity,
    isDarkTheme: Boolean,
    onToggleDarkTheme: () -> Unit,
    lang: AppLanguage,
    onToggleLanguage: () -> Unit,
    privacyHidden: Boolean,
    onTogglePrivacyHidden: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    var biometricAvailability by remember {
        mutableStateOf(BiometricAuthHelper.checkAvailability(context))
    }
    var biometricLockEnabled by remember {
        mutableStateOf(BiometricAuthHelper.isLockEnabled(context))
    }
    var isUnlocked by remember {
        mutableStateOf(!biometricLockEnabled)
    }
    var lockErrorMessage by remember { mutableStateOf<String?>(null) }
    var promptTrigger by remember { mutableIntStateOf(0) }
    var lastBackgroundedAtMillis by remember { mutableLongStateOf(0L) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    // Re-lock automatically when returning after >15s in background, and refresh enrollment status
    DisposableEffect(lifecycleOwner, biometricLockEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    lastBackgroundedAtMillis = System.currentTimeMillis()
                }
                Lifecycle.Event.ON_RESUME -> {
                    val freshAvailability = BiometricAuthHelper.checkAvailability(context)
                    biometricAvailability = freshAvailability
                    if (freshAvailability !is BiometricAvailability.Available) {
                        biometricLockEnabled = false
                        isUnlocked = true
                    } else if (
                        biometricLockEnabled &&
                        isUnlocked &&
                        lastBackgroundedAtMillis > 0L &&
                        (System.currentTimeMillis() - lastBackgroundedAtMillis) >= 15_000L
                    ) {
                        isUnlocked = false
                        lockErrorMessage = null
                        promptTrigger++
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    if (biometricLockEnabled && !isUnlocked) {
        BiometricLockScreen(
            errorMessage = lockErrorMessage,
            autoPromptTrigger = promptTrigger,
            onRequestAuthenticate = {
                lockErrorMessage = null
                BiometricAuthHelper.authenticate(
                    activity = activity,
                    title = "Unlock PayTrack",
                    subtitle = "Use your fingerprint, face, or screen lock",
                    onSuccess = {
                        lockErrorMessage = null
                        isUnlocked = true
                    },
                    onError = { err ->
                        lockErrorMessage = err
                    }
                )
            }
        )
    } else if (currentUser == null) {
        AuthScreen(
            lang = lang,
            onToggleLanguage = onToggleLanguage,
            isDarkTheme = isDarkTheme,
            onToggleDarkTheme = onToggleDarkTheme,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = currentUser!!.uid
        val displayName = currentUser!!.displayName.orEmpty()
        val userEmail = currentUser!!.email.orEmpty()
        val emailVerified = currentUser!!.isEmailVerified

        key(uid) {
            val viewModel: PayslipViewModel = viewModel(
                key = uid,
                factory = remember(context, uid) {
                    val appContext = context.applicationContext
                    val database = AppDatabase.getInstance(appContext)
                    val localRepo = PayslipRepository(database.payslipDao())
                    val networkMonitor = NetworkMonitor(appContext)
                    val lazyCloudRepo = lazy {
                        val databaseId = appContext.getString(R.string.firestore_database_id)
                        val firestore = FirebaseFirestore.getInstance(databaseId)
                        CloudBackupRepository(firestore)
                    }
                    PayslipViewModel.Factory(
                        appContext = appContext,
                        repository = localRepo,
                        cloudRepositoryProvider = { lazyCloudRepo.value },
                        networkMonitor = networkMonitor,
                        initialUserId = uid,
                        initialDisplayName = displayName,
                        initialUserEmail = userEmail,
                        initialEmailVerified = emailVerified
                    )
                }
            )

            LaunchedEffect(uid, displayName, userEmail, emailVerified) {
                viewModel.onAuthUserChanged(
                    userId = uid,
                    displayName = displayName,
                    email = userEmail,
                    emailVerified = emailVerified
                )
            }

            PayTrackScreen(
                viewModel = viewModel,
                isSignedIn = true,
                lang = lang,
                onToggleLanguage = onToggleLanguage,
                privacyHidden = privacyHidden,
                onTogglePrivacyHidden = onTogglePrivacyHidden,
                isDarkTheme = isDarkTheme,
                onToggleDarkTheme = onToggleDarkTheme,
                biometricLockEnabled = biometricLockEnabled,
                biometricAvailability = biometricAvailability,
                onToggleBiometricLock = { enableRequested ->
                    if (biometricAvailability !is BiometricAvailability.Available) {
                        BiometricAuthHelper.openSecuritySettings(context)
                    } else {
                        BiometricAuthHelper.authenticate(
                            activity = activity,
                            title = if (enableRequested) "Enable App Lock" else "Disable App Lock",
                            subtitle = "Confirm your identity to update PayTrack lock settings",
                            onSuccess = {
                                BiometricAuthHelper.setLockEnabled(context, enableRequested)
                                biometricLockEnabled = enableRequested
                                isUnlocked = true
                            },
                            onError = { _ -> }
                        )
                    }
                },
                onOpenBiometricSettings = {
                    BiometricAuthHelper.openSecuritySettings(context)
                },
                onLockNow = {
                    if (biometricLockEnabled && biometricAvailability is BiometricAvailability.Available) {
                        lockErrorMessage = null
                        isUnlocked = false
                        promptTrigger++
                    }
                },
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onSignedOut = { currentUser = null }
            )
        }
    }
}
