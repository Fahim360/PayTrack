package com.example.paytrack.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddBusiness
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.paytrack.R
import com.example.paytrack.data.AppLanguage
import com.example.paytrack.data.CompanyDirectoryHelper
import com.example.paytrack.data.CompanyProfile
import com.example.paytrack.data.CompanyRequest
import com.example.paytrack.data.CompanyRequestStatus
import com.example.paytrack.data.PayrollConfigEntity
import com.example.paytrack.data.PayTrackI18n
import com.example.paytrack.data.RegistrationCompanyChoice
import com.example.paytrack.data.RegistrationEmployeeDetails
import com.example.paytrack.data.RegistrationPayload
import com.example.paytrack.ui.theme.JetBrainsMono
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

/**
 * Reusable Employee Profile fields (Full Name, Employee ID, Section, Designation, Pay Group)
 * used in both 2-step Registration and ConfigTab.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmployeeProfileFields(
    employeeName: String,
    onEmployeeNameChange: (String) -> Unit,
    employeeId: String,
    onEmployeeIdChange: (String) -> Unit,
    section: String,
    onSectionChange: (String) -> Unit,
    designation: String,
    onDesignationChange: (String) -> Unit,
    payGroup: String,
    onPayGroupChange: (String) -> Unit,
    companyPayGroups: List<String>,
    lang: AppLanguage,
    modifier: Modifier = Modifier
) {
    fun t(key: String) = PayTrackI18n.tr(lang, key)

    val hasPresets = companyPayGroups.isNotEmpty()
    val isPresetSelected = hasPresets && companyPayGroups.any { it.equals(payGroup.trim(), ignoreCase = true) }
    var useCustomPayGroup by remember(companyPayGroups) {
        mutableStateOf(hasPresets && payGroup.isNotBlank() && !isPresetSelected)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = employeeName,
            onValueChange = onEmployeeNameChange,
            label = { Text(t("co.fullNameLabel")) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("employee_full_name_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = employeeId,
                onValueChange = onEmployeeIdChange,
                label = { Text(t("co.employeeIdLabel")) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("employee_id_input")
            )
            OutlinedTextField(
                value = section,
                onValueChange = onSectionChange,
                label = { Text(t("co.sectionLabel")) },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("employee_section_input")
            )
        }

        OutlinedTextField(
            value = designation,
            onValueChange = onDesignationChange,
            label = { Text(t("co.designationLabel")) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("employee_designation_input")
        )

        if (hasPresets) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = t("co.payGroupLabel"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    companyPayGroups.forEach { group ->
                        val selected = !useCustomPayGroup && payGroup.equals(group, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                useCustomPayGroup = false
                                onPayGroupChange(group)
                            },
                            label = { Text(group) },
                            modifier = Modifier.testTag("pay_group_chip_$group")
                        )
                    }
                    FilterChip(
                        selected = useCustomPayGroup,
                        onClick = {
                            useCustomPayGroup = true
                            if (isPresetSelected) onPayGroupChange("")
                        },
                        label = { Text(t("co.customPayGroupOther")) },
                        modifier = Modifier.testTag("pay_group_chip_other")
                    )
                }
                if (useCustomPayGroup) {
                    OutlinedTextField(
                        value = payGroup,
                        onValueChange = onPayGroupChange,
                        label = { Text(t("co.enterCustomPayGroup")) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("employee_pay_group_custom_input")
                    )
                }
            }
        } else {
            OutlinedTextField(
                value = payGroup,
                onValueChange = onPayGroupChange,
                label = { Text(t("co.payGroupLabel")) },
                placeholder = { Text("e.g. Worker, Staff, Officer") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("employee_pay_group_input")
            )
        }
    }
}

/**
 * Mandatory 2-Step Registration Gate shown to newly signed-in non-admin users who haven't
 * configured their company & employee profile yet.
 */
