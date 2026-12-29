package com.example

import com.example.data.repository.TourPlanningRepository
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
import com.example.domain.model.PlaceGeoPoint
import com.example.domain.model.SplitMode
import com.example.domain.model.TourFinanceCalculator
import com.example.domain.model.TourSummary
import com.example.domain.model.TripNote
import com.example.domain.model.VisitingPlace
import com.example.domain.model.formatShareWeight
import com.example.domain.model.sanitizeShareWeight
import com.example.domain.model.totalShareUnits
import com.example.data.preferences.SavedAttendeeTemplate
import com.example.data.preferences.mergeSavedAttendees
import com.example.util.BudgetReportExporter
import com.example.util.BudgetReportPayload
import com.example.util.CalendarShareUtil
import com.example.util.ExportFormat
import com.example.util.ListNoteShareUtil
import com.example.util.OfficeDocBuilder
import com.example.util.ProjectBackupUtil
import com.example.util.TripDateUtil
import com.example.util.WebLinkUtil
import com.example.util.capitalizeFirstLetter
import com.example.util.extractFirstName
import com.example.util.toFirstNameInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun financeCalculator_splitsVaryingContributionsAndSharesAccurately() {
        val alice = Attendee(1L, 1L, "Alice", 0xFF38BDF8L)
        val bob = Attendee(2L, 1L, "Bob", 0xFF34D399L)
        val charlie = Attendee(3L, 1L, "Charlie", 0xFFFBBF24L)
        val attendees = listOf(alice, bob, charlie)

        // Expense 1: Hotel $300 paid by Alice ($200) and Bob ($100), split equally ($100 each)
        val hotel = ExpenseDetail(
            id = 1L,
            tourId = 1L,
            title = "Hotel",
            category = ExpenseCategory.ACCOMMODATION,
            subCategory = "Hotel / Resort",
            totalAmount = 300.0,
            dayOffset = 0,
            placeId = null,
            placeName = null,
            splitMode = SplitMode.EQUAL,
            paidFromPool = false,
            notes = "",
            createdAt = 0L,
            payers = listOf(
                ExpensePayer(1L, "Alice", 200.0),
                ExpensePayer(2L, "Bob", 100.0)
            ),
            shares = listOf(
                ExpenseParticipantShare(1L, "Alice", 100.0, 1.0),
                ExpenseParticipantShare(2L, "Bob", 100.0, 1.0),
                ExpenseParticipantShare(3L, "Charlie", 100.0, 1.0)
            )
        )

        // Expense 2: Liquor $60 paid by Bob, shared only by Alice & Charlie ($30 each)
        val liquor = ExpenseDetail(
            id = 2L,
            tourId = 1L,
            title = "Night Liquor",
            category = ExpenseCategory.ENTERTAINMENT,
            subCategory = "Liquor",
            totalAmount = 60.0,
            dayOffset = 0,
            placeId = null,
            placeName = null,
            splitMode = SplitMode.EQUAL,
            paidFromPool = false,
            notes = "",
            createdAt = 0L,
            payers = listOf(ExpensePayer(2L, "Bob", 60.0)),
            shares = listOf(
                ExpenseParticipantShare(1L, "Alice", 30.0, 1.0),
                ExpenseParticipantShare(3L, "Charlie", 30.0, 1.0)
            )
        )

        // Charlie sends Bob $40 directly
        val transfer = ContributionRecord(
            id = 1L,
            tourId = 1L,
            fromAttendeeId = 3L,
            fromAttendeeName = "Charlie",
            toAttendeeId = 2L,
            toAttendeeName = "Bob",
            amount = 40.0,
            dayOffset = 1,
            note = "Advance",
            createdAt = 0L
        )

        val summary = TourFinanceCalculator.calculate(
            attendees = attendees,
            expenses = listOf(hotel, liquor),
            contributions = listOf(transfer)
        )

        assertEquals(360.0, summary.totalSpend, 0.01)
        assertEquals(120.0, summary.perPersonAverage, 0.01)

        val aliceLedger = summary.attendeeLedgers.first { it.attendee.id == 1L }
        val bobLedger = summary.attendeeLedgers.first { it.attendee.id == 2L }
        val charlieLedger = summary.attendeeLedgers.first { it.attendee.id == 3L }

        // Alice: paid 200, share 130 -> net +70
        assertEquals(70.0, aliceLedger.netBalance, 0.01)
        // Bob: paid 160, received 40 -> contributed 120, share 100 -> net +20
        assertEquals(20.0, bobLedger.netBalance, 0.01)
        // Charlie: paid 0, sent 40 -> contributed 40, share 130 -> net -90
        assertEquals(-90.0, charlieLedger.netBalance, 0.01)

        // Settlements: Charlie pays Alice 70 and Bob 20
        assertEquals(2, summary.settlements.size)
        assertEquals(90.0, summary.settlements.sumOf { it.amount }, 0.01)
    }

    @Test
    fun financeCalculator_tracksTipsAndTippingCategoryAccurately() {
        val alice = Attendee(1L, 1L, "Alice", 0xFF38BDF8L)
        val bob = Attendee(2L, 1L, "Bob", 0xFF34D399L)
        val attendees = listOf(alice, bob)

        val dinnerWithTip = ExpenseDetail(
            id = 1L,
            tourId = 1L,
            title = "Dinner",
            category = ExpenseCategory.FOOD,
            subCategory = "Dinner",
            totalAmount = 5500.0,
            tipAmount = 500.0,
            dayOffset = 0,
            placeId = null,
            placeName = null,
            splitMode = SplitMode.EQUAL,
            paidFromPool = false,
            notes = "",
            createdAt = 0L,
            payers = listOf(ExpensePayer(1L, "Alice", 5500.0)),
            shares = listOf(
                ExpenseParticipantShare(1L, "Alice", 2750.0, 1.0),
                ExpenseParticipantShare(2L, "Bob", 2750.0, 1.0)
            )
        )

        val driverTip = ExpenseDetail(
            id = 2L,
            tourId = 1L,
            title = "Driver Tip",
            category = ExpenseCategory.TIPPING,
            subCategory = "Driver / Guide",
            totalAmount = 2000.0,
            tipAmount = 0.0,
            dayOffset = 1,
            placeId = null,
            placeName = null,
            splitMode = SplitMode.EQUAL,
            paidFromPool = false,
            notes = "",
            createdAt = 0L,
            payers = listOf(ExpensePayer(2L, "Bob", 2000.0)),
            shares = listOf(
                ExpenseParticipantShare(1L, "Alice", 1000.0, 1.0),
                ExpenseParticipantShare(2L, "Bob", 1000.0, 1.0)
            )
        )

        val summary = TourFinanceCalculator.calculate(
            attendees = attendees,
            expenses = listOf(dinnerWithTip, driverTip),
            contributions = emptyList()
        )

        assertEquals(7500.0, summary.totalSpend, 0.01)
        assertEquals(2500.0, summary.totalTips, 0.01)
        assertEquals(3750.0, summary.perPersonAverage, 0.01)
        assertEquals(1, summary.settlements.size)
        assertEquals(1750.0, summary.settlements.first().amount, 0.01)
    }

    @Test
    fun financeCalculator_comparesEstimatedVsActualCosts() {
        val alice = Attendee(1L, 1L, "Alice", 0xFF38BDF8L)
        val hotelExp = ExpenseDetail(
            id = 1L,
            tourId = 1L,
            title = "Resort",
            category = ExpenseCategory.ACCOMMODATION,
            subCategory = "Hotel / Resort",
            totalAmount = 24000.0,
            dayOffset = 0,
            placeId = null,
            placeName = null,
            splitMode = SplitMode.EQUAL,
            paidFromPool = false,
            notes = "",
            createdAt = 0L,
            payers = listOf(ExpensePayer(1L, "Alice", 24000.0)),
            shares = listOf(ExpenseParticipantShare(1L, "Alice", 24000.0, 1.0))
        )
        val stopItems = listOf(
            ItineraryItem(
                id = 1L,
                tourId = 1L,
                dayOffset = 0,
                timeLabel = "09:00 AM",
                title = "Safari Jeep",
                placeId = null,
                placeName = null,
                notes = "",
                estimatedCost = 10000.0,
                category = ExpenseCategory.ATTRACTION
            ),
            ItineraryItem(
                id = 2L,
                tourId = 1L,
                dayOffset = 1,
                timeLabel = "03:00 PM",
                title = "Botanical Garden",
                placeId = null,
                placeName = null,
                notes = "",
                estimatedCost = 5000.0,
                category = ExpenseCategory.ATTRACTION
            )
        )
        val budgets = listOf(
            CategoryBudget(id = 1L, tourId = 1L, category = ExpenseCategory.ACCOMMODATION, estimatedAmount = 20000.0)
        )

        val summary = TourFinanceCalculator.calculate(
            attendees = listOf(alice),
            expenses = listOf(hotelExp),
            contributions = emptyList(),
            itineraryItems = stopItems,
            categoryBudgets = budgets
        )

        // Accommodation budget 20000 vs actual 24000 (+4000), Attraction stop sum 15000 vs actual 0 (-15000)
        assertEquals(35000.0, summary.totalEstimatedCost, 0.01)
        val accComp = summary.estimateComparisons.first { it.category == ExpenseCategory.ACCOMMODATION }
        assertEquals(20000.0, accComp.estimatedAmount, 0.01)
        assertEquals(24000.0, accComp.actualAmount, 0.01)
        assertEquals(4000.0, accComp.difference, 0.01)

        val attrComp = summary.estimateComparisons.first { it.category == ExpenseCategory.ATTRACTION }
        assertEquals(15000.0, attrComp.estimatedAmount, 0.01)
        assertEquals(0.0, attrComp.actualAmount, 0.01)
        assertEquals(-15000.0, attrComp.difference, 0.01)
    }

    @Test
    fun routePlanner_optimizesVisitingOrderKeepingOriginAnchored() {
        val colombo = VisitingPlace(1L, 1L, "Colombo", 0, 0, "", 0)
        val ella = VisitingPlace(2L, 1L, "Ella", 1, 1, "", 1)
        val kandy = VisitingPlace(3L, 1L, "Kandy", 2, 2, "", 2)
        val nuwaraEliya = VisitingPlace(4L, 1L, "Nuwara Eliya", 3, 3, "", 3)

        // Deliberately zig-zag order: Colombo -> Ella -> Kandy -> Nuwara Eliya
        val zigZag = listOf(colombo, ella, kandy, nuwaraEliya)
        val geoMap = mapOf(
            1L to PlaceGeoPoint(1L, "Colombo", "Colombo, LK", 6.9271, 79.8612),
            2L to PlaceGeoPoint(2L, "Ella", "Ella, LK", 6.8667, 81.0466),
            3L to PlaceGeoPoint(3L, "Kandy", "Kandy, LK", 7.2906, 80.6337),
            4L to PlaceGeoPoint(4L, "Nuwara Eliya", "Nuwara Eliya, LK", 6.9497, 80.7891)
        )

        val optimized = TourPlanningRepository.optimizeBestRoute(zigZag, geoMap)
        assertEquals(1L, optimized.first().id) // Origin anchored
        // Shortest path from Colombo goes Kandy -> Nuwara Eliya -> Ella
        assertEquals(listOf(1L, 3L, 4L, 2L), optimized.map { it.id })
        assertEquals("2h 15m", TourPlanningRepository.formatDuration(135))
    }

    @Test
    fun financeCalculator_aggregatesDetailedBudgetItemsSubcategoriesAndPerPersonEstimate() {
        val alice = Attendee(1L, 1L, "Alice", 0xFF38BDF8L)
        val bob = Attendee(2L, 1L, "Bob", 0xFF34D399L)
        val budgetItems = listOf(
            BudgetEstimateItem(
                id = 1L,
                tourId = 1L,
                title = "Resort Villa",
                category = ExpenseCategory.ACCOMMODATION,
                subCategory = "Hotel / Resort",
                unitCost = 18000.0,
                quantity = 2.0,
                unitLabel = "nights"
            ),
            BudgetEstimateItem(
                id = 2L,
                tourId = 1L,
                title = "Group Dinners",
                category = ExpenseCategory.FOOD,
                subCategory = "Dinner",
                unitCost = 2500.0,
                quantity = 4.0,
                unitLabel = "pax"
            )
        )
        val dinnerExpense = ExpenseDetail(
            id = 10L,
            tourId = 1L,
            title = "Ella Dinner",
            category = ExpenseCategory.FOOD,
            subCategory = "Dinner",
            totalAmount = 12000.0,
            dayOffset = 0,
            placeId = null,
            placeName = null,
            splitMode = SplitMode.EQUAL,
            paidFromPool = false,
            notes = "",
            createdAt = 0L,
            payers = listOf(ExpensePayer(1L, "Alice", 12000.0)),
            shares = listOf(
                ExpenseParticipantShare(1L, "Alice", 6000.0, 1.0),
                ExpenseParticipantShare(2L, "Bob", 6000.0, 1.0)
            )
        )

        val summary = TourFinanceCalculator.calculate(
            attendees = listOf(alice, bob),
            expenses = listOf(dinnerExpense),
            contributions = emptyList(),
            budgetItems = budgetItems
        )

        // Total planned = 36,000 + 10,000 = 46,000; per person (2 attendees) = 23,000
        assertEquals(46000.0, summary.totalEstimatedCost, 0.01)
        assertEquals(23000.0, summary.perPersonEstimatedCost, 0.01)

        val foodComp = summary.estimateComparisons.first { it.category == ExpenseCategory.FOOD }
        assertEquals(10000.0, foodComp.budgetItemEstimateSum, 0.01)
        assertEquals(12000.0, foodComp.actualAmount, 0.01)
        assertEquals(2000.0, foodComp.difference, 0.01)

        val dinnerSub = foodComp.subCategoryComparisons.first { it.subCategory == "Dinner" }
        assertEquals(10000.0, dinnerSub.estimatedAmount, 0.01)
        assertEquals(12000.0, dinnerSub.actualAmount, 0.01)
        assertEquals(2000.0, dinnerSub.difference, 0.01)
    }

    @Test
    fun groceriesCategoryAndMultiDateExpense_workCorrectly() {
        val alice = Attendee(1L, 1L, "Alice", 0xFF38BDF8L)
        val groceryRun = ExpenseDetail(
            id = 20L,
            tourId = 1L,
            title = "Supermarket Provisions",
            category = ExpenseCategory.GROCERIES,
            subCategory = "Water & Ice",
            totalAmount = 4800.0,
            dayOffset = 0,
            dayOffsets = listOf(0, 1, 2),
            placeId = null,
            placeName = null,
            splitMode = SplitMode.EQUAL,
            paidFromPool = false,
            notes = "",
            createdAt = 0L,
            payers = listOf(ExpensePayer(1L, "Alice", 4800.0)),
            shares = listOf(ExpenseParticipantShare(1L, "Alice", 4800.0, 1.0))
        )

        val summary = TourFinanceCalculator.calculate(
            attendees = listOf(alice),
            expenses = listOf(groceryRun),
            contributions = emptyList()
        )

        assertEquals(4800.0, summary.totalSpend, 0.01)
        val groceriesComp = summary.estimateComparisons.first { it.category == ExpenseCategory.GROCERIES }
        assertEquals(4800.0, groceriesComp.actualAmount, 0.01)
        assertEquals(listOf(0, 1, 2), groceryRun.effectiveDayOffsets)
        assertEquals("2026-12-20, 2026-12-22", TripDateUtil.formatIsoDatesList("2026-12-20", listOf(0, 2)))
    }

    @Test
    fun webLinkUtil_normalizesValidUrlsAndRejectsUnsafeSchemes() {
        assertEquals("https://booking.com/hotel/abc", WebLinkUtil.normalizeWebUrl("https://booking.com/hotel/abc"))
        assertEquals("http://example.org/quote?id=5", WebLinkUtil.normalizeWebUrl("  http://example.org/quote?id=5  "))
        assertEquals("https://www.airbnb.com/rooms/123", WebLinkUtil.normalizeWebUrl("www.airbnb.com/rooms/123"))
        assertEquals("booking.com", WebLinkUtil.displayHostLabel("https://www.booking.com/hotel/abc"))

        assertNull(WebLinkUtil.normalizeWebUrl(""))
        assertNull(WebLinkUtil.normalizeWebUrl("   "))
        assertNull(WebLinkUtil.normalizeWebUrl("javascript:alert(1)"))
        assertNull(WebLinkUtil.normalizeWebUrl("file:///etc/passwd"))
        assertNull(WebLinkUtil.normalizeWebUrl("content://media/external/images/1"))
        assertTrue(WebLinkUtil.isValidOrBlank(""))
        assertFalse(WebLinkUtil.isValidOrBlank("javascript:alert(1)"))
    }

    @Test
    fun tripDateUtil_parsesScheduleTimesAndComputesReminderTriggers() {
        assertEquals(8 to 30, TripDateUtil.parseTimeHourMinute("08:30 AM"))
        assertEquals(15 to 0, TripDateUtil.parseTimeHourMinute("03:00 PM"))
        assertEquals(0 to 15, TripDateUtil.parseTimeHourMinute("12:15 AM"))
        assertEquals(12 to 0, TripDateUtil.parseTimeHourMinute("12:00 PM"))
        assertEquals(18 to 45, TripDateUtil.parseTimeHourMinute("18:45"))
        assertNull(TripDateUtil.parseTimeHourMinute(""))

        val eventMillis = TripDateUtil.parseDateTimeMillis("2026-12-20", 1, "10:30 AM")
        val triggerMillis = TripDateUtil.computeReminderTriggerMillis("2026-12-20", 1, "10:30 AM", 30)
        assertNotNull(eventMillis)
        assertNotNull(triggerMillis)
        assertEquals(30 * 60_000L, eventMillis!! - triggerMillis!!)
    }

    @Test
    fun calendarShareUtil_generatesValidIcsWithRemindersAndScheduleText() {
        val tour = TourSummary(
            id = 1L,
            name = "Hill Country Escape",
            currencySymbol = "LKR",
            startDate = "2026-12-20",
            endDate = "2026-12-22",
            createdAt = 0L
        )
        val stops = listOf(
            ItineraryItem(
                id = 11L,
                tourId = 1L,
                dayOffset = 0,
                timeLabel = "08:30 AM",
                title = "Scenic Train Boarding",
                placeId = 1L,
                placeName = "Kandy Station",
                notes = "Platform 2",
                estimatedCost = 3000.0,
                category = ExpenseCategory.TRANSPORTATION,
                reminderMinutesBefore = 30
            )
        )

        val ics = CalendarShareUtil.buildIcsContent(tour, emptyList(), stops)
        assertTrue(ics.contains("BEGIN:VCALENDAR"))
        assertTrue(ics.contains("BEGIN:VEVENT"))
        assertTrue(ics.contains("SUMMARY:Scenic Train Boarding (Hill Country Escape)"))
        assertTrue(ics.contains("LOCATION:Kandy Station"))
        assertTrue(ics.contains("BEGIN:VALARM"))
        assertTrue(ics.contains("TRIGGER:-PT30M"))
        assertTrue(ics.contains("END:VCALENDAR"))

        val shareText = CalendarShareUtil.buildShareScheduleSummaryText(tour, emptyList(), stops)
        assertTrue(shareText.contains("Hill Country Escape — Schedule"))
        assertTrue(shareText.contains("[08:30 AM] Scenic Train Boarding @ Kandy Station"))
        assertTrue(shareText.contains("30 min before"))
    }

    @Test
    fun textCapitalizationUtil_capitalizesFirstNonWhitespaceLetter() {
        assertEquals("Colombo", "colombo".capitalizeFirstLetter())
        assertEquals("  Ella rock", "  ella rock".capitalizeFirstLetter())
        assertEquals("Already", "Already".capitalizeFirstLetter())
        assertEquals("123 road", "123 road".capitalizeFirstLetter())
        assertEquals("", "".capitalizeFirstLetter())
    }

    @Test
    fun routePlanner_buildRouteSequenceAndLockEndPointWorkAccurately() {
        val kandy = VisitingPlace(1L, 1L, "Kandy", 0, 0, "", 0)
        val ella = VisitingPlace(2L, 1L, "Ella", 1, 1, "", 1)
        val nuwaraEliya = VisitingPlace(3L, 1L, "Nuwara Eliya", 2, 2, "", 2)

        // Distinct start & end points prepend/append synthetic nodes
        val seq = TourPlanningRepository.buildRouteSequence(
            places = listOf(kandy, ella),
            startingPoint = "Colombo",
            endingPoint = "Galle",
            tourId = 1L
        )
        assertEquals(
            listOf(
                TourPlanningRepository.STARTING_POINT_ID,
                1L,
                2L,
                TourPlanningRepository.ENDING_POINT_ID
            ),
            seq.map { it.id }
        )

        // Round trip with same start/end keeps both synthetic nodes when stops exist
        val roundTrip = TourPlanningRepository.buildRouteSequence(
            places = listOf(kandy),
            startingPoint = "Colombo",
            endingPoint = "Colombo",
            tourId = 1L
        )
        assertEquals(
            listOf(
                TourPlanningRepository.STARTING_POINT_ID,
                1L,
                TourPlanningRepository.ENDING_POINT_ID
            ),
            roundTrip.map { it.id }
        )

        // Deduplicates when first stop already matches startingPoint and last stop matches endingPoint
        val dedup = TourPlanningRepository.buildRouteSequence(
            places = listOf(kandy, ella),
            startingPoint = "kandy",
            endingPoint = "ELLA",
            tourId = 1L
        )
        assertEquals(listOf(1L, 2L), dedup.map { it.id })

        // Empty places with identical start & end produces single start node
        val emptySame = TourPlanningRepository.buildRouteSequence(
            places = emptyList(),
            startingPoint = "Colombo",
            endingPoint = "Colombo",
            tourId = 1L
        )
        assertEquals(listOf(TourPlanningRepository.STARTING_POINT_ID), emptySame.map { it.id })

        // optimizeBestRoute with lockEnd = true keeps both start and end fixed
        val start = VisitingPlace(TourPlanningRepository.STARTING_POINT_ID, 1L, "Colombo", 0, 0, "", -1)
        val end = VisitingPlace(TourPlanningRepository.ENDING_POINT_ID, 1L, "Galle", 3, 3, "", Int.MAX_VALUE)
        val geoMap = mapOf(
            TourPlanningRepository.STARTING_POINT_ID to PlaceGeoPoint(TourPlanningRepository.STARTING_POINT_ID, "Colombo", "Colombo, LK", 6.9271, 79.8612),
            1L to PlaceGeoPoint(1L, "Kandy", "Kandy, LK", 7.2906, 80.6337),
            2L to PlaceGeoPoint(2L, "Ella", "Ella, LK", 6.8667, 81.0466),
            3L to PlaceGeoPoint(3L, "Nuwara Eliya", "Nuwara Eliya, LK", 6.9497, 80.7891),
            TourPlanningRepository.ENDING_POINT_ID to PlaceGeoPoint(TourPlanningRepository.ENDING_POINT_ID, "Galle", "Galle, LK", 6.0535, 80.2210)
        )
        val optimized = TourPlanningRepository.optimizeBestRoute(
            places = listOf(start, ella, kandy, nuwaraEliya, end),
            geoMap = geoMap,
            lockEnd = true
        )
        assertEquals(TourPlanningRepository.STARTING_POINT_ID, optimized.first().id)
        assertEquals(TourPlanningRepository.ENDING_POINT_ID, optimized.last().id)
        assertEquals(listOf(1L, 3L, 2L), optimized.subList(1, optimized.lastIndex).map { it.id })
    }

    @Test
    fun budgetEstimateItem_effectiveDayOffsetsHandlesLegacyMultiDayAndWholeTrip() {
        val wholeTrip = BudgetEstimateItem(
            id = 1L,
            tourId = 1L,
            title = "Insurance",
            category = ExpenseCategory.ENTERTAINMENT,
            subCategory = "Misc",
            unitCost = 5000.0,
            quantity = 1.0,
            unitLabel = "trip"
        )
        assertTrue(wholeTrip.effectiveDayOffsets.isEmpty())

        val legacySingle = wholeTrip.copy(id = 2L, dayOffset = 2, dayOffsets = emptyList())
        assertEquals(listOf(2), legacySingle.effectiveDayOffsets)

        val multiDay = wholeTrip.copy(id = 3L, dayOffset = 0, dayOffsets = listOf(3, 1, 3, 0))
        assertEquals(listOf(0, 1, 3), multiDay.effectiveDayOffsets)
    }

    @Test
    fun budgetReportExporter_buildShareTextIncludesTotalsVarianceAndMultiDateItems() {
        val tour = TourSummary(
            id = 1L,
            name = "Southern Coast",
            currencySymbol = "LKR",
            startDate = "2026-12-20",
            endDate = "2026-12-22",
            createdAt = 0L
        )
        val alice = Attendee(1L, 1L, "Alice", 0xFF38BDF8L)
        val bob = Attendee(2L, 1L, "Bob", 0xFF34D399L)
        val budgetItems = listOf(
            BudgetEstimateItem(
                id = 1L,
                tourId = 1L,
                title = "Beach Villa",
                category = ExpenseCategory.ACCOMMODATION,
                subCategory = "Hotel / Resort",
                unitCost = 15000.0,
                quantity = 2.0,
                unitLabel = "nights",
                dayOffset = 0,
                dayOffsets = listOf(0, 1)
            )
        )
        val actualExpense = ExpenseDetail(
            id = 10L,
            tourId = 1L,
            title = "Beach Villa Deposit",
            category = ExpenseCategory.ACCOMMODATION,
            subCategory = "Hotel / Resort",
            totalAmount = 24000.0,
            dayOffset = 0,
            placeId = null,
            placeName = null,
            splitMode = SplitMode.EQUAL,
            paidFromPool = false,
            notes = "",
            createdAt = 0L,
            payers = listOf(ExpensePayer(1L, "Alice", 24000.0)),
            shares = listOf(
                ExpenseParticipantShare(1L, "Alice", 12000.0, 1.0),
                ExpenseParticipantShare(2L, "Bob", 12000.0, 1.0)
            )
        )
        val summary = TourFinanceCalculator.calculate(
            attendees = listOf(alice, bob),
            expenses = listOf(actualExpense),
            contributions = emptyList(),
            budgetItems = budgetItems
        )
        val payload = BudgetReportPayload(
            tour = tour,
            attendeeCount = 2,
            budgetItems = budgetItems,
            summary = summary
        )

        val text = BudgetReportExporter.buildShareText(payload)
        assertTrue(text.contains("Southern Coast — Budget Report"))
        assertTrue(text.contains("Attendees: 2"))
        assertTrue(text.contains("Planned Estimate: LKR 30,000.00 (LKR 15,000.00 / pax)"))
        assertTrue(text.contains("Actual Spend: LKR 24,000.00 (LKR 12,000.00 / pax)"))
        assertTrue(text.contains("Under budget by LKR 6,000.00"))
        assertTrue(text.contains("Category Comparison:"))
        assertTrue(text.contains("Itemized Estimates (1):"))
        assertTrue(text.contains("Beach Villa"))
    }

    @Test
    fun listNoteShareUtil_formatsShoppingTodoAndNotesCleanly() {
        val items = listOf(
            ChecklistItem(
                id = 1L,
                tourId = 1L,
                type = ChecklistType.SHOPPING,
                title = "Bottled Water",
                categoryTag = "Drinks",
                quantity = "2 packs",
                assignedAttendeeId = 1L,
                assignedAttendeeName = "Alice",
                isCompleted = true,
                createdAt = 0L
            ),
            ChecklistItem(
                id = 2L,
                tourId = 1L,
                type = ChecklistType.SHOPPING,
                title = "Sunscreen",
                categoryTag = "Health",
                quantity = "",
                assignedAttendeeId = null,
                assignedAttendeeName = null,
                isCompleted = false,
                createdAt = 0L
            ),
            ChecklistItem(
                id = 3L,
                tourId = 1L,
                type = ChecklistType.TODO,
                title = "Confirm train tickets",
                categoryTag = "Booking",
                quantity = "",
                assignedAttendeeId = 2L,
                assignedAttendeeName = "Bob",
                isCompleted = false,
                createdAt = 0L
            )
        )

        val shoppingText = ListNoteShareUtil.buildChecklistShareText("Ella Escape", ChecklistType.SHOPPING, items)
        assertTrue(shoppingText.contains("Ella Escape — Shopping List"))
        assertTrue(shoppingText.contains("Progress: 1/2 completed"))
        assertTrue(shoppingText.contains("[x] Bottled Water (Drinks • Qty: 2 packs • Alice)"))
        assertTrue(shoppingText.contains("[ ] Sunscreen (Health)"))
        assertFalse(shoppingText.contains("Confirm train tickets"))
        assertTrue(shoppingText.contains("Shared from Travel Buddy"))

        val todoText = ListNoteShareUtil.buildChecklistShareText("Ella Escape", ChecklistType.TODO, items)
        assertTrue(todoText.contains("Ella Escape — To-Do List"))
        assertTrue(todoText.contains("Progress: 0/1 completed"))
        assertTrue(todoText.contains("[ ] Confirm train tickets (Booking • Bob)"))
        assertFalse(todoText.contains("Bottled Water"))

        val pinnedNote = TripNote(
            id = 10L,
            tourId = 1L,
            title = "Hotel Check-in",
            content = "Check-in opens at 2 PM\nAsk for mountain view",
            colorTag = NoteAccent.CYAN,
            isPinned = true,
            updatedAt = 0L
        )
        val regularNote = TripNote(
            id = 11L,
            tourId = 1L,
            title = "Packing Tip",
            content = "Bring light rain jacket",
            colorTag = NoteAccent.EMERALD,
            isPinned = false,
            updatedAt = 0L
        )

        val singleText = ListNoteShareUtil.buildSingleNoteShareText("Ella Escape", pinnedNote)
        assertTrue(singleText.contains("Ella Escape — Note"))
        assertTrue(singleText.contains("Hotel Check-in"))
        assertTrue(singleText.contains("Check-in opens at 2 PM"))
        assertTrue(singleText.contains("Shared from Travel Buddy"))

        val allText = ListNoteShareUtil.buildAllNotesShareText("Ella Escape", listOf(pinnedNote, regularNote))
        assertTrue(allText.contains("Ella Escape — Trip Notes (2)"))
        assertTrue(allText.contains("1. [Pinned] Hotel Check-in"))
        assertTrue(allText.contains("   Ask for mountain view"))
        assertTrue(allText.contains("2. Packing Tip"))
        assertTrue(allText.contains("Shared from Travel Buddy"))
    }

    @Test
    fun projectBackupUtil_suggestedFileNameSanitizesTourNames() {
        assertEquals(
            "ella_kandy_2026_backup.travelbuddy.json",
            ProjectBackupUtil.suggestedFileName("Ella & Kandy 2026!")
        )
        assertEquals(
            "travel_buddy_tour_backup.travelbuddy.json",
            ProjectBackupUtil.suggestedFileName("   ")
        )
    }

    @Test
    fun firstNameHelpers_extractAndSanitizeOnlyFirstName() {
        assertEquals("Ruvi", "ruvi perera".extractFirstName())
        assertEquals("Kasun", "   kasun   silva  ".extractFirstName())
        assertEquals("Alice", "Alice".extractFirstName())
        assertEquals("", "   ".extractFirstName())

        assertEquals("John", "john doe".toFirstNameInput())
        assertEquals("Maya", "  maya".toFirstNameInput())
        assertEquals("Nethmi", "nethmi\tperera".toFirstNameInput())
        assertEquals("", "   ".toFirstNameInput())
    }

    @Test
    fun attendeeShareWeight_formatsSanitizesAndWeightsFinanceSummary() {
        assertEquals("1", formatShareWeight(1.0))
        assertEquals("3", formatShareWeight(3.0))
        assertEquals("1.5", formatShareWeight(1.5))
        assertEquals("2.25", formatShareWeight(2.25))
        assertEquals(1.0, sanitizeShareWeight(0.0), 0.001)
        assertEquals(1.0, sanitizeShareWeight(-2.0), 0.001)
        assertEquals(1.0, sanitizeShareWeight(Double.NaN), 0.001)

        // Father covering family of 4 + solo friend = 5 total shares
        val father = Attendee(1L, 1L, "Ruvi", 0xFF38BDF8L, shareWeight = 4.0)
        val friend = Attendee(2L, 1L, "Kasun", 0xFF34D399L, shareWeight = 1.0)
        val attendees = listOf(father, friend)
        assertEquals(5.0, attendees.totalShareUnits(), 0.001)

        // Pool deposits: father puts 10,000; friend puts 0. Pool expense: 5,000 split 4:1 (4,000 / 1,000).
        // Unspent pool = 5,000 -> allocated 4,000 to father, 1,000 to friend.
        // Father net = 10,000 - 4,000 - 4,000 = +2,000; Friend net = 0 - 1,000 - 1,000 = -2,000.
        val poolDeposit = ContributionRecord(
            id = 1L,
            tourId = 1L,
            fromAttendeeId = 1L,
            fromAttendeeName = "Ruvi",
            toAttendeeId = null,
            toAttendeeName = null,
            amount = 10000.0,
            dayOffset = 0,
            note = "Kitty",
            createdAt = 0L
        )
        val villa = ExpenseDetail(
            id = 1L,
            tourId = 1L,
            title = "Villa",
            category = ExpenseCategory.ACCOMMODATION,
            subCategory = "Villa / Cabin",
            totalAmount = 5000.0,
            dayOffset = 0,
            placeId = null,
            placeName = null,
            splitMode = SplitMode.WEIGHTED,
            paidFromPool = true,
            notes = "",
            createdAt = 0L,
            payers = emptyList(),
            shares = listOf(
                ExpenseParticipantShare(1L, "Ruvi", 4000.0, 4.0),
                ExpenseParticipantShare(2L, "Kasun", 1000.0, 1.0)
            )
        )
        val budgetItems = listOf(
            BudgetEstimateItem(
                id = 1L,
                tourId = 1L,
                title = "Tour Plan",
                category = ExpenseCategory.FOOD,
                subCategory = "Dinner",
                unitCost = 2000.0,
                quantity = 5.0,
                unitLabel = "pax"
            )
        )

        val summary = TourFinanceCalculator.calculate(
            attendees = attendees,
            expenses = listOf(villa),
            contributions = listOf(poolDeposit),
            budgetItems = budgetItems
        )

        // Total spend = 5,000 across 5 shares -> 1,000 per share
        assertEquals(1000.0, summary.perPersonAverage, 0.01)
        // Total estimated = 10,000 across 5 shares -> 2,000 per share
        assertEquals(2000.0, summary.perPersonEstimatedCost, 0.01)

        val fatherLedger = summary.attendeeLedgers.first { it.attendee.id == 1L }
        val friendLedger = summary.attendeeLedgers.first { it.attendee.id == 2L }
        assertEquals(2000.0, fatherLedger.netBalance, 0.01)
        assertEquals(-2000.0, friendLedger.netBalance, 0.01)
        assertEquals(0.0, fatherLedger.netBalance + friendLedger.netBalance, 0.01)
    }

    @Test
    fun mergeSavedAttendees_deduplicatesByFirstNameAndUpdatesShareWeightAndColor() {
        val existing = listOf(
            SavedAttendeeTemplate(name = "Ruvi", avatarColorHex = 0xFF38BDF8L, shareWeight = 1.0),
            SavedAttendeeTemplate(name = "Kasun", avatarColorHex = 0xFF34D399L, shareWeight = 2.0)
        )
        val incoming = listOf(
            SavedAttendeeTemplate(name = "ruvi perera", avatarColorHex = 0L, shareWeight = 4.0),
            SavedAttendeeTemplate(name = "Nethmi Silva", avatarColorHex = 0xFFFBBF24L, shareWeight = 0.0)
        )
        val merged = mergeSavedAttendees(existing, incoming)
        assertEquals(3, merged.size)

        val ruvi = merged.first { it.name == "Ruvi" }
        assertEquals(4.0, ruvi.shareWeight, 0.001)
        assertEquals(0xFF38BDF8L, ruvi.avatarColorHex)

        val kasun = merged.first { it.name == "Kasun" }
        assertEquals(2.0, kasun.shareWeight, 0.001)

        val nethmi = merged.first { it.name == "Nethmi" }
        assertEquals(1.0, nethmi.shareWeight, 0.001)
        assertEquals(0xFFFBBF24L, nethmi.avatarColorHex)
    }

    @Test
    fun expensesLedgerShareText_andOfficeDocBuilderHelpers_workProperly() {
        val tour = TourSummary(
            id = 1L,
            name = "Kandy Trip",
            currencySymbol = "LKR",
            startDate = "2026-12-20",
            endDate = "2026-12-21",
            createdAt = 0L
        )
        val ruvi = Attendee(1L, 1L, "Ruvi", 0xFF38BDF8L, shareWeight = 2.0)
        val kasun = Attendee(2L, 1L, "Kasun", 0xFF34D399L, shareWeight = 1.0)
        val expense = ExpenseDetail(
            id = 1L,
            tourId = 1L,
            title = "Hotel",
            category = ExpenseCategory.ACCOMMODATION,
            subCategory = "Hotel / Resort",
            totalAmount = 9000.0,
            dayOffset = 0,
            placeId = null,
            placeName = "Kandy",
            splitMode = SplitMode.WEIGHTED,
            paidFromPool = false,
            notes = "",
            createdAt = 0L,
            payers = listOf(ExpensePayer(1L, "Ruvi", 9000.0)),
            shares = listOf(
                ExpenseParticipantShare(1L, "Ruvi", 6000.0, 2.0),
                ExpenseParticipantShare(2L, "Kasun", 3000.0, 1.0)
            )
        )
        val summary = TourFinanceCalculator.calculate(
            attendees = listOf(ruvi, kasun),
            expenses = listOf(expense),
            contributions = emptyList()
        )
        val text = ListNoteShareUtil.buildExpensesAndLedgerShareText(
            tour = tour,
            expenses = listOf(expense),
            contributions = emptyList(),
            summary = summary
        )
        assertTrue(text.contains("Kandy Trip — Expenses & Ledgers"))
        assertTrue(text.contains("Total Spend: LKR 9,000.00"))
        assertTrue(text.contains("Ruvi (2 shares)"))
        assertTrue(text.contains("Kasun → Ruvi: LKR 3,000.00"))
        assertTrue(text.contains("Hotel — LKR 9,000.00"))
        assertTrue(text.contains("Shared from Travel Buddy"))

        assertEquals("docx", ExportFormat.WORD.extension)
        assertEquals("A &amp; B &lt;C&gt; &quot;D&quot; &apos;E&apos;", OfficeDocBuilder.escapeXml("A & B <C> \"D\" 'E'"))
    }
}


