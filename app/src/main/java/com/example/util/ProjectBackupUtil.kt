package com.example.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.domain.model.Attendee
import com.example.domain.model.BudgetEstimateItem
import com.example.domain.model.CategoryBudget
import com.example.domain.model.ChecklistItem
import com.example.domain.model.ChecklistType
import com.example.domain.model.ContributionRecord
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.ExpenseDetail
import com.example.domain.model.ExpenseParticipantShare
import com.example.domain.model.ExpensePayer
import com.example.domain.model.ItineraryItem
import com.example.domain.model.NoteAccent
import com.example.domain.model.ProjectPriority
import com.example.domain.model.SplitMode
import com.example.domain.model.TourSummary
import com.example.domain.model.TripNote
import com.example.domain.model.VisitingPlace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

data class TourBackupSnapshot(
    val tour: TourSummary,
    val attendees: List<Attendee>,
    val places: List<VisitingPlace>,
    val itineraryItems: List<ItineraryItem>,
    val categoryBudgets: List<CategoryBudget>,
    val budgetItems: List<BudgetEstimateItem>,
    val expenses: List<ExpenseDetail>,
    val contributions: List<ContributionRecord>,
    val checklists: List<ChecklistItem>,
    val notes: List<TripNote>
)

object ProjectBackupUtil {
    const val BACKUP_FORMAT_TAG = "travel_buddy_backup"
    const val BACKUP_SCHEMA_VERSION = 1
    const val BACKUP_MIME_TYPE = "application/json"
    const val MAX_BACKUP_BYTES = 10L * 1024L * 1024L // 10 MB safety limit

