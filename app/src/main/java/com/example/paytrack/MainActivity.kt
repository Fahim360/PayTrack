package com.example.paytrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.paytrack.data.AppDatabase
import com.example.paytrack.data.CloudBackupRepository
import com.example.paytrack.data.PayslipRepository
import com.example.paytrack.ui.PayTrackScreen
import com.example.paytrack.ui.PayslipViewModel
import com.example.paytrack.ui.theme.PayTrackTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            PayTrackTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val viewModel: PayslipViewModel = viewModel(
        factory = remember(context) {
            val appContext = context.applicationContext
            val database = AppDatabase.getInstance(appContext)
            val localRepo = PayslipRepository(database.payslipDao())
            val lazyCloudRepo = lazy {
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(databaseId)
                CloudBackupRepository(firestore)
            }
            PayslipViewModel.Factory(
                repository = localRepo,
                cloudRepositoryProvider = { lazyCloudRepo.value },
                initialUserId = Firebase.auth.currentUser?.uid,
                initialDisplayName = Firebase.auth.currentUser?.displayName.orEmpty()
            )
        }
    )

    LaunchedEffect(currentUser?.uid, currentUser?.displayName) {
        viewModel.onAuthUserChanged(
            userId = currentUser?.uid,
            displayName = currentUser?.displayName.orEmpty()
        )
    }

    PayTrackScreen(
        viewModel = viewModel,
        isSignedIn = currentUser != null,
        onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        onSignedOut = { currentUser = null }
    )
}
