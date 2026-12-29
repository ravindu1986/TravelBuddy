package com.example.data.repository

import com.example.data.local.AttendeeEntity
import com.example.data.local.BudgetEstimateEntity
import com.example.data.local.CategoryBudgetEntity
import com.example.data.local.ChecklistItemEntity
import com.example.data.local.ContributionEntity
import com.example.data.local.ExpenseEntity
import com.example.data.local.ExpensePaymentEntity
import com.example.data.local.ExpenseShareEntity
import com.example.data.local.ItineraryItemEntity
import com.example.data.local.NoteEntity
import com.example.data.local.PlaceEntity
import com.example.data.local.TourEntity
import com.example.data.local.TripDao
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
import com.example.domain.model.SplitMode
import com.example.domain.model.TourSummary
import com.example.domain.model.TripNote
import com.example.domain.model.VisitingPlace
import com.example.util.TourBackupSnapshot
import com.example.util.TripDateUtil
import com.example.util.WebLinkUtil
import com.example.util.capitalizeFirstLetter
import com.example.util.extractFirstName
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class TripRepository(private val dao: TripDao) {

    val allTours: Flow<List<TourSummary>> = dao.observeAllTours().map { list ->
        list.map {
            TourSummary(
                id = it.id,
                name = it.name,
                currencySymbol = it.currencySymbol,
                startDate = it.startDate,
                endDate = it.endDate,
                createdAt = it.createdAt,
                startingPoint = it.startingPoint,
                endingPoint = it.endingPoint
            )
        }
    }

    fun observeAttendees(tourId: Long): Flow<List<Attendee>> =
        dao.observeAttendees(tourId).map { list ->
            list.map {
                Attendee(
                    id = it.id,
                    tourId = it.tourId,
                    name = it.name.extractFirstName(),
                    avatarColorHex = it.avatarColorHex,
                    shareWeight = com.example.domain.model.sanitizeShareWeight(it.shareWeight)
                )
            }
        }

    fun observePlaces(tourId: Long): Flow<List<VisitingPlace>> =
        dao.observePlaces(tourId).map { list ->
            list.map { VisitingPlace(it.id, it.tourId, it.name, it.startDayOffset, it.endDayOffset, it.notes, it.sortOrder) }
        }

    fun observeItineraryItems(tourId: Long): Flow<List<ItineraryItem>> {
        return combine(
            dao.observeItineraryItems(tourId),
            dao.observePlaces(tourId)
        ) { items, places ->
            val placeMap = places.associateBy { it.id }
            items.map { item ->
                ItineraryItem(
                    id = item.id,
                    tourId = item.tourId,
                    dayOffset = item.dayOffset,
                    timeLabel = item.timeLabel,
                    title = item.title,
                    placeId = item.placeId,
                    placeName = item.placeId?.let { placeMap[it]?.name },
                    notes = item.notes,
                    estimatedCost = item.estimatedCost,
                    category = item.category,
                    reminderMinutesBefore = item.reminderMinutesBefore
                )
            }
        }
    }

    fun observeCategoryBudgets(tourId: Long): Flow<List<CategoryBudget>> =
        dao.observeCategoryBudgets(tourId).map { list ->
            list.map { CategoryBudget(it.id, it.tourId, it.category, it.estimatedAmount) }
        }

    fun observeBudgetEstimateItems(tourId: Long): Flow<List<BudgetEstimateItem>> {
        return combine(
            dao.observeBudgetEstimateItems(tourId),
            dao.observePlaces(tourId)
        ) { items, places ->
            val placeMap = places.associateBy { it.id }
            items.map { item ->
                val effectiveDays = item.dayOffsets.ifEmpty {
                    item.dayOffset?.let { listOf(it) } ?: emptyList()
                }.distinct().sorted()
                BudgetEstimateItem(
                    id = item.id,
                    tourId = item.tourId,
                    title = item.title,
                    category = item.category,
                    subCategory = item.subCategory,
                    unitCost = item.unitCost,
                    quantity = item.quantity,
                    unitLabel = item.unitLabel,
                    dayOffset = effectiveDays.firstOrNull(),
                    dayOffsets = effectiveDays,
                    placeId = item.placeId,
                    placeName = item.placeId?.let { placeMap[it]?.name },
                    notes = item.notes,
                    referenceUrl = item.referenceUrl
                )
            }
        }
    }

    fun observeExpenses(tourId: Long): Flow<List<ExpenseDetail>> {
        return combine(
            dao.observeExpenses(tourId),
            dao.observeExpensePayments(tourId),
            dao.observeExpenseShares(tourId),
            dao.observeAttendees(tourId),
            dao.observePlaces(tourId)
        ) { expenses, payments, shares, attendees, places ->
            val attendeeMap = attendees.associateBy { it.id }
            val placeMap = places.associateBy { it.id }
            val paymentGroup = payments.groupBy { it.expenseId }
            val shareGroup = shares.groupBy { it.expenseId }

            expenses.map { exp ->
                val effectiveDays = exp.dayOffsets.ifEmpty { listOf(exp.dayOffset) }.distinct().sorted()
                ExpenseDetail(
                    id = exp.id,
                    tourId = exp.tourId,
                    title = exp.title,
                    category = exp.category,
                    subCategory = exp.subCategory,
                    totalAmount = exp.totalAmount,
                    tipAmount = exp.tipAmount,
                    dayOffset = effectiveDays.first(),
                    dayOffsets = effectiveDays,
                    placeId = exp.placeId,
                    placeName = exp.placeId?.let { placeMap[it]?.name },
                    splitMode = exp.splitMode,
                    paidFromPool = exp.paidFromPool,
                    notes = exp.notes,
                    receiptPhotoPath = exp.receiptPhotoPath,
                    referenceUrl = exp.referenceUrl,
                    createdAt = exp.createdAt,
                    payers = (paymentGroup[exp.id] ?: emptyList()).map { p ->
                        ExpensePayer(
                            attendeeId = p.attendeeId,
                            attendeeName = attendeeMap[p.attendeeId]?.name?.extractFirstName() ?: "Guest",
                            amountPaid = p.amountPaid
                        )
                    },
                    shares = (shareGroup[exp.id] ?: emptyList()).map { s ->
                        ExpenseParticipantShare(
                            attendeeId = s.attendeeId,
                            attendeeName = attendeeMap[s.attendeeId]?.name?.extractFirstName() ?: "Guest",
                            shareAmount = s.shareAmount,
                            weight = s.weight
                        )
                    }
                )
            }
        }
    }

    fun observeContributions(tourId: Long): Flow<List<ContributionRecord>> {
        return combine(
            dao.observeContributions(tourId),
            dao.observeAttendees(tourId)
        ) { contribs, attendees ->
            val map = attendees.associateBy { it.id }
            contribs.map { c ->
                ContributionRecord(
                    id = c.id,
                    tourId = c.tourId,
                    fromAttendeeId = c.fromAttendeeId,
                    fromAttendeeName = map[c.fromAttendeeId]?.name?.extractFirstName() ?: "Guest",
                    toAttendeeId = c.toAttendeeId,
                    toAttendeeName = c.toAttendeeId?.let { map[it]?.name?.extractFirstName() ?: "Guest" },
                    amount = c.amount,
                    dayOffset = c.dayOffset,
                    note = c.note,
                    createdAt = c.createdAt
                )
            }
        }
    }

    fun observeChecklistItems(tourId: Long): Flow<List<ChecklistItem>> {
        return combine(
            dao.observeChecklistItems(tourId),
            dao.observeAttendees(tourId)
        ) { items, attendees ->
            val map = attendees.associateBy { it.id }
            items.map { item ->
                ChecklistItem(
                    id = item.id,
                    tourId = item.tourId,
                    type = item.type,
                    title = item.title,
                    categoryTag = item.categoryTag,
                    quantity = item.quantity,
                    assignedAttendeeId = item.assignedAttendeeId,
                    assignedAttendeeName = item.assignedAttendeeId?.let { map[it]?.name?.extractFirstName() },
                    isCompleted = item.isCompleted,
                    createdAt = item.createdAt
                )
            }
        }
    }

    fun observeNotes(tourId: Long): Flow<List<TripNote>> =
        dao.observeNotes(tourId).map { list ->
            list.map { TripNote(it.id, it.tourId, it.title, it.content, it.colorTag, it.isPinned, it.updatedAt) }
        }

    suspend fun createTour(
        name: String,
        currencySymbol: String,
        startDate: String,
        endDate: String,
        attendeeEntries: List<Pair<String, Double>>,
        initialPlaces: List<Triple<String, Int, Int>>,
        startingPoint: String = "",
        endingPoint: String = "",
        preferredColors: Map<String, Long> = emptyMap()
    ): Long {
        val tourId = dao.insertTour(
            TourEntity(
                name = name.trim().capitalizeFirstLetter(),
                currencySymbol = currencySymbol.trim().ifBlank { "LKR" },
                startDate = startDate,
                endDate = endDate,
                startingPoint = startingPoint.trim().capitalizeFirstLetter(),
                endingPoint = endingPoint.trim().capitalizeFirstLetter()
            )
        )
        val palette = listOf(
            0xFF38BDF8L, // Ice Cyan
            0xFF34D399L, // Aurora Mint
            0xFFFBBF24L, // Sunset Amber
            0xFFFB7185L, // Coral Rose
            0xFFA78BFAL, // Mist Violet
            0xFF60A5FAL, // Sky Blue
            0xFFF472B6L, // Pink
            0xFF2DD4BFL  // Teal
        )
        attendeeEntries
            .map { (rawName, rawWeight) ->
                rawName.extractFirstName() to com.example.domain.model.sanitizeShareWeight(rawWeight)
            }
            .filter { it.first.isNotBlank() }
            .forEachIndexed { idx, (personName, shareWeight) ->
                val colorHex = preferredColors[personName.lowercase()]
                    ?.takeIf { it != 0L }
                    ?: palette[idx % palette.size]
                dao.insertAttendee(
                    AttendeeEntity(
                        tourId = tourId,
                        name = personName,
                        avatarColorHex = colorHex,
                        shareWeight = shareWeight
                    )
                )
            }
        initialPlaces.filter { it.first.isNotBlank() }.forEachIndexed { idx, (placeName, startDay, endDay) ->
            dao.insertPlace(
                PlaceEntity(
                    tourId = tourId,
                    name = placeName.trim().capitalizeFirstLetter(),
                    startDayOffset = startDay,
                    endDayOffset = endDay.coerceAtLeast(startDay),
                    sortOrder = idx
                )
            )
        }
        return tourId
    }

    suspend fun updateTour(tour: TourSummary) {
        dao.updateTour(
            TourEntity(
                id = tour.id,
                name = tour.name.trim().capitalizeFirstLetter(),
                currencySymbol = tour.currencySymbol.trim().ifBlank { "LKR" },
                startDate = tour.startDate,
                endDate = tour.endDate,
                createdAt = tour.createdAt,
                startingPoint = tour.startingPoint.trim().capitalizeFirstLetter(),
                endingPoint = tour.endingPoint.trim().capitalizeFirstLetter()
            )
        )
    }

    suspend fun updateTourEndpoints(tourId: Long, startingPoint: String, endingPoint: String) =
        dao.updateTourEndpoints(
            tourId = tourId,
            startingPoint = startingPoint.trim().capitalizeFirstLetter(),
            endingPoint = endingPoint.trim().capitalizeFirstLetter()
        )

    suspend fun updateTourCurrency(tourId: Long, currencySymbol: String) =
        dao.updateTourCurrency(tourId, currencySymbol.trim().ifBlank { "LKR" })

    suspend fun deleteTour(tourId: Long) = dao.deleteTour(tourId)

    suspend fun saveAttendee(
        attendeeId: Long = 0,
        tourId: Long,
        name: String,
        colorHex: Long,
        shareWeight: Double = 1.0
    ): Long =
        dao.insertAttendee(
            AttendeeEntity(
                id = attendeeId,
                tourId = tourId,
                name = name.extractFirstName(),
                avatarColorHex = colorHex,
                shareWeight = com.example.domain.model.sanitizeShareWeight(shareWeight)
            )
        )

    suspend fun deleteAttendee(attendeeId: Long) = dao.deleteAttendee(attendeeId)

    suspend fun savePlace(
        placeId: Long = 0,
        tourId: Long,
        name: String,
        startDayOffset: Int,
        endDayOffset: Int,
        notes: String,
        sortOrder: Int = 0
    ): Long =
        dao.insertPlace(
            PlaceEntity(
                id = placeId,
                tourId = tourId,
                name = name.trim().capitalizeFirstLetter(),
                startDayOffset = startDayOffset,
                endDayOffset = endDayOffset.coerceAtLeast(startDayOffset),
                notes = notes.trim().capitalizeFirstLetter(),
                sortOrder = sortOrder
            )
        )

    suspend fun reorderPlaces(orderedPlaces: List<VisitingPlace>) {
        val updated = orderedPlaces.mapIndexed { idx, p ->
            PlaceEntity(
                id = p.id,
                tourId = p.tourId,
                name = p.name,
                startDayOffset = p.startDayOffset,
                endDayOffset = p.endDayOffset,
                notes = p.notes,
                sortOrder = idx
            )
        }
        dao.updatePlaces(updated)
    }

    suspend fun deletePlace(placeId: Long) = dao.deletePlace(placeId)

    suspend fun saveItineraryItem(
        itemId: Long = 0,
        tourId: Long,
        dayOffset: Int,
        timeLabel: String,
        title: String,
        placeId: Long?,
        notes: String,
        estimatedCost: Double = 0.0,
        category: ExpenseCategory = ExpenseCategory.ATTRACTION,
        reminderMinutesBefore: Int? = null
    ): Long =
        dao.insertItineraryItem(
            ItineraryItemEntity(
                id = itemId,
                tourId = tourId,
                dayOffset = dayOffset,
                timeLabel = timeLabel.trim(),
                title = title.trim().capitalizeFirstLetter(),
                placeId = placeId,
                notes = notes.trim().capitalizeFirstLetter(),
                estimatedCost = estimatedCost,
                category = category,
                reminderMinutesBefore = reminderMinutesBefore
            )
        )

    suspend fun updateItineraryReminder(itemId: Long, reminderMinutesBefore: Int?) =
        dao.updateItineraryReminder(itemId, reminderMinutesBefore)

    suspend fun deleteItineraryItem(itemId: Long) = dao.deleteItineraryItem(itemId)

    suspend fun saveCategoryBudget(tourId: Long, category: ExpenseCategory, estimatedAmount: Double) {
        dao.deleteCategoryBudget(tourId, category)
        if (estimatedAmount > 0.0) {
            dao.insertCategoryBudget(
                CategoryBudgetEntity(
                    tourId = tourId,
                    category = category,
                    estimatedAmount = estimatedAmount
                )
            )
        }
    }

    suspend fun clearCategoryBudgets(tourId: Long) = dao.clearCategoryBudgets(tourId)

    suspend fun saveBudgetEstimateItem(
        itemId: Long = 0,
        tourId: Long,
        title: String,
        category: ExpenseCategory,
        subCategory: String,
        unitCost: Double,
        quantity: Double,
        unitLabel: String,
        dayOffset: Int?,
        dayOffsets: List<Int> = dayOffset?.let { listOf(it) } ?: emptyList(),
        placeId: Long?,
        notes: String,
        referenceUrl: String = ""
    ): Long {
        val cleanDays = dayOffsets.distinct().sorted()
        return dao.insertBudgetEstimateItem(
            BudgetEstimateEntity(
                id = itemId,
                tourId = tourId,
                title = title.trim().capitalizeFirstLetter(),
                category = category,
                subCategory = subCategory.ifBlank { category.subCategories.first() },
                unitCost = unitCost.coerceAtLeast(0.0),
                quantity = quantity.coerceAtLeast(0.01),
                unitLabel = unitLabel.trim().ifBlank { "item" },
                dayOffset = cleanDays.firstOrNull(),
                dayOffsets = cleanDays,
                placeId = placeId,
                notes = notes.trim().capitalizeFirstLetter(),
                referenceUrl = WebLinkUtil.normalizeWebUrl(referenceUrl) ?: ""
            )
        )
    }

    suspend fun deleteBudgetEstimateItem(itemId: Long) = dao.deleteBudgetEstimateItem(itemId)

    suspend fun saveExpense(
        expenseId: Long = 0,
        tourId: Long,
        title: String,
        category: ExpenseCategory,
        subCategory: String,
        totalAmount: Double,
        tipAmount: Double = 0.0,
        dayOffset: Int,
        dayOffsets: List<Int> = listOf(dayOffset),
        placeId: Long?,
        splitMode: SplitMode,
        paidFromPool: Boolean,
        notes: String,
        receiptPhotoPath: String? = null,
        referenceUrl: String = "",
        payers: List<Pair<Long, Double>>,
        shares: List<Triple<Long, Double, Double>> // attendeeId, shareAmount, weight
    ): Long {
        val cleanDays = dayOffsets.ifEmpty { listOf(dayOffset) }.distinct().sorted()
        val entity = ExpenseEntity(
            id = expenseId,
            tourId = tourId,
            title = title.trim().capitalizeFirstLetter(),
            category = category,
            subCategory = subCategory,
            totalAmount = totalAmount,
            tipAmount = tipAmount,
            dayOffset = cleanDays.first(),
            dayOffsets = cleanDays,
            placeId = placeId,
            splitMode = splitMode,
            paidFromPool = paidFromPool,
            notes = notes.trim().capitalizeFirstLetter(),
            receiptPhotoPath = receiptPhotoPath,
            referenceUrl = WebLinkUtil.normalizeWebUrl(referenceUrl) ?: ""
        )
        val paymentEntities = if (paidFromPool) {
            emptyList()
        } else {
            payers.filter { it.second > 0.0 }.map { (attId, amt) ->
                ExpensePaymentEntity(expenseId = expenseId, attendeeId = attId, amountPaid = amt)
            }
        }
        val shareEntities = shares.filter { it.second >= 0.0 }.map { (attId, shareAmt, weight) ->
            ExpenseShareEntity(
                expenseId = expenseId,
                attendeeId = attId,
                shareAmount = shareAmt,
                weight = weight
            )
        }
        return dao.saveExpenseWithRelations(entity, paymentEntities, shareEntities)
    }

    suspend fun deleteExpense(expenseId: Long) = dao.deleteExpense(expenseId)

    suspend fun addContribution(
        tourId: Long,
        fromAttendeeId: Long,
        toAttendeeId: Long?,
        amount: Double,
        dayOffset: Int,
        note: String
    ): Long {
        return dao.insertContribution(
            ContributionEntity(
                tourId = tourId,
                fromAttendeeId = fromAttendeeId,
                toAttendeeId = toAttendeeId,
                amount = amount,
                dayOffset = dayOffset,
                note = note.trim().capitalizeFirstLetter()
            )
        )
    }

    suspend fun deleteContribution(contributionId: Long) = dao.deleteContribution(contributionId)

    suspend fun addChecklistItem(
        tourId: Long,
        type: ChecklistType,
        title: String,
        categoryTag: String,
        quantity: String,
        assignedAttendeeId: Long?
    ): Long {
        return dao.insertChecklistItem(
            ChecklistItemEntity(
                tourId = tourId,
                type = type,
                title = title.trim().capitalizeFirstLetter(),
                categoryTag = categoryTag.trim().ifBlank { "General" },
                quantity = quantity.trim().capitalizeFirstLetter(),
                assignedAttendeeId = assignedAttendeeId
            )
        )
    }

    suspend fun toggleChecklistItem(itemId: Long, isCompleted: Boolean) =
        dao.updateChecklistCompleted(itemId, isCompleted)

    suspend fun deleteChecklistItem(itemId: Long) = dao.deleteChecklistItem(itemId)

    suspend fun saveNote(
        noteId: Long = 0,
        tourId: Long,
        title: String,
        content: String,
        colorTag: NoteAccent,
        isPinned: Boolean
    ): Long {
        return dao.insertNote(
            NoteEntity(
                id = noteId,
                tourId = tourId,
                title = title.trim().capitalizeFirstLetter(),
                content = content.trim().capitalizeFirstLetter(),
                colorTag = colorTag,
                isPinned = isPinned,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleNotePin(noteId: Long, isPinned: Boolean) = dao.updateNotePinned(noteId, isPinned)

    suspend fun deleteNote(noteId: Long) = dao.deleteNote(noteId)

    /**
     * Optional one-tap demo tour generator triggered only if the user taps "Explore Sample Tour".
     */
    suspend fun createSampleTour(): Long {
        val start = TripDateUtil.addDaysIso(TripDateUtil.todayIso(), 1)
        val end = TripDateUtil.addDaysIso(start, 3)
        val tourId = dao.insertTour(
            TourEntity(
                name = "Hill Country & Coast",
                currencySymbol = "LKR",
                startDate = start,
                endDate = end,
                startingPoint = "Colombo",
                endingPoint = "Colombo"
            )
        )
        val a1 = dao.insertAttendee(AttendeeEntity(tourId = tourId, name = "Kavindu", avatarColorHex = 0xFF38BDF8L))
        val a2 = dao.insertAttendee(AttendeeEntity(tourId = tourId, name = "Nethmi", avatarColorHex = 0xFF34D399L))
        val a3 = dao.insertAttendee(AttendeeEntity(tourId = tourId, name = "Kasun", avatarColorHex = 0xFFFBBF24L))
        val a4 = dao.insertAttendee(AttendeeEntity(tourId = tourId, name = "Dilshan", avatarColorHex = 0xFFFB7185L))

        val p1 = dao.insertPlace(PlaceEntity(tourId = tourId, name = "Kandy", startDayOffset = 0, endDayOffset = 1, notes = "Lake view villa & temple visit", sortOrder = 0))
        val p2 = dao.insertPlace(PlaceEntity(tourId = tourId, name = "Ella", startDayOffset = 1, endDayOffset = 2, notes = "Scenic train & Nine Arch Bridge", sortOrder = 1))
        val p3 = dao.insertPlace(PlaceEntity(tourId = tourId, name = "Galle", startDayOffset = 2, endDayOffset = 3, notes = "Fort sunset & coastal dinner", sortOrder = 2))

        val allIds = listOf(a1, a2, a3, a4)
        // 1. Accommodation
        saveExpense(
            tourId = tourId,
            title = "Misty Ridge Villa (2 Nights)",
            category = ExpenseCategory.ACCOMMODATION,
            subCategory = "Villa / Cabin",
            totalAmount = 48000.0,
            dayOffset = 0,
            placeId = p1,
            splitMode = SplitMode.EQUAL,
            paidFromPool = false,
            notes = "Booked 2 suites",
            payers = listOf(a1 to 30000.0, a2 to 18000.0),
            shares = allIds.map { Triple(it, 12000.0, 1.0) }
        )
        // 2. Transportation - Train & Taxi
        saveExpense(
            tourId = tourId,
            title = "Scenic Observation Train",
            category = ExpenseCategory.TRANSPORTATION,
            subCategory = "Train",
            totalAmount = 12000.0,
            dayOffset = 1,
            placeId = p2,
            splitMode = SplitMode.EQUAL,
            paidFromPool = false,
            notes = "Kandy to Ella seats",
            payers = listOf(a3 to 12000.0),
            shares = allIds.map { Triple(it, 3000.0, 1.0) }
        )
        saveExpense(
            tourId = tourId,
            title = "Fort Cab & Van Transfers",
            category = ExpenseCategory.TRANSPORTATION,
            subCategory = "Taxi",
            totalAmount = 18000.0,
            dayOffset = 2,
            placeId = p3,
            splitMode = SplitMode.EQUAL,
            paidFromPool = false,
            notes = "Evening shuttle",
            payers = listOf(a4 to 18000.0),
            shares = allIds.map { Triple(it, 4500.0, 1.0) }
        )
        // 3. Attraction
        saveExpense(
            tourId = tourId,
            title = "Botanical Gardens & Zip Line",
            category = ExpenseCategory.ATTRACTION,
            subCategory = "Entry Ticket",
            totalAmount = 16000.0,
            dayOffset = 1,
            placeId = p2,
            splitMode = SplitMode.EQUAL,
            paidFromPool = false,
            notes = "Group tickets",
            payers = listOf(a2 to 16000.0),
            shares = allIds.map { Triple(it, 4000.0, 1.0) }
        )
        // 4. Entertainment (Liquor, Chasers, Bites, Smokes) - custom subset!
        saveExpense(
            tourId = tourId,
            title = "Campfire Night Drinks & Bites",
            category = ExpenseCategory.ENTERTAINMENT,
            subCategory = "Liquor",
            totalAmount = 15000.0,
            dayOffset = 1,
            placeId = p2,
            splitMode = SplitMode.EQUAL,
            paidFromPool = false,
            notes = "Kavindu, Kasun & Dilshan only",
            payers = listOf(a1 to 15000.0),
            shares = listOf(a1, a3, a4).map { Triple(it, 5000.0, 1.0) }
        )
        saveExpense(
            tourId = tourId,
            title = "Chasers & Grill Bites",
            category = ExpenseCategory.ENTERTAINMENT,
            subCategory = "Bites",
            totalAmount = 6800.0,
            dayOffset = 1,
            placeId = p2,
            splitMode = SplitMode.EQUAL,
            paidFromPool = false,
            notes = "Sodas, lime & devilled cashews",
            payers = listOf(a3 to 6800.0),
            shares = allIds.map { Triple(it, 1700.0, 1.0) }
        )
        // 5. Food (with tip included)
        saveExpense(
            tourId = tourId,
            title = "Coastal Seafood Dinner",
            category = ExpenseCategory.FOOD,
            subCategory = "Dinner",
            totalAmount = 24000.0,
            tipAmount = 2000.0,
            dayOffset = 2,
            placeId = p3,
            splitMode = SplitMode.EQUAL,
            paidFromPool = false,
            notes = "Rampart terrace (includes LKR 2,000 service tip)",
            payers = listOf(a2 to 24000.0),
            shares = allIds.map { Triple(it, 6000.0, 1.0) }
        )

        // Itinerary activities (stop estimates kept on Attraction stop; detailed cost items below)
        saveItineraryItem(tourId = tourId, dayOffset = 0, timeLabel = "03:00 PM", title = "Temple of the Tooth & Villa Check-in", placeId = p1, notes = "Dress modestly", estimatedCost = 0.0, category = ExpenseCategory.ACCOMMODATION)
        saveItineraryItem(tourId = tourId, dayOffset = 1, timeLabel = "08:30 AM", title = "Kandy to Ella Scenic Train", placeId = p2, notes = "Platform 2 observation deck", estimatedCost = 0.0, category = ExpenseCategory.TRANSPORTATION)
        saveItineraryItem(tourId = tourId, dayOffset = 1, timeLabel = "04:00 PM", title = "Nine Arch Bridge & Zipline", placeId = p2, notes = "Short tuk-tuk ride from town", estimatedCost = 18000.0, category = ExpenseCategory.ATTRACTION)
        saveItineraryItem(tourId = tourId, dayOffset = 2, timeLabel = "05:15 PM", title = "Galle Dutch Fort & Seafood Dinner", placeId = p3, notes = "Dinner at 7 PM", estimatedCost = 0.0, category = ExpenseCategory.FOOD)

        // Detailed itemized cost breakdown estimates
        saveBudgetEstimateItem(tourId = tourId, title = "Misty Ridge Villa (2 Suites)", category = ExpenseCategory.ACCOMMODATION, subCategory = "Villa / Cabin", unitCost = 22500.0, quantity = 2.0, unitLabel = "nights", dayOffset = 0, placeId = p1, notes = "Includes breakfast")
        saveBudgetEstimateItem(tourId = tourId, title = "Observation Train Seats", category = ExpenseCategory.TRANSPORTATION, subCategory = "Train", unitCost = 3000.0, quantity = 4.0, unitLabel = "tickets", dayOffset = 1, placeId = p2, notes = "Kandy to Ella")
        saveBudgetEstimateItem(tourId = tourId, title = "Coastal Van & Cab Shuttles", category = ExpenseCategory.TRANSPORTATION, subCategory = "Taxi", unitCost = 5500.0, quantity = 3.0, unitLabel = "rides", dayOffset = 2, placeId = p3, notes = "Station & fort transfers")
        saveBudgetEstimateItem(tourId = tourId, title = "Campfire Night Drinks", category = ExpenseCategory.ENTERTAINMENT, subCategory = "Liquor", unitCost = 4500.0, quantity = 3.0, unitLabel = "bottles", dayOffset = 1, placeId = p2, notes = "Shared by crew")
        saveBudgetEstimateItem(tourId = tourId, title = "Chasers, Grill Bites & Snacks", category = ExpenseCategory.ENTERTAINMENT, subCategory = "Bites", unitCost = 1600.0, quantity = 4.0, unitLabel = "pax", dayOffset = 1, placeId = p2, notes = "Sodas, lime & snacks")
        saveBudgetEstimateItem(tourId = tourId, title = "Rampart Seafood Dinner", category = ExpenseCategory.FOOD, subCategory = "Dinner", unitCost = 5500.0, quantity = 4.0, unitLabel = "pax", dayOffset = 2, placeId = p3, notes = "Main coastal dinner")
        saveBudgetEstimateItem(tourId = tourId, title = "Lunches & Cafe Stops", category = ExpenseCategory.FOOD, subCategory = "Lunch", unitCost = 1500.0, quantity = 4.0, unitLabel = "pax", dayOffset = 1, placeId = p2, notes = "Ella town cafes")
        saveBudgetEstimateItem(tourId = tourId, title = "Driver & Bellboy Tips", category = ExpenseCategory.TIPPING, subCategory = "Driver / Guide", unitCost = 1500.0, quantity = 2.0, unitLabel = "days", dayOffset = 2, placeId = p3, notes = "Gratuity reserve")

        // Direct contribution / payment history
        addContribution(tourId, a4, a1, 10000.0, 1, "Partial villa advance")

        // Checklists
        addChecklistItem(tourId, ChecklistType.TODO, "Confirm train e-tickets QR", "Bookings", "", a3)
        addChecklistItem(tourId, ChecklistType.TODO, "Pack rain jackets for Ella", "Packing", "", a2)
        addChecklistItem(tourId, ChecklistType.SHOPPING, "Sparkling water & ginger beer", "Chasers", "6 bottles", a1)
        addChecklistItem(tourId, ChecklistType.SHOPPING, "Trail snacks & energy bars", "Snacks", "2 packs", a4)

        // Notes
        saveNote(
            tourId = tourId,
            title = "Train Departure Timing",
            content = "Be at platform 2 by 08:15 AM. Carry printed IDs for all 4 attendees.",
            colorTag = NoteAccent.CYAN,
            isPinned = true
        )
        saveNote(
            tourId = tourId,
            title = "Villa Host Contact",
            content = "Check-in from 2:00 PM. Breakfast included for Day 2 morning.",
            colorTag = NoteAccent.AMBER,
            isPinned = false
        )
        return tourId
    }

    suspend fun exportTourSnapshot(tourId: Long): TourBackupSnapshot? {
        val tour = allTours.first().firstOrNull { it.id == tourId } ?: return null
        return TourBackupSnapshot(
            tour = tour,
            attendees = observeAttendees(tourId).first(),
            places = observePlaces(tourId).first(),
            itineraryItems = observeItineraryItems(tourId).first(),
            categoryBudgets = observeCategoryBudgets(tourId).first(),
            budgetItems = observeBudgetEstimateItems(tourId).first(),
            expenses = observeExpenses(tourId).first(),
            contributions = observeContributions(tourId).first(),
            checklists = observeChecklistItems(tourId).first(),
            notes = observeNotes(tourId).first()
        )
    }

    suspend fun importTourSnapshot(snapshot: TourBackupSnapshot): Long {
        val t = snapshot.tour
        val newTourId = dao.insertTour(
            TourEntity(
                name = t.name.trim().capitalizeFirstLetter(),
                currencySymbol = t.currencySymbol.trim().ifBlank { "LKR" },
                startDate = t.startDate,
                endDate = t.endDate,
                createdAt = System.currentTimeMillis(),
                priority = t.priority,
                priorityColorHex = t.priorityColorHex,
                startingPoint = t.startingPoint.trim().capitalizeFirstLetter(),
                endingPoint = t.endingPoint.trim().capitalizeFirstLetter()
            )
        )

        val attendeeIdMap = mutableMapOf<Long, Long>()
        snapshot.attendees.forEach { a ->
            val newId = dao.insertAttendee(
                AttendeeEntity(
                    tourId = newTourId,
                    name = a.name.trim().capitalizeFirstLetter(),
                    avatarColorHex = a.avatarColorHex,
                    shareWeight = com.example.domain.model.sanitizeShareWeight(a.shareWeight)
                )
            )
            attendeeIdMap[a.id] = newId
        }

        val placeIdMap = mutableMapOf<Long, Long>()
        snapshot.places.forEachIndexed { idx, p ->
            val newId = dao.insertPlace(
                PlaceEntity(
                    tourId = newTourId,
                    name = p.name.trim().capitalizeFirstLetter(),
                    startDayOffset = p.startDayOffset,
                    endDayOffset = p.endDayOffset.coerceAtLeast(p.startDayOffset),
                    notes = p.notes.trim().capitalizeFirstLetter(),
                    sortOrder = if (p.sortOrder >= 0) p.sortOrder else idx
                )
            )
            placeIdMap[p.id] = newId
        }

        snapshot.itineraryItems.forEach { item ->
            dao.insertItineraryItem(
                ItineraryItemEntity(
                    tourId = newTourId,
                    dayOffset = item.dayOffset,
                    timeLabel = item.timeLabel.trim(),
                    title = item.title.trim().capitalizeFirstLetter(),
                    placeId = item.placeId?.let { placeIdMap[it] },
                    notes = item.notes.trim().capitalizeFirstLetter(),
                    estimatedCost = item.estimatedCost.coerceAtLeast(0.0),
                    category = item.category,
                    reminderMinutesBefore = item.reminderMinutesBefore
                )
            )
        }

        snapshot.categoryBudgets.forEach { b ->
            if (b.estimatedAmount > 0.0) {
                dao.insertCategoryBudget(
                    CategoryBudgetEntity(
                        tourId = newTourId,
                        category = b.category,
                        estimatedAmount = b.estimatedAmount
                    )
                )
            }
        }

        snapshot.budgetItems.forEach { b ->
            val cleanDays = b.effectiveDayOffsets
            dao.insertBudgetEstimateItem(
                BudgetEstimateEntity(
                    tourId = newTourId,
                    title = b.title.trim().capitalizeFirstLetter(),
                    category = b.category,
                    subCategory = b.subCategory.ifBlank { b.category.subCategories.first() },
                    unitCost = b.unitCost.coerceAtLeast(0.0),
                    quantity = b.quantity.coerceAtLeast(0.01),
                    unitLabel = b.unitLabel.trim().ifBlank { "item" },
                    dayOffset = cleanDays.firstOrNull(),
                    dayOffsets = cleanDays,
                    placeId = b.placeId?.let { placeIdMap[it] },
                    notes = b.notes.trim().capitalizeFirstLetter(),
                    referenceUrl = WebLinkUtil.normalizeWebUrl(b.referenceUrl) ?: ""
                )
            )
        }

        snapshot.expenses.forEach { exp ->
            val cleanDays = exp.effectiveDayOffsets
            val entity = ExpenseEntity(
                tourId = newTourId,
                title = exp.title.trim().capitalizeFirstLetter(),
                category = exp.category,
                subCategory = exp.subCategory.ifBlank { exp.category.subCategories.first() },
                totalAmount = exp.totalAmount.coerceAtLeast(0.0),
                tipAmount = exp.tipAmount.coerceAtLeast(0.0),
                dayOffset = cleanDays.first(),
                dayOffsets = cleanDays,
                placeId = exp.placeId?.let { placeIdMap[it] },
                splitMode = exp.splitMode,
                paidFromPool = exp.paidFromPool,
                notes = exp.notes.trim().capitalizeFirstLetter(),
                receiptPhotoPath = null,
                referenceUrl = WebLinkUtil.normalizeWebUrl(exp.referenceUrl) ?: "",
                createdAt = exp.createdAt
            )
            val payers = if (exp.paidFromPool) {
                emptyList()
            } else {
                exp.payers.mapNotNull { p ->
                    val mappedId = attendeeIdMap[p.attendeeId] ?: return@mapNotNull null
                    if (p.amountPaid <= 0.0) return@mapNotNull null
                    ExpensePaymentEntity(expenseId = 0L, attendeeId = mappedId, amountPaid = p.amountPaid)
                }
            }
            val shares = exp.shares.mapNotNull { s ->
                val mappedId = attendeeIdMap[s.attendeeId] ?: return@mapNotNull null
                ExpenseShareEntity(
                    expenseId = 0L,
                    attendeeId = mappedId,
                    shareAmount = s.shareAmount.coerceAtLeast(0.0),
                    weight = s.weight.coerceAtLeast(0.0)
                )
            }
            dao.saveExpenseWithRelations(entity, payers, shares)
        }

        snapshot.contributions.forEach { c ->
            val mappedFrom = attendeeIdMap[c.fromAttendeeId] ?: return@forEach
            val mappedTo = c.toAttendeeId?.let { attendeeIdMap[it] }
            if (c.amount > 0.0) {
                dao.insertContribution(
                    ContributionEntity(
                        tourId = newTourId,
                        fromAttendeeId = mappedFrom,
                        toAttendeeId = mappedTo,
                        amount = c.amount,
                        dayOffset = c.dayOffset,
                        note = c.note.trim().capitalizeFirstLetter(),
                        createdAt = c.createdAt
                    )
                )
            }
        }

        snapshot.checklists.forEach { item ->
            dao.insertChecklistItem(
                ChecklistItemEntity(
                    tourId = newTourId,
                    type = item.type,
                    title = item.title.trim().capitalizeFirstLetter(),
                    categoryTag = item.categoryTag.trim().ifBlank { "General" },
                    quantity = item.quantity.trim().capitalizeFirstLetter(),
                    assignedAttendeeId = item.assignedAttendeeId?.let { attendeeIdMap[it] },
                    isCompleted = item.isCompleted,
                    createdAt = item.createdAt
                )
            )
        }

        snapshot.notes.forEach { n ->
            dao.insertNote(
                NoteEntity(
                    tourId = newTourId,
                    title = n.title.trim().capitalizeFirstLetter(),
                    content = n.content.trim().capitalizeFirstLetter(),
                    colorTag = n.colorTag,
                    isPinned = n.isPinned,
                    updatedAt = n.updatedAt
                )
            )
        }

        return newTourId
    }
}
