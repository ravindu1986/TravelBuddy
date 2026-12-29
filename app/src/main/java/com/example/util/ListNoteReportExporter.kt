package com.example.util

import android.content.Context
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.domain.model.ChecklistItem
import com.example.domain.model.ChecklistType
import com.example.domain.model.ContributionRecord
import com.example.domain.model.ExpenseDetail
import com.example.domain.model.NoteAccent
import com.example.domain.model.TourFinancialSummary
import com.example.domain.model.TourSummary
import com.example.domain.model.TripNote
import com.example.domain.model.formatShareWeight
import com.example.util.OfficeDocBuilder.DocBlock
import com.example.util.OfficeDocBuilder.PagedCardCanvas
import com.example.util.OfficeDocBuilder.XlsCell
import com.example.util.OfficeDocBuilder.XlsSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

data class ChecklistReportPayload(
    val tourName: String,
    val type: ChecklistType,
    val items: List<ChecklistItem>
)

data class NotesReportPayload(
    val tourName: String,
    val titleOverride: String? = null,
    val notes: List<TripNote>
)

data class ExpensesLedgerReportPayload(
    val tour: TourSummary,
    val expenses: List<ExpenseDetail>,
    val contributions: List<ContributionRecord>,
    val summary: TourFinancialSummary
)

sealed interface DocShareTarget {
    val displayTitle: String
    val subject: String

    data class Checklist(val payload: ChecklistReportPayload) : DocShareTarget {
        override val displayTitle: String
            get() = if (payload.type == ChecklistType.SHOPPING) "Shopping List" else "To-Do List"
        override val subject: String
            get() = "${payload.tourName} — $displayTitle"
    }

    data class Notes(val payload: NotesReportPayload) : DocShareTarget {
        override val displayTitle: String
            get() = payload.titleOverride ?: if (payload.notes.size == 1) payload.notes.first().title else "Trip Notes"
        override val subject: String
            get() = "${payload.tourName} — $displayTitle"
    }

    data class ExpensesLedger(val payload: ExpensesLedgerReportPayload) : DocShareTarget {
        override val displayTitle: String = "Expenses & Ledgers"
        override val subject: String
            get() = "${payload.tour.name} — Expenses & Ledgers"
    }
}

object ListNoteReportExporter {

    private fun accentHex(accent: NoteAccent): String = when (accent) {
        NoteAccent.CYAN -> "#38BDF8"
        NoteAccent.AMBER -> "#FBBF24"
        NoteAccent.EMERALD -> "#34D399"
        NoteAccent.ROSE -> "#FB7185"
        NoteAccent.VIOLET -> "#A78BFA"
    }

    suspend fun generateFiles(
        context: Context,
        format: ExportFormat,
        target: DocShareTarget
    ): List<File> = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val baseName = when (target) {
            is DocShareTarget.Checklist -> {
                val kind = if (target.payload.type == ChecklistType.SHOPPING) "shopping_list" else "todo_list"
                "${OfficeDocBuilder.sanitizeFileName(target.payload.tourName)}_$kind"
            }
            is DocShareTarget.Notes -> {
                val suffix = if (target.payload.notes.size == 1) {
                    "note_${OfficeDocBuilder.sanitizeFileName(target.payload.notes.first().title, "note")}"
                } else {
                    "notes"
                }
                "${OfficeDocBuilder.sanitizeFileName(target.payload.tourName)}_$suffix"
            }
            is DocShareTarget.ExpensesLedger -> {
                "${OfficeDocBuilder.sanitizeFileName(target.payload.tour.name)}_expenses_ledgers"
            }
        }

        if (format == ExportFormat.PNG) {
            return@withContext when (target) {
                is DocShareTarget.Checklist -> writeChecklistPngPages(dir, baseName, target.payload)
                is DocShareTarget.Notes -> writeNotesPngPages(dir, baseName, target.payload)
                is DocShareTarget.ExpensesLedger -> writeExpensesLedgerPngPages(dir, baseName, target.payload)
            }
        }

