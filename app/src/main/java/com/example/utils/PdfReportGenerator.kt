package com.example.utils

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.ResultFlag
import com.example.data.TestBooking
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

object PdfReportGenerator {

  fun generateReportToCache(context: Context, booking: TestBooking): File {
    val reportsDir = File(context.cacheDir, "reports").apply { mkdirs() }
    val safeId = booking.bookingId.replace(Regex("[^A-Za-z0-9_-]"), "_")
    val pdfFile = File(reportsDir, "ASML_Report_$safeId.pdf")
    FileOutputStream(pdfFile).use { output ->
      writeReportPdf(booking, output)
    }
    return pdfFile
  }

  fun writeReportPdf(booking: TestBooking, outputStream: OutputStream) {
    val report = booking.report ?: error("No diagnostic report available for ${booking.bookingId}")
    val document = PdfDocument()
    val pageWidth = 595
    val pageHeight = 842
    var pageNumber = 1
    var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
    var page = document.startPage(pageInfo)
    var canvas = page.canvas

    val headerPaint = Paint().apply {
      color = Color.rgb(11, 93, 107)
      style = Paint.Style.FILL
    }
    val whiteTitlePaint = Paint().apply {
      color = Color.WHITE
      textSize = 20f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      isAntiAlias = true
    }
    val whiteSubPaint = Paint().apply {
      color = Color.rgb(205, 239, 245)
      textSize = 10.5f
      isAntiAlias = true
    }
    val sectionTitlePaint = Paint().apply {
      color = Color.rgb(11, 93, 107)
      textSize = 12f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      isAntiAlias = true
    }
    val labelPaint = Paint().apply {
      color = Color.rgb(75, 92, 96)
      textSize = 9.5f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      isAntiAlias = true
    }
    val bodyPaint = Paint().apply {
      color = Color.rgb(20, 30, 34)
      textSize = 10.5f
      isAntiAlias = true
    }
    val boldBodyPaint = Paint().apply {
      color = Color.rgb(20, 30, 34)
      textSize = 10.5f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      isAntiAlias = true
    }
    val dividerPaint = Paint().apply {
      color = Color.rgb(208, 224, 227)
      strokeWidth = 1f
    }
    val rowAltPaint = Paint().apply {
      color = Color.rgb(244, 250, 250)
      style = Paint.Style.FILL
    }

    fun drawHeader() {
      canvas.drawRect(0f, 0f, pageWidth.toFloat(), 88f, headerPaint)
      canvas.drawText("ASML DIAGNOSTIC CENTRE", 36f, 38f, whiteTitlePaint)
      canvas.drawText("Home Sample Collection & NABL-Aligned Clinical Laboratory", 36f, 56f, whiteSubPaint)
      canvas.drawText("Report ID: ${report.reportId}   |   Booking: ${booking.bookingId}", 36f, 73f, whiteSubPaint)
    }

    drawHeader()
    var y = 116f

    // Patient & Sample Information Box
    canvas.drawText("PATIENT & SAMPLE DETAILS", 36f, y, sectionTitlePaint)
    y += 10f
    canvas.drawLine(36f, y, pageWidth - 36f, y, dividerPaint)
    y += 18f

    canvas.drawText("Patient Name:", 36f, y, labelPaint)
    canvas.drawText(booking.patientName, 125f, y, boldBodyPaint)
    canvas.drawText("Report Date:", 330f, y, labelPaint)
    canvas.drawText(report.uploadedAt, 405f, y, bodyPaint)
    y += 18f

    canvas.drawText("Contact Phone:", 36f, y, labelPaint)
    canvas.drawText(booking.patientPhone, 125f, y, bodyPaint)
    canvas.drawText("Referred By:", 330f, y, labelPaint)
    canvas.drawText(booking.prescribedByDoctor.take(26), 405f, y, bodyPaint)
    y += 18f

    canvas.drawText("Home Address:", 36f, y, labelPaint)
    canvas.drawText(booking.collectionAddress.take(65), 125f, y, bodyPaint)
    y += 18f

    canvas.drawText("Phlebotomist:", 36f, y, labelPaint)
    canvas.drawText(booking.phlebotomistName, 125f, y, bodyPaint)
    canvas.drawText("Tests Ordered:", 330f, y, labelPaint)
    canvas.drawText("${booking.tests.size} Panel(s)", 405f, y, bodyPaint)
    y += 26f

    // Results Table Header
    canvas.drawText("DIAGNOSTIC LABORATORY RESULTS", 36f, y, sectionTitlePaint)
    y += 10f
    canvas.drawRect(36f, y, pageWidth - 36f, y + 24f, headerPaint)
    val tableHeaderPaint = Paint().apply {
      color = Color.WHITE
      textSize = 9.5f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      isAntiAlias = true
    }
    canvas.drawText("PARAMETER", 44f, y + 16f, tableHeaderPaint)
    canvas.drawText("RESULT", 250f, y + 16f, tableHeaderPaint)
    canvas.drawText("UNIT", 325f, y + 16f, tableHeaderPaint)
    canvas.drawText("REF. RANGE", 395f, y + 16f, tableHeaderPaint)
    canvas.drawText("STATUS", 495f, y + 16f, tableHeaderPaint)
    y += 24f

    report.results.forEachIndexed { index, item ->
      if (y > pageHeight - 130f) {
        document.finishPage(page)
        pageNumber++
        pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        page = document.startPage(pageInfo)
        canvas = page.canvas
        drawHeader()
        y = 116f
      }
      if (index % 2 == 1) {
        canvas.drawRect(36f, y, pageWidth - 36f, y + 24f, rowAltPaint)
      }
      val flagColor = when (item.flag) {
        ResultFlag.NORMAL -> Color.rgb(14, 112, 67)
        ResultFlag.HIGH, ResultFlag.LOW -> Color.rgb(179, 38, 30)
        ResultFlag.BORDERLINE -> Color.rgb(154, 91, 0)
      }
      val flagPaint = Paint(boldBodyPaint).apply { color = flagColor }

      canvas.drawText(item.parameterName.take(30), 44f, y + 16f, bodyPaint)
      canvas.drawText(item.observedValue, 250f, y + 16f, boldBodyPaint)
      canvas.drawText(item.unit, 325f, y + 16f, bodyPaint)
      canvas.drawText(item.referenceRange, 395f, y + 16f, bodyPaint)
      canvas.drawText(item.flag.label, 495f, y + 16f, flagPaint)
      canvas.drawLine(36f, y + 24f, pageWidth - 36f, y + 24f, dividerPaint)
      y += 24f
    }

    y += 24f
    if (y > pageHeight - 130f) {
      document.finishPage(page)
      pageNumber++
      pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
      page = document.startPage(pageInfo)
      canvas = page.canvas
      drawHeader()
      y = 116f
    }

    canvas.drawText("PATHOLOGIST INTERPRETATION & NOTES", 36f, y, sectionTitlePaint)
    y += 10f
    canvas.drawLine(36f, y, pageWidth - 36f, y, dividerPaint)
    y += 18f

    // Simple line wrapping for clinical notes
    val words = report.clinicalNotes.split(" ")
    val lineBuilder = StringBuilder()
    for (word in words) {
      if (lineBuilder.length + word.length + 1 > 78) {
        canvas.drawText(lineBuilder.toString(), 36f, y, bodyPaint)
        y += 16f
        lineBuilder.clear()
      }
      if (lineBuilder.isNotEmpty()) lineBuilder.append(" ")
      lineBuilder.append(word)
    }
    if (lineBuilder.isNotEmpty()) {
      canvas.drawText(lineBuilder.toString(), 36f, y, bodyPaint)
      y += 24f
    }

    y += 16f
    canvas.drawText("Verified & Electronically Signed By:", 36f, y, labelPaint)
    y += 15f
    canvas.drawText(report.pathologistName, 36f, y, boldBodyPaint)

    // Footer
    canvas.drawLine(36f, pageHeight - 48f, pageWidth - 36f, pageHeight - 48f, dividerPaint)
    canvas.drawText(
      "Generated via asml_test App • ASML Diagnostic Centre • Page $pageNumber",
      36f,
      pageHeight - 30f,
      labelPaint,
    )

    document.finishPage(page)
    document.writeTo(outputStream)
    document.close()
  }
}
