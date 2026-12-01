package com.example.paytrack.ui

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.paytrack.data.AppLanguage
import com.example.paytrack.data.PayTrackI18n
import com.example.paytrack.data.PayrollCalculator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PrintablePayslipData(
    val title: String,
    val periodLabel: String,
    val slipNumber: String,
    val companyName: String,
    val employeeName: String,
    val employeeId: String,
    val section: String = "",
    val designation: String,
    val payGroup: String = "",
    val currencySymbol: String,
    val workingDays: Double,
    val otHours: Double,
    val weeklyOffDays: Double,
    val holidayDays: Double,
    val absentDays: Double,
    val basicSalary: Double,
    val houseRent: Double,
    val medicalAllowance: Double,
    val otherFixedAllowance: Double,
    val attendanceBonus: Double,
    val oneTimeBonus: Double,
    val oneTimeBonusLabel: String,
    val otRate: Double,
    val otAmount: Double,
    val transportAmount: Double,
    val foodAmount: Double,
    val grossEarnings: Double,
    val absentDeduction: Double,
    val taxDeduction: Double,
    val fixedDeduction: Double,
    val advanceDeduction: Double,
    val advanceLabel: String,
    val totalDeductions: Double,
    val netPayable: Double
)

/**
 * Generates a clean Emerald-accented HTML payslip (matching PayTrack-Web's PrintablePayslip.tsx)
 * and launches Android's native Print / Save as PDF dialog via PrintManager.
 */
object PayslipPrinter {
    // Keep a strong reference until onPageFinished hands the adapter to PrintManager
    private var activeWebView: WebView? = null

    fun printPayslip(
        context: Context,
        data: PrintablePayslipData,
        lang: AppLanguage
    ) {
        val webView = WebView(context)
        activeWebView = webView

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false

            override fun onPageFinished(view: WebView, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                if (printManager != null) {
                    val safeTitle = data.title.replace(Regex("[^A-Za-z0-9 _-]"), "").trim().ifEmpty { "Payslip" }
                    val jobName = "PayTrack_$safeTitle"
                    val adapter = view.createPrintDocumentAdapter(jobName)
                    val attributes = PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                        .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                        .build()
                    printManager.print(jobName, adapter, attributes)
                }
                activeWebView = null
            }
        }

        val html = buildPayslipHtml(data, lang)
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    private fun escapeHtml(raw: String): String = raw
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")

    private fun buildPayslipHtml(data: PrintablePayslipData, lang: AppLanguage): String {
        val sym = data.currencySymbol
        fun fmt(v: Double): String = escapeHtml(PayrollCalculator.formatCurrency(v, sym))
        fun t(k: String): String = escapeHtml(PayTrackI18n.tr(lang, k))

        val generatedDate = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())
        val companyHeading = escapeHtml(data.companyName.ifBlank { "PayTrack" })
        val empName = escapeHtml(data.employeeName.ifBlank { "—" })
        val empId = escapeHtml(data.employeeId.ifBlank { "—" })
        val empSection = escapeHtml(data.section.ifBlank { "—" })
        val empRole = escapeHtml(data.designation.ifBlank { "—" })
        val empPayGroup = escapeHtml(data.payGroup.ifBlank { "—" })

        val earningsRows = buildString {
            append(row(t("sheet.basicSalary"), fmt(data.basicSalary)))
            append(row(t("sheet.houseRent"), fmt(data.houseRent)))
            append(row(t("sheet.medicalAllowance"), fmt(data.medicalAllowance)))
            if (data.otherFixedAllowance > 0.0) {
                append(row(t("sheet.otherFixed"), fmt(data.otherFixedAllowance)))
            }
            if (data.attendanceBonus > 0.0) {
                append(row(t("sheet.attendanceBonus"), fmt(data.attendanceBonus)))
            }
            if (data.oneTimeBonus > 0.0) {
                val bonusTitle = if (data.oneTimeBonusLabel.isNotBlank()) {
                    "${t("sheet.oneTimeBonus")} (${escapeHtml(data.oneTimeBonusLabel)})"
                } else {
                    t("sheet.oneTimeBonus")
                }
                append(row(bonusTitle, fmt(data.oneTimeBonus)))
            }
            val otTitle = if (data.otRate > 0.0) {
                "${t("sheet.overtime")} (${PayTrackI18n.trimZero(data.otHours)}h × ${fmt(data.otRate)})"
            } else {
                "${t("sheet.overtime")} (${PayTrackI18n.trimZero(data.otHours)}h)"
            }
            append(row(otTitle, fmt(data.otAmount)))
            append(row(t("sheet.transport"), fmt(data.transportAmount)))
            append(row(t("sheet.food"), fmt(data.foodAmount)))
        }

