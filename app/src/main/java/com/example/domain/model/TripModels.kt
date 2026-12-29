package com.example.domain.model

import kotlin.math.abs
import kotlin.math.roundToLong

enum class ExpenseCategory(
    val displayName: String,
    val subCategories: List<String>
) {
    ACCOMMODATION(
        displayName = "Accommodation",
        subCategories = listOf("Hotel / Resort", "Villa / Cabin", "Hostel", "Homestay", "Camping")
    ),
    TRANSPORTATION(
        displayName = "Transportation",
        subCategories = listOf("Bus", "Train", "Taxi", "Fuel / Rental", "Air Ticket", "Ferry / Flight")
    ),
    ATTRACTION(
        displayName = "Attraction Access",
        subCategories = listOf("Entry Ticket", "Guided Tour", "Safari / Park", "Museum / Show")
    ),
    ENTERTAINMENT(
        displayName = "Entertainment",
        subCategories = listOf("Liquor", "Chasers", "Bites", "Smokes", "Miscellaneous")
    ),
    FOOD(
        displayName = "Food",
        subCategories = listOf("Breakfast", "Lunch", "Dinner", "Snacks")
    ),
    GROCERIES(
        displayName = "Groceries",
        subCategories = listOf("Fresh Produce", "Snacks & Drinks", "Water & Ice", "Cooking Supplies", "Toiletries & Essentials")
    ),
    TIPPING(
        displayName = "Tipping",
        subCategories = listOf("Driver / Guide", "Restaurant / Bar", "Hotel / Bellboy", "Other Tip")
    )
}

enum class SplitMode(val displayName: String) {
    EQUAL("Equal Split"),
    WEIGHTED("By Shares"),
    EXACT("Custom Amounts")
}

enum class ChecklistType(val displayName: String) {
    TODO("To-Do List"),
    SHOPPING("Shopping List")
}

enum class NoteAccent(val displayName: String) {
    CYAN("Glacier Cyan"),
    AMBER("Sunset Amber"),
    EMERALD("Aurora Mint"),
    ROSE("Twilight Rose"),
    VIOLET("Mist Violet")
}

enum class ProjectPriority(
    val displayName: String,
    val defaultColorHex: Long
) {
    CRITICAL("Critical", 0xFFFB7185L),
    HIGH("High", 0xFFFBBF24L),
    MEDIUM("Medium", 0xFF38BDF8L),
    LOW("Low", 0xFF34D399L)
}

enum class ProjectTaskStatus(val displayName: String) {
    TODO("To Do"),
    IN_PROGRESS("In Progress"),
    DONE("Done")
}

object PriorityColorPalette {
    val swatches: List<Pair<String, Long>> = listOf(
        "Coral" to 0xFFFB7185L,
        "Amber" to 0xFFFBBF24L,
        "Cyan" to 0xFF38BDF8L,
        "Mint" to 0xFF34D399L,
        "Violet" to 0xFFA78BFAL,
        "Lime" to 0xFFA3E635L,
        "Teal" to 0xFF2DD4BFL,
        "Rose" to 0xFFF472B6L
    )
}

data class TourSummary(
    val id: Long,
    val name: String,
    val currencySymbol: String,
    val startDate: String,
    val endDate: String,
    val createdAt: Long,
    val priority: ProjectPriority = ProjectPriority.MEDIUM,
    val priorityColorHex: Long = 0L,
    val startingPoint: String = "",
    val endingPoint: String = ""
) {
    val effectivePriorityColorHex: Long
        get() = if (priorityColorHex != 0L) priorityColorHex else priority.defaultColorHex
}

data class ProjectTask(
    val id: Long = 0,
    val tourId: Long,
    val title: String,
    val description: String = "",
    val priority: ProjectPriority = ProjectPriority.MEDIUM,
    val customColorHex: Long = 0L,
    val status: ProjectTaskStatus = ProjectTaskStatus.TODO,
    val assignedAttendeeId: Long? = null,
    val assignedAttendeeName: String? = null,
    val dueDayOffset: Int? = null,
    val referenceUrl: String = "",
    val createdAt: Long = 0L
) {
    val effectiveColorHex: Long
        get() = if (customColorHex != 0L) customColorHex else priority.defaultColorHex
}

