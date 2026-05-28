package com.example.otpverification

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.otpverification.data.MedicineEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MedicinePdfExporter {

    private const val pageWidth = 595
    private const val pageHeight = 842
    private const val margin = 40f
    private const val rowSpacing = 6f

    fun export(
        context: Context,
        title: String,
        pharmacyName: String,
        currency: String,
        medicines: List<MedicineEntity>
    ): File {
        val exportDirectory = File(context.cacheDir, "exports").apply {
            if (!exists()) {
                mkdirs()
            }
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "${sanitizeFileName(title)}_$timestamp.pdf"
        val outputFile = File(exportDirectory, fileName)

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1F2937.toInt()
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subheadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF4B5563.toInt()
            textSize = 11f
        }
        val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF111827.toInt()
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1F2937.toInt()
            textSize = 10f
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF6B7280.toInt()
            textSize = 10f
        }
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE5E7EB.toInt()
            strokeWidth = 1f
        }

        val exportedAt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date())
        val medicineColumnWidth = 165f
        val categoryColumnWidth = 105f
        val dosageColumnWidth = 105f
        val priceColumnWidth = 80f
        val prescriptionColumnWidth = 60f

        val document = PdfDocument()

        try {
            var pageNumber = 1
            var page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
            var canvas = page.canvas
            var cursorY = drawPageHeader(
                canvas = canvas,
                title = title,
                pharmacyName = pharmacyName,
                exportedAt = exportedAt,
                itemCount = medicines.size,
                headerPaint = headerPaint,
                subheadPaint = subheadPaint,
                dividerPaint = dividerPaint
            )
            cursorY = drawTableHeader(
                context = context,
                canvas = canvas,
                startY = cursorY,
                medicineColumnWidth = medicineColumnWidth,
                categoryColumnWidth = categoryColumnWidth,
                dosageColumnWidth = dosageColumnWidth,
                priceColumnWidth = priceColumnWidth,
                prescriptionColumnWidth = prescriptionColumnWidth,
                tableHeaderPaint = tableHeaderPaint,
                dividerPaint = dividerPaint
            )

            medicines.forEach { medicine ->
                val medicineLines = wrapText(medicine.name, bodyPaint, medicineColumnWidth)
                val categoryLines = wrapText(medicine.category, bodyPaint, categoryColumnWidth)
                val dosageLines = wrapText(medicine.dosage, bodyPaint, dosageColumnWidth)
                val priceLines = wrapText(formatMoney(currency, medicine.price), bodyPaint, priceColumnWidth)
                val prescriptionLines = wrapText(
                    if (medicine.requiresPrescription) context.getString(R.string.required_label)
                    else context.getString(R.string.not_required_label),
                    bodyPaint,
                    prescriptionColumnWidth
                )

                val lineCount = maxOf(
                    medicineLines.size,
                    categoryLines.size,
                    dosageLines.size,
                    priceLines.size,
                    prescriptionLines.size
                )
                val rowHeight = (lineCount * (bodyPaint.textSize + 4f)) + rowSpacing + 10f

                if (cursorY + rowHeight > pageHeight - margin - 24f) {
                    drawPageFooter(context, canvas, footerPaint, pageNumber)
                    document.finishPage(page)

                    pageNumber += 1
                    page = document.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    cursorY = drawPageHeader(
                        canvas = canvas,
                        title = title,
                        pharmacyName = pharmacyName,
                        exportedAt = exportedAt,
                        itemCount = medicines.size,
                        headerPaint = headerPaint,
                        subheadPaint = subheadPaint,
                        dividerPaint = dividerPaint
                    )
                    cursorY = drawTableHeader(
                        context = context,
                        canvas = canvas,
                        startY = cursorY,
                        medicineColumnWidth = medicineColumnWidth,
                        categoryColumnWidth = categoryColumnWidth,
                        dosageColumnWidth = dosageColumnWidth,
                        priceColumnWidth = priceColumnWidth,
                        prescriptionColumnWidth = prescriptionColumnWidth,
                        tableHeaderPaint = tableHeaderPaint,
                        dividerPaint = dividerPaint
                    )
                }

                cursorY = drawRow(
                    canvas = canvas,
                    startY = cursorY,
                    medicineLines = medicineLines,
                    categoryLines = categoryLines,
                    dosageLines = dosageLines,
                    priceLines = priceLines,
                    prescriptionLines = prescriptionLines,
                    medicineColumnWidth = medicineColumnWidth,
                    categoryColumnWidth = categoryColumnWidth,
                    dosageColumnWidth = dosageColumnWidth,
                    priceColumnWidth = priceColumnWidth,
                    bodyPaint = bodyPaint,
                    dividerPaint = dividerPaint
                )
            }

            drawPageFooter(context, canvas, footerPaint, pageNumber)
            document.finishPage(page)

            FileOutputStream(outputFile).use { output ->
                document.writeTo(output)
            }
        } finally {
            document.close()
        }

        return outputFile
    }

    private fun drawPageHeader(
        canvas: android.graphics.Canvas,
        title: String,
        pharmacyName: String,
        exportedAt: String,
        itemCount: Int,
        headerPaint: Paint,
        subheadPaint: Paint,
        dividerPaint: Paint
    ): Float {
        var y = margin
        canvas.drawText(pharmacyName, margin, y, subheadPaint)
        y += 26f
        canvas.drawText(title, margin, y, headerPaint)
        y += 20f
        canvas.drawText("Exported: $exportedAt", margin, y, subheadPaint)
        canvas.drawText("Items: $itemCount", pageWidth - margin - 70f, y, subheadPaint)
        y += 16f
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint)
        return y + 20f
    }

    private fun drawTableHeader(
        context: Context,
        canvas: android.graphics.Canvas,
        startY: Float,
        medicineColumnWidth: Float,
        categoryColumnWidth: Float,
        dosageColumnWidth: Float,
        priceColumnWidth: Float,
        prescriptionColumnWidth: Float,
        tableHeaderPaint: Paint,
        dividerPaint: Paint
    ): Float {
        val headersY = startY
        var columnX = margin

        canvas.drawText(context.getString(R.string.pdf_header_medicine), columnX, headersY, tableHeaderPaint)
        columnX += medicineColumnWidth
        canvas.drawText(context.getString(R.string.pdf_header_category), columnX, headersY, tableHeaderPaint)
        columnX += categoryColumnWidth
        canvas.drawText(context.getString(R.string.pdf_header_dosage), columnX, headersY, tableHeaderPaint)
        columnX += dosageColumnWidth
        canvas.drawText(context.getString(R.string.pdf_header_price), columnX, headersY, tableHeaderPaint)
        columnX += priceColumnWidth
        canvas.drawText(context.getString(R.string.pdf_header_prescription), columnX, headersY, tableHeaderPaint)
        columnX += prescriptionColumnWidth

        val dividerY = headersY + 8f
        canvas.drawLine(margin, dividerY, pageWidth - margin, dividerY, dividerPaint)
        return dividerY + 18f
    }

    private fun drawRow(
        canvas: android.graphics.Canvas,
        startY: Float,
        medicineLines: List<String>,
        categoryLines: List<String>,
        dosageLines: List<String>,
        priceLines: List<String>,
        prescriptionLines: List<String>,
        medicineColumnWidth: Float,
        categoryColumnWidth: Float,
        dosageColumnWidth: Float,
        priceColumnWidth: Float,
        bodyPaint: Paint,
        dividerPaint: Paint
    ): Float {
        val lineHeight = bodyPaint.textSize + 4f
        val totalLines = maxOf(
            medicineLines.size,
            categoryLines.size,
            dosageLines.size,
            priceLines.size,
            prescriptionLines.size
        )

        val rowTop = startY
        val columnValues = listOf(
            medicineLines,
            categoryLines,
            dosageLines,
            priceLines,
            prescriptionLines
        )
        val columnPositions = listOf(
            margin,
            margin + medicineColumnWidth,
            margin + medicineColumnWidth + categoryColumnWidth,
            margin + medicineColumnWidth + categoryColumnWidth + dosageColumnWidth,
            margin + medicineColumnWidth + categoryColumnWidth + dosageColumnWidth + priceColumnWidth
        )

        columnValues.forEachIndexed { index, values ->
            values.forEachIndexed { lineIndex, value ->
                val y = rowTop + (lineIndex * lineHeight)
                canvas.drawText(value, columnPositions[index], y, bodyPaint)
            }
        }

        val rowBottom = rowTop + (totalLines * lineHeight) + rowSpacing
        canvas.drawLine(margin, rowBottom, pageWidth - margin, rowBottom, dividerPaint)
        return rowBottom + 14f
    }

    private fun drawPageFooter(
        context: Context,
        canvas: android.graphics.Canvas,
        footerPaint: Paint,
        pageNumber: Int
    ) {
        val footerText = context.getString(R.string.pdf_page_label, pageNumber)
        val textWidth = footerPaint.measureText(footerText)
        canvas.drawText(footerText, pageWidth - margin - textWidth, pageHeight - 20f, footerPaint)
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) {
            return listOf("-")
        }

        val words = text.trim().split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var currentLine = ""

        for (word in words) {
            val candidate = if (currentLine.isBlank()) word else "$currentLine $word"
            if (paint.measureText(candidate) <= maxWidth) {
                currentLine = candidate
            } else {
                if (currentLine.isNotBlank()) {
                    lines += currentLine
                }

                if (paint.measureText(word) <= maxWidth) {
                    currentLine = word
                } else {
                    lines += breakLongWord(word, paint, maxWidth)
                    currentLine = ""
                }
            }
        }

        if (currentLine.isNotBlank()) {
            lines += currentLine
        }

        return if (lines.isEmpty()) listOf("-") else lines
    }

    private fun breakLongWord(word: String, paint: Paint, maxWidth: Float): List<String> {
        val chunks = mutableListOf<String>()
        var currentChunk = ""

        word.forEach { character ->
            val candidate = currentChunk + character
            if (paint.measureText(candidate) <= maxWidth) {
                currentChunk = candidate
            } else {
                if (currentChunk.isNotBlank()) {
                    chunks += currentChunk
                }
                currentChunk = character.toString()
            }
        }

        if (currentChunk.isNotBlank()) {
            chunks += currentChunk
        }

        return chunks
    }

    private fun formatMoney(currency: String, amount: Double): String {
        return String.format(Locale.US, "%s %.2f", currency, amount)
    }

    private fun sanitizeFileName(title: String): String {
        return title
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "medicine_export" }
    }
}