        val deductionsSection = if (data.totalDeductions > 0.0) {
            val rows = buildString {
                if (data.absentDeduction > 0.0) {
                    append(row(t("sheet.absent"), "-${fmt(data.absentDeduction)}", isMuted = true))
                }
                if (data.taxDeduction > 0.0) {
                    append(row(t("sheet.taxPf"), "-${fmt(data.taxDeduction)}", isMuted = true))
                }
                if (data.fixedDeduction > 0.0) {
                    append(row(t("sheet.fixedDeduction"), "-${fmt(data.fixedDeduction)}", isMuted = true))
                }
                if (data.advanceDeduction > 0.0) {
                    val advTitle = if (data.advanceLabel.isNotBlank()) {
                        "${t("sheet.salaryAdvance")} (${escapeHtml(data.advanceLabel)})"
                    } else {
                        t("sheet.salaryAdvance")
                    }
                    append(row(advTitle, "-${fmt(data.advanceDeduction)}", isMuted = true))
                }
            }
            """
            <div class="section">
              <div class="section-title danger">${t("sheet.deductions")}</div>
              <table>
                $rows
                <tr class="total-row">
                  <td>${t("sheet.totalDeductions")}</td>
                  <td class="num danger">-${fmt(data.totalDeductions)}</td>
                </tr>
              </table>
            </div>
            """.trimIndent()
        } else {
            ""
        }