data class Attendee(
    val id: Long,
    val tourId: Long,
    val name: String,
    val avatarColorHex: Long,
    val shareWeight: Double = 1.0
)

fun sanitizeShareWeight(weight: Double): Double =
    if (weight.isFinite() && weight > 0.0) kotlin.math.round(weight * 100.0) / 100.0 else 1.0

fun formatShareWeight(weight: Double): String {
    val safe = sanitizeShareWeight(weight)
    return if (abs(safe - safe.toLong().toDouble()) < 0.001) {
        safe.toLong().toString()
    } else {
        String.format(java.util.Locale.US, "%.2f", safe).trimEnd('0').trimEnd('.')
    }
}

fun List<Attendee>.totalShareUnits(): Double =
    sumOf { sanitizeShareWeight(it.shareWeight) }

data class VisitingPlace(
    val id: Long,
    val tourId: Long,
    val name: String,
    val startDayOffset: Int,
    val endDayOffset: Int,
    val notes: String,
    val sortOrder: Int = 0
)

enum class ReminderLeadOption(
    val minutesBefore: Int?,
    val shortLabel: String,
    val displayName: String
) {
    OFF(null, "Off", "No reminder"),
    AT_TIME(0, "At time", "At event time"),
    MIN_15(15, "15m", "15 min before"),
    MIN_30(30, "30m", "30 min before"),
    HOUR_1(60, "1h", "1 hour before"),
    DAY_1(1440, "1d", "1 day before");

    companion object {
        fun labelForMinutes(minutes: Int?): String {
            if (minutes == null) return "Off"
            return entries.firstOrNull { it.minutesBefore == minutes }?.displayName
                ?: if (minutes >= 60) "${minutes / 60}h before" else "${minutes}m before"
        }
    }
}

data class ItineraryItem(
    val id: Long,
    val tourId: Long,
    val dayOffset: Int,
    val timeLabel: String,
    val title: String,
    val placeId: Long?,
    val placeName: String?,
    val notes: String,
    val estimatedCost: Double = 0.0,
    val category: ExpenseCategory = ExpenseCategory.ATTRACTION,
    val reminderMinutesBefore: Int? = null
)

data class ExpensePayer(
    val attendeeId: Long,
    val attendeeName: String,
    val amountPaid: Double
)

data class ExpenseParticipantShare(
    val attendeeId: Long,
    val attendeeName: String,
    val shareAmount: Double,
    val weight: Double
)

data class ExpenseDetail(
    val id: Long,
    val tourId: Long,
    val title: String,
    val category: ExpenseCategory,
    val subCategory: String,
    val totalAmount: Double,
    val tipAmount: Double = 0.0,
    val dayOffset: Int,
    val dayOffsets: List<Int> = listOf(dayOffset),
    val placeId: Long?,
    val placeName: String?,
    val splitMode: SplitMode,
    val paidFromPool: Boolean,
    val notes: String,
    val receiptPhotoPath: String? = null,
    val referenceUrl: String = "",
    val createdAt: Long,
    val payers: List<ExpensePayer>,
    val shares: List<ExpenseParticipantShare>
) {
    val effectiveDayOffsets: List<Int>
        get() = dayOffsets.ifEmpty { listOf(dayOffset) }.distinct().sorted()
}

data class ContributionRecord(
    val id: Long,
    val tourId: Long,
    val fromAttendeeId: Long,
    val fromAttendeeName: String,
    val toAttendeeId: Long?,
    val toAttendeeName: String?,
    val amount: Double,
    val dayOffset: Int,
    val note: String,
    val createdAt: Long
)

data class ChecklistItem(
    val id: Long,
    val tourId: Long,
    val type: ChecklistType,
    val title: String,
    val categoryTag: String,
    val quantity: String,
    val assignedAttendeeId: Long?,
    val assignedAttendeeName: String?,
    val isCompleted: Boolean,
    val createdAt: Long
)

data class TripNote(
    val id: Long,
    val tourId: Long,
    val title: String,
    val content: String,
    val colorTag: NoteAccent,
    val isPinned: Boolean,
    val updatedAt: Long
)

