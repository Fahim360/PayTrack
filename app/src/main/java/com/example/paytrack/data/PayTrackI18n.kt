package com.example.paytrack.data

import java.util.Calendar
import java.util.Locale

enum class AppLanguage(val code: String) {
    EN("en"),
    BN("bn");

    fun toggle(): AppLanguage = if (this == EN) BN else EN

    companion object {
        fun fromCode(code: String?): AppLanguage = if (code == "bn") BN else EN
    }
}

object PayTrackI18n {
    const val MASKED_AMOUNT = "••••••"

    const val PRIVACY_POLICY_URL = "https://mrfay0.github.io/PayTrack-Web/privacy.html"
    const val TERMS_OF_SERVICE_URL = "https://mrfay0.github.io/PayTrack-Web/terms.html"
    const val PAYTRACK_WEB_URL = "https://mrfay0.github.io/PayTrack-Web/"

    private val monthsEn = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    private val monthsShortEn = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )
    private val monthsBn = listOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )
    private val monthsShortBn = listOf(
        "জানু", "ফেব্রু", "মার্চ", "এপ্রি", "মে", "জুন",
        "জুলাই", "আগ", "সেপ্টে", "অক্টো", "নভে", "ডিসে"
    )

    private val weekdaysEn = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    private val weekdaysBn = listOf("রবি", "সোম", "মঙ্গল", "বুধ", "বৃহ", "শুক্র", "শনি")

    fun formatDisplayCurrency(
        amount: Double,
        symbol: String = "৳",
        privacyHidden: Boolean = false
    ): String {
        if (privacyHidden) return MASKED_AMOUNT
        return PayrollCalculator.formatCurrency(amount, symbol)
    }

    fun formatSignedDisplayCurrency(
        amount: Double,
        symbol: String = "৳",
        privacyHidden: Boolean = false,
        prefix: String = ""
    ): String {
        if (privacyHidden) return MASKED_AMOUNT
        return "$prefix${PayrollCalculator.formatCurrency(amount, symbol)}"
    }

    fun weekdayLabels(lang: AppLanguage): List<String> = if (lang == AppLanguage.BN) weekdaysBn else weekdaysEn

    fun localizeMonthTitle(year: Int, month1Based: Int, lang: AppLanguage): String {
        val idx = (month1Based - 1).coerceIn(0, 11)
        val name = if (lang == AppLanguage.BN) monthsBn[idx] else monthsEn[idx]
        return "$name $year"
    }

    fun localizeMonthTitleFromOrder(monthOrder: Int, fallbackTitle: String, lang: AppLanguage): String {
        val year = monthOrder / 100
        val month = monthOrder % 100
        return if (year in 2000..2100 && month in 1..12) {
            localizeMonthTitle(year, month, lang)
        } else {
            fallbackTitle
        }
    }

    fun localizeMonthShortLabel(monthOrder: Int, fallback: String, lang: AppLanguage): String {
        val year = monthOrder / 100
        val month = monthOrder % 100
        if (year in 2000..2100 && month in 1..12) {
            val mShort = if (lang == AppLanguage.BN) monthsShortBn[month - 1] else monthsShortEn[month - 1]
            return "$mShort '${(year % 100).toString().padStart(2, '0')}"
        }
        return fallback.take(6)
    }

    fun localizeShortRange(startKey: String, endKey: String, lang: AppLanguage): String {
        val sCal = PayCycleDateHelper.parseDateKey(startKey)
        val eCal = PayCycleDateHelper.parseDateKey(endKey)
        val sMonth = if (lang == AppLanguage.BN) monthsShortBn[sCal.get(Calendar.MONTH)] else monthsShortEn[sCal.get(Calendar.MONTH)]
        val eMonth = if (lang == AppLanguage.BN) monthsShortBn[eCal.get(Calendar.MONTH)] else monthsShortEn[eCal.get(Calendar.MONTH)]
        val sDay = sCal.get(Calendar.DAY_OF_MONTH)
        val eDay = eCal.get(Calendar.DAY_OF_MONTH)
        return "$sMonth $sDay – $eMonth $eDay"
    }

    fun localizeShortDisplayDate(dateKey: String, lang: AppLanguage): String {
        val cal = PayCycleDateHelper.parseDateKey(dateKey)
        val dow = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
        val w = if (lang == AppLanguage.BN) weekdaysBn[dow] else weekdaysEn[dow]
        val m = if (lang == AppLanguage.BN) monthsShortBn[cal.get(Calendar.MONTH)] else monthsShortEn[cal.get(Calendar.MONTH)]
        val d = cal.get(Calendar.DAY_OF_MONTH)
        val y = cal.get(Calendar.YEAR)
        return "$w, $m $d, $y"
    }

    fun localizeDayPillDate(dateKey: String, lang: AppLanguage): String {
        val cal = PayCycleDateHelper.parseDateKey(dateKey)
        val dow = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceIn(0, 6)
        val w = if (lang == AppLanguage.BN) weekdaysBn[dow] else weekdaysEn[dow]
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return "$w $d"
    }

    fun weeklyOffLabel(weeklyOffDay: String, lang: AppLanguage): String = when (weeklyOffDay) {
        "SATURDAY" -> if (lang == AppLanguage.BN) "শনি ছুটি" else "Sat Off"
        "SUNDAY" -> if (lang == AppLanguage.BN) "রবি ছুটি" else "Sun Off"
        else -> if (lang == AppLanguage.BN) "শুক্র ছুটি" else "Fri Off"
    }

    fun attendanceStatusLabel(status: String, lang: AppLanguage): String = when (status) {
        "PRESENT" -> if (lang == AppLanguage.BN) "উপস্থিত" else "Present"
        "BASIC_ABSENT" -> if (lang == AppLanguage.BN) "অনুপস্থিত" else "Absent"
        "FRIDAY" -> if (lang == AppLanguage.BN) "সাপ্তাহিক ছুটি" else "Off Day"
        "HOLIDAY" -> if (lang == AppLanguage.BN) "সরকারি ছুটি" else "Holiday"
        "COFF" -> if (lang == AppLanguage.BN) "সি-অফ" else "C-Off"
        "LATE" -> if (lang == AppLanguage.BN) "দেরি" else "Late"
        else -> status
    }

    fun attendanceStatusShort(status: String, lang: AppLanguage): String = when (status) {
        "PRESENT" -> if (lang == AppLanguage.BN) "উপস্থিত" else "Present"
        "BASIC_ABSENT" -> if (lang == AppLanguage.BN) "অনুপস্থিত" else "Absent"
        "FRIDAY" -> if (lang == AppLanguage.BN) "ছুটি" else "Off"
        "HOLIDAY" -> if (lang == AppLanguage.BN) "হলিডে" else "Holiday"
        "COFF" -> if (lang == AppLanguage.BN) "সি-অফ" else "C-Off"
        "LATE" -> if (lang == AppLanguage.BN) "দেরি" else "Late"
        else -> status
    }

    fun formatCycleCountdownText(
        cycle: PayCycleInfo,
        todayKey: String,
        lang: AppLanguage
    ): String {
        val info = PayCycleDateHelper.getCycleDaysRemaining(cycle, todayKey)
        val rangeText = localizeShortRange(cycle.periodStart, cycle.periodEnd, lang)
        val statusText = when (info.status) {
            CycleCountdownStatus.LAST_DAY -> if (lang == AppLanguage.BN) "চক্রের শেষ দিন" else "Last day of cycle"
            CycleCountdownStatus.ACTIVE -> if (lang == AppLanguage.BN) {
                "${info.daysLeft} দিন বাকি"
            } else {
                "${info.daysLeft} day${if (info.daysLeft == 1) "" else "s"} left"
            }
            CycleCountdownStatus.UPCOMING -> if (lang == AppLanguage.BN) {
                "${info.daysUntilStart} দিনে শুরু"
            } else {
                "Starts in ${info.daysUntilStart}d"
            }
            CycleCountdownStatus.ENDED -> if (lang == AppLanguage.BN) "চক্র শেষ হয়েছে" else "Cycle ended"
        }
        return "$rangeText · $statusText"
    }

    fun trimZero(v: Double): String = if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.1f", v)

    fun tr(lang: AppLanguage, key: String): String {
        return if (lang == AppLanguage.BN) bnStrings[key] ?: enStrings[key] ?: key
        else enStrings[key] ?: key
    }

    private val enStrings: Map<String, String> = mapOf(
        // Nav & Header
        "nav.overview" to "Overview",
        "nav.calendar" to "Calendar",
        "nav.config" to "Config",
        "nav.cloud" to "Cloud",
        "nav.admin" to "Admin",
        "sync.synced" to "Synced",
        "sync.syncing" to "Syncing",
        "sync.queued" to "Queued",
        "sync.offline" to "Offline",
        "sync.local" to "Local",
        "offline.banner" to "Offline mode · Changes are saved locally and sync automatically when online",
        "header.hideAmounts" to "Hide salary amounts",
        "header.showAmounts" to "Show salary amounts",
        "header.switchToDark" to "Switch to Dark Mode",
        "header.switchToLight" to "Switch to Light Mode",
        "header.lockNow" to "Lock App Now",

        // Auth Screen
        "auth.tagline" to "Personal Salary, Overtime & Attendance Tracker",
        "auth.description" to "Track daily attendance, OT hours, allowances, bonuses, and net pay with two-way sync across Android and PayTrack Web.",
        "auth.feat1" to "Custom salary, OT & deduction rules for any company",
        "auth.feat2" to "Unlimited pay-cycle calendar with auto BD holiday sync",
        "auth.feat3" to "Private Google-synced cloud backup & restore",
        "auth.signInGoogle" to "Sign in with Google",
        "legal.privacy" to "Privacy Policy",
        "legal.terms" to "Terms of Service",

        // Overview Hero & Quick-Start & Today Quick-Log
        "overview.netPaySuffix" to "Net Pay",
        "overview.hintUnconfigured" to "Enter your salary below to see your live monthly take-home pay",
        "overview.hintSynced" to "Synced with your saved payslip and calendar entries",
        "overview.hintLive" to "Calculated live from your calendar and salary settings",
        "overview.openFullConfig" to "Open Full Config",
        "overview.viewBreakdown" to "View Detailed Breakdown",
        "overview.logAttendance" to "Log Attendance",
        "overview.trendAndPayslips" to "Trend & Payslips",
        "overview.savedPayslipSingular" to "saved monthly payslip",
        "overview.savedPayslipPlural" to "saved monthly payslips",

        "quickStart.title" to "Quick Start Salary Setup",
        "quickStart.subtitle" to "Set your core salary in seconds — you can refine allowances and rules anytime in Config.",
        "quickStart.orPreset" to "Or apply a starter template",
        "quickStart.basic" to "Basic Salary",
        "quickStart.houseRent" to "House Rent",
        "quickStart.medical" to "Medical",
        "quickStart.cycle" to "Pay Cycle",
        "quickStart.weeklyOff" to "Weekly Off",
        "quickStart.fixedGross" to "Fixed Gross",
        "quickStart.autoOt" to "Auto OT (÷104)",
        "quickStart.startTracking" to "Start Tracking",
        "quickStart.enterAmount" to "Enter at least one salary amount to start.",

        "today.title" to "Today",
        "today.savedLocally" to "Saved locally",
        "today.otLabel" to "Overtime",
        "today.clearOt" to "Clear",
        "today.otUnit" to "h OT",

        // Breakdown Sheet & Printable Payslip
        "sheet.breakdown" to "Breakdown",
        "sheet.netTrend" to "Net Trend",
        "sheet.payslips" to "Payslips",
        "sheet.backToPayslips" to "Back to Payslips",
        "sheet.openInCalendar" to "Open in Calendar",
        "sheet.printPdf" to "Print / Save PDF",
        "sheet.bonusAdvance" to "Bonus / Advance",
        "sheet.working" to "Working",
        "sheet.otHours" to "OT Hours",
        "sheet.weeklyOff" to "Weekly Off",
        "sheet.absent" to "Absent",
        "sheet.earnings" to "EARNINGS",
        "sheet.basicSalary" to "Basic Salary",
        "sheet.houseRent" to "House Rent",
        "sheet.medicalAllowance" to "Medical Allowance",
        "sheet.otherFixed" to "Other Fixed",
        "sheet.attendanceBonus" to "Attendance Bonus",
        "sheet.oneTimeBonus" to "One-Time Bonus",
        "sheet.overtime" to "Overtime",
        "sheet.transport" to "Transport Allowance",
        "sheet.food" to "Food Allowance",
        "sheet.grossEarnings" to "Gross Earnings",
        "sheet.deductions" to "DEDUCTIONS",
        "sheet.taxPf" to "Tax / PF",
        "sheet.fixedDeduction" to "Fixed Deduction",
        "sheet.salaryAdvance" to "Salary Advance",
        "sheet.totalDeductions" to "Total Deductions",
        "sheet.netPayable" to "Net Payable",
        "sheet.avgNetPay" to "Average Net Pay",
        "sheet.highestNetPay" to "Highest Net Pay",
        "sheet.savedPayslips" to "Saved Payslips",
        "sheet.tapToInspect" to "Tap any month to inspect full breakdown",
        "sheet.logPayslip" to "Log Payslip",
        "sheet.noPayslipsTitle" to "No saved payslips yet",
        "sheet.noPayslipsDesc" to "Save a month from Calendar or tap Log Payslip above to start building your monthly history.",
        "sheet.deleteTitle" to "Remove Payslip?",
        "sheet.deleteMessage" to "Delete this payslip from your device and cloud sync?",
        "sheet.delete" to "Delete",
        "sheet.cancel" to "Cancel",
        "trend.title" to "Monthly Pay",
        "trend.emptyTitle" to "Monthly Pay Trend",
        "trend.emptyDesc" to "Log a payslip or save a month from Calendar to see your monthly pay chart.",
        "trend.tapHint" to "Tap any point",

        // Calendar Tab, Batch Week & Bonus/Advance
        "cal.today" to "Today",
        "cal.todayBadge" to "TODAY",
        "cal.batchWeek" to "Batch Week",
        "cal.bonusAdvance" to "Bonus & Advance",
        "cal.prevDay" to "Previous Day",
        "cal.nextDay" to "Next Day",
        "cal.copyPrevOt" to "Copy prev day",
        "cal.otHours" to "OT Hours",
        "cal.note" to "Note",
        "cal.saveDay" to "Save Day",
        "cal.estimateSuffix" to "Estimate",
        "cal.baseSalary" to "Base Salary",
        "cal.allowancesBonus" to "Allowances & Bonus",
        "cal.oneTimeBonus" to "One-Time Bonus",
        "cal.deductions" to "Deductions",
        "cal.advance" to "Salary Advance",
        "cal.savedUpToDate" to "Saved · Up to date",
        "cal.updateSaved" to "Update Saved",
        "cal.saveMonth" to "Save",
        "cal.legendWork" to "Work",
        "cal.legendOff" to "Off",
        "cal.legendHol" to "Hol",
        "cal.legendAbs" to "Abs",

        "batch.title" to "Batch Log Week",
        "batch.subtitle" to "Apply status or OT hours across multiple days in this week at once.",
        "batch.workdays" to "Workdays",
        "batch.allDays" to "All",
        "batch.clearSelection" to "None",
        "batch.statusAction" to "Status",
        "batch.keepExisting" to "Keep existing",
        "batch.setStatus" to "Set status",
        "batch.otAction" to "Overtime Hours",
        "batch.setOt" to "Set OT",
        "batch.apply" to "Apply to",
        "batch.daysUnit" to "days",

        "adj.title" to "Monthly Bonus & Advance",
        "adj.subtitle" to "Add a one-time Eid/festival bonus or salary advance for this cycle only.",
        "adj.bonusAmount" to "One-Time Bonus",
        "adj.bonusLabel" to "Bonus Label (e.g. Eid Bonus)",
        "adj.advanceAmount" to "Salary Advance / Loan",
        "adj.advanceLabel" to "Advance Label (e.g. Mid-month Advance)",
        "adj.save" to "Save Adjustments",
        "adj.clear" to "Clear",

        // Config Tab
        "cfg.mySalary" to "My Salary",
        "cfg.mySalaryDesc" to "Past saved payslips never change when you update your salary.",
        "cfg.company" to "Company",
        "cfg.yourName" to "Your Name",
        "cfg.basic" to "Basic",
        "cfg.houseRent" to "House Rent",
        "cfg.medical" to "Medical",
        "cfg.other" to "Other",
        "cfg.monthlySalary" to "Monthly Salary",
        "cfg.scheduleRaise" to "Schedule Salary Change / Raise",
        "cfg.scheduledRaises" to "Scheduled Salary Changes",
        "cfg.cycleAndOt" to "Pay Cycle & Overtime",
        "cfg.cycleAndOtDesc" to "Your monthly cut-off date, weekly off, and OT rate.",
        "cfg.autoOt" to "Auto OT",
        "cfg.customOt" to "Custom OT Rate",
        "cfg.otDivisor" to "OT Divisor",
        "cfg.currentOtRate" to "Current OT Rate",
        "cfg.appLock" to "App Lock (Fingerprint / Face)",
        "cfg.moreSettings" to "More Settings",
        "cfg.moreSettingsDesc" to "Templates, holidays & optional deductions",
        "cfg.quickTemplates" to "Quick Templates",
        "cfg.bdHolidays" to "BD Govt Holidays",
        "cfg.optionalDeductions" to "Optional Deductions",
        "cfg.clearLocal" to "Clear Local Payslips & Calendar",
        "cfg.saveSettings" to "Save Settings",

        // Cloud Tab
        "cloud.savedLocally" to "Saved Locally on Device",
        "cloud.savedLocallyDesc" to "Your payslips, salary settings, raises, and calendar are cached locally so the app opens instantly offline. Sign in with Google to sync automatically with PayTrack Web.",
        "cloud.signOut" to "Sign Out",
        "cloud.liveSync" to "Live Cloud & Web Sync",
        "cloud.liveSyncDesc" to "Config, payslips, calendar logs, and salary raises sync two-way in real time between Android and PayTrack Web using the same Google login.",
        "cloud.syncNow" to "Sync Now",
        "cloud.restore" to "Restore",
        "cloud.offlineStorage" to "Offline Device Storage",
        "cloud.offlineStorageDesc" to "Portable JSON backup compatible with PayTrack Web",
        "cloud.exportJson" to "Export JSON",
        "cloud.importJson" to "Import JSON",
        "cloud.appUpdates" to "App Updates",
        "cloud.checkUpdates" to "Check Updates",
        "cloud.install" to "Install",
        "cloud.webTitle" to "PayTrack Web (iOS & Desktop)",
        "cloud.webSubtitle" to "Access your synced salary & attendance from iPhone, iPad, or PC browser.",
        "cloud.openWeb" to "Open PayTrack Web",

        // Registration 2-Step, Company Directory & Admin
        "co.sectionLabel" to "Section",
        "co.payGroupLabel" to "Pay Group",
        "co.fullNameLabel" to "Full Name",
        "co.employeeIdLabel" to "Employee / Staff ID",
        "co.designationLabel" to "Designation",
        "co.selectCompany" to "Select Your Company",
        "co.changeCompany" to "Change Company",
        "co.searchPlaceholder" to "Search companies...",
        "co.noCompaniesMatch" to "No listed companies match your search.",
        "co.noCompaniesYet" to "No companies listed yet.",
        "co.notListed" to "My company isn't listed",
        "co.useCustomSetup" to "Use Custom Setup",
        "co.requestMyCompany" to "Request My Company",
        "co.requestSubtitle" to "Submit your workplace so the Admin can add its official payroll rules.",
        "co.submitRequest" to "Submit Request",
        "co.requestSubmitted" to "Company request submitted",
        "co.yourRequests" to "Your Requests",
        "co.statusPending" to "Pending",
        "co.statusApproved" to "Approved",
        "co.statusRejected" to "Declined",
        "co.useApprovedCompany" to "Use Company",
        "co.onboardingStep1" to "Step 1 of 2 · Select Company",
        "co.onboardingStep2" to "Step 2 of 2 · Employee Details",
        "co.completeRegTitle" to "Complete your profile",
        "co.completeRegDesc" to "Select your company and fill in your employee details to start tracking pay.",
        "co.nextEmployeeDetails" to "Next: Employee Details",
        "co.completeRegistration" to "Complete Registration",
        "co.backStep" to "Back",
        "co.customPayGroupOther" to "Other",
        "co.enterCustomPayGroup" to "Enter your pay group",
        "co.rulesLockedTitle" to "Company Payroll Rules",
        "co.rulesLockedNote" to "Managed by PayTrack Admin · Updates automatically for active cycles while keeping past payslips safe.",
        "co.customModeTitle" to "Custom Mode Active",
        "co.customModeNote" to "Your payroll rules are editable locally. Pick a listed company or request yours anytime.",
        "co.employeeProfile" to "Employee Profile",
        "co.employeeProfileDesc" to "Your personal workplace details shown on payslip receipts.",
        "co.personalDeductionsDesc" to "Personal tax/PF and fixed deductions remain editable even when company rules are locked.",
        "co.absentRuleLabel" to "Absent Deduction Rule",
        "co.bdHolidaysEnabled" to "Included automatically",
        "co.bdHolidaysDisabled" to "Manual only",
        "co.requestAlsoSubmit" to "Also send a request to Admin to add this company",
        "co.customModeLabel" to "Custom Mode",
        "co.companyPayrollRules" to "Company Payroll Rules",

        // Admin Tab
        "admin.title" to "Company Directory",
        "admin.subtitle" to "Define company-exclusive payroll rules once. Employees select their company and inherit updates automatically.",
        "admin.companiesTab" to "Companies",
        "admin.requestsTab" to "Requests",
        "admin.addCompany" to "Add Company",
        "admin.editCompany" to "Edit Company",
        "admin.saveCompany" to "Save Company",
        "admin.archiveCompany" to "Archive",
        "admin.restoreCompany" to "Restore",
        "admin.archivedLabel" to "Archived",
        "admin.activeLabel" to "Active",
        "admin.payGroupsHint" to "Pay Groups (comma-separated, optional)",
        "admin.payGroupsPlaceholder" to "e.g. Worker, Operator, Staff, Officer",
        "admin.approveAndCreate" to "Approve & Create",
        "admin.declineRequest" to "Decline",
        "admin.noRequestsYet" to "No company requests yet.",
        "admin.companySavedToast" to "Company saved",
        "admin.rulesSyncedToast" to "Company payroll rules updated automatically"
    )

    private val bnStrings: Map<String, String> = mapOf(
        // Nav & Header
        "nav.overview" to "সারাংশ",
        "nav.calendar" to "ক্যালেন্ডার",
        "nav.config" to "সেটিংস",
        "nav.cloud" to "ক্লাউড",
        "nav.admin" to "অ্যাডমিন",
        "sync.synced" to "সিঙ্কড",
        "sync.syncing" to "সিঙ্ক হচ্ছে",
        "sync.queued" to "অপেক্ষমাণ",
        "sync.offline" to "অফলাইন",
        "sync.local" to "লোকাল",
        "offline.banner" to "অফলাইন মোড · পরিবর্তনগুলো ডিভাইসে সংরক্ষিত হচ্ছে এবং অনলাইনে এলে স্বয়ংক্রিয়ভাবে সিঙ্ক হবে",
        "header.hideAmounts" to "বেতনের অঙ্ক লুকান",
        "header.showAmounts" to "বেতনের অঙ্ক দেখান",
        "header.switchToDark" to "ডার্ক মোডে যান",
        "header.switchToLight" to "লাইট মোডে যান",
        "header.lockNow" to "এখনই লক করুন",

        // Auth Screen
        "auth.tagline" to "ব্যক্তিগত বেতন, ওভারটাইম ও হাজিরা ট্র্যাকার",
        "auth.description" to "প্রতিদিনের হাজিরা, ওভারটাইম, ভাতা, বোনাস ও নিট বেতন হিসাব করুন — Android ও PayTrack Web-এ রিয়েল-টাইম সিঙ্কসহ।",
        "auth.feat1" to "যেকোনো কোম্পানির জন্য কাস্টম বেতন, ওটি ও কর্তন নিয়ম",
        "auth.feat2" to "স্বয়ংক্রিয় সরকারি ছুটিসহ সীমাহীন পে-সাইকেল ক্যালেন্ডার",
        "auth.feat3" to "নিরাপদ গুগল ক্লাউড ব্যাকআপ ও রিস্টোর",
        "auth.signInGoogle" to "Google দিয়ে সাইন ইন করুন",
        "legal.privacy" to "গোপনীয়তা নীতি",
        "legal.terms" to "ব্যবহারের শর্তাবলি",

        // Overview Hero & Quick-Start & Today Quick-Log
        "overview.netPaySuffix" to "নিট বেতন",
        "overview.hintUnconfigured" to "মাসিক নিট বেতন দেখতে নিচে আপনার বেতন সেট করুন",
        "overview.hintSynced" to "সংরক্ষিত পে-স্লিপ ও ক্যালেন্ডার এন্ট্রির সাথে সিঙ্ক করা",
        "overview.hintLive" to "আপনার ক্যালেন্ডার ও বেতন সেটিংস থেকে সরাসরি হিসাব করা",
        "overview.openFullConfig" to "সম্পূর্ণ সেটিংস খুলুন",
        "overview.viewBreakdown" to "বিস্তারিত হিসাব দেখুন",
        "overview.logAttendance" to "হাজিরা লিখুন",
        "overview.trendAndPayslips" to "ট্রেন্ড ও পে-স্লিপ",
        "overview.savedPayslipSingular" to "টি সংরক্ষিত মাসিক পে-স্লিপ",
        "overview.savedPayslipPlural" to "টি সংরক্ষিত মাসিক পে-স্লিপ",

        "quickStart.title" to "দ্রুত বেতন সেটআপ",
        "quickStart.subtitle" to "কয়েক সেকেন্ডে মূল বেতন সেট করুন — ভাতা ও নিয়ম পরে সেটিংসে পরিবর্তন করা যাবে।",
        "quickStart.orPreset" to "অথবা একটি টেমপ্লেট বেছে নিন",
        "quickStart.basic" to "মূল বেতন (Basic)",
        "quickStart.houseRent" to "বাড়ি ভাড়া",
        "quickStart.medical" to "চিকিৎসা ভাতা",
        "quickStart.cycle" to "বেতন চক্র",
        "quickStart.weeklyOff" to "সাপ্তাহিক ছুটি",
        "quickStart.fixedGross" to "মোট নির্ধারিত",
        "quickStart.autoOt" to "অটো ওটি (÷104)",
        "quickStart.startTracking" to "হিসাব শুরু করুন",
        "quickStart.enterAmount" to "শুরু করতে কমপক্ষে একটি বেতনের অঙ্ক লিখুন।",

        "today.title" to "আজ",
        "today.savedLocally" to "সংরক্ষিত হয়েছে",
        "today.otLabel" to "ওভারটাইম",
        "today.clearOt" to "মুছুন",
        "today.otUnit" to "ঘণ্টা ওটি",

        // Breakdown Sheet & Printable Payslip
        "sheet.breakdown" to "বিস্তারিত",
        "sheet.netTrend" to "বেতন ট্রেন্ড",
        "sheet.payslips" to "পে-স্লিপ",
        "sheet.backToPayslips" to "পে-স্লিপ তালিকায় ফিরুন",
        "sheet.openInCalendar" to "ক্যালেন্ডারে খুলুন",
        "sheet.printPdf" to "প্রিন্ট / PDF সংরক্ষণ",
        "sheet.bonusAdvance" to "বোনাস / অগ্রিম",
        "sheet.working" to "কর্মদিবস",
        "sheet.otHours" to "ওটি ঘণ্টা",
        "sheet.weeklyOff" to "সাপ্তাহিক ছুটি",
        "sheet.absent" to "অনুপস্থিত",
        "sheet.earnings" to "আয়সমূহ",
        "sheet.basicSalary" to "মূল বেতন",
        "sheet.houseRent" to "বাড়ি ভাড়া",
        "sheet.medicalAllowance" to "চিকিৎসা ভাতা",
        "sheet.otherFixed" to "অন্যান্য স্থায়ী ভাতা",
        "sheet.attendanceBonus" to "হাজিরা বোনাস",
        "sheet.oneTimeBonus" to "এককালীন বোনাস",
        "sheet.overtime" to "ওভারটাইম",
        "sheet.transport" to "যাতায়াত ভাতা",
        "sheet.food" to "খাবার ভাতা",
        "sheet.grossEarnings" to "মোট আয়",
        "sheet.deductions" to "কর্তনসমূহ",
        "sheet.taxPf" to "কর / পিএফ",
        "sheet.fixedDeduction" to "স্থায়ী কর্তন",
        "sheet.salaryAdvance" to "অগ্রিম বেতন / ঋণ",
        "sheet.totalDeductions" to "মোট কর্তন",
        "sheet.netPayable" to "নিট প্রাপ্য বেতন",
        "sheet.avgNetPay" to "গড় নিট বেতন",
        "sheet.highestNetPay" to "সর্বোচ্চ নিট বেতন",
        "sheet.savedPayslips" to "সংরক্ষিত পে-স্লিপ",
        "sheet.tapToInspect" to "সম্পূর্ণ হিসাব দেখতে যেকোনো মাসে ট্যাপ করুন",
        "sheet.logPayslip" to "পে-স্লিপ যোগ করুন",
        "sheet.noPayslipsTitle" to "এখনো কোনো পে-স্লিপ নেই",
        "sheet.noPayslipsDesc" to "মাসিক ইতিহাস তৈরি করতে ক্যালেন্ডার থেকে মাস সংরক্ষণ করুন বা পে-স্লিপ যোগ করুন।",
        "sheet.deleteTitle" to "পে-স্লিপ মুছবেন?",
        "sheet.deleteMessage" to "এই পে-স্লিপটি ডিভাইস ও ক্লাউড সিঙ্ক থেকে মুছে ফেলতে চান?",
        "sheet.delete" to "মুছে ফেলুন",
        "sheet.cancel" to "বাতিল",
        "trend.title" to "মাসিক বেতন",
        "trend.emptyTitle" to "মাসিক বেতন ট্রেন্ড",
        "trend.emptyDesc" to "বেতনের চার্ট দেখতে একটি পে-স্লিপ যোগ করুন বা ক্যালেন্ডার থেকে মাস সংরক্ষণ করুন।",
        "trend.tapHint" to "যেকোনো পয়েন্টে ট্যাপ করুন",

        // Calendar Tab, Batch Week & Bonus/Advance
        "cal.today" to "আজ",
        "cal.todayBadge" to "আজ",
        "cal.batchWeek" to "সপ্তাহ লগ",
        "cal.bonusAdvance" to "বোনাস ও অগ্রিম",
        "cal.prevDay" to "আগের দিন",
        "cal.nextDay" to "পরের দিন",
        "cal.copyPrevOt" to "আগের দিনের ওটি",
        "cal.otHours" to "ওটি ঘণ্টা",
        "cal.note" to "নোট",
        "cal.saveDay" to "দিন সংরক্ষণ করুন",
        "cal.estimateSuffix" to "আনুমানিক বেতন",
        "cal.baseSalary" to "মূল বেতন কাঠামো",
        "cal.allowancesBonus" to "ভাতা ও হাজিরা বোনাস",
        "cal.oneTimeBonus" to "এককালীন বোনাস",
        "cal.deductions" to "কর্তন",
        "cal.advance" to "অগ্রিম বেতন",
        "cal.savedUpToDate" to "সংরক্ষিত · হালনাগাদ আছে",
        "cal.updateSaved" to "হালনাগাদ করুন",
        "cal.saveMonth" to "সংরক্ষণ করুন",
        "cal.legendWork" to "কাজ",
        "cal.legendOff" to "ছুটি",
        "cal.legendHol" to "হলিডে",
        "cal.legendAbs" to "অনু",

        "batch.title" to "সাপ্তাহিক ব্যাচ লগ",
        "batch.subtitle" to "এই সপ্তাহের একাধিক দিনে একসাথে স্ট্যাটাস বা ওভারটাইম প্রয়োগ করুন।",
        "batch.workdays" to "কর্মদিবস",
        "batch.allDays" to "সব দিন",
        "batch.clearSelection" to "কোনোটি নয়",
        "batch.statusAction" to "স্ট্যাটাস",
        "batch.keepExisting" to "আগের মতো রাখুন",
        "batch.setStatus" to "স্ট্যাটাস দিন",
        "batch.otAction" to "ওভারটাইম ঘণ্টা",
        "batch.setOt" to "ওটি দিন",
        "batch.apply" to "প্রয়োগ করুন",
        "batch.daysUnit" to "দিনে",

        "adj.title" to "মাসিক বোনাস ও অগ্রিম",
        "adj.subtitle" to "শুধুমাত্র এই মাসের জন্য এককালীন ঈদ/উৎসব বোনাস বা অগ্রিম বেতন যোগ করুন।",
        "adj.bonusAmount" to "এককালীন বোনাস",
        "adj.bonusLabel" to "বোনাসের বিবরণ (যেমন: ঈদ বোনাস)",
        "adj.advanceAmount" to "অগ্রিম বেতন / ঋণ",
        "adj.advanceLabel" to "অগ্রিমের বিবরণ (যেমন: মাসের মাঝের অগ্রিম)",
        "adj.save" to "সংরক্ষণ করুন",
        "adj.clear" to "মুছুন",

        // Config Tab
        "cfg.mySalary" to "আমার বেতন",
        "cfg.mySalaryDesc" to "বেতন পরিবর্তন করলে আগে সংরক্ষিত পে-স্লিপ কখনো পরিবর্তন হয় না।",
        "cfg.company" to "কোম্পানি",
        "cfg.yourName" to "আপনার নাম",
        "cfg.basic" to "মূল বেতন",
        "cfg.houseRent" to "বাড়ি ভাড়া",
        "cfg.medical" to "চিকিৎসা",
        "cfg.other" to "অন্যান্য",
        "cfg.monthlySalary" to "মাসিক নির্ধারিত বেতন",
        "cfg.scheduleRaise" to "বেতন বৃদ্ধি / পরিবর্তন শিডিউল করুন",
        "cfg.scheduledRaises" to "নির্ধারিত বেতন পরিবর্তন",
        "cfg.cycleAndOt" to "বেতন চক্র ও ওভারটাইম",
        "cfg.cycleAndOtDesc" to "মাসিক কাট-অফ তারিখ, সাপ্তাহিক ছুটি এবং ওটি রেট।",
        "cfg.autoOt" to "অটো ওটি",
        "cfg.customOt" to "কাস্টম ওটি রেট",
        "cfg.otDivisor" to "ওটি ভাগফল",
        "cfg.currentOtRate" to "বর্তমান ওটি রেট",
        "cfg.appLock" to "অ্যাপ লক (ফিঙ্গারপ্রিন্ট / ফেস)",
        "cfg.moreSettings" to "আরও সেটিংস",
        "cfg.moreSettingsDesc" to "টেমপ্লেট, সরকারি ছুটি ও ঐচ্ছিক কর্তন",
        "cfg.quickTemplates" to "দ্রুত টেমপ্লেট",
        "cfg.bdHolidays" to "সরকারি ছুটি (বাংলাদেশ)",
        "cfg.optionalDeductions" to "ঐচ্ছিক কর্তন",
        "cfg.clearLocal" to "লোকাল পে-স্লিপ ও ক্যালেন্ডার মুছুন",
        "cfg.saveSettings" to "সেটিংস সংরক্ষণ করুন",

        // Cloud Tab
        "cloud.savedLocally" to "ডিভাইসে সংরক্ষিত আছে",
        "cloud.savedLocallyDesc" to "আপনার পে-স্লিপ, বেতন সেটিংস ও ক্যালেন্ডার লোকালি সংরক্ষিত আছে। PayTrack Web-এর সাথে স্বয়ংক্রিয় সিঙ্কের জন্য Google দিয়ে সাইন ইন করুন।",
        "cloud.signOut" to "সাইন আউট",
        "cloud.liveSync" to "লাইভ ক্লাউড ও ওয়েব সিঙ্ক",
        "cloud.liveSyncDesc" to "একই Google অ্যাকাউন্ট দিয়ে Android ও PayTrack Web-এ সেটিংস, পে-স্লিপ, ক্যালেন্ডার ও বেতন বৃদ্ধি রিয়েল-টাইমে সিঙ্ক হয়।",
        "cloud.syncNow" to "এখনই সিঙ্ক করুন",
        "cloud.restore" to "রিস্টোর",
        "cloud.offlineStorage" to "অফলাইন ডিভাইস স্টোরেজ",
        "cloud.offlineStorageDesc" to "PayTrack Web-এর সাথে সামঞ্জস্যপূর্ণ JSON ব্যাকআপ",
        "cloud.exportJson" to "JSON এক্সপোর্ট",
        "cloud.importJson" to "JSON ইম্পোর্ট",
        "cloud.appUpdates" to "অ্যাপ আপডেট",
        "cloud.checkUpdates" to "আপডেট খুঁজুন",
        "cloud.install" to "ইনস্টল করুন",
        "cloud.webTitle" to "PayTrack Web (iOS ও ডেস্কটপ)",
        "cloud.webSubtitle" to "iPhone, iPad বা কম্পিউটার ব্রাউজার থেকে সিঙ্কড বেতন ও হাজিরা দেখুন।",
        "cloud.openWeb" to "PayTrack Web খুলুন",

        // Registration 2-Step, Company Directory & Admin
        "co.sectionLabel" to "সেকশন",
        "co.payGroupLabel" to "পে-গ্রুপ",
        "co.fullNameLabel" to "পূর্ণ নাম",
        "co.employeeIdLabel" to "কর্মী আইডি নম্বর",
        "co.designationLabel" to "পদবি",
        "co.selectCompany" to "আপনার প্রতিষ্ঠান নির্বাচন করুন",
        "co.changeCompany" to "প্রতিষ্ঠান বদলান",
        "co.searchPlaceholder" to "প্রতিষ্ঠান খুঁজুন...",
        "co.noCompaniesMatch" to "আপনার খোঁজা নামে কোনো প্রতিষ্ঠান পাওয়া যায়নি।",
        "co.noCompaniesYet" to "এখনো কোনো প্রতিষ্ঠান যুক্ত হয়নি।",
        "co.notListed" to "আমার প্রতিষ্ঠান তালিকায় নেই",
        "co.useCustomSetup" to "কাস্টম সেটআপ ব্যবহার করুন",
        "co.requestMyCompany" to "প্রতিষ্ঠান যুক্ত করার অনুরোধ",
        "co.requestSubtitle" to "আপনার প্রতিষ্ঠানের নাম পাঠান যাতে অ্যাডমিন এর বেতন নিয়ম যুক্ত করতে পারেন।",
        "co.submitRequest" to "অনুরোধ পাঠান",
        "co.requestSubmitted" to "প্রতিষ্ঠান যুক্ত করার অনুরোধ পাঠানো হয়েছে",
        "co.yourRequests" to "আপনার অনুরোধসমূহ",
        "co.statusPending" to "অপেক্ষমাণ",
        "co.statusApproved" to "অনুমোদিত",
        "co.statusRejected" to "বাতিল",
        "co.useApprovedCompany" to "নির্বাচন করুন",
        "co.onboardingStep1" to "ধাপ ১/২ · প্রতিষ্ঠান নির্বাচন",
        "co.onboardingStep2" to "ধাপ ২/২ · কর্মীর তথ্য",
        "co.completeRegTitle" to "আপনার প্রোফাইল সম্পূর্ণ করুন",
        "co.completeRegDesc" to "বেতন হিসাব শুরু করতে আপনার প্রতিষ্ঠান বেছে নিন এবং কর্মীর তথ্য দিন।",
        "co.nextEmployeeDetails" to "পরবর্তী: কর্মীর তথ্য",
        "co.completeRegistration" to "নিবন্ধন সম্পন্ন করুন",
        "co.backStep" to "পেছনে",
        "co.customPayGroupOther" to "অন্যান্য",
        "co.enterCustomPayGroup" to "আপনার পে-গ্রুপ লিখুন",
        "co.rulesLockedTitle" to "প্রতিষ্ঠানের বেতন নিয়মাবলী",
        "co.rulesLockedNote" to "অ্যাডমিন দ্বারা পরিচালিত · চলতি চক্রে স্বয়ংক্রিয়ভাবে আপডেট হয়, পুরোনো পে-স্লিপ নিরাপদ থাকে।",
        "co.customModeTitle" to "কাস্টম মোড চালু আছে",
        "co.customModeNote" to "বেতনের নিয়ম আপনি নিজে সম্পাদনা করতে পারবেন। চাইলে তালিকাভুক্ত প্রতিষ্ঠান বেছে নিন।",
        "co.employeeProfile" to "কর্মীর প্রোফাইল",
        "co.employeeProfileDesc" to "আপনার চাকরির তথ্য যা পে-স্লিপ রসিদে প্রদর্শিত হয়।",
        "co.personalDeductionsDesc" to "ব্যক্তিগত কর/পিএফ এবং নির্ধারিত কর্তন সবসময় আপনি নিজে পরিবর্তন করতে পারবেন।",
        "co.absentRuleLabel" to "অনুপস্থিতি কর্তনের নিয়ম",
        "co.bdHolidaysEnabled" to "স্বয়ংক্রিয়ভাবে যুক্ত",
        "co.bdHolidaysDisabled" to "শুধু ম্যানুয়াল",
        "co.requestAlsoSubmit" to "প্রতিষ্ঠানটি তালিকায় যুক্ত করতে অ্যাডমিনকে অনুরোধ পাঠান",
        "co.customModeLabel" to "কাস্টম মোড",
        "co.companyPayrollRules" to "প্রতিষ্ঠানের বেতন নিয়মাবলী",

        // Admin Tab
        "admin.title" to "প্রতিষ্ঠান ডিরেক্টরি",
        "admin.subtitle" to "প্রতিটি প্রতিষ্ঠানের বেতন নিয়ম একবার নির্ধারণ করুন। কর্মীরা প্রতিষ্ঠান বেছে নিলেই নিয়ম স্বয়ংক্রিয়ভাবে প্রযোজ্য হবে।",
        "admin.companiesTab" to "প্রতিষ্ঠানসমূহ",
        "admin.requestsTab" to "অনুরোধসমূহ",
        "admin.addCompany" to "প্রতিষ্ঠান যোগ করুন",
        "admin.editCompany" to "প্রতিষ্ঠান সম্পাদনা",
        "admin.saveCompany" to "প্রতিষ্ঠান সেভ করুন",
        "admin.archiveCompany" to "আর্কাইভ",
        "admin.restoreCompany" to "পুনরুদ্ধার",
        "admin.archivedLabel" to "আর্কাইভড",
        "admin.activeLabel" to "সক্রিয়",
        "admin.payGroupsHint" to "পে-গ্রুপসমূহ (কমা দিয়ে আলাদা, ঐচ্ছিক)",
        "admin.payGroupsPlaceholder" to "যেমন: Worker, Operator, Staff, Officer",
        "admin.approveAndCreate" to "অনুমোদন ও তৈরি",
        "admin.declineRequest" to "প্রত্যাখ্যান",
        "admin.noRequestsYet" to "এখনো কোনো অনুরোধ আসেনি।",
        "admin.companySavedToast" to "প্রতিষ্ঠান সেভ হয়েছে",
        "admin.rulesSyncedToast" to "প্রতিষ্ঠানের বেতন নিয়ম স্বয়ংক্রিয়ভাবে আপডেট হয়েছে"
    )
}