        val outFile = File(dir, "$baseName.${format.extension}")
        when (format) {
            ExportFormat.PDF -> writePdf(outFile, target)
            ExportFormat.WORD -> writeDocx(outFile, target)
            ExportFormat.EXCEL -> writeXlsx(outFile, target)
            ExportFormat.PNG -> Unit
        }
        listOf(outFile)
    }

    // -------------------------------------------------------------------------
    // PNG (Multi-page Frosted Glass Cards)
    // -------------------------------------------------------------------------
    private fun writeChecklistPngPages(
        dir: File,
        baseName: String,
        payload: ChecklistReportPayload
    ): List<File> {
        val filtered = payload.items.filter { it.type == payload.type }
        val done = filtered.count { it.isCompleted }
        val pending = filtered.size - done
        val listLabel = if (payload.type == ChecklistType.SHOPPING) "Shopping List" else "To-Do List"

        val card = PagedCardCanvas(
            dir = dir,
            baseName = baseName,
            eyebrow = "TRAVEL BUDDY • $listLabel",
            title = payload.tourName,
            subtitle = "$done of ${filtered.size} completed  •  $pending pending",
            footerLabel = "Travel Buddy • $listLabel"
        )
        card.drawKpiGrid(
            listOf(
                Triple("Total Items", "${filtered.size}", listLabel),
                Triple("Progress", "$done / ${filtered.size}", if (filtered.isNotEmpty()) "${(done * 100 / filtered.size)}% done" else "No items")
            ),
            columns = 2
        )
        card.drawSectionTitle(listLabel)
        if (filtered.isEmpty()) {
            card.drawEmptyMessage("No items added yet.")
        } else {
            filtered.forEach { item ->
                val meta = buildList {
                    if (item.categoryTag.isNotBlank()) add(item.categoryTag)
                    if (item.quantity.isNotBlank()) add("Qty: ${item.quantity}")
                    if (!item.assignedAttendeeName.isNullOrBlank()) add(item.assignedAttendeeName)
                    add(if (item.isCompleted) "Done" else "Pending")
                }.joinToString("  •  ")
                card.drawCheckboxRow(
                    checked = item.isCompleted,
                    titleText = item.title,
                    metaText = meta
                )
            }
        }
        return card.finish()
    }

    private fun writeNotesPngPages(
        dir: File,
        baseName: String,
        payload: NotesReportPayload
    ): List<File> {
        val heading = payload.titleOverride ?: if (payload.notes.size == 1) "Trip Note" else "Trip Notes (${payload.notes.size})"
        val card = PagedCardCanvas(
            dir = dir,
            baseName = baseName,
            eyebrow = "TRAVEL BUDDY • $heading",
            title = payload.tourName,
            subtitle = if (payload.notes.size == 1) payload.notes.first().title else "${payload.notes.size} saved notes",
            footerLabel = "Travel Buddy • Notes"
        )
        if (payload.notes.isEmpty()) {
            card.drawEmptyMessage("No notes saved yet.")
        } else {
            payload.notes.forEachIndexed { idx, note ->
                val badge = if (note.isPinned) "Pinned" else null
                card.drawTextCard(
                    heading = if (payload.notes.size == 1) note.title else "${idx + 1}. ${note.title}",
                    body = note.content.ifBlank { "(No additional text)" },
                    badge = badge,
                    accentHex = accentHex(note.colorTag)
                )
            }
        }
        return card.finish()
    }

    private fun writeExpensesLedgerPngPages(
        dir: File,
        baseName: String,
        payload: ExpensesLedgerReportPayload
    ): List<File> {
        val cur = payload.tour.currencySymbol
        val s = payload.summary
        val card = PagedCardCanvas(
            dir = dir,
            baseName = baseName,
            eyebrow = "TRAVEL BUDDY • EXPENSES & LEDGERS",
            title = payload.tour.name,
            subtitle = TripDateUtil.formatDateRange(payload.tour.startDate, payload.tour.endDate),
            footerLabel = "Travel Buddy • Expenses & Ledgers"
        )
        card.drawKpiGrid(
            listOf(
                Triple("Total Spend", OfficeDocBuilder.fmtMoney(cur, s.totalSpend), "${payload.expenses.size} expenses logged"),
                Triple("Avg / Share", OfficeDocBuilder.fmtMoney(cur, s.perPersonAverage), "${s.attendeeLedgers.size} attendees"),
                Triple("Pool Deposited", OfficeDocBuilder.fmtMoney(cur, s.totalPoolDeposited), "Spent: ${OfficeDocBuilder.fmtMoney(cur, s.totalPoolSpent)}"),
                Triple("Pool Balance", OfficeDocBuilder.fmtMoney(cur, s.unspentPoolBalance), "Unspent shared pool")
            ),
            columns = 2
        )

        card.drawSectionTitle("Attendee Ledgers & Split")
        if (s.attendeeLedgers.isEmpty()) {
            card.drawEmptyMessage("No attendees recorded yet.")
        } else {
            s.attendeeLedgers.forEach { led ->
                val netStr = when {
                    led.netBalance > 0.01 -> "+${OfficeDocBuilder.fmtMoney(cur, led.netBalance)}"
                    led.netBalance < -0.01 -> "-${OfficeDocBuilder.fmtMoney(cur, abs(led.netBalance))}"
                    else -> "Settled"
                }
                val netColor = when {
                    led.netBalance > 0.01 -> Color.parseColor("#34D399")
                    led.netBalance < -0.01 -> Color.parseColor("#FB7185")
                    else -> Color.parseColor("#BAE6FD")
                }
                val shareSuffix = if (abs(led.attendee.shareWeight - 1.0) > 0.001) {
                    " (${formatShareWeight(led.attendee.shareWeight)} shares)"
                } else ""
                val details = "Paid ${OfficeDocBuilder.fmtMoney(cur, led.directExpensePaid)}  •  " +
                    "Pool ${OfficeDocBuilder.fmtMoney(cur, led.poolDeposits)}  •  " +
                    "Fair Share ${OfficeDocBuilder.fmtMoney(cur, led.totalFairShare)}"
                card.drawDetailRow(
                    titleText = "${led.attendee.name}$shareSuffix",
                    subText = details,
                    rightText = netStr,
                    rightColor = netColor,
                    accentHex = "#38BDF8"
                )
            }
        }

        if (s.settlements.isNotEmpty()) {
            card.drawSpacer(10f)
            card.drawSectionTitle("Settlement Transfers (${s.settlements.size})")
            s.settlements.forEach { tr ->
                card.drawDetailRow(
                    titleText = "${tr.fromAttendee.name}  →  ${tr.toAttendee.name}",
                    subText = "Suggested settlement payment",
                    rightText = OfficeDocBuilder.fmtMoney(cur, tr.amount),
                    rightColor = Color.parseColor("#FBBF24"),
                    accentHex = "#FBBF24"
                )
            }
        }

        card.drawSpacer(10f)
        card.drawSectionTitle("All Expenses (${payload.expenses.size})")
        if (payload.expenses.isEmpty()) {
            card.drawEmptyMessage("No expenses logged yet.")
        } else {
            payload.expenses.forEach { exp ->
                val dayLabel = TripDateUtil.formatDayLabels(payload.tour.startDate, exp.effectiveDayOffsets)
                val paidBy = if (exp.paidFromPool) {
                    "Shared Pool"
                } else {
                    exp.payers.joinToString(", ") { it.attendeeName }.ifBlank { "—" }
                }
                val sub = buildString {
                    append("${exp.category.displayName} • ${exp.subCategory}  •  $dayLabel  •  Paid by: $paidBy")
                    if (!exp.placeName.isNullOrBlank()) append("  •  ${exp.placeName}")
                    if (exp.notes.isNotBlank()) append("\n${exp.notes}")
                }
                card.drawDetailRow(
                    titleText = exp.title,
                    subText = sub,
                    rightText = OfficeDocBuilder.fmtMoney(cur, exp.totalAmount),
                    rightColor = Color.WHITE,
                    accentHex = "#34D399"
                )
            }
        }

        if (payload.contributions.isNotEmpty()) {
            card.drawSpacer(10f)
            card.drawSectionTitle("Pool Deposits & Transfers (${payload.contributions.size})")
            payload.contributions.forEach { tr ->
                val target = tr.toAttendeeName ?: "Shared Tour Pool"
                card.drawDetailRow(
                    titleText = "${tr.fromAttendeeName}  →  $target",
                    subText = tr.note.ifBlank { "Day ${tr.dayOffset + 1}" },
                    rightText = OfficeDocBuilder.fmtMoney(cur, tr.amount),
                    rightColor = Color.parseColor("#7DD3FC"),
                    accentHex = "#A78BFA"
                )
            }
        }
        return card.finish()
    }

    // -------------------------------------------------------------------------
    // PDF (android.graphics.pdf.PdfDocument)
    // -------------------------------------------------------------------------
    private fun writePdf(file: File, target: DocShareTarget) {
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val contentW = pageWidth - margin * 2f
        val doc = PdfDocument()

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = margin

        val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, pageWidth.toFloat(), 120f,
                Color.parseColor("#0B2A4A"),
                Color.parseColor("#0F6C74"),
                Shader.TileMode.CLAMP
            )
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CFE8F3")
            textSize = 10.5f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B2A4A")
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 9.5f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8.5f
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 0.8f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - margin - 20f) {
                canvas.drawText("Generated by Travel Buddy  •  Page $pageNumber", margin, pageHeight - 18f, mutedPaint)
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                y = margin
            }
        }

        fun drawWrapped(text: String, paint: Paint, x: Float, maxW: Float, lineH: Float) {
            text.split("\n").forEach { para ->
                if (para.isBlank()) {
                    y += lineH * 0.6f
                    return@forEach
                }
                val words = para.trim().split(Regex("\\s+"))
                var line = StringBuilder()
                words.forEach { word ->
                    val candidate = if (line.isEmpty()) word else "$line $word"
                    if (paint.measureText(candidate) <= maxW) {
                        line = StringBuilder(candidate)
                    } else {
                        ensureSpace(lineH)
                        canvas.drawText(line.toString(), x, y, paint)
                        y += lineH
                        line = StringBuilder(word)
                    }
                }
                if (line.isNotEmpty()) {
                    ensureSpace(lineH)
                    canvas.drawText(line.toString(), x, y, paint)
                    y += lineH
                }
            }
        }

        fun drawBanner(titleText: String, subtitleText: String) {
            canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + 72f), 12f, 12f, headerBg)
            canvas.drawText(titleText.take(52), margin + 16f, y + 30f, titlePaint)
            canvas.drawText(subtitleText.take(78), margin + 16f, y + 52f, subPaint)
            y += 90f
        }

        fun drawSection(text: String) {
            ensureSpace(34f)
            canvas.drawText(text, margin, y, sectionPaint)
            y += 7f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 14f
        }

        when (target) {
            is DocShareTarget.Checklist -> {
                val p = target.payload
                val filtered = p.items.filter { it.type == p.type }
                val done = filtered.count { it.isCompleted }
                val label = if (p.type == ChecklistType.SHOPPING) "Shopping List" else "To-Do List"
                drawBanner("${p.tourName} — $label", "$done/${filtered.size} completed  •  ${filtered.size - done} pending")
                drawSection("Items (${filtered.size})")
                if (filtered.isEmpty()) {
                    canvas.drawText("No items yet.", margin, y, mutedPaint)
                    y += 16f
                } else {
                    filtered.forEach { item ->
                        ensureSpace(28f)
                        val box = if (item.isCompleted) "[✓]" else "[  ]"
                        val status = if (item.isCompleted) "Done" else "Pending"
                        canvas.drawText("$box  ${item.title}".take(68), margin, y, boldPaint)
                        val sw = mutedPaint.measureText(status)
                        canvas.drawText(status, pageWidth - margin - sw, y, mutedPaint)
                        y += 12f
                        val meta = buildList {
                            if (item.categoryTag.isNotBlank()) add(item.categoryTag)
                            if (item.quantity.isNotBlank()) add("Qty: ${item.quantity}")
                            if (!item.assignedAttendeeName.isNullOrBlank()) add("Assigned: ${item.assignedAttendeeName}")
                        }.joinToString("  •  ")
                        if (meta.isNotBlank()) {
                            canvas.drawText(meta.take(90), margin + 22f, y, mutedPaint)
                            y += 12f
                        }
                        y += 4f
                    }
                }
            }
            is DocShareTarget.Notes -> {
                val p = target.payload
                drawBanner("${p.tourName} — ${target.displayTitle}", "${p.notes.size} note(s)")
                if (p.notes.isEmpty()) {
                    canvas.drawText("No notes saved yet.", margin, y, mutedPaint)
                } else {
                    p.notes.forEachIndexed { idx, note ->
                        ensureSpace(40f)
                        val pin = if (note.isPinned) "[Pinned] " else ""
                        drawSection(if (p.notes.size == 1) "$pin${note.title}" else "${idx + 1}. $pin${note.title}")
                        drawWrapped(note.content.ifBlank { "(Empty note)" }, bodyPaint, margin, contentW, 13.5f)
                        y += 12f
                    }
                }
            }
            is DocShareTarget.ExpensesLedger -> {
                val p = target.payload
                val cur = p.tour.currencySymbol
                val s = p.summary
                drawBanner(
                    "${p.tour.name} — Expenses & Ledgers",
                    "${TripDateUtil.formatDateRange(p.tour.startDate, p.tour.endDate)}  •  Total ${OfficeDocBuilder.fmtMoney(cur, s.totalSpend)}"
                )
                drawSection("Financial Summary")
                drawWrapped(
                    "Total Spend: ${OfficeDocBuilder.fmtMoney(cur, s.totalSpend)}   •   Avg / Share: ${OfficeDocBuilder.fmtMoney(cur, s.perPersonAverage)}\n" +
                        "Pool Deposited: ${OfficeDocBuilder.fmtMoney(cur, s.totalPoolDeposited)}   •   Pool Spent: ${OfficeDocBuilder.fmtMoney(cur, s.totalPoolSpent)}   •   Balance: ${OfficeDocBuilder.fmtMoney(cur, s.unspentPoolBalance)}",
                    bodyPaint,
                    margin,
                    contentW,
                    14f
                )
                y += 10f

                drawSection("Attendee Ledgers (${s.attendeeLedgers.size})")
                s.attendeeLedgers.forEach { led ->
                    ensureSpace(26f)
                    val netStr = when {
                        led.netBalance > 0.01 -> "+${OfficeDocBuilder.fmtMoney(cur, led.netBalance)}"
                        led.netBalance < -0.01 -> "-${OfficeDocBuilder.fmtMoney(cur, abs(led.netBalance))}"
                        else -> "Settled"
                    }
                    val shareTag = if (abs(led.attendee.shareWeight - 1.0) > 0.001) {
                        " (${formatShareWeight(led.attendee.shareWeight)}x)"
                    } else ""
                    canvas.drawText("${led.attendee.name}$shareTag", margin, y, boldPaint)
                    val nw = boldPaint.measureText(netStr)
                    canvas.drawText(netStr, pageWidth - margin - nw, y, boldPaint)
                    y += 12f
                    canvas.drawText(
                        "Direct ${OfficeDocBuilder.fmtMoney(cur, led.directExpensePaid)}  •  Pool ${OfficeDocBuilder.fmtMoney(cur, led.poolDeposits)}  •  Share ${OfficeDocBuilder.fmtMoney(cur, led.totalFairShare)}",
                        margin + 8f, y, mutedPaint
                    )
                    y += 15f
                }

                if (s.settlements.isNotEmpty()) {
                    y += 6f
                    drawSection("Settlement Transfers (${s.settlements.size})")
                    s.settlements.forEach { tr ->
                        ensureSpace(18f)
                        canvas.drawText("${tr.fromAttendee.name}  →  ${tr.toAttendee.name}", margin, y, bodyPaint)
                        val amt = OfficeDocBuilder.fmtMoney(cur, tr.amount)
                        canvas.drawText(amt, pageWidth - margin - boldPaint.measureText(amt), y, boldPaint)
                        y += 15f
                    }
                }

                y += 6f
                drawSection("Expenses Log (${p.expenses.size})")
                if (p.expenses.isEmpty()) {
                    canvas.drawText("No expenses logged yet.", margin, y, mutedPaint)
                } else {
                    p.expenses.forEach { exp ->
                        ensureSpace(30f)
                        val amt = OfficeDocBuilder.fmtMoney(cur, exp.totalAmount)
                        canvas.drawText(exp.title.take(56), margin, y, boldPaint)
                        canvas.drawText(amt, pageWidth - margin - boldPaint.measureText(amt), y, boldPaint)
                        y += 12f
                        val dayLabel = TripDateUtil.formatDayLabels(p.tour.startDate, exp.effectiveDayOffsets)
                        val paidBy = if (exp.paidFromPool) "Shared Pool" else exp.payers.joinToString(", ") { it.attendeeName }
                        canvas.drawText(
                            "${exp.category.displayName} • ${exp.subCategory}  •  $dayLabel  •  Paid by: $paidBy".take(92),
                            margin + 8f, y, mutedPaint
                        )
                        y += 15f
                    }
                }

                if (p.contributions.isNotEmpty()) {
                    y += 6f
                    drawSection("Pool Deposits & Transfers (${p.contributions.size})")
                    p.contributions.forEach { tr ->
                        ensureSpace(22f)
                        val toName = tr.toAttendeeName ?: "Shared Tour Pool"
                        canvas.drawText("${tr.fromAttendeeName}  →  $toName", margin, y, bodyPaint)
                        val amt = OfficeDocBuilder.fmtMoney(cur, tr.amount)
                        canvas.drawText(amt, pageWidth - margin - boldPaint.measureText(amt), y, boldPaint)
                        y += 12f
                        if (tr.note.isNotBlank()) {
                            canvas.drawText(tr.note.take(86), margin + 8f, y, mutedPaint)
                            y += 12f
                        }
                        y += 3f
                    }
                }
            }
        }

        canvas.drawText("Generated by Travel Buddy  •  Page $pageNumber", margin, pageHeight - 18f, mutedPaint)
        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
    }

    // -------------------------------------------------------------------------
    // WORD (.docx)
    // -------------------------------------------------------------------------
    private fun writeDocx(file: File, target: DocShareTarget) {
        val blocks = mutableListOf<DocBlock>()
        when (target) {
            is DocShareTarget.Checklist -> {
                val p = target.payload
                val filtered = p.items.filter { it.type == p.type }
                val done = filtered.count { it.isCompleted }
                val label = if (p.type == ChecklistType.SHOPPING) "Shopping List" else "To-Do List"
                blocks += DocBlock.Title("${p.tourName} — $label")
                blocks += DocBlock.Subtitle("$done of ${filtered.size} completed  •  ${filtered.size - done} pending")
                blocks += DocBlock.Heading(label)
                if (filtered.isEmpty()) {
                    blocks += DocBlock.Paragraph("No items added yet.", colorHex = "64748B")
                } else {
                    blocks += DocBlock.Table(
                        headers = listOf("Status", "Item", "Category", "Qty", "Assigned To"),
                        rows = filtered.map { item ->
                            listOf(
                                if (item.isCompleted) "Done" else "Pending",
                                item.title,
                                item.categoryTag.ifBlank { "-" },
                                item.quantity.ifBlank { "-" },
                                item.assignedAttendeeName ?: "Anyone"
                            )
                        }
                    )
                }
            }
            is DocShareTarget.Notes -> {
                val p = target.payload
                blocks += DocBlock.Title("${p.tourName} — ${target.displayTitle}")
                blocks += DocBlock.Subtitle("${p.notes.size} note(s)")
                if (p.notes.isEmpty()) {
                    blocks += DocBlock.Paragraph("No notes saved yet.", colorHex = "64748B")
                } else {
                    p.notes.forEachIndexed { idx, note ->
                        val pin = if (note.isPinned) "[Pinned] " else ""
                        blocks += DocBlock.Heading(if (p.notes.size == 1) "$pin${note.title}" else "${idx + 1}. $pin${note.title}")
                        blocks += DocBlock.Paragraph(note.content.ifBlank { "(No additional text)" })
                        blocks += DocBlock.Spacer
                    }
                }
            }
            is DocShareTarget.ExpensesLedger -> {
                val p = target.payload
                val cur = p.tour.currencySymbol
                val s = p.summary
                blocks += DocBlock.Title("${p.tour.name} — Expenses & Ledgers")
                blocks += DocBlock.Subtitle(
                    "${TripDateUtil.formatDateRange(p.tour.startDate, p.tour.endDate)}  •  Total Spend: ${OfficeDocBuilder.fmtMoney(cur, s.totalSpend)}"
                )
                blocks += DocBlock.Heading("Summary")
                blocks += DocBlock.Table(
                    headers = listOf("Metric", "Value ($cur)"),
                    rows = listOf(
                        listOf("Total Tour Spend", OfficeDocBuilder.fmtMoney(cur, s.totalSpend)),
                        listOf("Average per Share", OfficeDocBuilder.fmtMoney(cur, s.perPersonAverage)),
                        listOf("Total Pool Deposited", OfficeDocBuilder.fmtMoney(cur, s.totalPoolDeposited)),
                        listOf("Total Pool Spent", OfficeDocBuilder.fmtMoney(cur, s.totalPoolSpent)),
                        listOf("Unspent Pool Balance", OfficeDocBuilder.fmtMoney(cur, s.unspentPoolBalance))
                    )
                )
                blocks += DocBlock.Heading("Attendee Ledgers & Split")
                blocks += DocBlock.Table(
                    headers = listOf("Attendee", "Shares", "Direct Paid", "Pool Deposit", "Fair Share", "Net Balance"),
                    rows = s.attendeeLedgers.map { led ->
                        val netStr = when {
                            led.netBalance > 0.01 -> "+${OfficeDocBuilder.fmtMoney(cur, led.netBalance)}"
                            led.netBalance < -0.01 -> "-${OfficeDocBuilder.fmtMoney(cur, abs(led.netBalance))}"
                            else -> "Settled"
                        }
                        listOf(
                            led.attendee.name,
                            formatShareWeight(led.attendee.shareWeight),
                            OfficeDocBuilder.fmtMoney(cur, led.directExpensePaid),
                            OfficeDocBuilder.fmtMoney(cur, led.poolDeposits),
                            OfficeDocBuilder.fmtMoney(cur, led.totalFairShare),
                            netStr
                        )
                    }
                )
                if (s.settlements.isNotEmpty()) {
                    blocks += DocBlock.Heading("Suggested Settlements")
                    s.settlements.forEach { tr ->
                        blocks += DocBlock.Bullet(
                            "${tr.fromAttendee.name} pays ${tr.toAttendee.name}",
                            OfficeDocBuilder.fmtMoney(cur, tr.amount)
                        )
                    }
                }
                blocks += DocBlock.Heading("Expenses Log (${p.expenses.size})")
                if (p.expenses.isEmpty()) {
                    blocks += DocBlock.Paragraph("No expenses logged yet.", colorHex = "64748B")
                } else {
                    blocks += DocBlock.Table(
                        headers = listOf("Day", "Title", "Category", "Paid By", "Amount ($cur)"),
                        rows = p.expenses.map { exp ->
                            val dayLabel = TripDateUtil.formatDayLabels(p.tour.startDate, exp.effectiveDayOffsets)
                            val paidBy = if (exp.paidFromPool) "Shared Pool" else exp.payers.joinToString(", ") { it.attendeeName }
                            listOf(
                                dayLabel,
                                exp.title,
                                "${exp.category.displayName} (${exp.subCategory})",
                                paidBy,
                                OfficeDocBuilder.fmtMoney(cur, exp.totalAmount)
                            )
                        }
                    )
                }
                if (p.contributions.isNotEmpty()) {
                    blocks += DocBlock.Heading("Pool Deposits & Transfers (${p.contributions.size})")
                    blocks += DocBlock.Table(
                        headers = listOf("From", "To / Pool", "Amount ($cur)", "Note"),
                        rows = p.contributions.map { tr ->
                            listOf(
                                tr.fromAttendeeName,
                                tr.toAttendeeName ?: "Shared Tour Pool",
                                OfficeDocBuilder.fmtMoney(cur, tr.amount),
                                tr.note.ifBlank { "-" }
                            )
                        }
                    )
                }
            }
        }
        OfficeDocBuilder.writeDocxDocument(file, blocks)
    }

    // -------------------------------------------------------------------------
    // EXCEL (.xlsx)
    // -------------------------------------------------------------------------
    private fun writeXlsx(file: File, target: DocShareTarget) {
        val sheets = when (target) {
            is DocShareTarget.Checklist -> {
                val p = target.payload
                val filtered = p.items.filter { it.type == p.type }
                val label = if (p.type == ChecklistType.SHOPPING) "Shopping List" else "To-Do List"
                val rows = mutableListOf<List<XlsCell>>()
                rows += listOf(XlsCell.Text("${p.tourName} — $label", bold = true))
                rows += listOf(XlsCell.Text("Completed: ${filtered.count { it.isCompleted }} / ${filtered.size}"))
                rows.add(emptyList())
                rows += listOf(
                    XlsCell.Text("Status", bold = true),
                    XlsCell.Text("Item", bold = true),
                    XlsCell.Text("Category", bold = true),
                    XlsCell.Text("Quantity", bold = true),
                    XlsCell.Text("Assigned To", bold = true)
                )
                filtered.forEach { item ->
                    rows += listOf(
                        XlsCell.Text(if (item.isCompleted) "Done" else "Pending"),
                        XlsCell.Text(item.title),
                        XlsCell.Text(item.categoryTag.ifBlank { "-" }),
                        XlsCell.Text(item.quantity.ifBlank { "-" }),
                        XlsCell.Text(item.assignedAttendeeName ?: "Anyone")
                    )
                }
                listOf(XlsSheet(label, rows))
            }
            is DocShareTarget.Notes -> {
                val p = target.payload
                val rows = mutableListOf<List<XlsCell>>()
                rows += listOf(XlsCell.Text("${p.tourName} — ${target.displayTitle}", bold = true))
                rows.add(emptyList())
                rows += listOf(
                    XlsCell.Text("#", bold = true),
                    XlsCell.Text("Pinned", bold = true),
                    XlsCell.Text("Title", bold = true),
                    XlsCell.Text("Content", bold = true)
                )
                p.notes.forEachIndexed { idx, note ->
                    rows += listOf(
                        XlsCell.Num((idx + 1).toDouble()),
                        XlsCell.Text(if (note.isPinned) "Yes" else "No"),
                        XlsCell.Text(note.title, bold = true),
                        XlsCell.Text(note.content)
                    )
                }
                listOf(XlsSheet("Notes", rows))
            }
            is DocShareTarget.ExpensesLedger -> {
                val p = target.payload
                val cur = p.tour.currencySymbol
                val s = p.summary

                val ledgerRows = mutableListOf<List<XlsCell>>()
                ledgerRows += listOf(XlsCell.Text("${p.tour.name} — Ledgers & Summary", bold = true))
                ledgerRows += listOf(XlsCell.Text("Total Spend ($cur)", bold = true), XlsCell.Num(s.totalSpend, bold = true))
                ledgerRows += listOf(XlsCell.Text("Average per Share ($cur)"), XlsCell.Num(s.perPersonAverage))
                ledgerRows += listOf(XlsCell.Text("Pool Deposited ($cur)"), XlsCell.Num(s.totalPoolDeposited))
                ledgerRows += listOf(XlsCell.Text("Pool Spent ($cur)"), XlsCell.Num(s.totalPoolSpent))
                ledgerRows += listOf(XlsCell.Text("Unspent Pool Balance ($cur)"), XlsCell.Num(s.unspentPoolBalance))
                ledgerRows.add(emptyList())
                ledgerRows += listOf(
                    XlsCell.Text("Attendee", bold = true),
                    XlsCell.Text("Shares", bold = true),
                    XlsCell.Text("Direct Paid ($cur)", bold = true),
                    XlsCell.Text("Pool Deposit ($cur)", bold = true),
                    XlsCell.Text("Transfers Net ($cur)", bold = true),
                    XlsCell.Text("Total Contributed ($cur)", bold = true),
                    XlsCell.Text("Fair Share ($cur)", bold = true),
                    XlsCell.Text("Net Balance ($cur)", bold = true)
                )
                s.attendeeLedgers.forEach { led ->
                    ledgerRows += listOf(
                        XlsCell.Text(led.attendee.name, bold = true),
                        XlsCell.Num(led.attendee.shareWeight),
                        XlsCell.Num(led.directExpensePaid),
                        XlsCell.Num(led.poolDeposits),
                        XlsCell.Num(led.transfersSent - led.transfersReceived),
                        XlsCell.Num(led.totalContributed),
                        XlsCell.Num(led.totalFairShare),
                        XlsCell.Num(led.netBalance, bold = true)
                    )
                }
                if (s.settlements.isNotEmpty()) {
                    ledgerRows.add(emptyList())
                    ledgerRows += listOf(
                        XlsCell.Text("Settlement From", bold = true),
                        XlsCell.Text("Pays To", bold = true),
                        XlsCell.Text("Amount ($cur)", bold = true)
                    )
                    s.settlements.forEach { tr ->
                        ledgerRows += listOf(
                            XlsCell.Text(tr.fromAttendee.name),
                            XlsCell.Text(tr.toAttendee.name),
                            XlsCell.Num(tr.amount, bold = true)
                        )
                    }
                }

                val expRows = mutableListOf<List<XlsCell>>()
                expRows += listOf(
                    XlsCell.Text("Day", bold = true),
                    XlsCell.Text("Date", bold = true),
                    XlsCell.Text("Title", bold = true),
                    XlsCell.Text("Category", bold = true),
                    XlsCell.Text("Subcategory", bold = true),
                    XlsCell.Text("Place", bold = true),
                    XlsCell.Text("Tip ($cur)", bold = true),
                    XlsCell.Text("Total ($cur)", bold = true),
                    XlsCell.Text("Paid By", bold = true),
                    XlsCell.Text("Shared Among", bold = true),
                    XlsCell.Text("Notes", bold = true)
                )
                p.expenses.forEach { exp ->
                    val days = exp.effectiveDayOffsets
                    val paidBy = if (exp.paidFromPool) "Shared Pool"
                    else exp.payers.joinToString("; ") { "${it.attendeeName}: ${it.amountPaid}" }
                    val sharedAmong = exp.shares.joinToString("; ") { "${it.attendeeName}: ${it.shareAmount}" }
                    expRows += listOf(
                        XlsCell.Text(TripDateUtil.formatDayLabels(p.tour.startDate, days)),
                        XlsCell.Text(TripDateUtil.formatIsoDatesList(p.tour.startDate, days)),
                        XlsCell.Text(exp.title),
                        XlsCell.Text(exp.category.displayName),
                        XlsCell.Text(exp.subCategory),
                        XlsCell.Text(exp.placeName ?: "-"),
                        XlsCell.Num(exp.tipAmount),
                        XlsCell.Num(exp.totalAmount, bold = true),
                        XlsCell.Text(paidBy),
                        XlsCell.Text(sharedAmong),
                        XlsCell.Text(exp.notes)
                    )
                }

                val transferRows = mutableListOf<List<XlsCell>>()
                transferRows += listOf(
                    XlsCell.Text("From", bold = true),
                    XlsCell.Text("To / Pool", bold = true),
                    XlsCell.Text("Amount ($cur)", bold = true),
                    XlsCell.Text("Day", bold = true),
                    XlsCell.Text("Note", bold = true)
                )
                p.contributions.forEach { tr ->
                    transferRows += listOf(
                        XlsCell.Text(tr.fromAttendeeName),
                        XlsCell.Text(tr.toAttendeeName ?: "Shared Tour Pool"),
                        XlsCell.Num(tr.amount),
                        XlsCell.Text("Day ${tr.dayOffset + 1}"),
                        XlsCell.Text(tr.note)
                    )
                }

                listOf(
                    XlsSheet("Ledgers & Settlements", ledgerRows),
                    XlsSheet("Expenses", expRows),
                    XlsSheet("Pool & Transfers", transferRows)
                )
            }
        }
        OfficeDocBuilder.writeXlsxWorkbook(file, sheets)
    }
}
