
package com.example.potholedetection

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportExporter {

    fun exportReports(
        context: Context,
        reports: List<ReportEntity>,
        outputStream: OutputStream
    ) {

        require(reports.isNotEmpty()) {
            "There are no reports to export."
        }

        val pdfDocument = PdfDocument()

        val pageWidth = 595
        val pageHeight = 842

        val titlePaint = Paint().apply {
            color = android.graphics.Color.rgb(15, 35, 60)
            textSize = 25f
            isFakeBoldText = true
        }

        val headingPaint = Paint().apply {
            color = android.graphics.Color.rgb(20, 110, 160)
            textSize = 14f
            isFakeBoldText = true
        }

        val textPaint = Paint().apply {
            color = android.graphics.Color.DKGRAY
            textSize = 12f
        }

        val footerPaint = Paint().apply {
            color = android.graphics.Color.GRAY
            textSize = 9f
        }

        val dateFormat = SimpleDateFormat(
            "dd MMMM yyyy, hh:mm a",
            Locale.getDefault()
        )

        try {

            reports.forEachIndexed { index, report ->

                val pageInfo = PdfDocument.PageInfo.Builder(
                    pageWidth,
                    pageHeight,
                    index + 1
                ).create()

                val page = pdfDocument.startPage(pageInfo)
                val canvas = page.canvas

                // White page background
                canvas.drawColor(android.graphics.Color.WHITE)

                var y = 55f

                // Header
                canvas.drawText(
                    "ROADVISION AI",
                    40f,
                    y,
                    titlePaint
                )

                y += 25f

                canvas.drawText(
                    "SMART ROAD MONITORING SYSTEM",
                    40f,
                    y,
                    textPaint
                )

                y += 35f

                canvas.drawLine(
                    40f,
                    y,
                    555f,
                    y,
                    headingPaint
                )

                y += 35f

                canvas.drawText(
                    "POTHOLE INSPECTION REPORT",
                    40f,
                    y,
                    headingPaint
                )

                y += 35f

                canvas.drawText(
                    "Report ID: #${report.id}",
                    40f,
                    y,
                    textPaint
                )

                y += 25f

                canvas.drawText(
                    "Confidence: ${(report.confidence * 100).toInt()}%",
                    40f,
                    y,
                    textPaint
                )

                y += 25f

                canvas.drawText(
                    "Status: ${report.status}",
                    40f,
                    y,
                    textPaint
                )

                y += 25f

                canvas.drawText(
                    "Latitude: ${report.latitude}",
                    40f,
                    y,
                    textPaint
                )

                y += 25f

                canvas.drawText(
                    "Longitude: ${report.longitude}",
                    40f,
                    y,
                    textPaint
                )

                y += 25f

                canvas.drawText(
                    "Date: ${dateFormat.format(Date(report.timestamp))}",
                    40f,
                    y,
                    textPaint
                )

                y += 35f

                canvas.drawText(
                    "PHOTO EVIDENCE",
                    40f,
                    y,
                    headingPaint
                )

                y += 15f

                // Add saved pothole photo
                val photoBitmap = report.photoPath?.let { path ->
                    BitmapFactory.decodeFile(path)
                }

                if (photoBitmap != null) {

                    val availableWidth = 515f
                    val availableHeight = 280f

                    val scale = minOf(
                        availableWidth / photoBitmap.width,
                        availableHeight / photoBitmap.height
                    )

                    val imageWidth = photoBitmap.width * scale
                    val imageHeight = photoBitmap.height * scale

                    val left = (pageWidth - imageWidth) / 2f

                    val imageRect = RectF(
                        left,
                        y,
                        left + imageWidth,
                        y + imageHeight
                    )

                    canvas.drawBitmap(
                        photoBitmap,
                        null,
                        imageRect,
                        Paint(Paint.ANTI_ALIAS_FLAG)
                    )

                    photoBitmap.recycle()

                } else {

                    canvas.drawText(
                        "Photo not available",
                        40f,
                        y + 35f,
                        textPaint
                    )
                }

                // Notes
                val notes = report.notes

                if (notes.isNotBlank()) {

                    canvas.drawText(
                        "Notes: ${notes.take(75)}",
                        40f,
                        690f,
                        textPaint
                    )
                }

                canvas.drawLine(
                    40f,
                    785f,
                    555f,
                    785f,
                    footerPaint
                )

                canvas.drawText(
                    "Generated by ROADVISION AI",
                    40f,
                    805f,
                    footerPaint
                )

                canvas.drawText(
                    "Page ${index + 1}",
                    500f,
                    805f,
                    footerPaint
                )

                pdfDocument.finishPage(page)
            }

            pdfDocument.writeTo(outputStream)
            outputStream.flush()

        } finally {
            pdfDocument.close()
        }
    }
}