@Composable
fun OnboardingGateScreen(
    config: PayrollConfigEntity,
    companies: List<CompanyProfile>,
    companyRequests: List<CompanyRequest>,
    companiesLoading: Boolean,
    lang: AppLanguage,
    isDarkTheme: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onCompleteRegistration: (RegistrationPayload) -> Unit,
    onSignedOut: () -> Unit
) {
    fun t(key: String) = PayTrackI18n.tr(lang, key)

    val activeCompanies = remember(companies) { companies.filter { it.isActive } }

    var step by remember { mutableIntStateOf(1) }
    var searchQuery by remember { mutableStateOf("") }
    var isCustomMode by remember { mutableStateOf(false) }
    var selectedCompany by remember(config.companyId, activeCompanies) {
        mutableStateOf(activeCompanies.firstOrNull { it.id == config.companyId })
    }

    var customCompanyName by remember { mutableStateOf(if (config.companyId.isBlank()) config.companyName else "") }
    var suggestedCycleStart by remember { mutableIntStateOf(config.cycleStartDay.coerceIn(1, 28)) }
    var suggestedWeeklyOff by remember { mutableStateOf(config.weeklyOffDay) }
    var submitRequestToAdmin by remember { mutableStateOf(true) }
    var requestNote by remember { mutableStateOf("") }

    var employeeName by remember {
        mutableStateOf(if (config.employeeName == "Employee") "" else config.employeeName)
    }
    var employeeId by remember { mutableStateOf(config.employeeId) }
    var section by remember { mutableStateOf(config.section) }
    var designation by remember { mutableStateOf(config.designation) }
    var payGroup by remember { mutableStateOf(config.payGroup) }

    var errorMessage by remember { mutableStateOf<String?>(null) }

    val filteredCompanies = remember(activeCompanies, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) activeCompanies
        else activeCompanies.filter { it.name.lowercase().contains(q) }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .testTag("onboarding_gate_screen")
        ) {
            // Minimal header with brand, language, dark theme, and sign out
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "P",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .clickable { onToggleLanguage() }
                                    .testTag("onboarding_language_toggle")
                            ) {
                                Text(
                                    text = if (lang == AppLanguage.EN) "বাং" else "EN",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                )
                            }
                            IconButton(
                                onClick = onToggleDarkTheme,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = if (isDarkTheme) t("header.switchToLight") else t("header.switchToDark"),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    Firebase.auth.signOut()
                                    onSignedOut()
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("onboarding_sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = t("cloud.signOut"),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { if (step == 1) 0.5f else 1f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header Hero
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text(
                                text = if (step == 1) t("co.onboardingStep1") else t("co.onboardingStep2"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = t("co.completeRegTitle"),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = t("co.completeRegDesc"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (step == 1) {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Business,
                                            contentDescription = t("co.selectCompany"),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(8.dp).size(20.dp)
                                        )
                                    }
                                    Text(
                                        text = t("co.selectCompany"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (!isCustomMode) {
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        leadingIcon = {
                                            Icon(Icons.Default.Search, contentDescription = null)
                                        },
                                        placeholder = { Text(t("co.searchPlaceholder")) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_company_search_input")
                                    )

                                    if (companiesLoading && activeCompanies.isEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 24.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                                        }
                                    } else if (filteredCompanies.isEmpty()) {
                                        Text(
                                            text = if (activeCompanies.isEmpty()) t("co.noCompaniesYet")
                                            else t("co.noCompaniesMatch"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            filteredCompanies.forEach { company ->
                                                val isSelected = selectedCompany?.id == company.id
                                                CompanyListItemCard(
                                                    company = company,
                                                    selected = isSelected,
                                                    lang = lang,
                                                    onClick = {
                                                        selectedCompany = company
                                                        errorMessage = null
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    HorizontalDivider()

                                    OutlinedButton(
                                        onClick = {
                                            isCustomMode = true
                                            selectedCompany = null
                                            errorMessage = null
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("onboarding_not_listed_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AddBusiness,
                                            contentDescription = t("co.notListed"),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = t("co.notListed"),
                                            modifier = Modifier.padding(start = 8.dp),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                } else {
                                    // Custom company setup inline form
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = t("co.useCustomSetup"),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (activeCompanies.isNotEmpty()) {
                                            TextButton(
                                                onClick = {
                                                    isCustomMode = false
                                                    errorMessage = null
                                                }
                                            ) {
                                                Text(t("co.backStep"))
                                            }
                                        }
                                    }

                                    CustomCompanyInlineForm(
                                        customCompanyName = customCompanyName,
                                        onCustomCompanyNameChange = {
                                            customCompanyName = it
                                            errorMessage = null
                                        },
                                        cycleStartDay = suggestedCycleStart,
                                        onCycleStartDayChange = { suggestedCycleStart = it },
                                        weeklyOffDay = suggestedWeeklyOff,
                                        onWeeklyOffDayChange = { suggestedWeeklyOff = it },
                                        submitRequest = submitRequestToAdmin,
                                        onSubmitRequestChange = { submitRequestToAdmin = it },
                                        requestNote = requestNote,
                                        onRequestNoteChange = { requestNote = it },
                                        lang = lang
                                    )
                                }

                                if (companyRequests.isNotEmpty()) {
                                    HorizontalDivider()
                                    UserCompanyRequestsStrip(
                                        requests = companyRequests,
                                        companies = activeCompanies,
                                        lang = lang,
                                        onSelectApprovedCompany = { company ->
                                            isCustomMode = false
                                            selectedCompany = company
                                            errorMessage = null
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        // Step 2: Employee Profile
                        val chosenCompanyName = if (!isCustomMode) {
                            selectedCompany?.name.orEmpty()
                        } else {
                            customCompanyName.trim()
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = chosenCompanyName.ifBlank { t("co.customModeLabel") },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    val sub = selectedCompany?.let {
                                        CompanyDirectoryHelper.formatCompanyRuleSummary(it, lang)
                                    } ?: "${CompanyDirectoryHelper.formatCycleStartShort(suggestedCycleStart, lang)} · ${PayTrackI18n.weeklyOffLabel(suggestedWeeklyOff, lang)}"
                                    Text(
                                        text = sub,
                                        fontFamily = JetBrainsMono,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                                TextButton(onClick = { step = 1; errorMessage = null }) {
                                    Text(t("co.changeCompany"))
                                }
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Badge,
                                            contentDescription = t("co.employeeProfile"),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(8.dp).size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = t("co.employeeProfile"),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = t("co.employeeProfileDesc"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                EmployeeProfileFields(
                                    employeeName = employeeName,
                                    onEmployeeNameChange = { employeeName = it; errorMessage = null },
                                    employeeId = employeeId,
                                    onEmployeeIdChange = { employeeId = it; errorMessage = null },
                                    section = section,
                                    onSectionChange = { section = it; errorMessage = null },
                                    designation = designation,
                                    onDesignationChange = { designation = it; errorMessage = null },
                                    payGroup = payGroup,
                                    onPayGroupChange = { payGroup = it; errorMessage = null },
                                    companyPayGroups = if (!isCustomMode) selectedCompany?.payGroups.orEmpty() else emptyList(),
                                    lang = lang
                                )
                            }
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (step == 2) {
                            OutlinedButton(
                                onClick = {
                                    step = 1
                                    errorMessage = null
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(0.4f)
                                    .height(52.dp)
                                    .testTag("onboarding_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = t("co.backStep"),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = t("co.backStep"),
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val choice = RegistrationCompanyChoice(
                                    isListed = !isCustomMode,
                                    company = if (!isCustomMode) selectedCompany else null,
                                    customCompanyName = customCompanyName.trim(),
                                    suggestedCycleStartDay = suggestedCycleStart,
                                    suggestedWeeklyOffDay = suggestedWeeklyOff,
                                    requestNote = requestNote.trim(),
                                    submitRequest = submitRequestToAdmin
                                )
                                if (step == 1) {
                                    val err = CompanyDirectoryHelper.validateRegistrationStep1(choice)
                                    if (err != null) {
                                        errorMessage = err
                                    } else {
                                        errorMessage = null
                                        step = 2
                                    }
                                } else {
                                    val details = RegistrationEmployeeDetails(
                                        employeeName = employeeName,
                                        employeeId = employeeId,
                                        section = section,
                                        designation = designation,
                                        payGroup = payGroup
                                    )
                                    val err = CompanyDirectoryHelper.validateRegistrationStep2(details)
                                    if (err != null) {
                                        errorMessage = err
                                    } else {
                                        errorMessage = null
                                        onCompleteRegistration(
                                            RegistrationPayload(
                                                companyChoice = choice,
                                                employee = details
                                            )
                                        )
                                    }
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(if (step == 2) 0.6f else 1f)
                                .height(52.dp)
                                .testTag(if (step == 1) "onboarding_next_button" else "onboarding_complete_button")
                        ) {
                            Text(
                                text = if (step == 1) t("co.nextEmployeeDetails") else t("co.completeRegistration"),
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = if (step == 1) Icons.AutoMirrored.Filled.ArrowForward else Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.padding(start = 8.dp).size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

/**
 * Full Company Picker Dialog used when changing company from ConfigTab or Overview Quick-Start.
 */
@Composable
fun CompanyPickerModal(
    companies: List<CompanyProfile>,
    companyRequests: List<CompanyRequest>,
    currentCompanyId: String,
    currentCustomName: String,
    currentCycleStartDay: Int,
    currentWeeklyOffDay: String,
    lang: AppLanguage,
    onSelectCompany: (CompanyProfile) -> Unit,
    onSelectCustomMode: (
        customCompanyName: String,
        suggestedCycleStartDay: Int,
        suggestedWeeklyOffDay: String,
        submitRequest: Boolean,
        requestNote: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    fun t(key: String) = PayTrackI18n.tr(lang, key)
    val activeCompanies = remember(companies) { companies.filter { it.isActive } }

    var searchQuery by remember { mutableStateOf("") }
    var showCustomForm by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf(currentCustomName) }
    var customCycleStart by remember { mutableIntStateOf(currentCycleStartDay.coerceIn(1, 28)) }
    var customWeeklyOff by remember { mutableStateOf(currentWeeklyOffDay) }
    var submitRequest by remember { mutableStateOf(true) }
    var requestNote by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val filtered = remember(activeCompanies, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) activeCompanies
        else activeCompanies.filter { it.name.lowercase().contains(q) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .heightIn(max = 680.dp)
                .testTag("company_picker_modal")
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showCustomForm) t("co.useCustomSetup") else t("co.selectCompany"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!showCustomForm) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            placeholder = { Text(t("co.searchPlaceholder")) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("company_picker_search")
                        )

                        if (filtered.isEmpty()) {
                            Text(
                                text = if (activeCompanies.isEmpty()) t("co.noCompaniesYet")
                                else t("co.noCompaniesMatch"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            filtered.forEach { company ->
                                CompanyListItemCard(
                                    company = company,
                                    selected = company.id == currentCompanyId,
                                    lang = lang,
                                    onClick = {
                                        onSelectCompany(company)
                                        onDismiss()
                                    }
                                )
                            }
                        }

                        HorizontalDivider()

                        OutlinedButton(
                            onClick = { showCustomForm = true; errorMsg = null },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("company_picker_custom_mode_button")
                        ) {
                            Icon(Icons.Default.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(
                                text = t("co.notListed"),
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }

                        if (companyRequests.isNotEmpty()) {
                            HorizontalDivider()
                            UserCompanyRequestsStrip(
                                requests = companyRequests,
                                companies = activeCompanies,
                                lang = lang,
                                onSelectApprovedCompany = { company ->
                                    onSelectCompany(company)
                                    onDismiss()
                                }
                            )
                        }
                    } else {
                        CustomCompanyInlineForm(
                            customCompanyName = customName,
                            onCustomCompanyNameChange = { customName = it; errorMsg = null },
                            cycleStartDay = customCycleStart,
                            onCycleStartDayChange = { customCycleStart = it },
                            weeklyOffDay = customWeeklyOff,
                            onWeeklyOffDayChange = { customWeeklyOff = it },
                            submitRequest = submitRequest,
                            onSubmitRequestChange = { submitRequest = it },
                            requestNote = requestNote,
                            onRequestNoteChange = { requestNote = it },
                            lang = lang
                        )

                        if (!errorMsg.isNullOrBlank()) {
                            Text(
                                text = errorMsg!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showCustomForm = false; errorMsg = null },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(t("co.backStep"))
                            }
                            Button(
                                onClick = {
                                    val cleanName = customName.trim()
                                    if (cleanName.length < 2) {
                                        errorMsg = "Enter your company name (at least 2 characters)."
                                    } else {
                                        onSelectCustomMode(
                                            cleanName,
                                            customCycleStart,
                                            customWeeklyOff,
                                            submitRequest,
                                            requestNote.trim()
                                        )
                                        onDismiss()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(48.dp)
                                    .testTag("company_picker_confirm_custom_button")
                            ) {
                                Text(t("co.useCustomSetup"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Modal for submitting a company request to Admin from ConfigTab Custom Mode.
 */
@Composable
fun RequestCompanyModal(
    initialCompanyName: String,
    initialCycleStartDay: Int,
    initialWeeklyOffDay: String,
    companyRequests: List<CompanyRequest>,
    companies: List<CompanyProfile>,
    lang: AppLanguage,
    onSubmitRequest: (
        companyName: String,
        suggestedCycleStartDay: Int,
        suggestedWeeklyOffDay: String,
        note: String,
        onComplete: (Result<CompanyRequest>) -> Unit
    ) -> Unit,
    onSelectApprovedCompany: (CompanyProfile) -> Unit,
    onDismiss: () -> Unit
) {
    fun t(key: String) = PayTrackI18n.tr(lang, key)
    var companyName by remember { mutableStateOf(initialCompanyName) }
    var cycleStartDay by remember { mutableIntStateOf(initialCycleStartDay.coerceIn(1, 28)) }
    var weeklyOffDay by remember { mutableStateOf(initialWeeklyOffDay) }
    var note by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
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
                .fillMaxWidth(0.94f)
                .widthIn(max = 540.dp)
                .heightIn(max = 650.dp)
                .testTag("request_company_modal")
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = t("co.requestMyCompany"),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = t("co.requestSubtitle"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                OutlinedTextField(
                    value = companyName,
                    onValueChange = { companyName = it; errorMsg = null },
                    label = { Text(t("cfg.company")) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("request_company_name_input")
                )

                CycleAndOffSelector(
                    cycleStartDay = cycleStartDay,
                    onCycleStartDayChange = { cycleStartDay = it },
                    weeklyOffDay = weeklyOffDay,
                    onWeeklyOffDayChange = { weeklyOffDay = it },
                    lang = lang
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text("Note for Admin (optional)") },
                    placeholder = { Text("OT rate, allowances, pay groups...") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Button(
                    enabled = !submitting,
                    onClick = {
                        val clean = companyName.trim()
                        if (clean.length < 2) {
                            errorMsg = "Enter your company name (at least 2 characters)."
                            return@Button
                        }
                        submitting = true
                        onSubmitRequest(clean, cycleStartDay, weeklyOffDay, note.trim()) { res ->
                            submitting = false
                            res.onSuccess {
                                onDismiss()
                            }.onFailure { err ->
                                errorMsg = err.message ?: "Failed to submit request."
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("request_company_submit_button")
                ) {
                    if (submitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            text = t("co.submitRequest"),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }

                if (companyRequests.isNotEmpty()) {
                    HorizontalDivider()
                    UserCompanyRequestsStrip(
                        requests = companyRequests,
                        companies = companies.filter { it.isActive },
                        lang = lang,
                        onSelectApprovedCompany = { company ->
                            onSelectApprovedCompany(company)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CompanyListItemCard(
    company: CompanyProfile,
    selected: Boolean,
    lang: AppLanguage,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("company_item_${company.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = company.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = CompanyDirectoryHelper.formatCompanyRuleSummary(company, lang),
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun CustomCompanyInlineForm(
    customCompanyName: String,
    onCustomCompanyNameChange: (String) -> Unit,
    cycleStartDay: Int,
    onCycleStartDayChange: (Int) -> Unit,
    weeklyOffDay: String,
    onWeeklyOffDayChange: (String) -> Unit,
    submitRequest: Boolean,
    onSubmitRequestChange: (Boolean) -> Unit,
    requestNote: String,
    onRequestNoteChange: (String) -> Unit,
    lang: AppLanguage
) {
    fun t(key: String) = PayTrackI18n.tr(lang, key)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = customCompanyName,
            onValueChange = onCustomCompanyNameChange,
            label = { Text(t("cfg.company")) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("custom_company_name_input")
        )

        CycleAndOffSelector(
            cycleStartDay = cycleStartDay,
            onCycleStartDayChange = onCycleStartDayChange,
            weeklyOffDay = weeklyOffDay,
            onWeeklyOffDayChange = onWeeklyOffDayChange,
            lang = lang
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onSubmitRequestChange(!submitRequest) },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = submitRequest,
                onCheckedChange = onSubmitRequestChange
            )
            Text(
                text = t("co.requestAlsoSubmit"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (submitRequest) {
            OutlinedTextField(
                value = requestNote,
                onValueChange = { onRequestNoteChange(it.take(300)) },
                label = { Text("Note for Admin (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun CycleAndOffSelector(
    cycleStartDay: Int,
    onCycleStartDayChange: (Int) -> Unit,
    weeklyOffDay: String,
    onWeeklyOffDayChange: (String) -> Unit,
    lang: AppLanguage
) {
    var cycleText by remember(cycleStartDay) { mutableStateOf(cycleStartDay.toString()) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip(
            selected = cycleStartDay == 1,
            onClick = { onCycleStartDayChange(1) },
            label = { Text("1st–End") },
            modifier = Modifier.weight(1f)
        )
        FilterChip(
            selected = cycleStartDay == 26,
            onClick = { onCycleStartDayChange(26) },
            label = { Text("26th–25th") },
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = cycleText,
            onValueChange = { raw ->
                val digits = raw.filter { it.isDigit() }.take(2)
                cycleText = digits
                val parsed = digits.toIntOrNull()
                if (parsed != null && parsed in 1..28) {
                    onCycleStartDayChange(parsed)
                }
            },
            label = { Text("Start") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(0.75f)
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf("FRIDAY", "SATURDAY", "SUNDAY").forEach { day ->
            FilterChip(
                selected = weeklyOffDay == day,
                onClick = { onWeeklyOffDayChange(day) },
                label = { Text(PayTrackI18n.weeklyOffLabel(day, lang)) }
            )
        }
    }
}

@Composable
private fun UserCompanyRequestsStrip(
    requests: List<CompanyRequest>,
    companies: List<CompanyProfile>,
    lang: AppLanguage,
    onSelectApprovedCompany: (CompanyProfile) -> Unit
) {
    fun t(key: String) = PayTrackI18n.tr(lang, key)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = t("co.yourRequests"),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        requests.forEach { req ->
            val linked = if (req.linkedCompanyId.isNotBlank()) {
                companies.firstOrNull { it.id == req.linkedCompanyId }
            } else null

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = req.companyName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        val statusLabel = when (req.status) {
                            CompanyRequestStatus.APPROVED -> t("co.statusApproved")
                            CompanyRequestStatus.REJECTED -> t("co.statusRejected")
                            CompanyRequestStatus.PENDING -> t("co.statusPending")
                        }
                        val statusColor = when (req.status) {
                            CompanyRequestStatus.APPROVED -> MaterialTheme.colorScheme.primary
                            CompanyRequestStatus.REJECTED -> MaterialTheme.colorScheme.error
                            CompanyRequestStatus.PENDING -> MaterialTheme.colorScheme.tertiary
                        }
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                    if (req.status == CompanyRequestStatus.APPROVED && linked != null) {
                        OutlinedButton(
                            onClick = { onSelectApprovedCompany(linked) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(t("co.useApprovedCompany"))
                        }
                    }
                }
            }
        }
    }
}
