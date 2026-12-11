package com.example.feature.practicals

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.core.database.PracticalRecordEntity
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a multi-page A4 PDF practical record book using Android's native [PdfDocument].
 * Includes cover page, index, practical records (aim, algorithm, source code, actual output,
 * remarks), and reserved signature boxes without fabricating teacher signatures.
 */
object PracticalPdfExporter {

    private const val PAGE_WIDTH = 595   // A4 @ 72 DPI
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 44f
    private const val CONTENT_WIDTH = PAGE_WIDTH - 88f

    fun exportToPdf(
        records: List<PracticalRecordEntity>,
        studentName: String,
        schoolName: String,
        academicSession: String,
        outputStream: OutputStream
    ) {
        val doc = PdfDocument()
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())

        val titlePaint = Paint().apply {
            color = Color.rgb(17, 17, 17)
            textSize = 22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val headingPaint = Paint().apply {
            color = Color.rgb(10, 132, 255)
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(40, 40, 44)
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }
        val codePaint = Paint().apply {
            color = Color.rgb(25, 25, 30)
            textSize = 9.5f
            typeface = Typeface.MONOSPACE
            isAntiAlias = true
        }
        val subtlePaint = Paint().apply {
            color = Color.rgb(110, 110, 115)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.rgb(210, 210, 215)
            strokeWidth = 1f
        }

        // 1. Cover Page
        var pageNum = 1
        val coverPage = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum++).create())
        val cCanvas = coverPage.canvas
        cCanvas.drawText(schoolName.ifBlank { "PyStudio Computer Science Practical File" }, MARGIN_X, 160f, headingPaint)
        cCanvas.drawText("Practical Record Book", MARGIN_X, 200f, titlePaint)
        cCanvas.drawLine(MARGIN_X, 220f, PAGE_WIDTH - MARGIN_X, 220f, linePaint)
        cCanvas.drawText("Student Name: ${studentName.ifBlank { "Student" }}", MARGIN_X, 265f, bodyPaint)
        cCanvas.drawText("Academic Session: ${academicSession.ifBlank { "2026-27" }}", MARGIN_X, 288f, bodyPaint)
        cCanvas.drawText("Total Practicals: ${records.size}", MARGIN_X, 311f, bodyPaint)
        cCanvas.drawText("Generated on: ${dateFormat.format(Date())}", MARGIN_X, 334f, subtlePaint)

        // Reserved signature boxes on cover (never fabricated)
        cCanvas.drawRect(MARGIN_X, 680f, MARGIN_X + 180f, 750f, linePaint.apply { style = Paint.Style.STROKE })
        cCanvas.drawText("Internal Examiner Signature", MARGIN_X + 12f, 740f, subtlePaint)
        cCanvas.drawRect(PAGE_WIDTH - MARGIN_X - 180f, 680f, PAGE_WIDTH - MARGIN_X, 750f, linePaint)
        cCanvas.drawText("External Examiner Signature", PAGE_WIDTH - MARGIN_X - 168f, 740f, subtlePaint)
        linePaint.style = Paint.Style.FILL
        doc.finishPage(coverPage)

        // 2. Index Page
        val indexPage = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum++).create())
        val iCanvas = indexPage.canvas
        iCanvas.drawText("Index of Practicals", MARGIN_X, 64f, titlePaint)
        iCanvas.drawLine(MARGIN_X, 78f, PAGE_WIDTH - MARGIN_X, 78f, linePaint)
        var iy = 108f
        records.sortedBy { it.programNumber }.forEach { rec ->
            if (iy < PAGE_HEIGHT - 60f) {
                iCanvas.drawText("P${rec.programNumber}. ${rec.title}", MARGIN_X, iy, bodyPaint)
                iCanvas.drawText(rec.classLevel, PAGE_WIDTH - MARGIN_X - 90f, iy, subtlePaint)
                iy += 22f
            }
        }
        doc.finishPage(indexPage)

        // 3. Individual Practical Pages
        records.sortedBy { it.programNumber }.forEach { rec ->
            var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum++).create())
            var canvas = page.canvas
            var y = 60f

            fun ensureSpace(needed: Float) {
                if (y + needed > PAGE_HEIGHT - 60f) {
                    doc.finishPage(page)
                    page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum++).create())
                    canvas = page.canvas
                    y = 56f
                }
            }

            canvas.drawText("Practical #${rec.programNumber}: ${rec.title}", MARGIN_X, y, headingPaint)
            y += 18f
            canvas.drawText("Track: ${rec.classLevel}  |  Date: ${dateFormat.format(Date(rec.updatedAt))}", MARGIN_X, y, subtlePaint)
            y += 12f
            canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, linePaint)
            y += 20f

            fun drawSection(label: String, text: String, paint: Paint) {
                if (text.isBlank()) return
                ensureSpace(36f)
                canvas.drawText(label, MARGIN_X, y, headingPaint.apply { textSize = 11.5f })
                y += 16f
                wrapText(text, paint, CONTENT_WIDTH).forEach { line ->
                    ensureSpace(16f)
                    canvas.drawText(line, MARGIN_X, y, paint)
                    y += 14f
                }
                y += 10f
            }

            drawSection("Aim", rec.aim, bodyPaint)
            drawSection("Algorithm", rec.algorithm, bodyPaint)
            drawSection("Source Code", rec.sourceCode, codePaint)
            drawSection("Execution Output", rec.output.ifBlank { "(Not captured yet)" }, codePaint)
            drawSection("Teacher Remarks", rec.remarks, bodyPaint)

            ensureSpace(50f)
            canvas.drawText("Teacher Signature: ______________________", MARGIN_X, PAGE_HEIGHT - 42f, subtlePaint)
            doc.finishPage(page)
        }

        doc.writeTo(outputStream)
        doc.close()
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val result = mutableListOf<String>()
        text.split('\n').forEach { paragraph ->
            if (paragraph.isEmpty()) {
                result.add("")
                return@forEach
            }
            var remaining = paragraph
            while (remaining.isNotEmpty()) {
                val count = paint.breakText(remaining, true, maxWidth, null).coerceAtLeast(1)
                result.add(remaining.substring(0, count))
                remaining = remaining.substring(count)
            }
        }
        return result
    }
}