data class AttendeeLedger(
    val attendee: Attendee,
    val directExpensePaid: Double,
    val poolDeposits: Double,
    val transfersSent: Double,
    val transfersReceived: Double,
    val totalContributed: Double,
    val totalFairShare: Double,
    val netBalance: Double // positive = owed money back; negative = owes money
)

data class SettlementTransfer(
    val fromAttendee: Attendee,
    val toAttendee: Attendee,
    val amount: Double
)

data class CategoryBreakdown(
    val category: ExpenseCategory,
    val totalAmount: Double,
    val percentage: Float,
    val subTotals: Map<String, Double>
)

data class CategoryBudget(
    val id: Long = 0,
    val tourId: Long,
    val category: ExpenseCategory,
    val estimatedAmount: Double
)

data class BudgetEstimateItem(
    val id: Long = 0,
    val tourId: Long,
    val title: String,
    val category: ExpenseCategory,
    val subCategory: String,
    val unitCost: Double,
    val quantity: Double = 1.0,
    val unitLabel: String = "item",
    val dayOffset: Int? = null,
    val dayOffsets: List<Int> = dayOffset?.let { listOf(it) } ?: emptyList(),
    val placeId: Long? = null,
    val placeName: String? = null,
    val notes: String = "",
    val referenceUrl: String = ""
) {
    val effectiveDayOffsets: List<Int>
        get() = dayOffsets.ifEmpty { dayOffset?.let { listOf(it) } ?: emptyList() }.distinct().sorted()

    val estimatedTotal: Double
        get() = TourFinanceCalculator.round2(unitCost * quantity)
}

data class SubCategoryEstimateComparison(
    val subCategory: String,
    val estimatedAmount: Double,
    val actualAmount: Double,
    val difference: Double
)

data class CategoryEstimateComparison(
    val category: ExpenseCategory,
    val estimatedAmount: Double,
    val actualAmount: Double,
    val difference: Double, // positive = over estimate, negative = under estimate
    val stopEstimateSum: Double = 0.0,
    val budgetItemEstimateSum: Double = 0.0,
    val subCategoryComparisons: List<SubCategoryEstimateComparison> = emptyList()
)

data class TourFinancialSummary(
    val totalSpend: Double,
    val totalTips: Double = 0.0,
    val totalEstimatedCost: Double = 0.0,
    val perPersonEstimatedCost: Double = 0.0,
    val perPersonAverage: Double,
    val totalPoolDeposited: Double,
    val totalPoolSpent: Double,
    val unspentPoolBalance: Double,
    val categoryBreakdowns: List<CategoryBreakdown>,
    val estimateComparisons: List<CategoryEstimateComparison> = emptyList(),
    val attendeeLedgers: List<AttendeeLedger>,
    val settlements: List<SettlementTransfer>
)

data class PlaceGeoPoint(
    val placeId: Long,
    val placeName: String,
    val resolvedName: String,
    val latitude: Double,
    val longitude: Double
)

data class RouteLeg(
    val fromPlace: VisitingPlace,
    val toPlace: VisitingPlace,
    val distanceKm: Double,
    val durationMinutes: Int,
    val isRoadRouted: Boolean = false
)

data class TourRoutePlan(
    val orderedPlaces: List<VisitingPlace> = emptyList(),
    val optimizedPlaces: List<VisitingPlace> = emptyList(),
    val legs: List<RouteLeg> = emptyList(),
    val totalDistanceKm: Double = 0.0,
    val totalDurationMinutes: Int = 0,
    val googleMapsUrl: String? = null,
    val canOptimizeOrder: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val startingPoint: String = "",
    val endingPoint: String = "",
    val hasExplicitStart: Boolean = false,
    val hasExplicitEnd: Boolean = false
)

data class DayWeather(
    val isoDate: String,
    val dayOffset: Int,
    val weatherCode: Int,
    val conditionLabel: String,
    val tempMinC: Double,
    val tempMaxC: Double,
    val rainProbabilityPct: Int,
    val windMaxKmh: Double
)

data class PlaceWeatherState(
    val placeId: Long,
    val placeName: String,
    val resolvedLocationName: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isForecastAvailable: Boolean = true,
    val note: String? = null,
    val dailyForecasts: List<DayWeather> = emptyList()
)

