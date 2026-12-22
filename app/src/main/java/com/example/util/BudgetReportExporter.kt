package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.domain.model.BudgetEstimateItem
import com.example.domain.model.TourFinancialSummary
import com.example.domain.model.TourSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class BudgetReportPayload(
    val tour: TourSummary,
    val attendeeCount: Int,
    val budgetItems: List<BudgetEstimateItem>,
    val summary: TourFinancialSummary
)

enum class BudgetReportAction {
    SHARE,
    DOWNLOAD
}

object BudgetReportExporter {

    private fun fmtMoney(symbol: String, value: Double): String {
        val prefix = if (symbol.length > 1) "$symbol " else symbol
        return "$prefix${String.format(Locale.US, "%,.2f", value)}"
    }

    private fun sanitizeFileName(name: String): String {
        return name.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "travel_buddy" }
    }

    private fun formatBudgetDays(startDate: String, item: BudgetEstimateItem): String {
        val days = item.effectiveDayOffsets
        return if (days.isEmpty()) "Whole Trip" else TripDateUtil.formatDayLabels(startDate, days)
    }

    private fun formatQty(qty: Double): String {
        return if (qty % 1.0 == 0.0) qty.toInt().toString() else String.format(Locale.US, "%.1f", qty)
    }

    private fun varianceLabel(currency: String, estimated: Double, actual: Double): String {
        val diff = actual - estimated
        return when {
            estimated <= 0.0 -> "No estimates entered yet"
            diff > 0.01 -> "Over budget by ${fmtMoney(currency, diff)}"
            diff < -0.01 -> "Under budget by ${fmtMoney(currency, -diff)}"
            else -> "Exactly on budget"
        }
    }

    suspend fun generateBudgetReportFile(
        context: Context,
        format: ExportFormat,
        payload: BudgetReportPayload
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val baseName = "${sanitizeFileName(payload.tour.name)}_budget_report"
        val outFile = File(dir, "$baseName.${format.extension}")
        when (format) {
            ExportFormat.PDF -> writePdf(outFile, payload)
            ExportFormat.PNG -> writePng(outFile, payload)
            ExportFormat.EXCEL -> writeXlsx(outFile, payload)
        }
        outFile
    }

    fun buildShareIntent(context: Context, file: File, format: ExportFormat, tourName: String): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = format.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "$tourName — Budget Report")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun buildShareText(payload: BudgetReportPayload): String {
        val cur = payload.tour.currencySymbol
        val s = payload.summary
        val statusLine = varianceLabel(cur, s.totalEstimatedCost, s.totalSpend)
        return buildString {
            appendLine("${payload.tour.name} — Budget Report")
            appendLine(TripDateUtil.formatDateRange(payload.tour.startDate, payload.tour.endDate))
            appendLine("Attendees: ${payload.attendeeCount}")
            appendLine()
            appendLine("Planned Estimate: ${fmtMoney(cur, s.totalEstimatedCost)} (${fmtMoney(cur, s.perPersonEstimatedCost)} / pax)")
            appendLine("Actual Spend: ${fmtMoney(cur, s.totalSpend)} (${fmtMoney(cur, s.perPersonAverage)} / pax)")
            appendLine("Status: $statusLine")
            if (s.estimateComparisons.isNotEmpty()) {
                appendLine()
                appendLine("Category Comparison:")
                s.estimateComparisons.forEach { comp ->
                    appendLine("• ${comp.category.displayName}: Est ${fmtMoney(cur, comp.estimatedAmount)} | Act ${fmtMoney(cur, comp.actualAmount)}")
                }
            }
            if (payload.budgetItems.isNotEmpty()) {
                appendLine()
                appendLine("Itemized Estimates (${payload.budgetItems.size}):")
                payload.budgetItems.forEach { item ->
                    val daysText = formatBudgetDays(payload.tour.startDate, item)
                    appendLine(
                        "• ${item.title} [${item.category.displayName} • ${item.subCategory}] — " +
                            "${formatQty(item.quantity)} ${item.unitLabel} × ${fmtMoney(cur, item.unitCost)} = " +
                            "${fmtMoney(cur, item.estimatedTotal)} ($daysText)"
                    )
                }
            }
        }.trimEnd()
    }

    // -------------------------------------------------------------------------
    // PDF GENERATOR (android.graphics.pdf.PdfDocument)
    // -------------------------------------------------------------------------
    private fun writePdf(file: File, payload: BudgetReportPayload) {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val doc = PdfDocument()
        val cur = payload.tour.currencySymbol
        val s = payload.summary

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = margin

        val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, pageWidth.toFloat(), 130f,
                Color.parseColor("#0B2A4A"),
                Color.parseColor("#0F6C74"),
                Shader.TileMode.CLAMP
            )
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CFE8F3")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B2A4A")
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 9.5f
        }
        val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 0.8f
        }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1F5F9")
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - margin) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = margin
            }
        }

        // Top banner
        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 90f), 14f, 14f, headerBgPaint)
        canvas.drawText("${payload.tour.name} — Budget Report", margin + 18f, y + 34f, titlePaint)
        canvas.drawText(
            "${TripDateUtil.formatDateRange(payload.tour.startDate, payload.tour.endDate)}  •  ${payload.attendeeCount} Attendees",
            margin + 18f, y + 54f, subtitlePaint
        )
        canvas.drawText(
            varianceLabel(cur, s.totalEstimatedCost, s.totalSpend),
            margin + 18f, y + 73f, subtitlePaint
        )
        y += 110f

        // Summary KPI cards
        val cardWidth = (pageWidth - margin * 2 - 20f) / 3f
        val kpis = listOf(
            Triple("Planned Estimate", fmtMoney(cur, s.totalEstimatedCost), "${fmtMoney(cur, s.perPersonEstimatedCost)} / pax"),
            Triple("Actual Spend", fmtMoney(cur, s.totalSpend), "${fmtMoney(cur, s.perPersonAverage)} / pax"),
            Triple(
                "Variance (Act - Est)",
                fmtMoney(cur, s.totalSpend - s.totalEstimatedCost),
                if (s.totalSpend - s.totalEstimatedCost > 0.01) "Over budget" else "Within budget"
            )
        )
        kpis.forEachIndexed { idx, (label, value, sub) ->
            val left = margin + idx * (cardWidth + 10f)
            canvas.drawRoundRect(RectF(left, y, left + cardWidth, y + 60f), 10f, 10f, cardPaint)
            canvas.drawText(label, left + 10f, y + 18f, mutedPaint)
            canvas.drawText(value.take(22), left + 10f, y + 36f, bodyBoldPaint)
            canvas.drawText(sub.take(26), left + 10f, y + 50f, mutedPaint)
        }
        y += 80f

        // Category Estimate vs Actual
        canvas.drawText("Category Comparison", margin, y, sectionPaint)
        y += 10f
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 16f

        if (s.estimateComparisons.isEmpty()) {
            canvas.drawText("No budget estimates or expenses recorded yet.", margin, y, mutedPaint)
            y += 20f
        } else {
            val colEst = 260f
            val colAct = 370f
            val colDiff = 480f
            canvas.drawText("Category", margin, y, bodyBoldPaint)
            canvas.drawText("Estimated", colEst, y, bodyBoldPaint)
            canvas.drawText("Actual", colAct, y, bodyBoldPaint)
            canvas.drawText("Diff", colDiff, y, bodyBoldPaint)
            y += 14f

            s.estimateComparisons.forEach { comp ->
                ensureSpace(22f)
                canvas.drawText(comp.category.displayName, margin, y, bodyPaint)
                canvas.drawText(fmtMoney(cur, comp.estimatedAmount), colEst, y, bodyPaint)
                canvas.drawText(fmtMoney(cur, comp.actualAmount), colAct, y, bodyPaint)
                val diffColor = if (comp.difference > 0.01) "#BE123C" else "#047857"
                val diffPaint = Paint(bodyBoldPaint).apply { color = Color.parseColor(diffColor) }
                canvas.drawText(fmtMoney(cur, comp.difference), colDiff, y, diffPaint)
                y += 16f
            }
            y += 10f
        }

        // Itemized Estimates
        ensureSpace(40f)
        canvas.drawText("Itemized Budget Estimates (${payload.budgetItems.size})", margin, y, sectionPaint)
        y += 10f
        canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
        y += 16f

        if (payload.budgetItems.isEmpty()) {
            canvas.drawText("No itemized budget entries added yet.", margin, y, mutedPaint)
            y += 18f
        } else {
            payload.budgetItems.forEach { item ->
                ensureSpace(34f)
                val daysText = formatBudgetDays(payload.tour.startDate, item)
                canvas.drawText("${item.title} (${item.category.displayName})", margin, y, bodyBoldPaint)
                val totalStr = fmtMoney(cur, item.estimatedTotal)
                val rightX = pageWidth - margin - bodyBoldPaint.measureText(totalStr)
                canvas.drawText(totalStr, rightX, y, bodyBoldPaint)
                y += 13f
                val detailLine = buildString {
                    append("${item.subCategory}  •  ${formatQty(item.quantity)} ${item.unitLabel} × ${fmtMoney(cur, item.unitCost)}  •  $daysText")
                    if (!item.placeName.isNullOrBlank()) append("  •  ${item.placeName}")
                }
                canvas.drawText(detailLine.take(96), margin + 8f, y, mutedPaint)
                y += 16f
            }
        }

        // Footer
        ensureSpace(24f)
        y = (pageHeight - margin + 10f).coerceAtLeast(y + 8f)
        canvas.drawText("Generated by Travel Buddy", margin, pageHeight - 18f, mutedPaint)

        doc.finishPage(page)
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()
    }

    // -------------------------------------------------------------------------
    // PNG VISUAL CARD GENERATOR
    // -------------------------------------------------------------------------
    private fun writePng(file: File, payload: BudgetReportPayload) {
        val width = 1080
        val s = payload.summary
        val cur = payload.tour.currencySymbol
        val rowCount = s.estimateComparisons.size.coerceAtLeast(1)
        val itemCount = payload.budgetItems.size.coerceAtMost(8)
        val height = (620 + rowCount * 68 + itemCount * 58).coerceAtLeast(980)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                Color.parseColor("#081C30"),
                Color.parseColor("#0E3C4C"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1DFFFFFF") }
        val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 46f
        }
        val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B8E2F0")
            textSize = 26f
        }
        val sectionTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7DD3FC")
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 28f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 22f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 30f
        }
        val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 21f
        }

        val pad = 56f
        var y = 84f
        canvas.drawText(payload.tour.name, pad, y, whiteBold)
        y += 42f
        canvas.drawText(
            "Budget Report  •  ${TripDateUtil.formatDateRange(payload.tour.startDate, payload.tour.endDate)}  •  ${payload.attendeeCount} pax",
            pad, y, whiteSub
        )
        y += 38f
        canvas.drawText(varianceLabel(cur, s.totalEstimatedCost, s.totalSpend), pad, y, sectionTitle)
        y += 48f

        // Two KPI cards
        val halfW = (width - pad * 2 - 24f) / 2f
        canvas.drawRoundRect(RectF(pad, y, pad + halfW, y + 148f), 28f, 28f, cardBg)
        canvas.drawText("PLANNED ESTIMATE", pad + 28f, y + 46f, labelPaint)
        canvas.drawText(fmtMoney(cur, s.totalEstimatedCost), pad + 28f, y + 92f, valuePaint)
        canvas.drawText("${fmtMoney(cur, s.perPersonEstimatedCost)} per person", pad + 28f, y + 126f, smallPaint)

        val rightLeft = pad + halfW + 24f
        canvas.drawRoundRect(RectF(rightLeft, y, rightLeft + halfW, y + 148f), 28f, 28f, cardBg)
        canvas.drawText("ACTUAL SPEND", rightLeft + 28f, y + 46f, labelPaint)
        canvas.drawText(fmtMoney(cur, s.totalSpend), rightLeft + 28f, y + 92f, valuePaint)
        canvas.drawText("${fmtMoney(cur, s.perPersonAverage)} per person", rightLeft + 28f, y + 126f, smallPaint)
        y += 196f

        canvas.drawText("Category Breakdown", pad, y, sectionTitle)
        y += 24f
        if (s.estimateComparisons.isEmpty()) {
            canvas.drawRoundRect(RectF(pad, y, width - pad, y + 72f), 20f, 20f, cardBg)
            canvas.drawText("No estimates or expenses logged yet.", pad + 24f, y + 44f, labelPaint)
            y += 96f
        } else {
            s.estimateComparisons.forEach { comp ->
                canvas.drawRoundRect(RectF(pad, y, width - pad, y + 58f), 16f, 16f, cardBg)
                canvas.drawText(comp.category.displayName, pad + 24f, y + 37f, labelPaint)
                val rightText = "Est ${fmtMoney(cur, comp.estimatedAmount)}  |  Act ${fmtMoney(cur, comp.actualAmount)}"
                val rw = smallPaint.measureText(rightText)
                canvas.drawText(rightText, width - pad - 24f - rw, y + 37f, smallPaint)
                y += 68f
            }
        }

        if (payload.budgetItems.isNotEmpty()) {
            y += 24f
            canvas.drawText("Top Planned Items", pad, y, sectionTitle)
            y += 24f
            payload.budgetItems.take(8).forEach { item ->
                canvas.drawRoundRect(RectF(pad, y, width - pad, y + 48f), 14f, 14f, cardBg)
                val label = "${item.title.take(30)} (${formatBudgetDays(payload.tour.startDate, item).take(20)})"
                canvas.drawText(label, pad + 20f, y + 31f, smallPaint)
                val costStr = fmtMoney(cur, item.estimatedTotal)
                val cw = valuePaint.measureText(costStr) * 0.72f
                val costPaint = Paint(valuePaint).apply { textSize = 22f }
                canvas.drawText(costStr, width - pad - 20f - cw, y + 31f, costPaint)
                y += 58f
            }
        }

        canvas.drawText("Travel Buddy Budget Report", pad, height - 34f, smallPaint)
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 95, out) }
        bitmap.recycle()
    }

    // -------------------------------------------------------------------------
    // EXCEL (.xlsx) 2-SHEET GENERATOR
    // -------------------------------------------------------------------------
    private sealed class XlsCell(val bold: Boolean) {
        class Text(val value: String, bold: Boolean = false) : XlsCell(bold)
        class Num(val value: Double, bold: Boolean = false) : XlsCell(bold)
    }

    private fun writeXlsx(file: File, payload: BudgetReportPayload) {
        val summaryXml = buildWorksheetXml(buildSummarySheetRows(payload))
        val itemsXml = buildWorksheetXml(buildItemsSheetRows(payload))

        ZipOutputStream(FileOutputStream(file)).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", contentTypesXml())
            writeZipEntry(zip, "_rels/.rels", rootRelsXml())
            writeZipEntry(zip, "xl/workbook.xml", workbookXml())
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml())
            writeZipEntry(zip, "xl/styles.xml", stylesXml())
            writeZipEntry(zip, "xl/worksheets/sheet1.xml", summaryXml)
            writeZipEntry(zip, "xl/worksheets/sheet2.xml", itemsXml)
        }
    }

    private fun buildSummarySheetRows(payload: BudgetReportPayload): List<List<XlsCell>> {
        val rows = mutableListOf<List<XlsCell>>()
        val cur = payload.tour.currencySymbol
        val s = payload.summary

        rows += listOf(XlsCell.Text("${payload.tour.name} — Budget Report", bold = true))
        rows += listOf(XlsCell.Text("Dates"), XlsCell.Text(TripDateUtil.formatDateRange(payload.tour.startDate, payload.tour.endDate)))
        rows += listOf(XlsCell.Text("Attendees"), XlsCell.Num(payload.attendeeCount.toDouble()))
        rows += listOf(XlsCell.Text("Planned Total ($cur)"), XlsCell.Num(s.totalEstimatedCost, bold = true))
        rows += listOf(XlsCell.Text("Planned Per Person ($cur)"), XlsCell.Num(s.perPersonEstimatedCost))
        rows += listOf(XlsCell.Text("Actual Spend ($cur)"), XlsCell.Num(s.totalSpend, bold = true))
        rows += listOf(XlsCell.Text("Actual Per Person ($cur)"), XlsCell.Num(s.perPersonAverage))
        rows += listOf(XlsCell.Text("Variance Actual - Planned ($cur)"), XlsCell.Num(s.totalSpend - s.totalEstimatedCost, bold = true))
        rows += listOf(XlsCell.Text("Status"), XlsCell.Text(varianceLabel(cur, s.totalEstimatedCost, s.totalSpend)))
        rows.add(emptyList())

        rows += listOf(
            XlsCell.Text("Category", bold = true),
            XlsCell.Text("Estimated ($cur)", bold = true),
            XlsCell.Text("Actual ($cur)", bold = true),
            XlsCell.Text("Difference ($cur)", bold = true),
            XlsCell.Text("Item Estimates ($cur)", bold = true),
            XlsCell.Text("Stop Estimates ($cur)", bold = true)
        )
        s.estimateComparisons.forEach { comp ->
            rows += listOf(
                XlsCell.Text(comp.category.displayName, bold = true),
                XlsCell.Num(comp.estimatedAmount),
                XlsCell.Num(comp.actualAmount),
                XlsCell.Num(comp.difference, bold = true),
                XlsCell.Num(comp.budgetItemEstimateSum),
                XlsCell.Num(comp.stopEstimateSum)
            )
        }
        return rows
    }

    private fun buildItemsSheetRows(payload: BudgetReportPayload): List<List<XlsCell>> {
        val rows = mutableListOf<List<XlsCell>>()
        val cur = payload.tour.currencySymbol

        rows += listOf(
            XlsCell.Text("Title", bold = true),
            XlsCell.Text("Category", bold = true),
            XlsCell.Text("Subcategory", bold = true),
            XlsCell.Text("Unit Cost ($cur)", bold = true),
            XlsCell.Text("Quantity", bold = true),
            XlsCell.Text("Unit", bold = true),
            XlsCell.Text("Estimated Total ($cur)", bold = true),
            XlsCell.Text("Dates", bold = true),
            XlsCell.Text("Place", bold = true),
            XlsCell.Text("Web Link", bold = true),
            XlsCell.Text("Notes", bold = true)
        )
        payload.budgetItems.forEach { item ->
            rows += listOf(
                XlsCell.Text(item.title),
                XlsCell.Text(item.category.displayName),
                XlsCell.Text(item.subCategory),
                XlsCell.Num(item.unitCost),
                XlsCell.Num(item.quantity),
                XlsCell.Text(item.unitLabel),
                XlsCell.Num(item.estimatedTotal, bold = true),
                XlsCell.Text(formatBudgetDays(payload.tour.startDate, item)),
                XlsCell.Text(item.placeName ?: "-"),
                XlsCell.Text(item.referenceUrl.ifBlank { "-" }),
                XlsCell.Text(item.notes)
            )
        }
        return rows
    }

    private fun writeZipEntry(zip: ZipOutputStream, path: String, content: String) {
        zip.putNextEntry(ZipEntry(path))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun xmlEscape(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    private fun colLetter(colIdx: Int): String {
        var idx = colIdx
        val sb = StringBuilder()
        while (idx >= 0) {
            sb.insert(0, ('A' + (idx % 26)))
            idx = (idx / 26) - 1
        }
        return sb.toString()
    }

    private fun buildWorksheetXml(rows: List<List<XlsCell>>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rIdx, row ->
            val rNum = rIdx + 1
            sb.append("""<row r="$rNum">""")
            row.forEachIndexed { cIdx, cell ->
                val ref = "${colLetter(cIdx)}$rNum"
                when (cell) {
                    is XlsCell.Text -> {
                        val style = if (cell.bold) """ s="1"""" else ""
                        sb.append("""<c r="$ref" t="inlineStr"$style><is><t>${xmlEscape(cell.value)}</t></is></c>""")
                    }
                    is XlsCell.Num -> {
                        val style = if (cell.bold) """ s="1"""" else ""
                        sb.append("""<c r="$ref" t="n"$style><v>${cell.value}</v></c>""")
                    }
                }
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun contentTypesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/worksheets/sheet2.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""

    private fun rootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun workbookXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Budget Summary" sheetId="1" r:id="rId1"/>
    <sheet name="Budget Items" sheetId="2" r:id="rId2"/>
  </sheets>
</workbook>"""

    private fun workbookRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

    private fun stylesXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><name val="Calibri"/></font>
  </fonts>
  <fills count="2">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
  </fills>
  <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0"/>
  </cellXfs>
</styleSheet>"""
}
