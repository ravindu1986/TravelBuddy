package com.example.util

import com.example.domain.model.ChecklistItem
import com.example.domain.model.ChecklistType
import com.example.domain.model.TripNote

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
}
