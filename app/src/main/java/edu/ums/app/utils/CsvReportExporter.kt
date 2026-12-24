package edu.ums.app.utils

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import edu.ums.app.models.FeeRecord
import edu.ums.app.models.Transaction
import java.io.File

object CsvReportExporter {

    private fun escapeCsv(value: String): String {
        val sanitized = value.replace("\"", "\"\"")
        return "\"$sanitized\""
    }

    fun exportFeeReport(context: Context, fees: List<FeeRecord>): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "ums_financial_report_${System.currentTimeMillis()}.csv")
        val sb = StringBuilder()
        sb.appendLine("ChallanNo,StudentName,RegNumber,Department,Semester,Total,Paid,Due,Status,DueDate,PaidDate")
        fees.forEach { f ->
            sb.appendLine(
                listOf(
                    escapeCsv(f.challanNumber),
                    escapeCsv(f.studentName),
                    escapeCsv(f.registrationNumber),
                    escapeCsv(f.departmentName),
                    escapeCsv(f.semesterName),
                    f.totalAmount.toString(),
                    f.paidAmount.toString(),
                    f.dueAmount.toString(),
                    escapeCsv(f.status),
                    escapeCsv(f.dueDate),
                    escapeCsv(f.paidDate)
                ).joinToString(",")
            )
        }
        file.writeText(sb.toString())
        return file
    }

    fun exportTransactionsReport(context: Context, transactions: List<Transaction>): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "ums_transactions_${System.currentTimeMillis()}.csv")
        val sb = StringBuilder()
        sb.appendLine("ReceiptNo,ChallanNo,StudentName,RegNumber,Department,Amount,Method,Type,RecordedBy,Date")
        transactions.forEach { t ->
            sb.appendLine(
                listOf(
                    escapeCsv(t.receiptNumber),
                    escapeCsv(t.challanNumber),
                    escapeCsv(t.studentName),
                    escapeCsv(t.registrationNumber),
                    escapeCsv(t.departmentName),
                    t.amount.toString(),
                    escapeCsv(t.paymentMethod),
                    escapeCsv(t.type),
                    escapeCsv(t.recordedByName),
                    escapeCsv(DateTimeUtils.formatDateTime(t.timestamp))
                ).joinToString(",")
            )
        }
        file.writeText(sb.toString())
        return file
    }

    fun shareCsv(context: Context, file: File, chooserTitle: String = "Share Report CSV") {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}
