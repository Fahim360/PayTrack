package com.example.paytrack.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.paytrack.data.AppLanguage
import com.example.paytrack.data.CompanyDirectoryHelper
import com.example.paytrack.data.CompanyProfile
import com.example.paytrack.data.CompanyRequest
import com.example.paytrack.data.CompanyRequestStatus
import com.example.paytrack.data.PayTrackI18n
import com.example.paytrack.data.PayrollCalculator
import com.example.paytrack.ui.theme.JetBrainsMono

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminTab(
    companies: List<CompanyProfile>,
    companyRequests: List<CompanyRequest>,
    companiesLoading: Boolean,
    lang: AppLanguage,
    onRefresh: () -> Unit,
    onSaveCompany: (CompanyProfile, String?, (Result<CompanyProfile>) -> Unit) -> Unit,
    onToggleCompanyActive: (CompanyProfile) -> Unit,
    onDeclineRequest: (String) -> Unit,
    onDeleteRequest: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    fun t(key: String) = PayTrackI18n.tr(lang, key)

    var subTab by remember { mutableIntStateOf(0) } // 0 = Companies, 1 = Requests
    var searchQuery by remember { mutableStateOf("") }
    var editingCompany by remember { mutableStateOf<CompanyProfile?>(null) }
    var approvingRequestId by remember { mutableStateOf<String?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val pendingCount = remember(companyRequests) {
        companyRequests.count { it.status == CompanyRequestStatus.PENDING }
    }

    val filteredCompanies = remember(companies, searchQuery) {
        val q = searchQuery.trim().lowercase()
        val matching = if (q.isEmpty()) companies else companies.filter { it.name.lowercase().contains(q) }
        matching.sortedWith(compareByDescending<CompanyProfile> { it.isActive }.thenBy { it.name.lowercase() })
    }

    val sortedRequests = remember(companyRequests) {
        companyRequests.sortedWith(
            compareBy<CompanyRequest> {
                when (it.status) {
                    CompanyRequestStatus.PENDING -> 0
                    CompanyRequestStatus.APPROVED -> 1
                    CompanyRequestStatus.REJECTED -> 2
                }
            }.thenByDescending { it.createdAt }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("admin_tab_container"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Admin Header Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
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
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = t("admin.title"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(8.dp).size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = t("admin.title"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = t("admin.subtitle"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("admin_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh"
                        )
                    }
                }

                // Segmented switcher: Companies vs Requests
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = subTab == 0,
                        onClick = { subTab = 0 },
                        label = {
                            Text("${t("admin.companiesTab")} (${companies.size})")
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_subtab_companies")
                    )
                    FilterChip(
                        selected = subTab == 1,
                        onClick = { subTab = 1 },
                        label = {
                            Text(
                                if (pendingCount > 0) "${t("admin.requestsTab")} ($pendingCount)"
                                else "${t("admin.requestsTab")} (${companyRequests.size})"
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_subtab_requests")
                    )
                }

                if (subTab == 0) {
                    Button(
                        onClick = {
                            editingCompany = null
                            approvingRequestId = null
                            showEditor = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_add_company_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = t("admin.addCompany"), modifier = Modifier.size(18.dp))
                        Text(
                            text = t("admin.addCompany"),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
            }
        }

        if (subTab == 0) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text(t("co.searchPlaceholder")) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_company_search_input")
            )

            if (companiesLoading && companies.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (filteredCompanies.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (companies.isEmpty()) t("co.noCompaniesYet") else t("co.noCompaniesMatch"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                filteredCompanies.forEach { company ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(
                            1.dp,
                            if (company.isActive) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_company_card_${company.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = company.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    color = if (company.isActive) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = if (company.isActive) t("admin.activeLabel") else t("admin.archivedLabel"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (company.isActive) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Text(
                                text = CompanyDirectoryHelper.formatCompanyRuleSummary(company, lang),
                                fontFamily = JetBrainsMono,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )

                            val extras = buildList {
                                add("${t("co.absentRuleLabel")}: ${CompanyDirectoryHelper.getAbsentRuleShortLabel(company.absentRule, lang)}")
                                if (company.transportRate > 0.0) {
                                    add("Transport ${PayrollCalculator.formatCurrency(company.transportRate, company.currencySymbol)}/${if (company.transportMode == "MONTHLY") "mo" else "day"}")
                                }
                                if (company.foodRate > 0.0) {
                                    add("Food ${PayrollCalculator.formatCurrency(company.foodRate, company.currencySymbol)}/${if (company.foodMode == "MONTHLY") "mo" else "day"}")
                                }
                                if (company.attendanceBonus > 0.0) {
                                    add("Att. Bonus ${PayrollCalculator.formatCurrency(company.attendanceBonus, company.currencySymbol)}")
                                }
                            }
                            Text(
                                text = extras.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (company.payGroups.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    company.payGroups.forEach { pg ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = pg,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider()

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        editingCompany = company
                                        approvingRequestId = null
                                        showEditor = true
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Edit", modifier = Modifier.padding(start = 6.dp))
                                }
                                OutlinedButton(
                                    onClick = { onToggleCompanyActive(company) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (company.isActive) Icons.Default.Archive else Icons.Default.Unarchive,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (company.isActive) t("admin.archiveCompany") else t("admin.restoreCompany"),
                                        modifier = Modifier.padding(start = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Requests sub-tab
            if (sortedRequests.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = t("admin.noRequestsYet"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                sortedRequests.forEach { req ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_request_card_${req.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = req.companyName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (req.requestedByName.isNotBlank()) {
                                        Text(
                                            text = "By ${req.requestedByName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                val (badgeText, badgeBg, badgeFg) = when (req.status) {
                                    CompanyRequestStatus.PENDING -> Triple(
                                        t("co.statusPending"),
                                        MaterialTheme.colorScheme.tertiaryContainer,
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    CompanyRequestStatus.APPROVED -> Triple(
                                        t("co.statusApproved"),
                                        MaterialTheme.colorScheme.primaryContainer,
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    CompanyRequestStatus.REJECTED -> Triple(
                                        t("co.statusRejected"),
                                        MaterialTheme.colorScheme.errorContainer,
                                        MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(color = badgeBg, shape = RoundedCornerShape(10.dp)) {
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeFg,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteRequest(req.id) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete request",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "${CompanyDirectoryHelper.formatCycleStartShort(req.suggestedCycleStartDay, lang)} · ${PayTrackI18n.weeklyOffLabel(req.suggestedWeeklyOffDay, lang)}",
                                fontFamily = JetBrainsMono,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )

                            if (req.note.isNotBlank()) {
                                Text(
                                    text = req.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (req.status == CompanyRequestStatus.PENDING) {
                                HorizontalDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            editingCompany = CompanyProfile(
                                                id = "",
                                                name = req.companyName,
                                                cycleStartDay = req.suggestedCycleStartDay,
                                                weeklyOffDay = req.suggestedWeeklyOffDay
                                            )
                                            approvingRequestId = req.id
                                            showEditor = true
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1.3f)
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = t("admin.approveAndCreate"),
                                            modifier = Modifier.padding(start = 6.dp)
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onDeclineRequest(req.id) },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(0.9f)
                                    ) {
                                        Text(t("admin.declineRequest"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }

    if (showEditor) {
        AdminCompanyEditorDialog(
            initial = editingCompany,
            lang = lang,
            onSave = { draft, onDone ->
                onSaveCompany(draft, approvingRequestId) { res ->
                    onDone(res)
                    if (res.isSuccess) {
                        showEditor = false
                        editingCompany = null
                        approvingRequestId = null
                    }
                }
            },
            onDismiss = {
                showEditor = false
                editingCompany = null
                approvingRequestId = null
            }
        )
    }
}

@Composable
private fun AdminCompanyEditorDialog(
    initial: CompanyProfile?,
    lang: AppLanguage,
    onSave: (CompanyProfile, (Result<CompanyProfile>) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    fun t(key: String) = PayTrackI18n.tr(lang, key)

    val isEdit = initial != null && initial.id.isNotBlank()
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var currencySymbol by remember { mutableStateOf(initial?.currencySymbol?.ifBlank { "৳" } ?: "৳") }
    var cycleStartText by remember { mutableStateOf((initial?.cycleStartDay ?: 1).toString()) }
    var weeklyOffDay by remember { mutableStateOf(initial?.weeklyOffDay ?: "FRIDAY") }

    var useAutoOt by remember { mutableStateOf((initial?.otDivisor ?: 104.0) > 0.0) }
    var otDivisorText by remember {
        mutableStateOf(
            if ((initial?.otDivisor ?: 104.0) > 0.0) formatNum(initial?.otDivisor ?: 104.0) else "104"
        )
    }
    var customOtText by remember { mutableStateOf(formatNum(initial?.customOtRate ?: 0.0)) }

    var absentRule by remember { mutableStateOf(initial?.absentRule ?: "BASIC_CYCLE_DAYS") }
    var transportMode by remember { mutableStateOf(initial?.transportMode ?: "DAILY") }
    var transportRateText by remember { mutableStateOf(formatNum(initial?.transportRate ?: 0.0)) }
    var foodMode by remember { mutableStateOf(initial?.foodMode ?: "DAILY") }
    var foodRateText by remember { mutableStateOf(formatNum(initial?.foodRate ?: 0.0)) }
    var attendanceBonusText by remember { mutableStateOf(formatNum(initial?.attendanceBonus ?: 0.0)) }
    var autoSyncBdHolidays by remember { mutableStateOf(initial?.autoSyncBdHolidays ?: true) }
    var payGroupsText by remember { mutableStateOf(initial?.payGroups?.joinToString(", ").orEmpty()) }

    var saving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 580.dp)
                .heightIn(max = 720.dp)
                .testTag("admin_company_editor_dialog")
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEdit) t("admin.editCompany") else t("admin.addCompany"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; errorMsg = null },
                        label = { Text(t("cfg.company")) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_editor_name_input")
                    )

                    // Currency chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("৳", "$", "€", "£", "₹", "AED", "SAR").forEach { sym ->
                            FilterChip(
                                selected = currencySymbol == sym,
                                onClick = { currencySymbol = sym },
                                label = { Text(sym, fontFamily = JetBrainsMono, fontWeight = FontWeight.Bold) }
                            )
                        }
                    }

                    // Cycle start
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = cycleStartText == "1",
                            onClick = { cycleStartText = "1" },
                            label = { Text("1st–End") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = cycleStartText == "26",
                            onClick = { cycleStartText = "26" },
                            label = { Text("26th–25th") },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = cycleStartText,
                            onValueChange = { cycleStartText = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Start") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.75f)
                        )
                    }

                    // Weekly off
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("FRIDAY", "SATURDAY", "SUNDAY").forEach { off ->
                            FilterChip(
                                selected = weeklyOffDay == off,
                                onClick = { weeklyOffDay = off },
                                label = { Text(PayTrackI18n.weeklyOffLabel(off, lang)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HorizontalDivider()

                    // OT Formula
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = useAutoOt,
                            onClick = { useAutoOt = true },
                            label = { Text("${t("cfg.autoOt")} (÷$otDivisorText)") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = !useAutoOt,
                            onClick = { useAutoOt = false },
                            label = { Text(t("cfg.customOt")) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (useAutoOt) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = otDivisorText,
                                onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) otDivisorText = it },
                                label = { Text(t("cfg.otDivisor")) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = otDivisorText == "104",
                                onClick = { otDivisorText = "104" },
                                label = { Text("÷104") }
                            )
                            FilterChip(
                                selected = otDivisorText == "208",
                                onClick = { otDivisorText = "208" },
                                label = { Text("÷208") }
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = customOtText,
                            onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) customOtText = it },
                            label = { Text("${t("cfg.customOt")} ($currencySymbol/hr)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Absent rule
                    Text(
                        text = t("co.absentRuleLabel"),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val absentRules = listOf(
                        "BASIC_CYCLE_DAYS",
                        "BASIC_30_DAYS",
                        "GROSS_CYCLE_DAYS",
                        "GROSS_30_DAYS"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        absentRules.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { key ->
                                    FilterChip(
                                        selected = absentRule == key,
                                        onClick = { absentRule = key },
                                        label = { Text(CompanyDirectoryHelper.getAbsentRuleShortLabel(key, lang)) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    // Transport & Food mode + rates
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = transportMode == "DAILY",
                            onClick = { transportMode = if (transportMode == "DAILY") "MONTHLY" else "DAILY" },
                            label = { Text("Transport: ${if (transportMode == "DAILY") "Daily" else "Monthly"}") },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = foodMode == "DAILY",
                            onClick = { foodMode = if (foodMode == "DAILY") "MONTHLY" else "DAILY" },
                            label = { Text("Food: ${if (foodMode == "DAILY") "Daily" else "Monthly"}") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = transportRateText,
                            onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) transportRateText = it },
                            label = { Text("Transport ($currencySymbol)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = foodRateText,
                            onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) foodRateText = it },
                            label = { Text("Food ($currencySymbol)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = attendanceBonusText,
                        onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) attendanceBonusText = it },
                        label = { Text("Attendance Bonus ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = t("cfg.bdHolidays"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Switch(
                            checked = autoSyncBdHolidays,
                            onCheckedChange = { autoSyncBdHolidays = it }
                        )
                    }

                    OutlinedTextField(
                        value = payGroupsText,
                        onValueChange = { payGroupsText = it },
                        label = { Text(t("admin.payGroupsHint")) },
                        placeholder = { Text(t("admin.payGroupsPlaceholder")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!errorMsg.isNullOrBlank()) {
                        Text(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    enabled = !saving,
                    onClick = {
                        val cleanName = name.trim()
                        if (cleanName.length < 2) {
                            errorMsg = "Company name must be at least 2 characters."
                            return@Button
                        }
                        val safeCycle = (cycleStartText.toIntOrNull() ?: 1).coerceIn(1, 28)
                        val draft = CompanyProfile(
                            id = initial?.id.orEmpty(),
                            name = cleanName,
                            currencySymbol = currencySymbol.ifBlank { "৳" },
                            cycleStartDay = safeCycle,
                            weeklyOffDay = weeklyOffDay,
                            otDivisor = if (useAutoOt) (otDivisorText.toDoubleOrNull()?.coerceAtLeast(1.0) ?: 104.0) else 0.0,
                            customOtRate = if (useAutoOt) 0.0 else (customOtText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0),
                            absentRule = absentRule,
                            transportMode = transportMode,
                            transportRate = transportRateText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            foodMode = foodMode,
                            foodRate = foodRateText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            attendanceBonus = attendanceBonusText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0,
                            autoSyncBdHolidays = autoSyncBdHolidays,
                            payGroups = CompanyDirectoryHelper.parsePayGroupsInput(payGroupsText),
                            isActive = initial?.isActive ?: true,
                            createdAt = initial?.createdAt ?: System.currentTimeMillis(),
                            updatedAt = System.currentTimeMillis()
                        )
                        saving = true
                        onSave(draft) { res ->
                            saving = false
                            res.onFailure { err ->
                                errorMsg = err.message ?: "Could not save company."
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("admin_editor_save_button")
                ) {
                    if (saving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            text = t("admin.saveCompany"),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatNum(value: Double): String {
    return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
}
