package com.example.paytrack.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

enum class CompanyRequestStatus {
    PENDING,
    APPROVED,
    REJECTED;

    companion object {
        fun fromRaw(raw: String?): CompanyRequestStatus = when (raw?.uppercase()) {
            "APPROVED" -> APPROVED
            "REJECTED" -> REJECTED
            else -> PENDING
        }
    }
}

data class CompanyProfile(
    val id: String = "",
    val name: String = "",
    val currencySymbol: String = "৳",
    val cycleStartDay: Int = 1, // 1..28
    val weeklyOffDay: String = "FRIDAY", // FRIDAY, SATURDAY, SUNDAY
    val otDivisor: Double = 104.0, // >0 for Basic/divisor, 0 for custom hourly rate
    val customOtRate: Double = 0.0,
    val absentRule: String = "BASIC_CYCLE_DAYS",
    val transportMode: String = "DAILY", // DAILY or MONTHLY
    val transportRate: Double = 0.0,
    val foodMode: String = "DAILY", // DAILY or MONTHLY
    val foodRate: Double = 0.0,
    val attendanceBonus: Double = 0.0,
    val autoSyncBdHolidays: Boolean = true,
    val payGroups: List<String> = emptyList(),
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class CompanyRequest(
    val id: String = "",
    val companyName: String = "",
    val suggestedCycleStartDay: Int = 1,
    val suggestedWeeklyOffDay: String = "FRIDAY",
    val note: String = "",
    val requestedByUid: String = "",
    val requestedByName: String = "",
    val status: CompanyRequestStatus = CompanyRequestStatus.PENDING,
    val linkedCompanyId: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class RegistrationCompanyChoice(
    val isListed: Boolean,
    val company: CompanyProfile? = null,
    val customCompanyName: String = "",
    val suggestedCycleStartDay: Int = 1,
    val suggestedWeeklyOffDay: String = "FRIDAY",
    val requestNote: String = "",
    val submitRequest: Boolean = true
)

data class RegistrationEmployeeDetails(
    val employeeName: String = "",
    val employeeId: String = "",
    val section: String = "",
    val designation: String = "",
    val payGroup: String = ""
)

data class RegistrationPayload(
    val companyChoice: RegistrationCompanyChoice,
    val employee: RegistrationEmployeeDetails
)

object CompanyDirectoryHelper {
    const val ADMIN_EMAIL = "mrfay.fahim@gmail.com"
    private const val PREFS_NAME = "paytrack_company_catalog_prefs"
    private const val KEY_COMPANIES_CACHE = "paytrack_companies_catalog_v1"

    fun isAdminUser(email: String?, emailVerified: Boolean?): Boolean {
        val normalized = (email ?: "").trim().lowercase()
        return normalized == ADMIN_EMAIL && emailVerified == true
    }

    /**
     * Applies ONLY Admin-managed company-exclusive rules onto a user's PayrollConfigEntity.
     * Strictly preserves all personal fields (Name, ID, Section, Designation, Pay Group,
     * Basic Salary, House Rent, Medical, Other Fixed Allowance, Tax/PF %, Fixed Deduction).
     */
    fun applyCompanyRulesToConfig(
        config: PayrollConfigEntity,
        company: CompanyProfile
    ): PayrollConfigEntity {
        return config.copy(
            companyId = company.id,
            companyName = company.name,
            currencySymbol = company.currencySymbol.ifBlank { "৳" },
            cycleStartDay = company.cycleStartDay.coerceIn(1, 28),
            weeklyOffDay = company.weeklyOffDay,
            otDivisor = company.otDivisor.coerceAtLeast(0.0),
            customOtRate = company.customOtRate.coerceAtLeast(0.0),
            absentRule = company.absentRule,
            transportMode = if (company.transportMode == "MONTHLY") "MONTHLY" else "DAILY",
            transportRate = company.transportRate.coerceAtLeast(0.0),
            foodMode = if (company.foodMode == "MONTHLY") "MONTHLY" else "DAILY",
            foodRate = company.foodRate.coerceAtLeast(0.0),
            attendanceBonus = company.attendanceBonus.coerceAtLeast(0.0)
        )
    }

    fun hasCompanyRuleChanges(
        config: PayrollConfigEntity,
        company: CompanyProfile
    ): Boolean {
        return config.companyId != company.id ||
            config.companyName != company.name ||
            config.currencySymbol != company.currencySymbol ||
            config.cycleStartDay != company.cycleStartDay ||
            config.weeklyOffDay != company.weeklyOffDay ||
            config.otDivisor != company.otDivisor ||
            config.customOtRate != company.customOtRate ||
            config.absentRule != company.absentRule ||
            config.transportMode != company.transportMode ||
            config.transportRate != company.transportRate ||
            config.foodMode != company.foodMode ||
            config.foodRate != company.foodRate ||
            config.attendanceBonus != company.attendanceBonus
    }

    /**
     * Resolves the Admin-managed CompanyProfile linked to a user's config.
     * - Matches by companyId first (even if archived, so existing users keep their rules).
     * - Empty companyId means explicit Custom Mode -> returns null.
     */
    fun findLinkedCompany(
        config: PayrollConfigEntity,
        companies: List<CompanyProfile>
    ): CompanyProfile? {
        if (config.companyId.isNotBlank()) {
            return companies.firstOrNull { it.id == config.companyId }
        }
        return null
    }

    fun getAbsentRuleShortLabel(rule: String, lang: AppLanguage): String {
        return if (lang == AppLanguage.BN) {
            when (rule) {
                "BASIC_30_DAYS" -> "বেসিক ÷ ৩০ দিন"
                "GROSS_CYCLE_DAYS" -> "গ্রস ÷ চক্রের দিন"
                "GROSS_30_DAYS" -> "গ্রস ÷ ৩০ দিন"
                else -> "বেসিক ÷ চক্রের দিন"
            }
        } else {
            when (rule) {
                "BASIC_30_DAYS" -> "Basic ÷ 30d"
                "GROSS_CYCLE_DAYS" -> "Gross ÷ Cycle"
                "GROSS_30_DAYS" -> "Gross ÷ 30d"
                else -> "Basic ÷ Cycle"
            }
        }
    }

    fun formatCycleStartShort(cycleStartDay: Int, lang: AppLanguage): String {
        val day = cycleStartDay.coerceIn(1, 28)
        if (lang == AppLanguage.BN) {
            return if (day == 1) "১–শেষ তারিখ" else "$day–${day - 1} তারিখ"
        }
        if (day == 1) return "1st–End"
        val prev = day - 1
        return "${day}${ordinalSuffix(day)}–${prev}${ordinalSuffix(prev)}"
    }

    private fun ordinalSuffix(n: Int): String {
        val mod100 = n % 100
        if (mod100 in 11..13) return "th"
        return when (n % 10) {
            1 -> "st"
            2 -> "nd"
            3 -> "rd"
            else -> "th"
        }
    }

    fun formatCompanyRuleSummary(company: CompanyProfile, lang: AppLanguage): String {
        val cycle = formatCycleStartShort(company.cycleStartDay, lang)
        val off = PayTrackI18n.weeklyOffLabel(company.weeklyOffDay, lang)
        val ot = if (company.otDivisor > 0.0) {
            val divStr = PayTrackI18n.trimZero(company.otDivisor)
            if (lang == AppLanguage.BN) "ওটি বেসিক÷$divStr" else "OT Basic÷$divStr"
        } else {
            val rateStr = PayTrackI18n.trimZero(company.customOtRate)
            if (lang == AppLanguage.BN) "ওটি ${company.currencySymbol}$rateStr/ঘণ্টা"
            else "OT ${company.currencySymbol}$rateStr/hr"
        }
        return "$cycle · $off · $ot"
    }

    fun parsePayGroupsInput(raw: String): List<String> {
        val seen = mutableSetOf<String>()
        val out = mutableListOf<String>()
        for (part in raw.split(",")) {
            val clean = part.trim().take(40)
            if (clean.isEmpty()) continue
            val key = clean.lowercase()
            if (key in seen) continue
            seen.add(key)
            out.add(clean)
            if (out.size >= 20) break
        }
        return out
    }

    fun validateRegistrationStep1(choice: RegistrationCompanyChoice?): String? {
        if (choice == null) return "Please select your company to continue."
        if (choice.isListed) {
            if (choice.company == null || choice.company.id.isBlank()) {
                return "Please select a company from the list."
            }
            return null
        }
        val customName = choice.customCompanyName.trim()
        if (customName.length < 2) return "Enter your company name (at least 2 characters)."
        if (customName.length > 100) return "Company name must be 100 characters or fewer."
        return null
    }

    fun validateRegistrationStep2(details: RegistrationEmployeeDetails): String? {
        if (details.employeeName.trim().length < 2) return "Please enter your full name."
        if (details.employeeId.trim().isEmpty()) return "Please enter your employee ID."
        if (details.section.trim().isEmpty()) return "Please enter your section or department."
        if (details.designation.trim().isEmpty()) return "Please enter your designation."
        if (details.payGroup.trim().isEmpty()) return "Please select or enter your pay group."
        return null
    }

    fun buildConfigFromRegistration(
        baseConfig: PayrollConfigEntity,
        payload: RegistrationPayload
    ): PayrollConfigEntity {
        val withEmployee = baseConfig.copy(
            employeeName = payload.employee.employeeName.trim().take(100),
            employeeId = payload.employee.employeeId.trim().take(60),
            section = payload.employee.section.trim().take(80),
            designation = payload.employee.designation.trim().take(100),
            payGroup = payload.employee.payGroup.trim().take(80)
        )
        return if (payload.companyChoice.isListed && payload.companyChoice.company != null) {
            applyCompanyRulesToConfig(withEmployee, payload.companyChoice.company)
        } else {
            withEmployee.copy(
                companyId = "",
                companyName = payload.companyChoice.customCompanyName.trim().take(100),
                cycleStartDay = payload.companyChoice.suggestedCycleStartDay.coerceIn(1, 28),
                weeklyOffDay = payload.companyChoice.suggestedWeeklyOffDay
            )
        }
    }

    /**
     * Determines whether a freshly authenticated user must complete the mandatory
     * 2-step registration (Company + Employee Details) before entering the app.
     * Returning users (with existing salary, saved payslips, or already-filled profile)
     * and the Admin account skip this gate.
     */
    fun needsRegistrationCompletion(
        config: PayrollConfigEntity,
        payslipsCount: Int,
        isAdmin: Boolean
    ): Boolean {
        if (isAdmin) return false
        if (payslipsCount > 0) return false
        val hasExistingSalary = config.basicSalary > 0.0 ||
            config.houseRent > 0.0 ||
            config.medicalAllowance > 0.0 ||
            config.otherFixedAllowance > 0.0
        if (hasExistingSalary) return false

        val hasCompany = config.companyId.isNotBlank() || config.companyName.isNotBlank()
        val hasEmployeeDetails = config.employeeName.isNotBlank() &&
            config.employeeId.isNotBlank() &&
            config.section.isNotBlank() &&
            config.designation.isNotBlank() &&
            config.payGroup.isNotBlank()
        return !hasCompany || !hasEmployeeDetails
    }

    fun slugifyCompanyId(name: String): String {
        val base = name.trim().lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(48)
        val suffix = java.util.UUID.randomUUID().toString().replace("-", "").take(6)
        return if (base.isNotEmpty()) "co_${base}_$suffix"
        else "co_${System.currentTimeMillis().toString(36)}_$suffix"
    }

    fun createCompanyRequestId(): String {
        val suffix = java.util.UUID.randomUUID().toString().replace("-", "").take(6)
        return "req_${System.currentTimeMillis().toString(36)}_$suffix"
    }

    fun loadCachedCompanies(context: Context): List<CompanyProfile> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_COMPANIES_CACHE, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<CompanyProfile>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").trim()
                val name = obj.optString("name", "").trim()
                if (id.isEmpty() || name.isEmpty()) continue
                val groupsArr = obj.optJSONArray("payGroups")
                val groups = mutableListOf<String>()
                if (groupsArr != null) {
                    for (g in 0 until groupsArr.length()) {
                        val item = groupsArr.optString(g, "").trim()
                        if (item.isNotEmpty()) groups.add(item)
                    }
                }
                list.add(
                    CompanyProfile(
                        id = id,
                        name = name,
                        currencySymbol = obj.optString("currencySymbol", "৳").ifBlank { "৳" },
                        cycleStartDay = obj.optInt("cycleStartDay", 1).coerceIn(1, 28),
                        weeklyOffDay = obj.optString("weeklyOffDay", "FRIDAY"),
                        otDivisor = obj.optDouble("otDivisor", 104.0).coerceAtLeast(0.0),
                        customOtRate = obj.optDouble("customOtRate", 0.0).coerceAtLeast(0.0),
                        absentRule = obj.optString("absentRule", "BASIC_CYCLE_DAYS"),
                        transportMode = obj.optString("transportMode", "DAILY"),
                        transportRate = obj.optDouble("transportRate", 0.0).coerceAtLeast(0.0),
                        foodMode = obj.optString("foodMode", "DAILY"),
                        foodRate = obj.optDouble("foodRate", 0.0).coerceAtLeast(0.0),
                        attendanceBonus = obj.optDouble("attendanceBonus", 0.0).coerceAtLeast(0.0),
                        autoSyncBdHolidays = obj.optBoolean("autoSyncBdHolidays", true),
                        payGroups = groups,
                        isActive = obj.optBoolean("isActive", true),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
            list.sortedBy { it.name.lowercase() }
        }.getOrDefault(emptyList())
    }

    fun saveCachedCompanies(context: Context, companies: List<CompanyProfile>) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val arr = JSONArray()
        companies.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("currencySymbol", c.currencySymbol)
                    put("cycleStartDay", c.cycleStartDay)
                    put("weeklyOffDay", c.weeklyOffDay)
                    put("otDivisor", c.otDivisor)
                    put("customOtRate", c.customOtRate)
                    put("absentRule", c.absentRule)
                    put("transportMode", c.transportMode)
                    put("transportRate", c.transportRate)
                    put("foodMode", c.foodMode)
                    put("foodRate", c.foodRate)
                    put("attendanceBonus", c.attendanceBonus)
                    put("autoSyncBdHolidays", c.autoSyncBdHolidays)
                    put("payGroups", JSONArray(c.payGroups))
                    put("isActive", c.isActive)
                    put("createdAt", c.createdAt)
                    put("updatedAt", c.updatedAt)
                }
            )
        }
        prefs.edit().putString(KEY_COMPANIES_CACHE, arr.toString()).apply()
    }
}
