package com.example.aiinterviewcoach.util

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import org.apache.poi.xwpf.usermodel.*
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STJc
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

object ReportGenerator {

    fun generateReport(
        context: Context,
        candidateName: String,
        company: String,
        domain: String,
        aptitudeScore: Float,
        codingScore: Float,
        interviewScore: Float,
        overallSummary: String,
        aptitudeAnalysis: String,
        codingAnalysis: String,
        interviewAnalysis: String,
        mistakes: List<String>,
        skillGaps: List<String>,
        improvements: List<String>,
        readiness: String,
        confidenceRating: Int
    ): File? {
        return try {
            val document = XWPFDocument()
            val dateStr = SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault()).format(Date())
            val overallScore = ((aptitudeScore + codingScore + interviewScore) / 3).toInt()

            // ===== TITLE HEADER =====
            val title = document.createParagraph()
            title.alignment = ParagraphAlignment.CENTER
            val titleRun = title.createRun()
            titleRun.setText("AI INTERVIEW COACH")
            titleRun.isBold = true
            titleRun.fontSize = 24
            titleRun.color = "0288D1"

            val subtitle = document.createParagraph()
            subtitle.alignment = ParagraphAlignment.CENTER
            val subRun = subtitle.createRun()
            subRun.setText("Interview Performance Report")
            subRun.isBold = true
            subRun.fontSize = 16
            subRun.color = "455A64"

            addEmptyLine(document)

            // ===== CANDIDATE INFO TABLE =====
            addSectionHeading(document, "Candidate Information")
            val infoTable = document.createTable(4, 2)
            styleTable(infoTable)
            setCellText(infoTable, 0, 0, "Candidate Name")
            setCellText(infoTable, 0, 1, candidateName)
            setCellText(infoTable, 1, 0, "Target Company")
            setCellText(infoTable, 1, 1, company)
            setCellText(infoTable, 2, 0, "Target Domain")
            setCellText(infoTable, 2, 1, domain)
            setCellText(infoTable, 3, 0, "Assessment Date")
            setCellText(infoTable, 3, 1, dateStr)

            addEmptyLine(document)

            // ===== SCORE SUMMARY TABLE =====
            addSectionHeading(document, "Score Summary")
            val scoreTable = document.createTable(5, 2)
            styleTable(scoreTable)
            setCellText(scoreTable, 0, 0, "Round")
            setCellText(scoreTable, 0, 1, "Score")
            setCellText(scoreTable, 1, 0, "Aptitude Round")
            setCellText(scoreTable, 1, 1, "${aptitudeScore.toInt()}/100")
            setCellText(scoreTable, 2, 0, "Coding Round")
            setCellText(scoreTable, 2, 1, "${codingScore.toInt()}/100")
            setCellText(scoreTable, 3, 0, "AI Interview Round")
            setCellText(scoreTable, 3, 1, "${interviewScore.toInt()}/100")
            setCellText(scoreTable, 4, 0, "Overall Score")
            setCellText(scoreTable, 4, 1, "$overallScore/100")

            addEmptyLine(document)

            // ===== EXECUTIVE SUMMARY =====
            addSectionHeading(document, "Executive Summary")
            addBodyText(document, overallSummary)

            addEmptyLine(document)

            // ===== READINESS & CONFIDENCE =====
            addSectionHeading(document, "Readiness Assessment")
            addBodyText(document, "Readiness: $readiness")
            addBodyText(document, "Confidence Rating: $confidenceRating/10")

            addEmptyLine(document)

            // ===== PERFORMANCE BREAKDOWN =====
            addSectionHeading(document, "Performance Breakdown")

            addSubHeading(document, "Aptitude Round Analysis")
            addBodyText(document, aptitudeAnalysis)

            addSubHeading(document, "Coding Round Analysis")
            addBodyText(document, codingAnalysis)

            addSubHeading(document, "Interview Round Analysis")
            addBodyText(document, interviewAnalysis)

            addEmptyLine(document)

            // ===== MISTAKES IDENTIFIED (bullet points) =====
            addSectionHeading(document, "Mistakes Identified")
            for (mistake in mistakes) {
                addBulletPoint(document, mistake)
            }

            addEmptyLine(document)

            // ===== SKILL GAPS (bullet points) =====
            addSectionHeading(document, "Skill Gaps")
            for (gap in skillGaps) {
                addBulletPoint(document, gap)
            }

            addEmptyLine(document)

            // ===== IMPROVEMENT ROADMAP (numbered steps) =====
            addSectionHeading(document, "Improvement Roadmap")
            for ((index, suggestion) in improvements.withIndex()) {
                addNumberedItem(document, index + 1, suggestion)
            }

            addEmptyLine(document)

            // ===== FOOTER =====
            val footer = document.createParagraph()
            footer.alignment = ParagraphAlignment.CENTER
            val footerRun = footer.createRun()
            footerRun.setText("Generated by AI Interview Coach • $dateStr")
            footerRun.fontSize = 9
            footerRun.isItalic = true
            footerRun.color = "90A4AE"

            // Save to Downloads
            val fileName = "Interview_Report_${candidateName.replace(" ", "_")}_${System.currentTimeMillis()}.docx"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val contentValues = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                uri?.let {
                    context.contentResolver.openOutputStream(it)?.use { outputStream ->
                        document.write(outputStream)
                    }
                }
                document.close()
                // Return a reference file
                val file = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), fileName)
                file
            } else {
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val file = File(downloadsDir, fileName)
                FileOutputStream(file).use { document.write(it) }
                document.close()
                file
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun addSectionHeading(document: XWPFDocument, text: String) {
        val para = document.createParagraph()
        para.style = "Heading2"
        val run = para.createRun()
        run.setText(text)
        run.isBold = true
        run.fontSize = 16
        run.color = "0288D1"
    }

    private fun addSubHeading(document: XWPFDocument, text: String) {
        val para = document.createParagraph()
        val run = para.createRun()
        run.setText(text)
        run.isBold = true
        run.fontSize = 13
        run.color = "37474F"
    }

    private fun addBodyText(document: XWPFDocument, text: String) {
        val para = document.createParagraph()
        val run = para.createRun()
        run.setText(text)
        run.fontSize = 11
    }

    private fun addBulletPoint(document: XWPFDocument, text: String) {
        val para = document.createParagraph()
        val run = para.createRun()
        run.setText("• $text")
        run.fontSize = 11
    }

    private fun addNumberedItem(document: XWPFDocument, number: Int, text: String) {
        val para = document.createParagraph()
        val run = para.createRun()
        run.setText("$number. $text")
        run.fontSize = 11
    }

    private fun addEmptyLine(document: XWPFDocument) {
        val para = document.createParagraph()
        val run = para.createRun()
        run.setText("")
    }

    private fun styleTable(table: XWPFTable) {
        table.setWidth("100%")
    }

    private fun setCellText(table: XWPFTable, row: Int, col: Int, text: String) {
        val cell = table.getRow(row).getCell(col)
        cell.text = text
    }
}
