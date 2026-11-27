package com.example.paytrack.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.paytrack.data.CloudAttendanceDay
import com.example.paytrack.data.CloudPayrollConfig
import com.example.paytrack.data.CloudPayslip
import com.example.paytrack.data.CloudTransaction
import com.example.paytrack.data.PayrollConfigEntity
import com.example.paytrack.ui.theme.JetBrainsMono
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun BackupRestoreTab(
    config: PayrollConfigEntity,
    localPayslipCount: Int,
    localAttendanceCount: Int,
    localTransactionCount: Int,
    cloudConfigState: UiState<CloudPayrollConfig?>,
    cloudPayslipsState: UiState<List<CloudPayslip>>,
    cloudAttendanceState: UiState<List<CloudAttendanceDay>>,
    cloudTransactionsState: UiState<List<CloudTransaction>>,
    backupStatusMessage: String?,
    onBackupNow: () -> Unit,
    onRestoreNow: () -> Unit,
    onSignedOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentUser = Firebase.auth.currentUser

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("backup_restore_tab"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = "Google Account Connected",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentUser?.displayName ?: config.employeeName.ifBlank { "PayTrack Account" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = currentUser?.email ?: "Signed in securely",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        signOut(
                            credentialManager = credentialManager,
                            scope = scope,
                            onSignOutComplete = onSignedOut
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sign Out"
                    )
                    Text(
                        text = "Sign Out",
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Private Cloud Backup & Restore",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Your company profile, salary rules, unlimited monthly payslips, daily calendar logs, and smart spending records are privately isolated to your Google account in Cloud Firestore.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider()

                StatusMetricRow("Local Company Profile", config.companyName.ifBlank { "Not configured" })
                StatusMetricRow("Local Payslips", "$localPayslipCount months")
                StatusMetricRow("Local Calendar Logs", "$localAttendanceCount days")
                StatusMetricRow("Local Transactions", "$localTransactionCount items")

                HorizontalDivider()

                val cloudConfigSummary = when (cloudConfigState) {
                    is UiState.Loading -> "Syncing..."
                    is UiState.Success -> cloudConfigState.data?.companyName?.ifBlank { "Saved" } ?: "Not backed up"
                    is UiState.Error -> "Sync error"
                }
                val cloudPayslipSummary = when (cloudPayslipsState) {
                    is UiState.Loading -> "Syncing..."
                    is UiState.Success -> "${cloudPayslipsState.data.size} months"
                    is UiState.Error -> "Sync error"
                }
                val cloudAttendanceSummary = when (cloudAttendanceState) {
                    is UiState.Loading -> "Syncing..."
                    is UiState.Success -> "${cloudAttendanceState.data.size} days"
                    is UiState.Error -> "Sync error"
                }
                val cloudTransactionsSummary = when (cloudTransactionsState) {
                    is UiState.Loading -> "Syncing..."
                    is UiState.Success -> "${cloudTransactionsState.data.size} items"
                    is UiState.Error -> "Sync error"
                }

                StatusMetricRow("Cloud Company Config", cloudConfigSummary, accent = true)
                StatusMetricRow("Cloud Payslips", cloudPayslipSummary, accent = true)
                StatusMetricRow("Cloud Calendar Logs", cloudAttendanceSummary, accent = true)
                StatusMetricRow("Cloud Transactions", cloudTransactionsSummary, accent = true)

                if (!backupStatusMessage.isNullOrBlank()) {
                    Text(
                        text = backupStatusMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onBackupNow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("backup_to_cloud_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudUpload,
                            contentDescription = "Backup Now"
                        )
                        Text(
                            text = "Backup Now",
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = onRestoreNow,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("restore_from_cloud_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = "Restore"
                        )
                        Text(
                            text = "Restore",
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusMetricRow(label: String, value: String, accent: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = if (accent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}
