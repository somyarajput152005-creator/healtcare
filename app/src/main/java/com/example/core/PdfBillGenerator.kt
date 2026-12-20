package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.config.BrandConfig
import com.example.data.model.MedicalBill
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfBillGenerator {
    private val inrFormat: NumberFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 0
    }

    fun generateAndShareBill(context: Context, bill: MedicalBill): Result<File> {
        return try {
            val dir = File(context.cacheDir, "bills").apply { mkdirs() }
            val safeName = bill.treatmentName.replace(Regex("[^a-zA-Z0-9]+"), "_").take(24)
            val file = File(dir, "CareNav_Bill_${safeName}_${System.currentTimeMillis()}.pdf")

            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas = page.canvas

            val navyPaint = Paint().apply {
                color = Color.parseColor("#0B1F33")
                textSize = 20f
                isFakeBoldText = true
            }
            val tealPaint = Paint().apply {
                color = Color.parseColor("#007A78")
                textSize = 12f
                isFakeBoldText = true
            }
            val bodyPaint = Paint().apply {
                color = Color.parseColor("#1E293B")
                textSize = 11f
            }
            val mutedPaint = Paint().apply {
                color = Color.parseColor("#64748B")
                textSize = 9.5f
            }
            val linePaint = Paint().apply {
                color = Color.parseColor("#CBD5E1")
                strokeWidth = 1f
            }
            val headerBg = Paint().apply {
                color = Color.parseColor("#E6F4F4")
            }

            var y = 48f
            canvas.drawText(BrandConfig.APP_NAME, 40f, y, navyPaint)
            canvas.drawText("Transparent Itemized Medical Estimate / Bill", 40f, y + 18f, tealPaint)
            val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date())
            canvas.drawText("Generated: $dateStr", 380f, y, mutedPaint)
            y += 38f
            canvas.drawLine(40f, y, 555f, y, linePaint)
            y += 24f

            canvas.drawText("Hospital: ${bill.hospitalName}", 40f, y, bodyPaint.apply { isFakeBoldText = true })
            y += 18f
            bodyPaint.isFakeBoldText = false
            canvas.drawText("Treatment / Procedure: ${bill.treatmentName}", 40f, y, bodyPaint)
            y += 16f
            canvas.drawText("Room Category: ${bill.roomCategory}   |   Duration: ${bill.stayDays} day(s)", 40f, y, bodyPaint)
            y += 16f
            canvas.drawText("Price Source: ${bill.priceSource.ifBlank { "Hospital-Published Pricing" }}", 40f, y, mutedPaint)
            y += 14f
            canvas.drawText("Verification Status: ${bill.verificationStatus.uppercase()}   |   Payment: ${bill.paymentStatus.uppercase()}", 40f, y, mutedPaint)
            y += 22f

            canvas.drawRect(40f, y, 555f, y + 26f, headerBg)
            canvas.drawText("Line Item", 48f, y + 17f, tealPaint)
            canvas.drawText("Category", 280f, y + 17f, tealPaint)
            canvas.drawText("Amount (INR)", 455f, y + 17f, tealPaint)
            y += 38f

            bill.lineItems.forEach { item ->
                if (y < 700f) {
                    canvas.drawText(item.label.take(36), 48f, y, bodyPaint)
                    canvas.drawText(item.category.take(22), 280f, y, mutedPaint)
                    canvas.drawText(inrFormat.format(item.amount), 455f, y, bodyPaint)
                    y += 18f
                    canvas.drawLine(40f, y - 6f, 555f, y - 6f, Paint().apply { color = Color.parseColor("#E2E8F0"); strokeWidth = 0.7f })
                }
            }

            y += 14f
            canvas.drawLine(40f, y, 555f, y, linePaint)
            y += 22f
            navyPaint.textSize = 14f
            canvas.drawText("Estimated Total: ${inrFormat.format(bill.estimatedTotal)}", 40f, y, navyPaint)
            if (bill.actualTotal > 0L) {
                y += 20f
                canvas.drawText("Actual Billed Total: ${inrFormat.format(bill.actualTotal)}", 40f, y, tealPaint.apply { textSize = 13f })
                val diff = bill.actualTotal - bill.estimatedTotal
                y += 18f
                canvas.drawText("Variance: ${if (diff >= 0) "+" else ""}${inrFormat.format(diff)}", 40f, y, bodyPaint)
            }
            if (bill.varianceReason.isNotBlank()) {
                y += 18f
                canvas.drawText("Variance Reason: ${bill.varianceReason.take(78)}", 40f, y, mutedPaint)
            }
            if (bill.insuranceName.isNotBlank() || bill.schemeName.isNotBlank()) {
                y += 24f
                canvas.drawText(
                    "Insurance / Scheme Considered: ${listOf(bill.insuranceName, bill.schemeName).filter { it.isNotBlank() }.joinToString(" • ")}",
                    40f, y, bodyPaint
                )
            }
            y += 24f
            canvas.drawText("Exclusions & Disclosures:", 40f, y, tealPaint.apply { textSize = 10.5f })
            y += 15f
            val exclusions = bill.exclusionsNote.ifBlank {
                "Implants, high-end consumables, emergency ICU upgrades, and unforeseen complications may be billed separately."
            }
            exclusions.chunked(86).take(4).forEach { chunk ->
                canvas.drawText(chunk, 40f, y, mutedPaint)
                y += 13f
            }
            y += 10f
            BrandConfig.INSURANCE_DISCLAIMER.chunked(86).forEach { chunk ->
                canvas.drawText(chunk, 40f, y, mutedPaint)
                y += 13f
            }

            doc.finishPage(page)
            FileOutputStream(file).use { out -> doc.writeTo(out) }
            doc.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share PDF Bill"))
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