        return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset="utf-8" />
          <style>
            * { box-sizing: border-box; margin: 0; padding: 0; }
            body {
              font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
              color: #0F172A;
              background: #FFFFFF;
              padding: 28px;
              font-size: 13px;
              line-height: 1.45;
            }
            .header {
              display: flex;
              justify-content: space-between;
              align-items: flex-start;
              border-bottom: 2px solid #059669;
              padding-bottom: 14px;
              margin-bottom: 18px;
            }
            .brand { font-size: 20px; font-weight: 800; color: #059669; }
            .sub { font-size: 12px; color: #475569; margin-top: 2px; }
            .slip-meta { text-align: right; }
            .slip-title { font-size: 16px; font-weight: 700; color: #0F172A; }
            .mono { font-family: ui-monospace, SFMono-Regular, Menlo, monospace; }
            .info-grid {
              display: grid;
              grid-template-columns: repeat(3, 1fr);
              gap: 10px;
              background: #F8FAFC;
              border: 1px solid #E2E8F0;
              border-radius: 10px;
              padding: 12px;
              margin-bottom: 16px;
            }
            .info-label { font-size: 10px; text-transform: uppercase; letter-spacing: 0.05em; color: #64748B; }
            .info-val { font-size: 13px; font-weight: 600; color: #0F172A; margin-top: 2px; }
            .stats-grid {
              display: grid;
              grid-template-columns: repeat(4, 1fr);
              gap: 8px;
              margin-bottom: 18px;
            }
            .stat-box {
              border: 1px solid #E2E8F0;
              border-radius: 8px;
              padding: 8px;
              text-align: center;
            }
            .stat-val { font-size: 14px; font-weight: 700; color: #0F172A; }
            .stat-lbl { font-size: 11px; color: #64748B; }
            .section {
              border: 1px solid #E2E8F0;
              border-radius: 10px;
              padding: 12px 14px;
              margin-bottom: 14px;
            }
            .section-title {
              font-size: 11px;
              font-weight: 700;
              letter-spacing: 0.06em;
              color: #059669;
              margin-bottom: 8px;
            }
            .section-title.danger, .danger { color: #B91C1C; }
            table { width: 100%; border-collapse: collapse; }
            td { padding: 5px 0; border-bottom: 1px solid #F1F5F9; }
            tr:last-child td { border-bottom: none; }
            td.num { text-align: right; font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-weight: 500; }
            tr.total-row td { padding-top: 8px; border-top: 1px solid #CBD5E1; font-weight: 700; }
            .muted { color: #475569; }
            .net-box {
              background: #ECFDF5;
              border: 1.5px solid #059669;
              border-radius: 12px;
              padding: 14px 16px;
              display: flex;
              justify-content: space-between;
              align-items: center;
              margin-top: 6px;
            }
            .net-label { font-size: 15px; font-weight: 700; color: #064E3B; }
            .net-amount { font-size: 20px; font-weight: 800; color: #059669; }
            .footer {
              margin-top: 22px;
              font-size: 11px;
              color: #94A3B8;
              display: flex;
              justify-content: space-between;
            }
          </style>
        </head>
        <body>
          <div class="header">
            <div>
              <div class="brand">$companyHeading</div>
              <div class="sub">PayTrack Salary Statement</div>
            </div>
            <div class="slip-meta">
              <div class="slip-title">${escapeHtml(data.title)}</div>
              <div class="sub mono">${escapeHtml(data.periodLabel)}</div>
              <div class="sub mono">${escapeHtml(data.slipNumber)}</div>
            </div>
          </div>

          <div class="info-grid">
            <div>
              <div class="info-label">${t("co.fullNameLabel")}</div>
              <div class="info-val">$empName</div>
            </div>
            <div>
              <div class="info-label">${t("co.employeeIdLabel")}</div>
              <div class="info-val mono">$empId</div>
            </div>
            <div>
              <div class="info-label">${t("co.sectionLabel")}</div>
              <div class="info-val">$empSection</div>
            </div>
            <div>
              <div class="info-label">${t("co.designationLabel")}</div>
              <div class="info-val">$empRole</div>
            </div>
            <div>
              <div class="info-label">${t("co.payGroupLabel")}</div>
              <div class="info-val">$empPayGroup</div>
            </div>
            <div>
              <div class="info-label">${t("sheet.working")}</div>
              <div class="info-val mono">${PayTrackI18n.trimZero(data.workingDays)}d</div>
            </div>
          </div>

          <div class="stats-grid">
            <div class="stat-box">
              <div class="stat-val mono">${PayTrackI18n.trimZero(data.workingDays)}d</div>
              <div class="stat-lbl">${t("sheet.working")}</div>
            </div>
            <div class="stat-box">
              <div class="stat-val mono">${PayTrackI18n.trimZero(data.otHours)}h</div>
              <div class="stat-lbl">${t("sheet.otHours")}</div>
            </div>
            <div class="stat-box">
              <div class="stat-val mono">${PayTrackI18n.trimZero(data.weeklyOffDays)}d</div>
              <div class="stat-lbl">${t("sheet.weeklyOff")}</div>
            </div>
            <div class="stat-box">
              <div class="stat-val mono">${PayTrackI18n.trimZero(data.absentDays)}d</div>
              <div class="stat-lbl">${t("sheet.absent")}</div>
            </div>
          </div>

          <div class="section">
            <div class="section-title">${t("sheet.earnings")}</div>
            <table>
              $earningsRows
              <tr class="total-row">
                <td>${t("sheet.grossEarnings")}</td>
                <td class="num">${fmt(data.grossEarnings)}</td>
              </tr>
            </table>
          </div>

          $deductionsSection

          <div class="net-box">
            <div class="net-label">${t("sheet.netPayable")}</div>
            <div class="net-amount mono">${fmt(data.netPayable)}</div>
          </div>

          <div class="footer">
            <span>Generated by PayTrack</span>
            <span>$generatedDate</span>
          </div>
        </body>
        </html>
        """.trimIndent()
    }

    private fun row(label: String, value: String, isMuted: Boolean = false): String {
        val cls = if (isMuted) " class=\"muted\"" else ""
        return "<tr$cls><td>$label</td><td class=\"num\">$value</td></tr>"
    }
}
