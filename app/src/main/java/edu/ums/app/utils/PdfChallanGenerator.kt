package edu.ums.app.utils

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import edu.ums.app.models.FeeRecord
import java.io.File
import java.io.FileOutputStream

object PdfChallanGenerator {

    fun generateChallanPdf(context: Context, fee: FeeRecord): File {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 points
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.parseColor("#1B365D")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 11f
        }
        val headerPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelPaint = Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 11f
        }
        val valuePaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }
        val accentBoxPaint = Paint().apply {
            color = Color.parseColor("#F1F5F9")
        }

        var y = 52f
        canvas.drawText(Constants.UNIVERSITY_NAME, 40f, y, titlePaint)
        y += 18f
        canvas.drawText("Official Semester Fee Challan — Student Copy", 40f, y, subtitlePaint)
        y += 18f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 28f

        canvas.drawRect(40f, y - 16f, 555f, y + 32f, accentBoxPaint)
        canvas.drawText("Challan No: ${fee.challanNumber}", 52f, y, valuePaint)
        canvas.drawText("Status: ${fee.status}", 400f, y, valuePaint)
        canvas.drawText("Issue Date: ${DateTimeUtils.formatIsoToDisplay(fee.issueDate)}", 52f, y + 18f, labelPaint)
        canvas.drawText("Due Date: ${DateTimeUtils.formatIsoToDisplay(fee.dueDate)}", 400f, y + 18f, labelPaint)
        y += 58f

        canvas.drawText("Student Details", 40f, y, headerPaint)
        y += 20f
        fun drawPair(label: String, value: String) {
            canvas.drawText(label, 48f, y, labelPaint)
            canvas.drawText(value.ifBlank { "—" }, 210f, y, valuePaint)
            y += 18f
        }
        drawPair("Student Name", fee.studentName)
        drawPair("Registration Number", fee.registrationNumber)
        drawPair("Department", fee.departmentName)
        drawPair("Semester", fee.semesterName)
        drawPair("Bank / Branch", "${Constants.BANK_NAME} (${Constants.BANK_ACCOUNT})")

        y += 12f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 26f
        canvas.drawText("Fee Breakdown", 40f, y, headerPaint)
        y += 22f

        fun drawFeeRow(label: String, amount: Double, bold: Boolean = false) {
            val paint = if (bold) valuePaint else labelPaint
            canvas.drawText(label, 48f, y, paint)
            canvas.drawText(CurrencyUtils.formatPkr(amount), 430f, y, if (bold) valuePaint else labelPaint)
            y += 20f
        }
        drawFeeRow("Tuition Fee", fee.tuitionFee)
        drawFeeRow("Library Fee", fee.libraryFee)
        drawFeeRow("Laboratory Fee", fee.labFee)
        drawFeeRow("Examination Fee", fee.examinationFee)
        drawFeeRow("Other Charges", fee.otherFee)
        canvas.drawLine(40f, y - 6f, 555f, y - 6f, linePaint)
        y += 10f
        drawFeeRow("Total Amount", fee.totalAmount, bold = true)
        drawFeeRow("Paid Amount", fee.paidAmount, bold = true)
        drawFeeRow("Remaining Due", fee.dueAmount, bold = true)

        if (fee.paidDate.isNotBlank()) {
            y += 12f
            drawPair("Paid Date", DateTimeUtils.formatIsoToDisplay(fee.paidDate))
            drawPair("Payment Method", fee.paymentMethod)
        }
        if (fee.remarks.isNotBlank()) {
            drawPair("Remarks", fee.remarks)
        }

        y += 40f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 18f
        canvas.drawText(
            "This is a system-generated digital challan from the University Management System.",
            40f,
            y,
            subtitlePaint
        )

        pdfDocument.finishPage(page)

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "challan_${fee.challanNumber}.pdf")
        FileOutputStream(file).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()
        return file
    }

    fun sharePdf(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Fee Challan PDF"))
    }
}