object TourFinanceCalculator {

    fun calculate(
        attendees: List<Attendee>,
        expenses: List<ExpenseDetail>,
        contributions: List<ContributionRecord>,
        itineraryItems: List<ItineraryItem> = emptyList(),
        categoryBudgets: List<CategoryBudget> = emptyList(),
        budgetItems: List<BudgetEstimateItem> = emptyList()
    ): TourFinancialSummary {
        val totalSpend = expenses.sumOf { it.totalAmount }
        val totalTips = expenses.sumOf {
            if (it.category == ExpenseCategory.TIPPING) it.totalAmount else it.tipAmount
        }
        val totalShareUnits = attendees.totalShareUnits().takeIf { it > 0.0 } ?: attendees.size.toDouble()
        val perPersonAvg = if (totalShareUnits > 0.0) totalSpend / totalShareUnits else 0.0

        val poolDepositsTotal = contributions.filter { it.toAttendeeId == null }.sumOf { it.amount }
        val poolSpentTotal = expenses.filter { it.paidFromPool }.sumOf { it.totalAmount }
        val unspentPool = poolDepositsTotal - poolSpentTotal

        // Category breakdowns
        val byCategory = ExpenseCategory.entries.map { cat ->
            val catExpenses = expenses.filter { it.category == cat }
            val sum = catExpenses.sumOf { it.totalAmount }
            val subMap = catExpenses
                .groupBy { it.subCategory.ifBlank { "General" } }
                .mapValues { (_, list) -> list.sumOf { it.totalAmount } }
            CategoryBreakdown(
                category = cat,
                totalAmount = sum,
                percentage = if (totalSpend > 0.0) (sum / totalSpend).toFloat() else 0f,
                subTotals = subMap
            )
        }.filter { it.totalAmount > 0.0 }

        // Per-attendee ledger
        // Note: If there is unspent pool cash (> 0), pool depositors still contributed it;
        // for fair settlement among individuals, unspent pool cash belongs equally or stays in kitty.
        // We compute netBalance relative to expenses + transfers + pool deposits used.
        // Specifically: if pool is used, each depositor's pool deposit counts toward group contributions,
        // and any unspent pool balance is deducted equally from pool claim or reported separately.
        val ledgers = attendees.map { person ->
            val directPaid = expenses
                .filter { !it.paidFromPool }
                .sumOf { exp ->
                    exp.payers.filter { it.attendeeId == person.id }.sumOf { it.amountPaid }
                }
            val poolDeposit = contributions
                .filter { it.fromAttendeeId == person.id && it.toAttendeeId == null }
                .sumOf { it.amount }
            val sent = contributions
                .filter { it.fromAttendeeId == person.id && it.toAttendeeId != null }
                .sumOf { it.amount }
            val received = contributions
                .filter { it.toAttendeeId == person.id }
                .sumOf { it.amount }

            val fairShare = expenses.sumOf { exp ->
                exp.shares.filter { it.attendeeId == person.id }.sumOf { it.shareAmount }
            }

            // Net position considering direct payments, pool deposits, and direct transfers
            val totalContributed = directPaid + poolDeposit + sent - received
            // Adjust for unspent pool proportionally by each attendee's share weight so settlements sum to 0
            val poolAdjustment = if (totalShareUnits > 0.0) {
                unspentPool * (sanitizeShareWeight(person.shareWeight) / totalShareUnits)
            } else {
                0.0
            }
            val net = round2(totalContributed - fairShare - poolAdjustment)

            AttendeeLedger(
                attendee = person,
                directExpensePaid = round2(directPaid),
                poolDeposits = round2(poolDeposit),
                transfersSent = round2(sent),
                transfersReceived = round2(received),
                totalContributed = round2(totalContributed),
                totalFairShare = round2(fairShare),
                netBalance = net
            )
        }

        val settlements = computeMinimumSettlements(ledgers)

        // Category & subcategory detailed estimate vs actual comparison
        val comparisons = ExpenseCategory.entries.map { cat ->
            val catExpenses = expenses.filter { it.category == cat }
            val catBudgetItems = budgetItems.filter { it.category == cat }
            val stopSum = round2(itineraryItems.filter { it.category == cat }.sumOf { it.estimatedCost })
            val itemSum = round2(catBudgetItems.sumOf { it.estimatedTotal })
            val manualEst = categoryBudgets.firstOrNull { it.category == cat }?.estimatedAmount

            val est = when {
                itemSum > 0.0 -> round2(itemSum + stopSum)
                manualEst != null -> round2(manualEst)
                else -> stopSum
            }
            val act = round2(catExpenses.sumOf { it.totalAmount })

            val subEstMap = catBudgetItems
                .groupBy { it.subCategory.ifBlank { "General" } }
                .mapValues { (_, list) -> round2(list.sumOf { it.estimatedTotal }) }
            val subActMap = catExpenses
                .groupBy { it.subCategory.ifBlank { "General" } }
                .mapValues { (_, list) -> round2(list.sumOf { it.totalAmount }) }

            val allSubs = (subEstMap.keys + subActMap.keys).distinct()
            val subComparisons = allSubs.map { sub ->
                val eSub = subEstMap[sub] ?: 0.0
                val aSub = subActMap[sub] ?: 0.0
                SubCategoryEstimateComparison(
                    subCategory = sub,
                    estimatedAmount = eSub,
                    actualAmount = aSub,
                    difference = round2(aSub - eSub)
                )
            }.toMutableList()

            if (stopSum > 0.0) {
                subComparisons.add(
                    SubCategoryEstimateComparison(
                        subCategory = "Scheduled Stops",
                        estimatedAmount = stopSum,
                        actualAmount = 0.0,
                        difference = round2(-stopSum)
                    )
                )
            }

            CategoryEstimateComparison(
                category = cat,
                estimatedAmount = est,
                actualAmount = act,
                difference = round2(act - est),
                stopEstimateSum = stopSum,
                budgetItemEstimateSum = itemSum,
                subCategoryComparisons = subComparisons
            )
        }.filter { it.estimatedAmount > 0.0 || it.actualAmount > 0.0 }
        val totalEstimatedCost = round2(comparisons.sumOf { it.estimatedAmount })
        val perPersonEstimatedCost = if (totalShareUnits > 0.0) round2(totalEstimatedCost / totalShareUnits) else 0.0

        return TourFinancialSummary(
            totalSpend = round2(totalSpend),
            totalTips = round2(totalTips),
            totalEstimatedCost = totalEstimatedCost,
            perPersonEstimatedCost = perPersonEstimatedCost,
            perPersonAverage = round2(perPersonAvg),
            totalPoolDeposited = round2(poolDepositsTotal),
            totalPoolSpent = round2(poolSpentTotal),
            unspentPoolBalance = round2(unspentPool),
            categoryBreakdowns = byCategory,
            estimateComparisons = comparisons,
            attendeeLedgers = ledgers,
            settlements = settlements
        )
    }

