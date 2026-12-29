package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.example.domain.model.ChecklistType
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.NoteAccent
import com.example.domain.model.ProjectPriority
import com.example.domain.model.ProjectTaskStatus
import com.example.domain.model.SplitMode

@Entity(tableName = "tours")
data class TourEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val currencySymbol: String,
    val startDate: String,
    val endDate: String,
    val createdAt: Long = System.currentTimeMillis(),
    val priority: ProjectPriority = ProjectPriority.MEDIUM,
    val priorityColorHex: Long = 0L,
    val startingPoint: String = "",
    val endingPoint: String = ""
)

@Entity(
    tableName = "attendees",
    foreignKeys = [
        ForeignKey(
            entity = TourEntity::class,
            parentColumns = ["id"],
            childColumns = ["tourId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tourId")]
)
data class AttendeeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tourId: Long,
    val name: String,
    val avatarColorHex: Long,
    val shareWeight: Double = 1.0
)

@Entity(
    tableName = "visiting_places",
    foreignKeys = [
        ForeignKey(
            entity = TourEntity::class,
            parentColumns = ["id"],
            childColumns = ["tourId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tourId")]
)
data class PlaceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tourId: Long,
    val name: String,
    val startDayOffset: Int,
    val endDayOffset: Int,
    val notes: String = "",
    val sortOrder: Int = 0
)

@Entity(
    tableName = "itinerary_items",
    foreignKeys = [
        ForeignKey(
            entity = TourEntity::class,
            parentColumns = ["id"],
            childColumns = ["tourId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tourId")]
)
data class ItineraryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tourId: Long,
    val dayOffset: Int,
    val timeLabel: String = "",
    val title: String,
    val placeId: Long? = null,
    val notes: String = "",
    val estimatedCost: Double = 0.0,
    val category: ExpenseCategory = ExpenseCategory.ATTRACTION,
    val reminderMinutesBefore: Int? = null
)

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = TourEntity::class,
            parentColumns = ["id"],
            childColumns = ["tourId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tourId")]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tourId: Long,
    val title: String,
    val category: ExpenseCategory,
    val subCategory: String,
    val totalAmount: Double,
    val tipAmount: Double = 0.0,
    val dayOffset: Int,
    val dayOffsets: List<Int> = emptyList(),
    val placeId: Long?,
    val splitMode: SplitMode,
    val paidFromPool: Boolean = false,
    val notes: String = "",
    val receiptPhotoPath: String? = null,
    val referenceUrl: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "expense_payments",
    foreignKeys = [
        ForeignKey(
            entity = ExpenseEntity::class,
            parentColumns = ["id"],
            childColumns = ["expenseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("expenseId"), Index("attendeeId")]
)
data class ExpensePaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val expenseId: Long,
    val attendeeId: Long,
    val amountPaid: Double
)

@Entity(
    tableName = "expense_shares",
    foreignKeys = [
        ForeignKey(
            entity = ExpenseEntity::class,
            parentColumns = ["id"],
            childColumns = ["expenseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("expenseId"), Index("attendeeId")]
)
data class ExpenseShareEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val expenseId: Long,
    val attendeeId: Long,
    val shareAmount: Double,
    val weight: Double = 1.0
)

@Entity(
    tableName = "contributions",
    foreignKeys = [
        ForeignKey(
            entity = TourEntity::class,
            parentColumns = ["id"],
            childColumns = ["tourId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tourId")]
)
data class ContributionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tourId: Long,
    val fromAttendeeId: Long,
    val toAttendeeId: Long?,
    val amount: Double,
    val dayOffset: Int,
    val note: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "checklist_items",
    foreignKeys = [
        ForeignKey(
            entity = TourEntity::class,
            parentColumns = ["id"],
            childColumns = ["tourId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tourId")]
)
data class ChecklistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tourId: Long,
    val type: ChecklistType,
    val title: String,
    val categoryTag: String,
    val quantity: String = "",
    val assignedAttendeeId: Long? = null,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "trip_notes",
    foreignKeys = [
        ForeignKey(
            entity = TourEntity::class,
            parentColumns = ["id"],
            childColumns = ["tourId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tourId")]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tourId: Long,
    val title: String,
    val content: String,
    val colorTag: NoteAccent = NoteAccent.CYAN,
    val isPinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "category_budgets",
    foreignKeys = [
        ForeignKey(
            entity = TourEntity::class,
            parentColumns = ["id"],
            childColumns = ["tourId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tourId")]
)
data class CategoryBudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tourId: Long,
    val category: ExpenseCategory,
    val estimatedAmount: Double
)

@Entity(
    tableName = "budget_estimate_items",
    foreignKeys = [
        ForeignKey(
            entity = TourEntity::class,
            parentColumns = ["id"],
            childColumns = ["tourId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tourId")]
)
data class BudgetEstimateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tourId: Long,
    val title: String,
    val category: ExpenseCategory,
    val subCategory: String,
    val unitCost: Double,
    val quantity: Double = 1.0,
    val unitLabel: String = "item",
    val dayOffset: Int? = null,
    val dayOffsets: List<Int> = emptyList(),
    val placeId: Long? = null,
    val notes: String = "",
    val referenceUrl: String = ""
)

@Entity(
    tableName = "project_tasks",
    foreignKeys = [
        ForeignKey(
            entity = TourEntity::class,
            parentColumns = ["id"],
            childColumns = ["tourId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("tourId")]
)
data class ProjectTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tourId: Long,
    val title: String,
    val description: String = "",
    val priority: ProjectPriority = ProjectPriority.MEDIUM,
    val customColorHex: Long = 0L,
    val status: ProjectTaskStatus = ProjectTaskStatus.TODO,
    val assignedAttendeeId: Long? = null,
    val dueDayOffset: Int? = null,
    val referenceUrl: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

class TripTypeConverters {
    @TypeConverter
    fun fromExpenseCategory(value: ExpenseCategory): String = value.name

    @TypeConverter
    fun toExpenseCategory(value: String): ExpenseCategory = ExpenseCategory.valueOf(value)

    @TypeConverter
    fun fromSplitMode(value: SplitMode): String = value.name

    @TypeConverter
    fun toSplitMode(value: String): SplitMode = SplitMode.valueOf(value)

    @TypeConverter
    fun fromChecklistType(value: ChecklistType): String = value.name

    @TypeConverter
    fun toChecklistType(value: String): ChecklistType = ChecklistType.valueOf(value)

    @TypeConverter
    fun fromNoteAccent(value: NoteAccent): String = value.name

    @TypeConverter
    fun toNoteAccent(value: String): NoteAccent = NoteAccent.valueOf(value)

    @TypeConverter
    fun fromDayOffsets(value: List<Int>): String =
        value.distinct().sorted().joinToString(",")

    @TypeConverter
    fun toDayOffsets(value: String): List<Int> =
        if (value.isBlank()) emptyList()
        else value.split(",").mapNotNull { it.trim().toIntOrNull() }.distinct().sorted()

    @TypeConverter
    fun fromProjectPriority(value: ProjectPriority): String = value.name

    @TypeConverter
    fun toProjectPriority(value: String): ProjectPriority =
        runCatching { ProjectPriority.valueOf(value) }.getOrDefault(ProjectPriority.MEDIUM)

    @TypeConverter
    fun fromProjectTaskStatus(value: ProjectTaskStatus): String = value.name

    @TypeConverter
    fun toProjectTaskStatus(value: String): ProjectTaskStatus =
        runCatching { ProjectTaskStatus.valueOf(value) }.getOrDefault(ProjectTaskStatus.TODO)
}
