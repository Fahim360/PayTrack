package com.example.paytrack.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.paytrack.BuildConfig
import com.example.paytrack.R
import com.example.paytrack.data.AppLanguage
import com.example.paytrack.data.AppUpdateState
import com.example.paytrack.data.CloudAttendanceDay
import com.example.paytrack.data.CloudPayrollConfig
import com.example.paytrack.data.CloudPayslip
import com.example.paytrack.data.CloudSalaryRevision
import com.example.paytrack.data.PayTrackI18n
import com.example.paytrack.data.PayrollConfigEntity
import com.example.paytrack.ui.theme.JetBrainsMono
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val PAYTRACK_WEB_URL = PayTrackI18n.PAYTRACK_WEB_URL

@Composable
fun BackupRestoreTab(
    config: PayrollConfigEntity,
    isSignedIn: Boolean,
    syncUiState: SyncUiState,
    localPayslipCount: Int,
    localAttendanceCount: Int,
    localRevisionCount: Int,
    cloudConfigState: UiState<CloudPayrollConfig?>,
    cloudPayslipsState: UiState<List<CloudPayslip>>,
    cloudAttendanceState: UiState<List<CloudAttendanceDay>>,
    cloudRevisionsState: UiState<List<CloudSalaryRevision>>,
    backupStatusMessage: String?,
    updateState: AppUpdateState,
    autoCheckUpdates: Boolean,
    onToggleAutoCheckUpdates: (Boolean) -> Unit,
    onCheckForUpdateNow: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onExportJson: suspend () -> String,
    onImportJson: (String) -> Unit,
    onAuthSuccess: () -> Unit,
    onBackupNow: () -> Unit,
    onRestoreNow: () -> Unit,
    onSignedOut: () -> Unit,
    lang: AppLanguage = AppLanguage.EN,
    modifier: Modifier = Modifier
) {
    fun t(key: String) = PayTrackI18n.tr(lang, key)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val currentUser = if (isSignedIn) Firebase.auth.currentUser else null
    var authError by remember { mutableStateOf<String?>(null) }
    var jsonTransferMessage by remember { mutableStateOf<String?>(null) }

    fun openExternalUrl(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            // Ignore if no browser is installed
        }
    }

    val exportDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = onExportJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                    jsonTransferMessage = "Exported PayTrack JSON backup successfully."
                } catch (e: Exception) {
                    jsonTransferMessage = "Export failed: ${e.localizedMessage ?: "unable to write file"}"
                }
            }
        }
    }

    val importDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val text = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    }
                    if (!text.isNullOrBlank()) {
                        jsonTransferMessage = null
                        onImportJson(text)
                    } else {
                        jsonTransferMessage = "Selected file is empty."
                    }
                } catch (e: Exception) {
                    jsonTransferMessage = "Import failed: ${e.localizedMessage ?: "unable to read file"}"
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("backup_restore_tab"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Account & Live Cloud Sync
        if (currentUser == null) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = "Offline Cache Active",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp)
                    )
                    Text(
                        text = t("cloud.savedLocally"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = t("cloud.savedLocallyDesc"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    GoogleSignInButton(
                        onAuthSuccess = {
                            authError = null
                            onAuthSuccess()
                        },
                        onAuthError = { msg -> authError = msg },
                        lang = lang
                    )

                    if (!authError.isNullOrBlank()) {
                        Text(
                            text = authError!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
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
                                text = currentUser.displayName ?: config.employeeName.ifBlank { "PayTrack Account" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = currentUser.email ?: "Signed in",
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = t("cloud.signOut")
                        )
                        Text(
                            text = t("cloud.signOut"),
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
                    val (syncIcon, syncLabel) = when (syncUiState) {
                        is SyncUiState.Syncing -> Icons.Default.CloudSync to "Syncing with Cloud & Web..."
                        is SyncUiState.OfflineCached -> {
                            val suffix = if (syncUiState.hasPendingChanges) " · Pending sync" else ""
                            Icons.Default.CloudOff to "Offline (cached locally$suffix)"
                        }
                        is SyncUiState.PendingSync -> Icons.Default.CloudSync to "Changes queued for sync"
                        is SyncUiState.Synced -> {
                            val timeLabel = if (syncUiState.lastSyncedAtMillis > 0L) {
                                " · ${formatSyncTime(syncUiState.lastSyncedAtMillis)}"
                            } else {
                                ""
                            }
                            Icons.Default.CloudDone to "Synced with PayTrack Web$timeLabel"
                        }
                        is SyncUiState.LocalOnly -> Icons.Default.CloudOff to "Local only"
                    }

                    Text(
                        text = t("cloud.liveSync"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = syncIcon,
                                contentDescription = "Sync Status",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = syncLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    Text(
                        text = t("cloud.liveSyncDesc"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider()

                    val cloudPayslipSummary = when (cloudPayslipsState) {
                        is UiState.Loading -> "..."
                        is UiState.Success -> "${cloudPayslipsState.data.size} mo"
                        is UiState.Error -> t("sync.offline")
                    }
                    val cloudAttendanceSummary = when (cloudAttendanceState) {
                        is UiState.Loading -> "..."
                        is UiState.Success -> "${cloudAttendanceState.data.size} d"
                        is UiState.Error -> t("sync.offline")
                    }
                    val cloudRevisionSummary = when (cloudRevisionsState) {
                        is UiState.Loading -> "..."
                        is UiState.Success -> "${cloudRevisionsState.data.size} rev"
                        is UiState.Error -> t("sync.offline")
                    }
                    val cloudConfigSummary = when (cloudConfigState) {
                        is UiState.Loading -> "..."
                        is UiState.Success -> if (cloudConfigState.data != null) t("sync.synced") else "—"
                        is UiState.Error -> t("sync.offline")
                    }

                    StatusMetricRow("Cloud Config", cloudConfigSummary, accent = true)
                    StatusMetricRow(
                        "Cloud Records",
                        "$cloudPayslipSummary · $cloudAttendanceSummary · $cloudRevisionSummary",
                        accent = true
                    )

                    if (!backupStatusMessage.isNullOrBlank()) {
                        Text(
                            text = backupStatusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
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
                                contentDescription = t("cloud.syncNow")
                            )
                            Text(
                                text = t("cloud.syncNow"),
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
                                contentDescription = t("cloud.restore")
                            )
                            Text(
                                text = t("cloud.restore"),
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Offline Device Storage (Portable JSON Backup — 100% compatible with PayTrack Web)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("offline_device_storage_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Storage,
                        contentDescription = "Offline Device Storage",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t("cloud.offlineStorage"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = t("cloud.offlineStorageDesc"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StorageCountPill(t("sheet.payslips"), localPayslipCount, Modifier.weight(1f))
                    StorageCountPill(t("nav.calendar"), localAttendanceCount, Modifier.weight(1f))
                    StorageCountPill("Raises", localRevisionCount, Modifier.weight(1f))
                }

                if (!jsonTransferMessage.isNullOrBlank()) {
                    Text(
                        text = jsonTransferMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                            exportDocumentLauncher.launch("paytrack-backup-$today.json")
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("export_json_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = t("cloud.exportJson"),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = t("cloud.exportJson"),
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            importDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("import_json_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.UploadFile,
                            contentDescription = t("cloud.importJson"),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = t("cloud.importJson"),
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
            }
        }

        // 3. App Updates (in Cloud tab)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cloud_app_updates_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = t("cloud.appUpdates"),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "${t("cloud.appUpdates")} (v${BuildConfig.VERSION_NAME})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            val updateText = when (updateState) {
                                is AppUpdateState.Idle -> "Auto-check when online"
                                is AppUpdateState.Checking -> "Checking..."
                                is AppUpdateState.UpToDate -> "Up to date"
                                is AppUpdateState.UpdateAvailable -> "New update: ${updateState.release.tagName}"
                                is AppUpdateState.Downloading -> "Downloading (${updateState.progressPercent}%)"
                                is AppUpdateState.ReadyToInstall -> "Ready to install ${updateState.release.tagName}"
                                is AppUpdateState.Error -> updateState.message
                            }
                            Text(
                                text = updateText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = autoCheckUpdates,
                        onCheckedChange = onToggleAutoCheckUpdates,
                        modifier = Modifier.testTag("cloud_auto_update_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onCheckForUpdateNow,
                        enabled = updateState !is AppUpdateState.Checking && updateState !is AppUpdateState.Downloading,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("cloud_check_update_button")
                    ) {
                        if (updateState is AppUpdateState.Checking) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = t("cloud.checkUpdates"),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(t("cloud.checkUpdates"), modifier = Modifier.padding(start = 6.dp))
                    }
                    if (updateState is AppUpdateState.UpdateAvailable ||
                        updateState is AppUpdateState.Downloading ||
                        updateState is AppUpdateState.ReadyToInstall
                    ) {
                        Button(
                            onClick = onOpenUpdateDialog,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("cloud_open_update_dialog_button")
                        ) {
                            Text(t("cloud.install"))
                        }
                    }
                }
            }
        }

        // 4. PayTrack Web Companion card (works on iPhone, iPad, and Desktop browsers)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("paytrack_web_companion_card")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = t("cloud.webTitle"),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t("cloud.webTitle"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = t("cloud.webSubtitle"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FilledTonalButton(
                    onClick = { openExternalUrl(PAYTRACK_WEB_URL) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_paytrack_web_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = t("cloud.openWeb")
                    )
                    Text(
                        text = t("cloud.openWeb"),
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        // 5. Legal links footer (Privacy Policy & Terms of Service — matches PayTrack-Web CloudTab)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = t("legal.privacy"),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable { openExternalUrl(PayTrackI18n.PRIVACY_POLICY_URL) }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("cloud_privacy_policy_link")
            )
            Text(
                text = "·",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = t("legal.terms"),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clickable { openExternalUrl(PayTrackI18n.TERMS_OF_SERVICE_URL) }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("cloud_terms_link")
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun StorageCountPill(
    label: String,
    count: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                fontFamily = JetBrainsMono,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun formatSyncTime(millis: Long): String {
    return try {
        SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(millis))
    } catch (_: Exception) {
        ""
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
