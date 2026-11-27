package com.example.paytrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.paytrack.data.AppDatabase
import com.example.paytrack.data.CloudBackupRepository
import com.example.paytrack.data.PayslipRepository
import com.example.paytrack.data.TransactionCategorizer
import com.example.paytrack.data.configureAppCheck
import com.example.paytrack.ui.AuthScreen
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

        // Configure Firebase App Check with launch intent BEFORE any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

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

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        val context = LocalContext.current
        key(uid) {
            val viewModel: PayslipViewModel = viewModel(
                key = uid,
                factory = remember(uid, context) {
                    val appContext = context.applicationContext
                    val database = AppDatabase.getInstance(appContext)
                    val localRepo = PayslipRepository(database.payslipDao())
                    val databaseId = appContext.getString(R.string.firestore_database_id)
                    val firestore = FirebaseFirestore.getInstance(databaseId)
                    val cloudRepo = CloudBackupRepository(firestore)
                    val categorizer = TransactionCategorizer()
                    PayslipViewModel.Factory(
                        repository = localRepo,
                        cloudRepository = cloudRepo,
                        categorizer = categorizer,
                        currentUserId = uid,
                        defaultDisplayName = user.displayName.orEmpty()
                    )
                }
            )
            PayTrackScreen(
                viewModel = viewModel,
                onSignedOut = { currentUser = null }
            )
        }
    }
}
