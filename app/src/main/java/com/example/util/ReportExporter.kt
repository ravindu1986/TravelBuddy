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
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.domain.model.BudgetEstimateItem
import com.example.domain.model.ChecklistItem
import com.example.domain.model.ChecklistType
import com.example.domain.model.ContributionRecord
import com.example.domain.model.ExpenseDetail
import com.example.domain.model.ItineraryItem
import com.example.domain.model.TourFinancialSummary
import com.example.domain.model.TourSummary
import com.example.domain.model.TripNote
import com.example.domain.model.VisitingPlace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class ExportFormat(
    val extension: String,
    val mimeType: String,
    val label: String
) {
    EXCEL(
        extension = "xlsx",
        mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        label = "Excel (.xlsx)"
    ),
    PDF(
        extension = "pdf",
        mimeType = "application/pdf",
        label = "PDF Document (.pdf)"
    ),
    PNG(
        extension = "png",
        mimeType = "image/png",
        label = "Visual Card (.png)"
    )
}

data class TourReportPayload(
    val tour: TourSummary,
    val places: List<VisitingPlace>,
    val itinerary: List<ItineraryItem> = emptyList(),
    val budgetItems: List<BudgetEstimateItem> = emptyList(),
    val expenses: List<ExpenseDetail>,
    val contributions: List<ContributionRecord>,
    val checklists: List<ChecklistItem>,
    val notes: List<TripNote>,
    val summary: TourFinancialSummary
)

object ReportExporter {

    private fun fmtMoney(symbol: String, value: Double): String {
        val prefix = if (symbol.length > 1) "$symbol " else symbol
        return "$prefix${String.format(Locale.US, "%,.2f", value)}"
    }