    fun suggestedFileName(tourName: String): String {
        val slug = tourName.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "travel_buddy_tour" }
        return "${slug}_backup.travelbuddy.json"
    }

    suspend fun generateBackupFile(context: Context, snapshot: TourBackupSnapshot): File =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(dir, suggestedFileName(snapshot.tour.name))
            outFile.writeText(encodeToJson(snapshot), Charsets.UTF_8)
            outFile
        }

    fun buildShareIntent(context: Context, file: File, tourName: String): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = BACKUP_MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "$tourName — Travel Buddy Project Backup")
            putExtra(
                Intent.EXTRA_TEXT,
                "Open this backup file in Travel Buddy (Home → Import Backup) to load \"$tourName\" on another device."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun encodeToJson(snapshot: TourBackupSnapshot): String {
        val root = JSONObject()
        root.put("format", BACKUP_FORMAT_TAG)
        root.put("schemaVersion", BACKUP_SCHEMA_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        val t = snapshot.tour
        root.put(
            "tour",
            JSONObject().apply {
                put("name", t.name)
                put("currencySymbol", t.currencySymbol)
                put("startDate", t.startDate)
                put("endDate", t.endDate)
                put("createdAt", t.createdAt)
                put("priority", t.priority.name)
                put("priorityColorHex", t.priorityColorHex)
                put("startingPoint", t.startingPoint)
                put("endingPoint", t.endingPoint)
            }
        )

        root.put(
            "attendees",
            JSONArray().apply {
                snapshot.attendees.forEach { a ->
                    put(
                        JSONObject().apply {
                            put("id", a.id)
                            put("name", a.name)
                            put("avatarColorHex", a.avatarColorHex)
                            put("shareWeight", a.shareWeight)
                        }
                    )
                }
            }
        )

        root.put(
            "places",
            JSONArray().apply {
                snapshot.places.forEach { p ->
                    put(
                        JSONObject().apply {
                            put("id", p.id)
                            put("name", p.name)
                            put("startDayOffset", p.startDayOffset)
                            put("endDayOffset", p.endDayOffset)
                            put("notes", p.notes)
                            put("sortOrder", p.sortOrder)
                        }
                    )
                }
            }
        )

        root.put(
            "itineraryItems",
            JSONArray().apply {
                snapshot.itineraryItems.forEach { item ->
                    put(
                        JSONObject().apply {
                            put("dayOffset", item.dayOffset)
                            put("timeLabel", item.timeLabel)
                            put("title", item.title)
                            put("placeId", item.placeId ?: JSONObject.NULL)
                            put("notes", item.notes)
                            put("estimatedCost", item.estimatedCost)
                            put("category", item.category.name)
                            put("reminderMinutesBefore", item.reminderMinutesBefore ?: JSONObject.NULL)
                        }
                    )
                }
            }
        )

        root.put(
            "categoryBudgets",
            JSONArray().apply {
                snapshot.categoryBudgets.forEach { b ->
                    put(
                        JSONObject().apply {
                            put("category", b.category.name)
                            put("estimatedAmount", b.estimatedAmount)
                        }
                    )
                }
            }
        )

        root.put(
            "budgetItems",
            JSONArray().apply {
                snapshot.budgetItems.forEach { b ->
                    put(
                        JSONObject().apply {
                            put("title", b.title)
                            put("category", b.category.name)
                            put("subCategory", b.subCategory)
                            put("unitCost", b.unitCost)
                            put("quantity", b.quantity)
                            put("unitLabel", b.unitLabel)
                            put("dayOffset", b.dayOffset ?: JSONObject.NULL)
                            put("dayOffsets", JSONArray(b.effectiveDayOffsets))
                            put("placeId", b.placeId ?: JSONObject.NULL)
                            put("notes", b.notes)
                            put("referenceUrl", b.referenceUrl)
                        }
                    )
                }
            }
        )

        root.put(
            "expenses",
            JSONArray().apply {
                snapshot.expenses.forEach { exp ->
                    put(
                        JSONObject().apply {
                            put("title", exp.title)
                            put("category", exp.category.name)
                            put("subCategory", exp.subCategory)
                            put("totalAmount", exp.totalAmount)
                            put("tipAmount", exp.tipAmount)
                            put("dayOffset", exp.dayOffset)
                            put("dayOffsets", JSONArray(exp.effectiveDayOffsets))
                            put("placeId", exp.placeId ?: JSONObject.NULL)
                            put("splitMode", exp.splitMode.name)
                            put("paidFromPool", exp.paidFromPool)
                            put("notes", exp.notes)
                            put("referenceUrl", exp.referenceUrl)
                            put("createdAt", exp.createdAt)
                            put(
                                "payers",
                                JSONArray().apply {
                                    exp.payers.forEach { p ->
                                        put(
                                            JSONObject().apply {
                                                put("attendeeId", p.attendeeId)
                                                put("attendeeName", p.attendeeName)
                                                put("amountPaid", p.amountPaid)
                                            }
                                        )
                                    }
                                }
                            )
                            put(
                                "shares",
                                JSONArray().apply {
                                    exp.shares.forEach { s ->
                                        put(
                                            JSONObject().apply {
                                                put("attendeeId", s.attendeeId)
                                                put("attendeeName", s.attendeeName)
                                                put("shareAmount", s.shareAmount)
                                                put("weight", s.weight)
                                            }
                                        )
                                    }
                                }
                            )
                        }
                    )
                }
            }
        )

        root.put(
            "contributions",
            JSONArray().apply {
                snapshot.contributions.forEach { c ->
                    put(
                        JSONObject().apply {
                            put("fromAttendeeId", c.fromAttendeeId)
                            put("fromAttendeeName", c.fromAttendeeName)
                            put("toAttendeeId", c.toAttendeeId ?: JSONObject.NULL)
                            put("toAttendeeName", c.toAttendeeName ?: JSONObject.NULL)
                            put("amount", c.amount)
                            put("dayOffset", c.dayOffset)
                            put("note", c.note)
                            put("createdAt", c.createdAt)
                        }
                    )
                }
            }
        )

        root.put(
            "checklists",
            JSONArray().apply {
                snapshot.checklists.forEach { item ->
                    put(
                        JSONObject().apply {
                            put("type", item.type.name)
                            put("title", item.title)
                            put("categoryTag", item.categoryTag)
                            put("quantity", item.quantity)
                            put("assignedAttendeeId", item.assignedAttendeeId ?: JSONObject.NULL)
                            put("assignedAttendeeName", item.assignedAttendeeName ?: JSONObject.NULL)
                            put("isCompleted", item.isCompleted)
                            put("createdAt", item.createdAt)
                        }
                    )
                }
            }
        )

        root.put(
            "notes",
            JSONArray().apply {
                snapshot.notes.forEach { n ->
                    put(
                        JSONObject().apply {
                            put("title", n.title)
                            put("content", n.content)
                            put("colorTag", n.colorTag.name)
                            put("isPinned", n.isPinned)
                            put("updatedAt", n.updatedAt)
                        }
                    )
                }
            }
        )

        return root.toString(2)
    }

    fun decodeFromJson(rawJson: String): TourBackupSnapshot {
        val root = try {
            JSONObject(rawJson)
        } catch (_: Exception) {
            throw IllegalArgumentException("This file is not a valid JSON backup.")
        }

        val format = root.optString("format", "")
        if (format != BACKUP_FORMAT_TAG) {
            throw IllegalArgumentException("This file is not a Travel Buddy project backup.")
        }
        val version = root.optInt("schemaVersion", 0)
        if (version < 1 || version > BACKUP_SCHEMA_VERSION) {
            throw IllegalArgumentException("Unsupported backup version ($version). Please update Travel Buddy.")
        }

        val tourObj = root.optJSONObject("tour")
            ?: throw IllegalArgumentException("Backup file is missing tour details.")
        val tourName = tourObj.optString("name", "").trim()
        if (tourName.isBlank()) {
            throw IllegalArgumentException("Backup tour name is missing.")
        }
        val startDate = tourObj.optString("startDate", TripDateUtil.todayIso()).ifBlank { TripDateUtil.todayIso() }
        val endDate = tourObj.optString("endDate", startDate).ifBlank { startDate }

        val tour = TourSummary(
            id = 0L,
            name = tourName,
            currencySymbol = tourObj.optString("currencySymbol", "LKR").ifBlank { "LKR" },
            startDate = startDate,
            endDate = endDate,
            createdAt = tourObj.optLong("createdAt", System.currentTimeMillis()),
            priority = safeEnum(tourObj.optString("priority"), ProjectPriority.MEDIUM),
            priorityColorHex = tourObj.optLong("priorityColorHex", 0L),
            startingPoint = tourObj.optString("startingPoint", ""),
            endingPoint = tourObj.optString("endingPoint", "")
        )

        val attendeesArr = root.optJSONArray("attendees") ?: JSONArray()
        val attendees = buildList {
            for (i in 0 until attendeesArr.length()) {
                val obj = attendeesArr.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim()
                if (name.isBlank()) continue
                val shareWeight = obj.optDouble("shareWeight", 1.0)
                    .takeIf { it.isFinite() && it > 0.0 } ?: 1.0
                add(
                    Attendee(
                        id = obj.optLong("id", (i + 1).toLong()),
                        tourId = 0L,
                        name = name,
                        avatarColorHex = obj.optLong("avatarColorHex", 0xFF38BDF8L),
                        shareWeight = shareWeight
                    )
                )
            }
        }

        val placesArr = root.optJSONArray("places") ?: JSONArray()
        val places = buildList {
            for (i in 0 until placesArr.length()) {
                val obj = placesArr.optJSONObject(i) ?: continue
                val name = obj.optString("name", "").trim()
                if (name.isBlank()) continue
                val startOff = obj.optInt("startDayOffset", 0).coerceAtLeast(0)
                val endOff = obj.optInt("endDayOffset", startOff).coerceAtLeast(startOff)
                add(
                    VisitingPlace(
                        id = obj.optLong("id", (i + 1).toLong()),
                        tourId = 0L,
                        name = name,
                        startDayOffset = startOff,
                        endDayOffset = endOff,
                        notes = obj.optString("notes", ""),
                        sortOrder = obj.optInt("sortOrder", i)
                    )
                )
            }
        }

        val itinArr = root.optJSONArray("itineraryItems") ?: JSONArray()
        val itineraryItems = buildList {
            for (i in 0 until itinArr.length()) {
                val obj = itinArr.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim()
                if (title.isBlank()) continue
                val placeId = obj.optNullableLong("placeId")
                val reminder = obj.optNullableInt("reminderMinutesBefore")
                add(
                    ItineraryItem(
                        id = 0L,
                        tourId = 0L,
                        dayOffset = obj.optInt("dayOffset", 0).coerceAtLeast(0),
                        timeLabel = obj.optString("timeLabel", ""),
                        title = title,
                        placeId = placeId,
                        placeName = null,
                        notes = obj.optString("notes", ""),
                        estimatedCost = obj.optDouble("estimatedCost", 0.0).coerceAtLeast(0.0),
                        category = safeEnum(obj.optString("category"), ExpenseCategory.ATTRACTION),
                        reminderMinutesBefore = reminder
                    )
                )
            }
        }

        val catBudgetsArr = root.optJSONArray("categoryBudgets") ?: JSONArray()
        val categoryBudgets = buildList {
            for (i in 0 until catBudgetsArr.length()) {
                val obj = catBudgetsArr.optJSONObject(i) ?: continue
                val amount = obj.optDouble("estimatedAmount", 0.0)
                if (amount <= 0.0) continue
                add(
                    CategoryBudget(
                        id = 0L,
                        tourId = 0L,
                        category = safeEnum(obj.optString("category"), ExpenseCategory.ACCOMMODATION),
                        estimatedAmount = amount
                    )
                )
            }
        }

        val budgetItemsArr = root.optJSONArray("budgetItems") ?: JSONArray()
        val budgetItems = buildList {
            for (i in 0 until budgetItemsArr.length()) {
                val obj = budgetItemsArr.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim()
                if (title.isBlank()) continue
                val cat = safeEnum(obj.optString("category"), ExpenseCategory.ACCOMMODATION)
                val dayOffsets = obj.optIntList("dayOffsets")
                val singleDay = obj.optNullableInt("dayOffset")
                val mergedDays = dayOffsets.ifEmpty { singleDay?.let { listOf(it) } ?: emptyList() }.distinct().sorted()
                add(
                    BudgetEstimateItem(
                        id = 0L,
                        tourId = 0L,
                        title = title,
                        category = cat,
                        subCategory = obj.optString("subCategory", cat.subCategories.first()).ifBlank { cat.subCategories.first() },
                        unitCost = obj.optDouble("unitCost", 0.0).coerceAtLeast(0.0),
                        quantity = obj.optDouble("quantity", 1.0).coerceAtLeast(0.01),
                        unitLabel = obj.optString("unitLabel", "item").ifBlank { "item" },
                        dayOffset = mergedDays.firstOrNull(),
                        dayOffsets = mergedDays,
                        placeId = obj.optNullableLong("placeId"),
                        placeName = null,
                        notes = obj.optString("notes", ""),
                        referenceUrl = WebLinkUtil.normalizeWebUrl(obj.optString("referenceUrl", "")) ?: ""
                    )
                )
            }
        }

        val expensesArr = root.optJSONArray("expenses") ?: JSONArray()
        val expenses = buildList {
            for (i in 0 until expensesArr.length()) {
                val obj = expensesArr.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim()
                if (title.isBlank()) continue
                val cat = safeEnum(obj.optString("category"), ExpenseCategory.FOOD)
                val dayOff = obj.optInt("dayOffset", 0).coerceAtLeast(0)
                val dayOffsets = obj.optIntList("dayOffsets").ifEmpty { listOf(dayOff) }.distinct().sorted()

                val payersArr = obj.optJSONArray("payers") ?: JSONArray()
                val payers = buildList {
                    for (j in 0 until payersArr.length()) {
                        val p = payersArr.optJSONObject(j) ?: continue
                        val amt = p.optDouble("amountPaid", 0.0)
                        if (amt <= 0.0) continue
                        add(
                            ExpensePayer(
                                attendeeId = p.optLong("attendeeId", 0L),
                                attendeeName = p.optString("attendeeName", "Guest"),
                                amountPaid = amt
                            )
                        )
                    }
                }

                val sharesArr = obj.optJSONArray("shares") ?: JSONArray()
                val shares = buildList {
                    for (j in 0 until sharesArr.length()) {
                        val s = sharesArr.optJSONObject(j) ?: continue
                        add(
                            ExpenseParticipantShare(
                                attendeeId = s.optLong("attendeeId", 0L),
                                attendeeName = s.optString("attendeeName", "Guest"),
                                shareAmount = s.optDouble("shareAmount", 0.0).coerceAtLeast(0.0),
                                weight = s.optDouble("weight", 1.0).coerceAtLeast(0.0)
                            )
                        )
                    }
                }

                add(
                    ExpenseDetail(
                        id = 0L,
                        tourId = 0L,
                        title = title,
                        category = cat,
                        subCategory = obj.optString("subCategory", cat.subCategories.first()).ifBlank { cat.subCategories.first() },
                        totalAmount = obj.optDouble("totalAmount", 0.0).coerceAtLeast(0.0),
                        tipAmount = obj.optDouble("tipAmount", 0.0).coerceAtLeast(0.0),
                        dayOffset = dayOffsets.first(),
                        dayOffsets = dayOffsets,
                        placeId = obj.optNullableLong("placeId"),
                        placeName = null,
                        splitMode = safeEnum(obj.optString("splitMode"), SplitMode.EQUAL),
                        paidFromPool = obj.optBoolean("paidFromPool", false),
                        notes = obj.optString("notes", ""),
                        receiptPhotoPath = null, // Device-local receipt paths are not transferable across devices
                        referenceUrl = WebLinkUtil.normalizeWebUrl(obj.optString("referenceUrl", "")) ?: "",
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                        payers = payers,
                        shares = shares
                    )
                )
            }
        }

        val contribsArr = root.optJSONArray("contributions") ?: JSONArray()
        val contributions = buildList {
            for (i in 0 until contribsArr.length()) {
                val obj = contribsArr.optJSONObject(i) ?: continue
                val amount = obj.optDouble("amount", 0.0)
                if (amount <= 0.0) continue
                add(
                    ContributionRecord(
                        id = 0L,
                        tourId = 0L,
                        fromAttendeeId = obj.optLong("fromAttendeeId", 0L),
                        fromAttendeeName = obj.optString("fromAttendeeName", "Guest"),
                        toAttendeeId = obj.optNullableLong("toAttendeeId"),
                        toAttendeeName = obj.optNullableString("toAttendeeName"),
                        amount = amount,
                        dayOffset = obj.optInt("dayOffset", 0).coerceAtLeast(0),
                        note = obj.optString("note", ""),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val checkArr = root.optJSONArray("checklists") ?: JSONArray()
        val checklists = buildList {
            for (i in 0 until checkArr.length()) {
                val obj = checkArr.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim()
                if (title.isBlank()) continue
                add(
                    ChecklistItem(
                        id = 0L,
                        tourId = 0L,
                        type = safeEnum(obj.optString("type"), ChecklistType.TODO),
                        title = title,
                        categoryTag = obj.optString("categoryTag", "General").ifBlank { "General" },
                        quantity = obj.optString("quantity", ""),
                        assignedAttendeeId = obj.optNullableLong("assignedAttendeeId"),
                        assignedAttendeeName = obj.optNullableString("assignedAttendeeName"),
                        isCompleted = obj.optBoolean("isCompleted", false),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }

        val notesArr = root.optJSONArray("notes") ?: JSONArray()
        val notes = buildList {
            for (i in 0 until notesArr.length()) {
                val obj = notesArr.optJSONObject(i) ?: continue
                val title = obj.optString("title", "").trim()
                if (title.isBlank()) continue
                add(
                    TripNote(
                        id = 0L,
                        tourId = 0L,
                        title = title,
                        content = obj.optString("content", ""),
                        colorTag = safeEnum(obj.optString("colorTag"), NoteAccent.CYAN),
                        isPinned = obj.optBoolean("isPinned", false),
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }
        }

        return TourBackupSnapshot(
            tour = tour,
            attendees = attendees,
            places = places,
            itineraryItems = itineraryItems,
            categoryBudgets = categoryBudgets,
            budgetItems = budgetItems,
            expenses = expenses,
            contributions = contributions,
            checklists = checklists,
            notes = notes
        )
    }

    private inline fun <reified T : Enum<T>> safeEnum(name: String?, fallback: T): T {
        if (name.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<T>(name) }.getOrDefault(fallback)
    }

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (!has(key) || isNull(key)) null else optLong(key)

    private fun JSONObject.optNullableInt(key: String): Int? =
        if (!has(key) || isNull(key)) null else optInt(key)

    private fun JSONObject.optNullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotBlank() }

    private fun JSONObject.optIntList(key: String): List<Int> {
        val arr = optJSONArray(key) ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val v = arr.optInt(i, -1)
                if (v >= 0) add(v)
            }
        }
    }
}
