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

    suspend fun generateBudgetReportFiles(
        context: Context,
        format: ExportFormat,
        payload: BudgetReportPayload
    ): List<File> = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val baseName = "${sanitizeFileName(payload.tour.name)}_budget_report"
        if (format == ExportFormat.PNG) {
            return@withContext writePngPages(dir, baseName, payload)
        }
        val outFile = File(dir, "$baseName.${format.extension}")
        when (format) {
            ExportFormat.PDF -> writePdf(outFile, payload)
            ExportFormat.WORD -> writeDocx(outFile, payload)
            ExportFormat.EXCEL -> writeXlsx(outFile, payload)
            ExportFormat.PNG -> Unit
        }
        listOf(outFile)
    }

    fun buildShareIntent(
        context: Context,
        files: List<File>,
        format: ExportFormat,
        tourName: String
    ): Intent {
        return OfficeDocBuilder.buildShareIntent(
            context = context,
            files = files,
            mimeType = format.mimeType,
            subject = "$tourName — Budget Report"
        )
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
    // MULTI-PAGE PNG VISUAL CARD GENERATOR (All categories & items)
    // -------------------------------------------------------------------------
    private fun writePngPages(dir: File, baseName: String, payload: BudgetReportPayload): List<File> {
        val s = payload.summary
        val cur = payload.tour.currencySymbol
        val card = OfficeDocBuilder.PagedCardCanvas(
            dir = dir,
            baseName = baseName,
            eyebrow = "TRAVEL BUDDY • BUDGET REPORT",
            title = payload.tour.name,
            subtitle = "${TripDateUtil.formatDateRange(payload.tour.startDate, payload.tour.endDate)}  •  ${payload.attendeeCount} attendees  •  ${varianceLabel(cur, s.totalEstimatedCost, s.totalSpend)}",
            footerLabel = "Travel Buddy • Budget Report"
        )

        card.drawKpiGrid(
            listOf(
                Triple("Planned Estimate", fmtMoney(cur, s.totalEstimatedCost), "${fmtMoney(cur, s.perPersonEstimatedCost)} / share"),
                Triple("Actual Spend", fmtMoney(cur, s.totalSpend), "${fmtMoney(cur, s.perPersonAverage)} / share")
            ),
            columns = 2
        )

        card.drawSectionTitle("Category Comparison (${s.estimateComparisons.size})")
        if (s.estimateComparisons.isEmpty()) {
            card.drawEmptyMessage("No estimates or expenses logged yet.")
        } else {
            s.estimateComparisons.forEach { comp ->
                val diffColor = if (comp.difference > 0.01) Color.parseColor("#FB7185") else Color.parseColor("#34D399")
                val diffText = when {
                    comp.difference > 0.01 -> "+${fmtMoney(cur, comp.difference)}"
                    comp.difference < -0.01 -> "-${fmtMoney(cur, -comp.difference)}"
                    else -> "On budget"
                }
                card.drawDetailRow(
                    titleText = comp.category.displayName,
                    subText = "Est ${fmtMoney(cur, comp.estimatedAmount)}  •  Actual ${fmtMoney(cur, comp.actualAmount)}",
                    rightText = diffText,
                    rightColor = diffColor,
                    accentHex = if (comp.difference > 0.01) "#FB7185" else "#34D399"
                )
                comp.subCategoryComparisons.forEach { sub ->
                    card.drawDetailRow(
                        titleText = "  • ${sub.subCategory}",
                        subText = "Est ${fmtMoney(cur, sub.estimatedAmount)}  •  Actual ${fmtMoney(cur, sub.actualAmount)}",
                        rightText = fmtMoney(cur, sub.difference),
                        rightColor = Color.parseColor("#BAE6FD")
                    )
                }
            }
        }

        card.drawSpacer(10f)
        card.drawSectionTitle("All Planned Budget Items (${payload.budgetItems.size})")
        if (payload.budgetItems.isEmpty()) {
            card.drawEmptyMessage("No itemized budget entries added yet.")
        } else {
            payload.budgetItems.forEach { item ->
                val daysText = formatBudgetDays(payload.tour.startDate, item)
                val sub = buildString {
                    append("${item.category.displayName} • ${item.subCategory}  •  ${formatQty(item.quantity)} ${item.unitLabel} × ${fmtMoney(cur, item.unitCost)}  •  $daysText")
                    if (!item.placeName.isNullOrBlank()) append("  •  ${item.placeName}")
                    if (item.notes.isNotBlank()) append("\n${item.notes}")
                }
                card.drawDetailRow(
                    titleText = item.title,
                    subText = sub,
                    rightText = fmtMoney(cur, item.estimatedTotal),
                    rightColor = Color.parseColor("#FBBF24"),
                    accentHex = "#38BDF8"
                )
            }
        }

        return card.finish()
    }

    // -------------------------------------------------------------------------
    // WORD (.docx) GENERATOR
    // -------------------------------------------------------------------------
    private fun writeDocx(file: File, payload: BudgetReportPayload) {
        val cur = payload.tour.currencySymbol
        val s = payload.summary
        val blocks = mutableListOf<OfficeDocBuilder.DocBlock>()

        blocks += OfficeDocBuilder.DocBlock.Title("${payload.tour.name} — Budget Report")
        blocks += OfficeDocBuilder.DocBlock.Subtitle(
            "${TripDateUtil.formatDateRange(payload.tour.startDate, payload.tour.endDate)}  •  ${payload.attendeeCount} attendees  •  ${varianceLabel(cur, s.totalEstimatedCost, s.totalSpend)}"
        )
        blocks += OfficeDocBuilder.DocBlock.Heading("Summary")
        blocks += OfficeDocBuilder.DocBlock.Table(
            headers = listOf("Metric", "Value ($cur)"),
            rows = listOf(
                listOf("Planned Estimate", fmtMoney(cur, s.totalEstimatedCost)),
                listOf("Planned per Share", fmtMoney(cur, s.perPersonEstimatedCost)),
                listOf("Actual Spend", fmtMoney(cur, s.totalSpend)),
                listOf("Actual per Share", fmtMoney(cur, s.perPersonAverage)),
                listOf("Variance (Act - Est)", fmtMoney(cur, s.totalSpend - s.totalEstimatedCost))
            )
        )

        if (s.estimateComparisons.isNotEmpty()) {
            blocks += OfficeDocBuilder.DocBlock.Heading("Category Comparison")
            blocks += OfficeDocBuilder.DocBlock.Table(
                headers = listOf("Category", "Estimated ($cur)", "Actual ($cur)", "Variance ($cur)"),
                rows = s.estimateComparisons.map { comp ->
                    listOf(
                        comp.category.displayName,
                        fmtMoney(cur, comp.estimatedAmount),
                        fmtMoney(cur, comp.actualAmount),
                        fmtMoney(cur, comp.difference)
                    )
                }
            )
        }

        blocks += OfficeDocBuilder.DocBlock.Heading("Planned Budget Items (${payload.budgetItems.size})")
        if (payload.budgetItems.isEmpty()) {
            blocks += OfficeDocBuilder.DocBlock.Paragraph("No itemized budget entries added yet.", colorHex = "64748B")
        } else {
            blocks += OfficeDocBuilder.DocBlock.Table(
                headers = listOf("Item", "Category", "Qty × Unit", "Days", "Total ($cur)"),
                rows = payload.budgetItems.map { item ->
                    listOf(
                        item.title,
                        "${item.category.displayName} (${item.subCategory})",
                        "${formatQty(item.quantity)} ${item.unitLabel} × ${fmtMoney(cur, item.unitCost)}",
                        formatBudgetDays(payload.tour.startDate, item),
                        fmtMoney(cur, item.estimatedTotal)
                    )
                }
            )
        }
        OfficeDocBuilder.writeDocxDocument(file, blocks)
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