    private fun sanitizeFileName(name: String): String {
        return name.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "travel_buddy_report" }
    }

    suspend fun generateReportFile(
        context: Context,
        format: ExportFormat,
        payload: TourReportPayload
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val baseName = "${sanitizeFileName(payload.tour.name)}_report"
        val outFile = File(dir, "$baseName.${format.extension}")
        when (format) {
            ExportFormat.PDF -> writePdf(outFile, payload)
            ExportFormat.PNG -> writePng(outFile, payload)
            ExportFormat.EXCEL -> writeXlsx(outFile, payload)
        }
        outFile
    }

    fun getShareUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun buildShareIntent(context: Context, file: File, format: ExportFormat, tourName: String): Intent {
        val uri = getShareUri(context, file)
        return Intent(Intent.ACTION_SEND).apply {
            type = format.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "$tourName — Travel Buddy Report")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    // -------------------------------------------------------------------------
    // PDF GENERATOR (android.graphics.pdf.PdfDocument)
    // -------------------------------------------------------------------------
    private fun writePdf(file: File, payload: TourReportPayload) {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val contentWidth = pageWidth - margin * 2

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F2744")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 10.5f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0284C7")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 10f
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val positivePaint = Paint(boldBodyPaint).apply { color = Color.parseColor("#059669") }
        val negativePaint = Paint(boldBodyPaint).apply { color = Color.parseColor("#E11D48") }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 1f
        }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F1F5F9")
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = margin

        fun newPage() {
            doc.finishPage(page)
            pageNum++
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            canvas = page.canvas
            y = margin
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - margin) {
                newPage()
            }
        }

        val cur = payload.tour.currencySymbol
        val summary = payload.summary

        // Header
        canvas.drawText("${payload.tour.name} — Tour Report", margin, y + 18f, titlePaint)
        y += 26f
        canvas.drawText(
            "Dates: ${TripDateUtil.formatDateRange(payload.tour.startDate, payload.tour.endDate)}   |   Attendees: ${summary.attendeeLedgers.size}   |   Places: ${payload.places.size}",
            margin,
            y + 10f,
            subtitlePaint
        )
        y += 22f
        canvas.drawLine(margin, y, margin + contentWidth, y, linePaint)
        y += 16f

        // KPI Summary Box
        canvas.drawRoundRect(RectF(margin, y, margin + contentWidth, y + 54f), 8f, 8f, cardPaint)
        canvas.drawText("Total Tour Spend", margin + 14f, y + 20f, subtitlePaint)
        canvas.drawText(fmtMoney(cur, summary.totalSpend), margin + 14f, y + 38f, titlePaint)
        canvas.drawText("Avg / Person", margin + 200f, y + 20f, subtitlePaint)
        canvas.drawText(fmtMoney(cur, summary.perPersonAverage), margin + 200f, y + 38f, titlePaint)
        canvas.drawText("Total Tips", margin + 375f, y + 20f, subtitlePaint)
        canvas.drawText(fmtMoney(cur, summary.totalTips), margin + 375f, y + 38f, titlePaint)
        y += 72f

        // Category Breakdown
        ensureSpace(40f)
        canvas.drawText("Expense Breakdown by Category", margin, y, sectionPaint)
        y += 16f
        summary.categoryBreakdowns.forEach { cat ->
            ensureSpace(18f)
            canvas.drawText(cat.category.displayName, margin, y, boldBodyPaint)
            canvas.drawText(
                "${fmtMoney(cur, cat.totalAmount)} (${(cat.percentage * 100).toInt()}%)",
                margin + 260f,
                y,
                bodyPaint
            )
            y += 16f
        }
        y += 10f

        if (summary.estimateComparisons.isNotEmpty() && summary.totalEstimatedCost > 0.0) {
            ensureSpace(56f)
            canvas.drawText(
                "Estimated vs Actual Comparison (Est. ${fmtMoney(cur, summary.totalEstimatedCost)} | Per Person Est. ${fmtMoney(cur, summary.perPersonEstimatedCost)})",
                margin,
                y,
                sectionPaint
            )
            y += 16f
            canvas.drawText("Category / Subcategory", margin, y, boldBodyPaint)
            canvas.drawText("Estimated", margin + 170f, y, boldBodyPaint)
            canvas.drawText("Actual", margin + 290f, y, boldBodyPaint)
            canvas.drawText("Variance", margin + 400f, y, boldBodyPaint)
            y += 6f
            canvas.drawLine(margin, y, margin + contentWidth, y, linePaint)
            y += 14f

            summary.estimateComparisons.forEach { comp ->
                ensureSpace(18f)
                canvas.drawText(comp.category.displayName, margin, y, boldBodyPaint)
                canvas.drawText(fmtMoney(cur, comp.estimatedAmount), margin + 170f, y, bodyPaint)
                canvas.drawText(fmtMoney(cur, comp.actualAmount), margin + 290f, y, bodyPaint)
                val vLabel = when {
                    comp.estimatedAmount <= 0.0 -> "Unbudgeted"
                    comp.difference > 0.01 -> "+${fmtMoney(cur, comp.difference)} Over"
                    comp.difference < -0.01 -> "-${fmtMoney(cur, -comp.difference)} Under"
                    else -> "On Budget"
                }
                val vPaint = when {
                    comp.estimatedAmount <= 0.0 -> bodyPaint
                    comp.difference > 0.01 -> negativePaint
                    else -> positivePaint
                }
                canvas.drawText(vLabel, margin + 400f, y, vPaint)
                y += 15f

                comp.subCategoryComparisons.forEach { subComp ->
                    ensureSpace(15f)
                    canvas.drawText("  - ${subComp.subCategory}", margin, y, subtitlePaint)
                    canvas.drawText(fmtMoney(cur, subComp.estimatedAmount), margin + 170f, y, subtitlePaint)
                    canvas.drawText(fmtMoney(cur, subComp.actualAmount), margin + 290f, y, subtitlePaint)
                    val sLabel = when {
                        subComp.estimatedAmount <= 0.0 -> "Unbudgeted"
                        subComp.difference > 0.01 -> "+${fmtMoney(cur, subComp.difference)} Over"
                        subComp.difference < -0.01 -> "-${fmtMoney(cur, -subComp.difference)} Under"
                        else -> "On Budget"
                    }
                    canvas.drawText(sLabel, margin + 400f, y, subtitlePaint)
                    y += 14f
                }
            }
            y += 10f
        }

        if (payload.budgetItems.isNotEmpty()) {
            ensureSpace(44f)
            canvas.drawText("Detailed Budget Estimate Breakdown", margin, y, sectionPaint)
            y += 16f
            payload.budgetItems.forEach { item ->
                ensureSpace(28f)
                val days = item.effectiveDayOffsets
                val dayPart = if (days.isNotEmpty()) " | ${TripDateUtil.formatDayLabels(payload.tour.startDate, days)}" else ""
                val placePart = item.placeName?.let { " | $it" }.orEmpty()
                val qtyStr = if (item.quantity % 1.0 == 0.0) item.quantity.toInt().toString() else String.format(Locale.US, "%.1f", item.quantity)
                canvas.drawText(
                    "${item.title} [${item.category.displayName} / ${item.subCategory}]",
                    margin,
                    y,
                    boldBodyPaint
                )
                canvas.drawText(fmtMoney(cur, item.estimatedTotal), margin + 440f, y, boldBodyPaint)
                y += 13f
                canvas.drawText(
                    "${fmtMoney(cur, item.unitCost)} x $qtyStr ${item.unitLabel}$dayPart$placePart",
                    margin + 8f,
                    y,
                    subtitlePaint
                )
                y += 14f
                if (item.referenceUrl.isNotBlank()) {
                    canvas.drawText("Link: ${item.referenceUrl}", margin + 8f, y, subtitlePaint)
                    y += 13f
                }
            }
            y += 8f
        }

        // Attendee Balances
        ensureSpace(50f)
        canvas.drawText("Attendee Contributions & Cost Split", margin, y, sectionPaint)
        y += 16f
        canvas.drawText("Attendee", margin, y, boldBodyPaint)
        canvas.drawText("Contributed", margin + 160f, y, boldBodyPaint)
        canvas.drawText("Fair Share", margin + 275f, y, boldBodyPaint)
        canvas.drawText("Net Balance", margin + 390f, y, boldBodyPaint)
        y += 6f
        canvas.drawLine(margin, y, margin + contentWidth, y, linePaint)
        y += 14f

        summary.attendeeLedgers.forEach { ledger ->
            ensureSpace(18f)
            canvas.drawText(ledger.attendee.name.take(22), margin, y, bodyPaint)
            canvas.drawText(fmtMoney(cur, ledger.totalContributed), margin + 160f, y, bodyPaint)
            canvas.drawText(fmtMoney(cur, ledger.totalFairShare), margin + 275f, y, bodyPaint)
            val netLabel = when {
                ledger.netBalance > 0.01 -> "+${fmtMoney(cur, ledger.netBalance)} (Gets back)"
                ledger.netBalance < -0.01 -> "-${fmtMoney(cur, -ledger.netBalance)} (Owes)"
                else -> "Settled"
            }
            val p = when {
                ledger.netBalance > 0.01 -> positivePaint
                ledger.netBalance < -0.01 -> negativePaint
                else -> bodyPaint
            }
            canvas.drawText(netLabel, margin + 390f, y, p)
            y += 16f
        }
        y += 12f

        // Settlements
        if (summary.settlements.isNotEmpty()) {
            ensureSpace(40f)
            canvas.drawText("Recommended Settlement Plan", margin, y, sectionPaint)
            y += 16f
            summary.settlements.forEach { s ->
                ensureSpace(16f)
                canvas.drawText(
                    "• ${s.fromAttendee.name} pays ${s.toAttendee.name}: ${fmtMoney(cur, s.amount)}",
                    margin + 8f,
                    y,
                    boldBodyPaint
                )
                y += 15f
            }
            y += 12f
        }

        // Expense Ledger
        ensureSpace(44f)
        canvas.drawText("Itemized Expenses", margin, y, sectionPaint)
        y += 16f
        payload.expenses.forEach { exp ->
            ensureSpace(32f)
            val dayStr = TripDateUtil.formatDayLabels(payload.tour.startDate, exp.effectiveDayOffsets)
            val payerStr = if (exp.paidFromPool) "Shared Pool"
            else exp.payers.joinToString(", ") { "${it.attendeeName} (${fmtMoney(cur, it.amountPaid)})" }
            canvas.drawText(
                "$dayStr • ${exp.title} [${exp.category.displayName} / ${exp.subCategory}]",
                margin,
                y,
                boldBodyPaint
            )
            canvas.drawText(fmtMoney(cur, exp.totalAmount), margin + 440f, y, boldBodyPaint)
            y += 13f
            val tipNote = if (exp.tipAmount > 0.0) "   |   Tip: ${fmtMoney(cur, exp.tipAmount)}" else ""
            canvas.drawText(
                "Paid by: $payerStr   |   Split among ${exp.shares.size} attendees$tipNote",
                margin + 8f,
                y,
                subtitlePaint
            )
            y += 14f
            if (exp.referenceUrl.isNotBlank()) {
                canvas.drawText("Link: ${exp.referenceUrl}", margin + 8f, y, subtitlePaint)
                y += 14f
            }
        }

        // Checklists & Notes summary
        if (payload.checklists.isNotEmpty()) {
            y += 8f
            ensureSpace(36f)
            canvas.drawText("To-Do & Shopping Checklists", margin, y, sectionPaint)
            y += 16f
            payload.checklists.forEach { item ->
                ensureSpace(16f)
                val box = if (item.isCompleted) "[x]" else "[ ]"
                val qty = if (item.quantity.isNotBlank()) " (${item.quantity})" else ""
                canvas.drawText(
                    "$box [${item.type.displayName}] ${item.title}$qty",
                    margin,
                    y,
                    bodyPaint
                )
                y += 14f
            }
        }

        if (payload.notes.isNotEmpty()) {
            y += 8f
            ensureSpace(36f)
            canvas.drawText("Tour Notes", margin, y, sectionPaint)
            y += 16f
            payload.notes.forEach { note ->
                ensureSpace(28f)
                canvas.drawText("• ${note.title}", margin, y, boldBodyPaint)
                y += 13f
                canvas.drawText(note.content.take(100), margin + 10f, y, subtitlePaint)
                y += 16f
            }
        }

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
    }

    // -------------------------------------------------------------------------
    // PNG VISUAL INFOGRAPHIC GENERATOR
    // -------------------------------------------------------------------------
    private fun writePng(file: File, payload: TourReportPayload) {
        val width = 1080
        val ledgerCount = payload.summary.attendeeLedgers.size.coerceAtLeast(1)
        val catCount = payload.summary.categoryBreakdowns.size.coerceAtLeast(1)
        val settleCount = payload.summary.settlements.size
        val height = (620 + catCount * 64 + ledgerCount * 76 + settleCount * 52).coerceIn(1100, 2800)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Deep twilight ocean gradient backdrop
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.parseColor("#091526"),
                    Color.parseColor("#0F2744"),
                    Color.parseColor("#133A5C")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle luminous aurora orbs
        val orbPaint1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(48, 56, 189, 248)
        }
        canvas.drawCircle(width * 0.85f, 160f, 240f, orbPaint1)
        val orbPaint2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, 52, 211, 153)
        }
        canvas.drawCircle(140f, height * 0.65f, 260f, orbPaint2)

        val glassFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(34, 255, 255, 255)
        }
        val glassBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(80, 255, 255, 255)
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#BAE6FD")
            textSize = 24f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#38BDF8")
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 24f
        }
        val boldValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val cur = payload.tour.currencySymbol
        val summary = payload.summary
        val pad = 48f
        var y = 64f

        canvas.drawText("TRIP BUDDY • TOUR REPORT", pad, y, subPaint)
        y += 54f
        canvas.drawText(payload.tour.name, pad, y, titlePaint)
        y += 38f
        canvas.drawText(
            TripDateUtil.formatDateRange(payload.tour.startDate, payload.tour.endDate),
            pad,
            y,
            subPaint
        )
        y += 40f

        // Hero KPI Frosted Panel
        val hasEst = summary.totalEstimatedCost > 0.0
        val kpiHeight = if (hasEst) 182f else 148f
        val kpiRect = RectF(pad, y, width - pad, y + kpiHeight)
        canvas.drawRoundRect(kpiRect, 28f, 28f, glassFill)
        canvas.drawRoundRect(kpiRect, 28f, 28f, glassBorder)
        canvas.drawText("TOTAL TOUR SPEND", pad + 32f, y + 48f, subPaint)
        canvas.drawText(fmtMoney(cur, summary.totalSpend), pad + 32f, y + 108f, titlePaint)
        canvas.drawText("AVG / PERSON", width / 2f + 20f, y + 48f, subPaint)
        canvas.drawText(fmtMoney(cur, summary.perPersonAverage), width / 2f + 20f, y + 108f, titlePaint)
        if (hasEst) {
            val diff = summary.totalSpend - summary.totalEstimatedCost
            val statusStr = if (diff > 0.01) "+${fmtMoney(cur, diff)} over est." else "${fmtMoney(cur, -diff)} under est."
            canvas.drawText(
                "ESTIMATE: ${fmtMoney(cur, summary.totalEstimatedCost)}   •   $statusStr",
                pad + 32f,
                y + 154f,
                subPaint
            )
        }
        y += kpiHeight + 32f

        // Category Breakdown Glass Panel
        val catHeight = 96f + catCount * 62f
        val catRect = RectF(pad, y, width - pad, y + catHeight)
        canvas.drawRoundRect(catRect, 28f, 28f, glassFill)
        canvas.drawRoundRect(catRect, 28f, 28f, glassBorder)
        canvas.drawText("CATEGORY BREAKDOWN", pad + 28f, y + 48f, sectionPaint)

        val barBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(40, 255, 255, 255) }
        val barColors = listOf("#38BDF8", "#34D399", "#FBBF24", "#FB7185", "#A78BFA", "#A3E635", "#2DD4BF")
        var cy = y + 92f
        summary.categoryBreakdowns.forEachIndexed { idx, cat ->
            canvas.drawText(cat.category.displayName, pad + 28f, cy, labelPaint)
            val rightText = "${fmtMoney(cur, cat.totalAmount)} (${(cat.percentage * 100).toInt()}%)"
            val tw = boldValPaint.measureText(rightText)
            canvas.drawText(rightText, width - pad - 28f - tw, cy, boldValPaint)
            val barRect = RectF(pad + 28f, cy + 12f, width - pad - 28f, cy + 26f)
            canvas.drawRoundRect(barRect, 8f, 8f, barBgPaint)
            val fillWidth = (barRect.width() * cat.percentage).coerceAtLeast(12f)
            val barFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(barColors[idx % barColors.size])
            }
            canvas.drawRoundRect(
                RectF(barRect.left, barRect.top, barRect.left + fillWidth, barRect.bottom),
                8f,
                8f,
                barFill
            )
            cy += 62f
        }
        y += catHeight + 28f

        // Attendee Balances Glass Panel
        val ledHeight = 96f + ledgerCount * 72f
        val ledRect = RectF(pad, y, width - pad, y + ledHeight)
        canvas.drawRoundRect(ledRect, 28f, 28f, glassFill)
        canvas.drawRoundRect(ledRect, 28f, 28f, glassBorder)
        canvas.drawText("ATTENDEE LEDGER & NET SPLIT", pad + 28f, y + 48f, sectionPaint)

        var ly = y + 98f
        summary.attendeeLedgers.forEach { ledger ->
            canvas.drawText(ledger.attendee.name, pad + 28f, ly, boldValPaint)
            canvas.drawText(
                "Paid ${fmtMoney(cur, ledger.totalContributed)}  •  Share ${fmtMoney(cur, ledger.totalFairShare)}",
                pad + 28f,
                ly + 28f,
                subPaint
            )
            val netText = when {
                ledger.netBalance > 0.01 -> "+${fmtMoney(cur, ledger.netBalance)}"
                ledger.netBalance < -0.01 -> "-${fmtMoney(cur, -ledger.netBalance)}"
                else -> "Settled"
            }
            val netPaint = Paint(boldValPaint).apply {
                color = when {
                    ledger.netBalance > 0.01 -> Color.parseColor("#34D399")
                    ledger.netBalance < -0.01 -> Color.parseColor("#FB7185")
                    else -> Color.parseColor("#BAE6FD")
                }
            }
            val ntw = netPaint.measureText(netText)
            canvas.drawText(netText, width - pad - 28f - ntw, ly + 10f, netPaint)
            ly += 72f
        }
        y += ledHeight + 28f

        // Settlements Panel
        if (summary.settlements.isNotEmpty()) {
            val sHeight = 84f + settleCount * 48f
            val sRect = RectF(pad, y, width - pad, y + sHeight)
            canvas.drawRoundRect(sRect, 28f, 28f, glassFill)
            canvas.drawRoundRect(sRect, 28f, 28f, glassBorder)
            canvas.drawText("SETTLEMENT TRANSFERS", pad + 28f, y + 46f, sectionPaint)
            var sy = y + 90f
            summary.settlements.forEach { tr ->
                canvas.drawText(
                    "${tr.fromAttendee.name}  →  ${tr.toAttendee.name}   ${fmtMoney(cur, tr.amount)}",
                    pad + 28f,
                    sy,
                    boldValPaint
                )
                sy += 48f
            }
        }

        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()
    }

    // -------------------------------------------------------------------------
    // REAL OOXML EXCEL (.xlsx) GENERATOR (Multi-sheet Workbook)
    // -------------------------------------------------------------------------
    private fun writeXlsx(file: File, payload: TourReportPayload) {
        val summaryRows = buildSummarySheetRows(payload)
        val expenseRows = buildExpensesSheetRows(payload)
        val extraRows = buildExtraSheetRows(payload)

        ZipOutputStream(FileOutputStream(file)).use { zip ->
            writeZipEntry(zip, "[Content_Types].xml", contentTypesXml())
            writeZipEntry(zip, "_rels/.rels", rootRelsXml())
            writeZipEntry(zip, "xl/workbook.xml", workbookXml())
            writeZipEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelsXml())
            writeZipEntry(zip, "xl/styles.xml", stylesXml())
            writeZipEntry(zip, "xl/worksheets/sheet1.xml", buildWorksheetXml(summaryRows))
            writeZipEntry(zip, "xl/worksheets/sheet2.xml", buildWorksheetXml(expenseRows))
            writeZipEntry(zip, "xl/worksheets/sheet3.xml", buildWorksheetXml(extraRows))
        }
    }

    private sealed interface XlsCell {
        data class Text(val value: String, val bold: Boolean = false) : XlsCell
        data class Num(val value: Double, val bold: Boolean = false) : XlsCell
    }

    private fun buildSummarySheetRows(payload: TourReportPayload): List<List<XlsCell>> {
        val rows = mutableListOf<List<XlsCell>>()
        val s = payload.summary
        val cur = payload.tour.currencySymbol

        rows += listOf(XlsCell.Text("Travel Buddy — Tour Summary", bold = true))
        rows += listOf(XlsCell.Text("Tour Name"), XlsCell.Text(payload.tour.name, bold = true))
        rows += listOf(
            XlsCell.Text("Dates"),
            XlsCell.Text("${payload.tour.startDate} to ${payload.tour.endDate}")
        )
        rows += listOf(XlsCell.Text("Currency"), XlsCell.Text(cur))
        rows += listOf(XlsCell.Text("Total Tour Spend", bold = true), XlsCell.Num(s.totalSpend, bold = true))
        rows += listOf(XlsCell.Text("Total Estimated Cost"), XlsCell.Num(s.totalEstimatedCost))
        rows += listOf(XlsCell.Text("Per-Person Estimated Cost"), XlsCell.Num(s.perPersonEstimatedCost))
        rows += listOf(XlsCell.Text("Average Per Person (Actual)"), XlsCell.Num(s.perPersonAverage))
        rows.add(emptyList())

        rows += listOf(
            XlsCell.Text("Category / Subcategory Breakdown & Estimate Comparison", bold = true),
            XlsCell.Text("Estimated ($cur)", bold = true),
            XlsCell.Text("Actual ($cur)", bold = true),
            XlsCell.Text("Variance ($cur)", bold = true)
        )
        s.estimateComparisons.forEach { comp ->
            rows += listOf(
                XlsCell.Text(comp.category.displayName, bold = true),
                XlsCell.Num(comp.estimatedAmount, bold = true),
                XlsCell.Num(comp.actualAmount, bold = true),
                XlsCell.Num(comp.difference, bold = true)
            )
            comp.subCategoryComparisons.forEach { subComp ->
                rows += listOf(
                    XlsCell.Text("  • ${subComp.subCategory}"),
                    XlsCell.Num(subComp.estimatedAmount),
                    XlsCell.Num(subComp.actualAmount),
                    XlsCell.Num(subComp.difference)
                )
            }
        }
        rows.add(emptyList())

        rows += listOf(
            XlsCell.Text("Attendee", bold = true),
            XlsCell.Text("Direct Paid ($cur)", bold = true),
            XlsCell.Text("Pool Deposit ($cur)", bold = true),
            XlsCell.Text("Transfers Net ($cur)", bold = true),
            XlsCell.Text("Total Contributed ($cur)", bold = true),
            XlsCell.Text("Fair Share ($cur)", bold = true),
            XlsCell.Text("Net Balance ($cur)", bold = true)
        )
        s.attendeeLedgers.forEach { led ->
            rows += listOf(
                XlsCell.Text(led.attendee.name, bold = true),
                XlsCell.Num(led.directExpensePaid),
                XlsCell.Num(led.poolDeposits),
                XlsCell.Num(led.transfersSent - led.transfersReceived),
                XlsCell.Num(led.totalContributed),
                XlsCell.Num(led.totalFairShare),
                XlsCell.Num(led.netBalance, bold = true)
            )
        }
        rows.add(emptyList())

        rows += listOf(
            XlsCell.Text("Settlement From", bold = true),
            XlsCell.Text("Pays To", bold = true),
            XlsCell.Text("Amount ($cur)", bold = true)
        )
        s.settlements.forEach { tr ->
            rows += listOf(
                XlsCell.Text(tr.fromAttendee.name),
                XlsCell.Text(tr.toAttendee.name),
                XlsCell.Num(tr.amount, bold = true)
            )
        }
        return rows
    }

    private fun buildExpensesSheetRows(payload: TourReportPayload): List<List<XlsCell>> {
        val rows = mutableListOf<List<XlsCell>>()
        val cur = payload.tour.currencySymbol
        rows += listOf(
            XlsCell.Text("Day", bold = true),
            XlsCell.Text("Date", bold = true),
            XlsCell.Text("Place", bold = true),
            XlsCell.Text("Expense Title", bold = true),
            XlsCell.Text("Category", bold = true),
            XlsCell.Text("Subcategory", bold = true),
            XlsCell.Text("Tip ($cur)", bold = true),
            XlsCell.Text("Total Amount ($cur)", bold = true),
            XlsCell.Text("Paid By", bold = true),
            XlsCell.Text("Shared Among", bold = true),
            XlsCell.Text("Receipt Attached", bold = true),
            XlsCell.Text("Web Link", bold = true),
            XlsCell.Text("Notes", bold = true)
        )
        payload.expenses.forEach { exp ->
            val daysList = exp.effectiveDayOffsets
            val dateIso = TripDateUtil.formatIsoDatesList(payload.tour.startDate, daysList)
            val dayLabel = if (daysList.size == 1) "Day ${daysList.first() + 1}"
            else "Days ${daysList.joinToString(", ") { "${it + 1}" }}"
            val paidBy = if (exp.paidFromPool) "Shared Pool"
            else exp.payers.joinToString("; ") { "${it.attendeeName}: ${it.amountPaid}" }
            val sharedAmong = exp.shares.joinToString("; ") { "${it.attendeeName}: ${it.shareAmount}" }
            rows += listOf(
                XlsCell.Text(dayLabel),
                XlsCell.Text(dateIso),
                XlsCell.Text(exp.placeName ?: "-"),
                XlsCell.Text(exp.title),
                XlsCell.Text(exp.category.displayName),
                XlsCell.Text(exp.subCategory),
                XlsCell.Num(exp.tipAmount),
                XlsCell.Num(exp.totalAmount),
                XlsCell.Text(paidBy),
                XlsCell.Text(sharedAmong),
                XlsCell.Text(if (!exp.receiptPhotoPath.isNullOrBlank()) "Yes" else "No"),
                XlsCell.Text(exp.referenceUrl.ifBlank { "-" }),
                XlsCell.Text(exp.notes)
            )
        }
        return rows
    }

    private fun buildExtraSheetRows(payload: TourReportPayload): List<List<XlsCell>> {
        val rows = mutableListOf<List<XlsCell>>()
        val cur = payload.tour.currencySymbol
        rows += listOf(
            XlsCell.Text("Visiting Places", bold = true),
            XlsCell.Text("Relative Days", bold = true),
            XlsCell.Text("Notes", bold = true)
        )
        payload.places.forEach { p ->
            rows += listOf(
                XlsCell.Text(p.name),
                XlsCell.Text("Day ${p.startDayOffset + 1} – Day ${p.endDayOffset + 1}"),
                XlsCell.Text(p.notes)
            )
        }
        rows.add(emptyList())

        if (payload.itinerary.isNotEmpty()) {
            rows += listOf(
                XlsCell.Text("Itinerary Day", bold = true),
                XlsCell.Text("Time", bold = true),
                XlsCell.Text("Activity / Stop", bold = true),
                XlsCell.Text("Place", bold = true),
                XlsCell.Text("Notes", bold = true)
            )
            payload.itinerary.forEach { item ->
                rows += listOf(
                    XlsCell.Text("Day ${item.dayOffset + 1}"),
                    XlsCell.Text(item.timeLabel.ifBlank { "-" }),
                    XlsCell.Text(item.title),
                    XlsCell.Text(item.placeName ?: "-"),
                    XlsCell.Text(item.notes)
                )
            }
            rows.add(emptyList())
        }

        if (payload.budgetItems.isNotEmpty()) {
            rows += listOf(
                XlsCell.Text("Budget Category", bold = true),
                XlsCell.Text("Subcategory", bold = true),
                XlsCell.Text("Item Title", bold = true),
                XlsCell.Text("Unit Cost ($cur)", bold = true),
                XlsCell.Text("Quantity", bold = true),
                XlsCell.Text("Unit", bold = true),
                XlsCell.Text("Estimated Total ($cur)", bold = true),
                XlsCell.Text("Day", bold = true),
                XlsCell.Text("Place", bold = true),
                XlsCell.Text("Web Link", bold = true),
                XlsCell.Text("Notes", bold = true)
            )
            payload.budgetItems.forEach { b ->
                rows += listOf(
                    XlsCell.Text(b.category.displayName),
                    XlsCell.Text(b.subCategory),
                    XlsCell.Text(b.title),
                    XlsCell.Num(b.unitCost),
                    XlsCell.Num(b.quantity),
                    XlsCell.Text(b.unitLabel),
                    XlsCell.Num(b.estimatedTotal, bold = true),
                    XlsCell.Text(
                        b.effectiveDayOffsets.takeIf { it.isNotEmpty() }
                            ?.let { TripDateUtil.formatDayLabels(payload.tour.startDate, it) }
                            ?: "Any"
                    ),
                    XlsCell.Text(b.placeName ?: "-"),
                    XlsCell.Text(b.referenceUrl.ifBlank { "-" }),
                    XlsCell.Text(b.notes)
                )
            }
            rows.add(emptyList())
        }

        rows += listOf(
            XlsCell.Text("Checklist Type", bold = true),
            XlsCell.Text("Item", bold = true),
            XlsCell.Text("Tag", bold = true),
            XlsCell.Text("Quantity", bold = true),
            XlsCell.Text("Assigned To", bold = true),
            XlsCell.Text("Status", bold = true)
        )
        payload.checklists.forEach { c ->
            rows += listOf(
                XlsCell.Text(c.type.displayName),
                XlsCell.Text(c.title),
                XlsCell.Text(c.categoryTag),
                XlsCell.Text(c.quantity.ifBlank { "-" }),
                XlsCell.Text(c.assignedAttendeeName ?: "Anyone"),
                XlsCell.Text(if (c.isCompleted) "Done" else "Pending")
            )
        }
        rows.add(emptyList())

        rows += listOf(
            XlsCell.Text("Payment History From", bold = true),
            XlsCell.Text("To / Pool", bold = true),
            XlsCell.Text("Amount ($cur)", bold = true),
            XlsCell.Text("Note", bold = true)
        )
        payload.contributions.forEach { tr ->
            rows += listOf(
                XlsCell.Text(tr.fromAttendeeName),
                XlsCell.Text(tr.toAttendeeName ?: "Shared Tour Pool"),
                XlsCell.Num(tr.amount),
                XlsCell.Text(tr.note)
            )
        }
        rows.add(emptyList())

        rows += listOf(XlsCell.Text("Note Title", bold = true), XlsCell.Text("Note Content", bold = true))
        payload.notes.forEach { n ->
            rows += listOf(XlsCell.Text(n.title), XlsCell.Text(n.content))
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
  <Override PartName="/xl/worksheets/sheet3.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""

    private fun rootRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

    private fun workbookXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Summary &amp; Balances" sheetId="1" r:id="rId1"/>
    <sheet name="Expenses" sheetId="2" r:id="rId2"/>
    <sheet name="Places Checklists Notes" sheetId="3" r:id="rId3"/>
  </sheets>
</workbook>"""

    private fun workbookRelsXml(): String = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet2.xml"/>
  <Relationship Id="rId3" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet3.xml"/>
  <Relationship Id="rId4" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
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
