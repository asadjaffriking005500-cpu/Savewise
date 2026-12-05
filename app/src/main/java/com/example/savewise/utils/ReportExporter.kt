package com.example.savewise.utils

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.savewise.domain.model.FinanceTransaction
import com.example.savewise.domain.model.MonthlySummary
import java.io.File
import java.io.FileOutputStream

object ReportExporter {

    fun exportCsvAndShare(
        context: Context,
        monthKey: String,
        transactions: List<FinanceTransaction>
    ): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "SaveWise_Report_${monthKey}.csv")
        val sb = StringBuilder()
        sb.appendLine("Date,Time,Type,Category,Description,Payment Method,Amount (PKR),Notes")
        for (tx in transactions.sortedByDescending { it.occurredAtMillis }) {
            val date = DateUtils.formatDate(tx.occurredAtMillis)
            val time = DateUtils.formatTime(tx.occurredAtMillis)
            val desc = csvEscape(tx.description)
            val notes = csvEscape(tx.notes.orEmpty())
            val amount = MoneyFormatter.paisaToInputString(tx.amountPaisa).ifEmpty { "0" }
            sb.appendLine("$date,$time,${tx.type.name},${csvEscape(tx.category)},$desc,${csvEscape(tx.paymentMethod)},$amount,$notes")
        }
        file.writeText(sb.toString(), Charsets.UTF_8)
        shareFile(context, file, "text/csv", "SaveWise CSV Report ($monthKey)")
    }

    fun exportPdfAndShare(
        context: Context,
        monthKey: String,
        summary: MonthlySummary,
        transactions: List<FinanceTransaction>
    ): Result<Unit> = runCatching {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "SaveWise_Monthly_Report_${monthKey}.pdf")

        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.rgb(4, 120, 87)
            textSize = 22f
            isFakeBoldText = true
        }
        val headerPaint = Paint().apply {
            color = Color.rgb(17, 24, 39)
            textSize = 14f
            isFakeBoldText = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(55, 65, 81)
            textSize = 11.5f
        }
        val mutedPaint = Paint().apply {
            color = Color.rgb(107, 114, 128)
            textSize = 10f
        }

        var y = 52f
        canvas.drawText("SaveWise Monthly Financial Report", 40f, y, titlePaint)
        y += 22f
        canvas.drawText("Period: ${DateUtils.monthDisplayName(monthKey)}   |   Currency: PKR", 40f, y, mutedPaint)
        y += 28f

        canvas.drawText("Financial Overview", 40f, y, headerPaint)
        y += 20f
        val lines = listOf(
            "Opening Balance: ${MoneyFormatter.formatPkr(summary.openingBalancePaisa)}",
            "Monthly Income: ${MoneyFormatter.formatPkr(summary.monthlyIncomePaisa)}",
            "Net Monthly Expenses: ${MoneyFormatter.formatPkr(summary.monthlyExpensesPaisa)}",
            "Actual Savings Allocated: ${MoneyFormatter.formatPkr(summary.monthlySavingsAllocatedPaisa)} (${summary.savingsRatePercent}%)",
            "Available Cash Balance: ${MoneyFormatter.formatPkr(summary.availableBalancePaisa)}",
            "Total Allocated Savings: ${MoneyFormatter.formatPkr(summary.totalAllocatedSavingsPaisa)}",
            "Outstanding Borrowed Debt: ${MoneyFormatter.formatPkr(summary.outstandingBorrowedDebtPaisa)}",
            "Daily Spending Average: ${MoneyFormatter.formatPkr(summary.dailySpendingAveragePaisa)}"
        )
        for (line in lines) {
            canvas.drawText(line, 44f, y, bodyPaint)
            y += 17f
        }

        y += 16f
        canvas.drawText("Top Spending Categories", 40f, y, headerPaint)
        y += 20f
        if (summary.categoryBreakdown.isEmpty()) {
            canvas.drawText("No expenses recorded in this month.", 44f, y, bodyPaint)
            y += 18f
        } else {
            summary.categoryBreakdown.take(8).forEach { item ->
                val pct = (item.percentage * 100).toInt()
                canvas.drawText(
                    "• ${item.category}: ${MoneyFormatter.formatPkr(item.amountPaisa)} ($pct%)",
                    44f,
                    y,
                    bodyPaint
                )
                y += 17f
            }
        }

        y += 16f
        canvas.drawText("Recent Month Transactions (${transactions.size} total)", 40f, y, headerPaint)
        y += 20f
        transactions.sortedByDescending { it.occurredAtMillis }.take(15).forEach { tx ->
            if (y < 790f) {
                val row = "${DateUtils.formatDate(tx.occurredAtMillis)}  |  ${tx.category}  |  ${MoneyFormatter.formatPkr(tx.amountPaisa)}  |  ${tx.description.take(28)}"
                canvas.drawText(row, 44f, y, bodyPaint)
                y += 15f
            }
        }

        canvas.drawText("Generated by SaveWise — Track Your Money. Build Your Future.", 40f, 818f, mutedPaint)
        pdf.finishPage(page)

        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()

        shareFile(context, file, "application/pdf", "SaveWise PDF Report ($monthKey)")
    }

    private fun shareFile(context: Context, file: File, mimeType: String, subject: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, subject).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun csvEscape(raw: String): String {
        val escaped = raw.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
