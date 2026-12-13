package com.example.myapplication.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.myapplication.data.CompletionRecordEntity
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object PdfReportExporter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 42f
    private const val CONTENT_BOTTOM = 790f

    fun export(
        context: Context,
        records: List<CompletionRecordEntity>,
        startDate: LocalDate,
        endDate: LocalDate,
    ): File? {
        val zone = ZoneId.systemDefault()
        val filtered = records
            .filter { record ->
                val date = Instant.ofEpochMilli(record.completedAt).atZone(zone).toLocalDate()
                !date.isBefore(startDate) && !date.isAfter(endDate)
            }
            .sortedBy(CompletionRecordEntity::completedAt)
        if (filtered.isEmpty()) return null

        val directory = File(context.cacheDir, "reports").apply { mkdirs() }
        val stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm", Locale.US).format(java.time.LocalDateTime.now())
        val output = File(directory, "GetToIt-report-$stamp.pdf")
        val document = PdfDocument()
        var pageNumber = 1
        var page = document.startPage(
            PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create(),
        )
        var canvas = page.canvas
        var y = drawPageHeader(canvas, pageNumber, startDate, endDate, filtered.size)

        fun newPage() {
            document.finishPage(page)
            pageNumber += 1
            page = document.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create(),
            )
            canvas = page.canvas
            y = drawPageHeader(canvas, pageNumber, startDate, endDate, filtered.size)
        }

        fun ensureSpace(required: Float) {
            if (y + required > CONTENT_BOTTOM) newPage()
        }

        val grouped = filtered.groupBy {
            Instant.ofEpochMilli(it.completedAt).atZone(zone).toLocalDate()
        }
        grouped.forEach { (date, dayRecords) ->
            ensureSpace(54f)
            val datePaint = textPaint(14f, Color.rgb(23, 50, 45), true)
            canvas.drawText(
                date.format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.ENGLISH)),
                MARGIN,
                y,
                datePaint,
            )
            y += 18f
            canvas.drawText(
                "${date.format(DateTimeFormatter.ofPattern("M月d日", Locale.SIMPLIFIED_CHINESE))} · " +
                    "${dayRecords.size} completed / ${dayRecords.size} 项完成",
                MARGIN,
                y,
                textPaint(10f, Color.rgb(82, 100, 95), false),
            )
            y += 22f

            dayRecords.forEach { record ->
                val titleLines = wrap(record.titleSnapshot, textPaint(13f, Color.rgb(23, 50, 45), true), 500f)
                val reviewLines = wrap(record.reviewText, textPaint(11f, Color.rgb(65, 76, 71), false), 490f)
                val required = 16f + titleLines.size * 17f + 7f + reviewLines.size * 15f + 16f
                ensureSpace(required)

                val titlePaint = textPaint(13f, Color.rgb(23, 50, 45), true)
                titleLines.forEach { line ->
                    canvas.drawText(line, MARGIN + 12f, y, titlePaint)
                    y += 17f
                }
                y += 2f
                val reviewPaint = textPaint(11f, Color.rgb(65, 76, 71), false)
                reviewLines.forEach { line ->
                    canvas.drawText(line, MARGIN + 12f, y, reviewPaint)
                    y += 15f
                }
                y += 15f
            }
            y += 4f
        }

        document.finishPage(page)
        FileOutputStream(output).use(document::writeTo)
        document.close()
        return output
    }

    private fun drawPageHeader(
        canvas: Canvas,
        pageNumber: Int,
        startDate: LocalDate,
        endDate: LocalDate,
        recordCount: Int,
    ): Float {
        canvas.drawColor(Color.rgb(249, 244, 235))
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 8f, fillPaint(Color.rgb(233, 106, 58)))
        canvas.drawText("Get to It", MARGIN, 58f, textPaint(25f, Color.rgb(23, 50, 45), true))
        canvas.drawText("该做正事了", MARGIN, 77f, textPaint(11f, Color.rgb(82, 100, 95), false))
        canvas.drawText(
            "Execution report / 执行报告",
            PAGE_WIDTH - MARGIN,
            58f,
            textPaint(15f, Color.rgb(23, 50, 45), true).apply {
                textAlign = Paint.Align.RIGHT
            },
        )
        canvas.drawText(
            "${startDate}  —  ${endDate}  ·  $recordCount completed",
            PAGE_WIDTH - MARGIN,
            77f,
            textPaint(9f, Color.rgb(82, 100, 95), false).apply {
                textAlign = Paint.Align.RIGHT
            },
        )
        canvas.drawLine(MARGIN, 94f, PAGE_WIDTH - MARGIN, 94f, strokePaint(Color.rgb(206, 198, 184)))
        canvas.drawText(
            "Page / 页 $pageNumber",
            PAGE_WIDTH - MARGIN,
            822f,
            textPaint(8f, Color.rgb(107, 118, 112), false).apply {
                textAlign = Paint.Align.RIGHT
            },
        )
        return 126f
    }

    private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        val lines = mutableListOf<String>()
        text.lines().forEach { paragraph ->
            if (paragraph.isBlank()) {
                lines += ""
                return@forEach
            }
            var remaining = paragraph
            while (remaining.isNotEmpty()) {
                val count = paint.breakText(remaining, true, maxWidth, null).coerceAtLeast(1)
                lines += remaining.take(count)
                remaining = remaining.drop(count)
            }
        }
        return lines.ifEmpty { listOf("") }
    }

    private fun textPaint(size: Float, color: Int, bold: Boolean): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = Typeface.create(
                Typeface.SANS_SERIF,
                if (bold) Typeface.BOLD else Typeface.NORMAL,
            )
        }

    private fun fillPaint(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.FILL
    }

    private fun strokePaint(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = 1f
    }
}