    private fun computeMinimumSettlements(ledgers: List<AttendeeLedger>): List<SettlementTransfer> {
        val debtors = ledgers
            .filter { it.netBalance < -0.01 }
            .map { it.attendee to abs(it.netBalance) }
            .sortedByDescending { it.second }
            .toMutableList()

        val creditors = ledgers
            .filter { it.netBalance > 0.01 }
            .map { it.attendee to it.netBalance }
            .sortedByDescending { it.second }
            .toMutableList()

        val transfers = mutableListOf<SettlementTransfer>()
        var i = 0
        var j = 0
        while (i < debtors.size && j < creditors.size) {
            val (debtor, oweAmount) = debtors[i]
            val (creditor, receiveAmount) = creditors[j]
            val settle = minOf(oweAmount, receiveAmount)
            val rounded = round2(settle)
            if (rounded > 0.01) {
                transfers.add(
                    SettlementTransfer(
                        fromAttendee = debtor,
                        toAttendee = creditor,
                        amount = rounded
                    )
                )
            }
            val remDebt = round2(oweAmount - settle)
            val remCredit = round2(receiveAmount - settle)
            if (remDebt <= 0.01) i++ else debtors[i] = debtor to remDebt
            if (remCredit <= 0.01) j++ else creditors[j] = creditor to remCredit
        }
        return transfers
    }

    fun round2(value: Double): Double {
        return (value * 100.0).roundToLong() / 100.0
    }
}
