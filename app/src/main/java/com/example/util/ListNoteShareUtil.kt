package com.example.util

import com.example.domain.model.ChecklistItem
import com.example.domain.model.ChecklistType
import com.example.domain.model.ContributionRecord
import com.example.domain.model.ExpenseDetail
import com.example.domain.model.TourFinancialSummary
import com.example.domain.model.TourSummary
import com.example.domain.model.TripNote
import com.example.domain.model.formatShareWeight
import kotlin.math.abs

object ListNoteShareUtil {

    fun buildChecklistShareText(
        tourName: String,
        type: ChecklistType,
        items: List<ChecklistItem>
    ): String {
        val listTitle = if (type == ChecklistType.SHOPPING) "Shopping List" else "To-Do List"
        val filtered = items.filter { it.type == type }
        val completedCount = filtered.count { it.isCompleted }

        return buildString {
            appendLine("$tourName — $listTitle")
            appendLine("Progress: $completedCount/${filtered.size} completed")
            appendLine()
            if (filtered.isEmpty()) {
                appendLine("(No items yet)")
            } else {
                filtered.forEach { item ->
                    val box = if (item.isCompleted) "[x]" else "[ ]"
                    val details = buildList {
                        if (item.categoryTag.isNotBlank()) add(item.categoryTag)
                        if (item.quantity.isNotBlank()) add("Qty: ${item.quantity}")
                        if (!item.assignedAttendeeName.isNullOrBlank()) add(item.assignedAttendeeName)
                    }
                    val suffix = if (details.isNotEmpty()) " (${details.joinToString(" • ")})" else ""
                    appendLine("$box ${item.title}$suffix")
                }
            }
            appendLine()
            append("Shared from Travel Buddy")
        }
    }

    fun buildSingleNoteShareText(tourName: String, note: TripNote): String {
        return buildString {
            appendLine("$tourName — Note")
            appendLine(note.title)
            if (note.content.isNotBlank()) {
                appendLine()
                appendLine(note.content)
            }
            appendLine()
            append("Shared from Travel Buddy")
        }
    }

    fun buildAllNotesShareText(tourName: String, notes: List<TripNote>): String {
        return buildString {
            appendLine("$tourName — Trip Notes (${notes.size})")
            appendLine()
            if (notes.isEmpty()) {
                appendLine("(No notes yet)")
            } else {
                notes.forEachIndexed { index, note ->
                    val pinTag = if (note.isPinned) "[Pinned] " else ""
                    appendLine("${index + 1}. $pinTag${note.title}")
                    if (note.content.isNotBlank()) {
                        appendLine("   ${note.content.replace("\n", "\n   ")}")
                    }
                    if (index < notes.lastIndex) {
                        appendLine()
                    }
                }
            }
            appendLine()
            append("Shared from Travel Buddy")
        }
    }

    fun buildExpensesAndLedgerShareText(
        tour: TourSummary,
        expenses: List<ExpenseDetail>,
        contributions: List<ContributionRecord>,
        summary: TourFinancialSummary
    ): String {
        val cur = tour.currencySymbol
        fun money(v: Double) = OfficeDocBuilder.fmtMoney(cur, v)

        return buildString {
            appendLine("${tour.name} — Expenses & Ledgers")
            appendLine(TripDateUtil.formatDateRange(tour.startDate, tour.endDate))
            appendLine()
            appendLine("Total Spend: ${money(summary.totalSpend)} (${money(summary.perPersonAverage)} / share)")
            if (summary.totalPoolDeposited > 0.0 || summary.totalPoolSpent > 0.0) {
                appendLine(
                    "Shared Pool: Deposited ${money(summary.totalPoolDeposited)} • " +
                        "Spent ${money(summary.totalPoolSpent)} • Balance ${money(summary.unspentPoolBalance)}"
                )
            }

            if (summary.attendeeLedgers.isNotEmpty()) {
                appendLine()
                appendLine("Attendee Ledgers:")
                summary.attendeeLedgers.forEach { led ->
                    val shareTag = if (abs(led.attendee.shareWeight - 1.0) > 0.001) {
                        " (${formatShareWeight(led.attendee.shareWeight)} shares)"
                    } else ""
                    val netStr = when {
                        led.netBalance > 0.01 -> "gets back ${money(led.netBalance)}"
                        led.netBalance < -0.01 -> "owes ${money(abs(led.netBalance))}"
                        else -> "settled"
                    }
                    appendLine(
                        "• ${led.attendee.name}$shareTag: Paid ${money(led.directExpensePaid)} • " +
                            "Pool ${money(led.poolDeposits)} • Share ${money(led.totalFairShare)} → $netStr"
                    )
                }
            }

            if (summary.settlements.isNotEmpty()) {
                appendLine()
                appendLine("Settlement Transfers:")
                summary.settlements.forEach { tr ->
                    appendLine("• ${tr.fromAttendee.name} → ${tr.toAttendee.name}: ${money(tr.amount)}")
                }
            }

            appendLine()
            appendLine("Expenses (${expenses.size}):")
            if (expenses.isEmpty()) {
                appendLine("(No expenses logged yet)")
            } else {
                expenses.forEach { exp ->
                    val dayLabel = TripDateUtil.formatDayLabels(tour.startDate, exp.effectiveDayOffsets)
                    val paidBy = if (exp.paidFromPool) "Shared Pool"
                    else exp.payers.joinToString(", ") { it.attendeeName }.ifBlank { "-" }
                    appendLine("• ${exp.title} — ${money(exp.totalAmount)} [$dayLabel • ${exp.category.displayName} • Paid by $paidBy]")
                }
            }

            if (contributions.isNotEmpty()) {
                appendLine()
                appendLine("Pool Deposits & Transfers (${contributions.size}):")
                contributions.forEach { tr ->
                    val toName = tr.toAttendeeName ?: "Shared Tour Pool"
                    val notePart = if (tr.note.isNotBlank()) " (${tr.note})" else ""
                    appendLine("• ${tr.fromAttendeeName} → $toName: ${money(tr.amount)}$notePart")
                }
            }

            appendLine()
            append("Shared from Travel Buddy")
        }
    }
}
