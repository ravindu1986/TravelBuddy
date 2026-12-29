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

import com.example.domain.model.formatShareWeight
import com.example.util.OfficeDocBuilder.DocBlock
import com.example.util.OfficeDocBuilder.PagedCardCanvas
import kotlin.math.abs

enum class ExportFormat(
    val extension: String,
    val mimeType: String,
    val label: String
) {
    PDF(
        extension = "pdf",
        mimeType = "application/pdf",
        label = "PDF Document (.pdf)"
    ),
    WORD(
        extension = "docx",
        mimeType = "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        label = "Word (.docx)"
    ),
    EXCEL(
        extension = "xlsx",
        mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        label = "Excel (.xlsx)"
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
        return OfficeDocBuilder.sanitizeFileName(name, "travel_buddy_report")
    }

    suspend fun generateReportFiles(
        context: Context,
        format: ExportFormat,
        payload: TourReportPayload
    ): List<File> = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val baseName = "${sanitizeFileName(payload.tour.name)}_report"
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

    fun getShareUri(context: Context, file: File): Uri {
        return OfficeDocBuilder.getShareUri(context, file)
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
            subject = "$tourName — Travel Buddy Report"
        )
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
    // FULL MULTI-PAGE PNG VISUAL REPORT GENERATOR (1080 × 1520 pages)
    // -------------------------------------------------------------------------
    private fun writePngPages(dir: File, baseName: String, payload: TourReportPayload): List<File> {
        val cur = payload.tour.currencySymbol
        val summary = payload.summary
        val routeLine = buildString {
            append(TripDateUtil.formatDateRange(payload.tour.startDate, payload.tour.endDate))
            if (payload.tour.startingPoint.isNotBlank() || payload.tour.endingPoint.isNotBlank()) {
                append("  •  ${payload.tour.startingPoint.ifBlank { "Start" }} → ${payload.tour.endingPoint.ifBlank { "End" }}")
            }
        }
        val card = PagedCardCanvas(
            dir = dir,
            baseName = baseName,
            eyebrow = "TRAVEL BUDDY • TOUR REPORT",
            title = payload.tour.name,
            subtitle = routeLine,
            footerLabel = "Travel Buddy • Tour Report"
        )

        val kpis = buildList {
            add(Triple("Total Tour Spend", fmtMoney(cur, summary.totalSpend), "${payload.expenses.size} expenses logged"))
            add(Triple("Avg / Share", fmtMoney(cur, summary.perPersonAverage), "${summary.attendeeLedgers.size} attendees"))
            if (summary.totalEstimatedCost > 0.0) {
                val diff = summary.totalSpend - summary.totalEstimatedCost
                val statusStr = if (diff > 0.01) "+${fmtMoney(cur, diff)} over est." else "${fmtMoney(cur, -diff)} under est."
                add(Triple("Planned Estimate", fmtMoney(cur, summary.totalEstimatedCost), statusStr))
            }
            if (summary.totalPoolDeposited > 0.0 || summary.totalPoolSpent > 0.0) {
                add(Triple("Shared Pool Balance", fmtMoney(cur, summary.unspentPoolBalance), "Deposited ${fmtMoney(cur, summary.totalPoolDeposited)}"))
            }
        }
        card.drawKpiGrid(kpis, columns = 2)

        // Category breakdown
        card.drawSectionTitle("Category Breakdown")
        if (summary.categoryBreakdowns.isEmpty()) {
            card.drawEmptyMessage("No categorized spending recorded yet.")
        } else {
            val barColors = listOf("#38BDF8", "#34D399", "#FBBF24", "#FB7185", "#A78BFA", "#A3E635", "#2DD4BF")
            summary.categoryBreakdowns.forEachIndexed { idx, cat ->
                card.drawProgressRow(
                    label = cat.category.displayName,
                    rightLabel = "${fmtMoney(cur, cat.totalAmount)} (${(cat.percentage * 100).toInt()}%)",
                    percentage = cat.percentage,
                    barColorHex = barColors[idx % barColors.size]
                )
            }
        }

        // Attendee Ledgers & Split
        card.drawSpacer(10f)
        card.drawSectionTitle("Attendee Ledger & Net Split")
        if (summary.attendeeLedgers.isEmpty()) {
            card.drawEmptyMessage("No attendees added yet.")
        } else {
            summary.attendeeLedgers.forEach { ledger ->
                val netText = when {
                    ledger.netBalance > 0.01 -> "+${fmtMoney(cur, ledger.netBalance)}"
                    ledger.netBalance < -0.01 -> "-${fmtMoney(cur, -ledger.netBalance)}"
                    else -> "Settled"
                }
                val netColor = when {
                    ledger.netBalance > 0.01 -> Color.parseColor("#34D399")
                    ledger.netBalance < -0.01 -> Color.parseColor("#FB7185")
                    else -> Color.parseColor("#BAE6FD")
                }
                val shareTag = if (abs(ledger.attendee.shareWeight - 1.0) > 0.001) {
                    " (${formatShareWeight(ledger.attendee.shareWeight)} shares)"
                } else ""
                card.drawDetailRow(
                    titleText = "${ledger.attendee.name}$shareTag",
                    subText = "Paid ${fmtMoney(cur, ledger.totalContributed)}  •  Pool ${fmtMoney(cur, ledger.poolDeposits)}  •  Fair Share ${fmtMoney(cur, ledger.totalFairShare)}",
                    rightText = netText,
                    rightColor = netColor,
                    accentHex = "#38BDF8"
                )
            }
        }

        // Settlement Transfers
        if (summary.settlements.isNotEmpty()) {
            card.drawSpacer(10f)
            card.drawSectionTitle("Settlement Transfers (${summary.settlements.size})")
            summary.settlements.forEach { tr ->
                card.drawDetailRow(
                    titleText = "${tr.fromAttendee.name}  →  ${tr.toAttendee.name}",
                    subText = "Suggested transfer to settle balances",
                    rightText = fmtMoney(cur, tr.amount),
                    rightColor = Color.parseColor("#FBBF24"),
                    accentHex = "#FBBF24"
                )
            }
        }

        // Full Expenses Log
        card.drawSpacer(10f)
        card.drawSectionTitle("Expenses Log (${payload.expenses.size})")
        if (payload.expenses.isEmpty()) {
            card.drawEmptyMessage("No expenses logged yet.")
        } else {
            payload.expenses.forEach { exp ->
                val dayLabel = TripDateUtil.formatDayLabels(payload.tour.startDate, exp.effectiveDayOffsets)
                val paidBy = if (exp.paidFromPool) "Shared Pool"
                else exp.payers.joinToString(", ") { it.attendeeName }.ifBlank { "—" }
                val sub = buildString {
                    append("${exp.category.displayName} • ${exp.subCategory}  •  $dayLabel  •  Paid by: $paidBy")
                    if (!exp.placeName.isNullOrBlank()) append("  •  ${exp.placeName}")
                    if (exp.notes.isNotBlank()) append("\n${exp.notes}")
                }
                card.drawDetailRow(
                    titleText = exp.title,
                    subText = sub,
                    rightText = fmtMoney(cur, exp.totalAmount),
                    rightColor = Color.WHITE,
                    accentHex = "#34D399"
                )
            }
        }

        // Pool Deposits & Direct Transfers
        if (payload.contributions.isNotEmpty()) {
            card.drawSpacer(10f)
            card.drawSectionTitle("Pool Deposits & Transfers (${payload.contributions.size})")
            payload.contributions.forEach { tr ->
                val target = tr.toAttendeeName ?: "Shared Tour Pool"
                card.drawDetailRow(
                    titleText = "${tr.fromAttendeeName}  →  $target",
                    subText = tr.note.ifBlank { "Day ${tr.dayOffset + 1}" },
                    rightText = fmtMoney(cur, tr.amount),
                    rightColor = Color.parseColor("#7DD3FC"),
                    accentHex = "#A78BFA"
                )
            }
        }

        // Visiting Places
        if (payload.places.isNotEmpty()) {
            card.drawSpacer(10f)
            card.drawSectionTitle("Visiting Places (${payload.places.size})")
            payload.places.forEach { place ->
                val days = if (place.startDayOffset == place.endDayOffset) {
                    "Day ${place.startDayOffset + 1}"
                } else {
                    "Days ${place.startDayOffset + 1}–${place.endDayOffset + 1}"
                }
                card.drawDetailRow(
                    titleText = place.name,
                    subText = place.notes.ifBlank { null },
                    rightText = days,
                    rightColor = Color.parseColor("#BAE6FD"),
                    accentHex = "#2DD4BF"
                )
            }
        }

        // Itinerary Schedule
        if (payload.itinerary.isNotEmpty()) {
            card.drawSpacer(10f)
            card.drawSectionTitle("Itinerary Stops (${payload.itinerary.size})")
            payload.itinerary.forEach { item ->
                val sub = buildString {
                    append("Day ${item.dayOffset + 1}")
                    if (item.timeLabel.isNotBlank()) append("  •  ${item.timeLabel}")
                    if (!item.placeName.isNullOrBlank()) append("  •  ${item.placeName}")
                    if (item.notes.isNotBlank()) append("\n${item.notes}")
                }
                val right = if (item.estimatedCost > 0.0) fmtMoney(cur, item.estimatedCost) else null
                card.drawDetailRow(
                    titleText = item.title,
                    subText = sub,
                    rightText = right,
                    rightColor = Color.parseColor("#BAE6FD"),
                    accentHex = "#38BDF8"
                )
            }
        }

        // Budget Estimates
        if (payload.budgetItems.isNotEmpty()) {
            card.drawSpacer(10f)
            card.drawSectionTitle("Planned Budget Items (${payload.budgetItems.size})")
            payload.budgetItems.forEach { b ->
                val days = b.effectiveDayOffsets.takeIf { it.isNotEmpty() }
                    ?.let { TripDateUtil.formatDayLabels(payload.tour.startDate, it) }
                    ?: "Whole Trip"
                card.drawDetailRow(
                    titleText = b.title,
                    subText = "${b.category.displayName} • ${b.subCategory}  •  $days",
                    rightText = fmtMoney(cur, b.estimatedTotal),
                    rightColor = Color.parseColor("#FBBF24"),
                    accentHex = "#FBBF24"
                )
            }
        }

        // Checklists
        val todoItems = payload.checklists.filter { it.type == ChecklistType.TODO }
        val shopItems = payload.checklists.filter { it.type == ChecklistType.SHOPPING }
        if (todoItems.isNotEmpty()) {
            card.drawSpacer(10f)
            card.drawSectionTitle("To-Do List (${todoItems.count { it.isCompleted }}/${todoItems.size})")
            todoItems.forEach { item ->
                val meta = buildList {
                    if (item.categoryTag.isNotBlank()) add(item.categoryTag)
                    if (!item.assignedAttendeeName.isNullOrBlank()) add(item.assignedAttendeeName)
                }.joinToString("  •  ").ifBlank { null }
                card.drawCheckboxRow(item.isCompleted, item.title, meta)
            }
        }
        if (shopItems.isNotEmpty()) {
            card.drawSpacer(10f)
            card.drawSectionTitle("Shopping List (${shopItems.count { it.isCompleted }}/${shopItems.size})")
            shopItems.forEach { item ->
                val meta = buildList {
                    if (item.categoryTag.isNotBlank()) add(item.categoryTag)
                    if (item.quantity.isNotBlank()) add("Qty: ${item.quantity}")
                    if (!item.assignedAttendeeName.isNullOrBlank()) add(item.assignedAttendeeName)
                }.joinToString("  •  ").ifBlank { null }
                card.drawCheckboxRow(item.isCompleted, item.title, meta)
            }
        }

        // Notes
        if (payload.notes.isNotEmpty()) {
            card.drawSpacer(10f)
            card.drawSectionTitle("Trip Notes (${payload.notes.size})")
            payload.notes.forEach { n ->
                card.drawTextCard(
                    heading = n.title,
                    body = n.content.ifBlank { "(Empty note)" },
                    badge = if (n.isPinned) "Pinned" else null,
                    accentHex = "#A78BFA"
                )
            }
        }

        return card.finish()
    }

    // -------------------------------------------------------------------------
    // WORD (.docx) GENERATOR
    // -------------------------------------------------------------------------
    private fun writeDocx(file: File, payload: TourReportPayload) {
        val cur = payload.tour.currencySymbol
        val s = payload.summary
        val blocks = mutableListOf<DocBlock>()

        blocks += DocBlock.Title("${payload.tour.name} — Tour Report")
        val routeLine = buildString {
            append(TripDateUtil.formatDateRange(payload.tour.startDate, payload.tour.endDate))
            if (payload.tour.startingPoint.isNotBlank() || payload.tour.endingPoint.isNotBlank()) {
                append("  •  ${payload.tour.startingPoint.ifBlank { "Start" }} → ${payload.tour.endingPoint.ifBlank { "End" }}")
            }
        }
        blocks += DocBlock.Subtitle(routeLine)

        blocks += DocBlock.Heading("Summary")
        blocks += DocBlock.Table(
            headers = listOf("Metric", "Amount ($cur)"),
            rows = listOf(
                listOf("Total Tour Spend", fmtMoney(cur, s.totalSpend)),
                listOf("Average per Share", fmtMoney(cur, s.perPersonAverage)),
                listOf("Total Planned Estimate", fmtMoney(cur, s.totalEstimatedCost)),
                listOf("Total Pool Deposited", fmtMoney(cur, s.totalPoolDeposited)),
                listOf("Unspent Pool Balance", fmtMoney(cur, s.unspentPoolBalance))
            )
        )

        if (s.categoryBreakdowns.isNotEmpty()) {
            blocks += DocBlock.Heading("Category Breakdown")
            blocks += DocBlock.Table(
                headers = listOf("Category", "Amount ($cur)", "Share"),
                rows = s.categoryBreakdowns.map { cat ->
                    listOf(cat.category.displayName, fmtMoney(cur, cat.totalAmount), "${(cat.percentage * 100).toInt()}%")
                }
            )
        }

        blocks += DocBlock.Heading("Attendee Ledgers & Split")
        blocks += DocBlock.Table(
            headers = listOf("Attendee", "Shares", "Paid", "Pool", "Fair Share", "Net"),
            rows = s.attendeeLedgers.map { led ->
                val netStr = when {
                    led.netBalance > 0.01 -> "+${fmtMoney(cur, led.netBalance)}"
                    led.netBalance < -0.01 -> "-${fmtMoney(cur, -led.netBalance)}"
                    else -> "Settled"
                }
                listOf(
                    led.attendee.name,
                    formatShareWeight(led.attendee.shareWeight),
                    fmtMoney(cur, led.directExpensePaid),
                    fmtMoney(cur, led.poolDeposits),
                    fmtMoney(cur, led.totalFairShare),
                    netStr
                )
            }
        )

        if (s.settlements.isNotEmpty()) {
            blocks += DocBlock.Heading("Settlement Transfers")
            s.settlements.forEach { tr ->
                blocks += DocBlock.Bullet("${tr.fromAttendee.name} → ${tr.toAttendee.name}", fmtMoney(cur, tr.amount))
            }
        }

        if (payload.expenses.isNotEmpty()) {
            blocks += DocBlock.Heading("Expenses (${payload.expenses.size})")
            blocks += DocBlock.Table(
                headers = listOf("Day", "Title", "Category", "Paid By", "Amount ($cur)"),
                rows = payload.expenses.map { exp ->
                    val paidBy = if (exp.paidFromPool) "Shared Pool" else exp.payers.joinToString(", ") { it.attendeeName }
                    listOf(
                        TripDateUtil.formatDayLabels(payload.tour.startDate, exp.effectiveDayOffsets),
                        exp.title,
                        "${exp.category.displayName} (${exp.subCategory})",
                        paidBy,
                        fmtMoney(cur, exp.totalAmount)
                    )
                }
            )
        }

        if (payload.places.isNotEmpty()) {
            blocks += DocBlock.Heading("Visiting Places (${payload.places.size})")
            blocks += DocBlock.Table(
                headers = listOf("Place", "Days", "Notes"),
                rows = payload.places.map { p ->
                    listOf(p.name, "Day ${p.startDayOffset + 1}–${p.endDayOffset + 1}", p.notes.ifBlank { "-" })
                }
            )
        }

        if (payload.itinerary.isNotEmpty()) {
            blocks += DocBlock.Heading("Itinerary (${payload.itinerary.size})")
            blocks += DocBlock.Table(
                headers = listOf("Day", "Time", "Activity", "Place"),
                rows = payload.itinerary.map { item ->
                    listOf("Day ${item.dayOffset + 1}", item.timeLabel.ifBlank { "-" }, item.title, item.placeName ?: "-")
                }
            )
        }

        if (payload.checklists.isNotEmpty()) {
            blocks += DocBlock.Heading("Checklists (${payload.checklists.size})")
            blocks += DocBlock.Table(
                headers = listOf("List", "Status", "Item", "Assigned To"),
                rows = payload.checklists.map { c ->
                    listOf(
                        c.type.displayName,
                        if (c.isCompleted) "Done" else "Pending",
                        c.title,
                        c.assignedAttendeeName ?: "Anyone"
                    )
                }
            )
        }

        if (payload.notes.isNotEmpty()) {
            blocks += DocBlock.Heading("Trip Notes (${payload.notes.size})")
            payload.notes.forEach { n ->
                blocks += DocBlock.Bullet(n.title, n.content.ifBlank { "(Empty)" })
            }
        }

        OfficeDocBuilder.writeDocxDocument(file, blocks)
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
