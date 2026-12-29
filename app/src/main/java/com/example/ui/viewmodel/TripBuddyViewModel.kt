package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.TripDatabase
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.AppSettings
import com.example.data.preferences.SavedAttendeeTemplate
import com.example.data.repository.TourPlanningRepository
import com.example.data.repository.TripRepository
import com.example.data.repository.WeatherRepository
import com.example.domain.model.Attendee
import com.example.domain.model.BudgetEstimateItem
import com.example.domain.model.CategoryBudget
import com.example.domain.model.ChecklistItem
import com.example.domain.model.ChecklistType
import com.example.domain.model.ContributionRecord
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.ExpenseDetail
import com.example.domain.model.ItineraryItem
import com.example.domain.model.NoteAccent
import com.example.domain.model.PlaceWeatherState
import com.example.domain.model.SplitMode
import com.example.domain.model.TourFinanceCalculator
import com.example.domain.model.TourFinancialSummary
import com.example.domain.model.TourRoutePlan
import com.example.domain.model.TourSummary
import com.example.domain.model.TripNote
import com.example.domain.model.VisitingPlace
import com.example.domain.model.totalShareUnits
import kotlin.math.roundToInt
import com.example.util.BudgetReportExporter
import com.example.util.BudgetReportPayload
import com.example.util.DocShareTarget
import com.example.util.ExportFormat
import com.example.util.ListNoteReportExporter
import com.example.util.ListNoteShareUtil
import com.example.util.OfficeDocBuilder
import com.example.util.ProjectBackupUtil
import com.example.util.ReceiptStorageUtil
import com.example.util.ReminderScheduleResult
import com.example.util.ReportExporter
import com.example.util.TourReportPayload
import com.example.util.TripDateUtil
import com.example.util.TripReminderScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Generating(val format: ExportFormat) : ExportUiState
    data class Ready(val files: List<File>, val format: ExportFormat) : ExportUiState {
        val file: File get() = files.first()
        val pageCount: Int get() = files.size
    }
    data class SavedToDevice(val format: ExportFormat, val count: Int = 1) : ExportUiState
    data class Error(val message: String) : ExportUiState
}

sealed interface BackupUiState {
    data object Idle : BackupUiState
    data class Working(val message: String) : BackupUiState
    data class ReadyToShare(val file: File, val tourName: String) : BackupUiState
    data class SavedToDevice(val tourName: String) : BackupUiState
    data class Imported(val tourId: Long, val tourName: String) : BackupUiState
    data class Error(val message: String) : BackupUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class TripBuddyViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TripRepository(TripDatabase.getInstance(application).tripDao())
    private val weatherRepository = WeatherRepository()
    private val planningRepository = TourPlanningRepository()
    private val appPreferences = AppPreferences(application)

    private val _appSettings = MutableStateFlow(appPreferences.loadSettings())
    val appSettings: StateFlow<AppSettings> = _appSettings.asStateFlow()

    fun setDarkMode(isDarkMode: Boolean) {
        appPreferences.saveDarkMode(isDarkMode)
        _appSettings.value = _appSettings.value.copy(isDarkMode = isDarkMode)
    }

    fun saveAdminProfile(adminName: String, startLocation: String, endLocation: String) {
        _appSettings.value = appPreferences.saveAdminProfile(adminName, startLocation, endLocation)
    }

    fun saveSavedAttendeeTemplate(name: String, shareWeight: Double = 1.0, colorHex: Long = 0L) {
        val clean = name.trim()
        if (clean.isBlank()) return
        _appSettings.value = appPreferences.upsertSavedAttendees(
            listOf(
                SavedAttendeeTemplate(
                    name = clean,
                    avatarColorHex = colorHex,
                    shareWeight = shareWeight
                )
            )
        )
    }

    fun removeSavedAttendee(name: String) {
        _appSettings.value = appPreferences.removeSavedAttendee(name)
    }

    val allTours: StateFlow<List<TourSummary>> = repository.allTours
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedTourId = MutableStateFlow<Long?>(null)

    val activeTour: StateFlow<TourSummary?> = combine(allTours, _selectedTourId) { tours, selectedId ->
        tours.firstOrNull { it.id == selectedId } ?: tours.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val attendees: StateFlow<List<Attendee>> = activeTour
        .flatMapLatest { tour ->
            if (tour == null) flowOf(emptyList()) else repository.observeAttendees(tour.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val places: StateFlow<List<VisitingPlace>> = activeTour
        .flatMapLatest { tour ->
            if (tour == null) flowOf(emptyList()) else repository.observePlaces(tour.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val itineraryItems: StateFlow<List<ItineraryItem>> = activeTour
        .flatMapLatest { tour ->
            if (tour == null) flowOf(emptyList()) else repository.observeItineraryItems(tour.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categoryBudgets: StateFlow<List<CategoryBudget>> = activeTour
        .flatMapLatest { tour ->
            if (tour == null) flowOf(emptyList()) else repository.observeCategoryBudgets(tour.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgetEstimateItems: StateFlow<List<BudgetEstimateItem>> = activeTour
        .flatMapLatest { tour ->
            if (tour == null) flowOf(emptyList()) else repository.observeBudgetEstimateItems(tour.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<ExpenseDetail>> = activeTour
        .flatMapLatest { tour ->
            if (tour == null) flowOf(emptyList()) else repository.observeExpenses(tour.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val contributions: StateFlow<List<ContributionRecord>> = activeTour
        .flatMapLatest { tour ->
            if (tour == null) flowOf(emptyList()) else repository.observeContributions(tour.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val checklists: StateFlow<List<ChecklistItem>> = activeTour
        .flatMapLatest { tour ->
            if (tour == null) flowOf(emptyList()) else repository.observeChecklistItems(tour.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<TripNote>> = activeTour
        .flatMapLatest { tour ->
            if (tour == null) flowOf(emptyList()) else repository.observeNotes(tour.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val financialSummary: StateFlow<TourFinancialSummary> = combine(
        combine(attendees, expenses, contributions) { a, e, c -> Triple(a, e, c) },
        combine(itineraryItems, categoryBudgets, budgetEstimateItems) { i, cb, bi -> Triple(i, cb, bi) }
    ) { (att, exp, con), (itin, budgets, bItems) ->
        TourFinanceCalculator.calculate(att, exp, con, itin, budgets, bItems)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        TourFinancialSummary(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, emptyList(), emptyList(), emptyList(), emptyList())
    )

    private val _weatherByPlace = MutableStateFlow<Map<Long, PlaceWeatherState>>(emptyMap())
    val weatherByPlace: StateFlow<Map<Long, PlaceWeatherState>> = _weatherByPlace.asStateFlow()

    private val _placeImages = MutableStateFlow<Map<Long, String>>(emptyMap())
    val placeImages: StateFlow<Map<Long, String>> = _placeImages.asStateFlow()

    private val _selectedBackdropPlaceId = MutableStateFlow<Long?>(null)
    val activeBackdropImageUrl: StateFlow<String?> = combine(
        places,
        _placeImages,
        _selectedBackdropPlaceId
    ) { placeList, imageMap, selectedId ->
        val targetId = selectedId?.takeIf { id -> placeList.any { it.id == id } }
            ?: placeList.firstOrNull { imageMap.containsKey(it.id) }?.id
            ?: placeList.firstOrNull()?.id
        targetId?.let { imageMap[it] }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _routePlan = MutableStateFlow(TourRoutePlan())
    val routePlan: StateFlow<TourRoutePlan> = _routePlan.asStateFlow()

    private val fetchedWeatherKeys = mutableMapOf<Long, String>()
    private val fetchedImageKeys = mutableMapOf<Long, String>()
    private var lastRouteSignature: String = ""

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _budgetExportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val budgetExportState: StateFlow<ExportUiState> = _budgetExportState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(activeTour, places) { tour, placeList ->
                tour to placeList
            }.collect { (tour, placeList) ->
                if (tour == null) {
                    _weatherByPlace.value = emptyMap()
                    _placeImages.value = emptyMap()
                    _routePlan.value = TourRoutePlan()
                    lastRouteSignature = ""
                    return@collect
                }
                placeList.forEach { place ->
                    val cacheKey = "${place.id}:${place.name}:${place.startDayOffset}:${place.endDayOffset}:${tour.startDate}"
                    if (fetchedWeatherKeys[place.id] != cacheKey) {
                        fetchedWeatherKeys[place.id] = cacheKey
                        fetchWeatherForPlace(place, tour.startDate)
                    }
                    val imgKey = "${place.id}:${place.name}"
                    if (fetchedImageKeys[place.id] != imgKey) {
                        fetchedImageKeys[place.id] = imgKey
                        fetchImageForPlace(place)
                    }
                }
                val routeSig = "${tour.startingPoint}|${tour.endingPoint}||" +
                    placeList.joinToString("|") { "${it.id}:${it.name}:${it.sortOrder}" }
                if (routeSig != lastRouteSignature) {
                    lastRouteSignature = routeSig
                    computeRoutePlan(placeList, tour.startingPoint, tour.endingPoint)
                }
            }
        }
    }

    fun selectTour(tourId: Long) {
        _selectedTourId.value = tourId
        _selectedBackdropPlaceId.value = null
        fetchedWeatherKeys.clear()
        fetchedImageKeys.clear()
        lastRouteSignature = ""
    }

    fun selectBackdropPlace(placeId: Long) {
        _selectedBackdropPlaceId.value = placeId
    }

    fun refreshAllWeather() {
        val tour = activeTour.value ?: return
        fetchedWeatherKeys.clear()
        places.value.forEach { place ->
            val cacheKey = "${place.id}:${place.name}:${place.startDayOffset}:${place.endDayOffset}:${tour.startDate}"
            fetchedWeatherKeys[place.id] = cacheKey
            fetchWeatherForPlace(place, tour.startDate)
        }
    }

    fun refreshRoutePlan() {
        val tour = activeTour.value
        computeRoutePlan(places.value, tour?.startingPoint.orEmpty(), tour?.endingPoint.orEmpty())
    }

    private fun computeRoutePlan(
        placeList: List<VisitingPlace>,
        startingPoint: String = "",
        endingPoint: String = ""
    ) {
        val cleanStart = startingPoint.trim()
        val cleanEnd = endingPoint.trim()
        val initialNodes = TourPlanningRepository.buildRouteSequence(
            places = placeList,
            startingPoint = cleanStart,
            endingPoint = cleanEnd,
            tourId = placeList.firstOrNull()?.tourId ?: 0L
        )
        if (initialNodes.isEmpty()) {
            _routePlan.value = TourRoutePlan(
                startingPoint = cleanStart,
                endingPoint = cleanEnd,
                hasExplicitStart = cleanStart.isNotBlank(),
                hasExplicitEnd = cleanEnd.isNotBlank()
            )
            return
        }
        _routePlan.value = _routePlan.value.copy(
            orderedPlaces = initialNodes,
            isLoading = true,
            errorMessage = null,
            startingPoint = cleanStart,
            endingPoint = cleanEnd,
            hasExplicitStart = cleanStart.isNotBlank(),
            hasExplicitEnd = cleanEnd.isNotBlank()
        )
        viewModelScope.launch {
            _routePlan.value = planningRepository.buildRoutePlan(placeList, cleanStart, cleanEnd)
        }
    }

    fun applyOptimizedRoute() {
        val optimized = _routePlan.value.optimizedPlaces
        if (optimized.size < 2) return
        viewModelScope.launch {
            repository.reorderPlaces(optimized)
        }
    }

    fun movePlace(placeId: Long, delta: Int) {
        val current = places.value.toMutableList()
        val idx = current.indexOfFirst { it.id == placeId }
        if (idx == -1) return
        val newIdx = (idx + delta).coerceIn(0, current.lastIndex)
        if (newIdx == idx) return
        val moved = current.removeAt(idx)
        current.add(newIdx, moved)
        viewModelScope.launch {
            repository.reorderPlaces(current)
        }
    }

    fun buildShareRouteText(tour: TourSummary, plan: TourRoutePlan): String {
        return buildString {
            appendLine("${tour.name} — Route Plan")
            appendLine(TripDateUtil.formatDateRange(tour.startDate, tour.endDate))
            appendLine()
            plan.orderedPlaces.forEachIndexed { idx, p ->
                val roleTag = when (p.id) {
                    TourPlanningRepository.STARTING_POINT_ID -> " (Start)"
                    TourPlanningRepository.ENDING_POINT_ID -> " (End)"
                    else -> if (p.startDayOffset == p.endDayOffset) {
                        " (${TripDateUtil.formatDayLabel(tour.startDate, p.startDayOffset)})"
                    } else {
                        " (Day ${p.startDayOffset + 1}–${p.endDayOffset + 1})"
                    }
                }
                appendLine("${idx + 1}. ${p.name}$roleTag")
                val leg = plan.legs.getOrNull(idx)
                if (leg != null) {
                    val dist = if (leg.distanceKm > 0.0) "${leg.distanceKm} km" else "Distance N/A"
                    val time = TourPlanningRepository.formatDuration(leg.durationMinutes)
                    appendLine("   ↓ $dist • $time")
                }
            }
            if (plan.totalDistanceKm > 0.0) {
                appendLine()
                appendLine("Total: ${plan.totalDistanceKm} km • Est. Drive ${TourPlanningRepository.formatDuration(plan.totalDurationMinutes)}")
            }
            plan.googleMapsUrl?.let {
                appendLine()
                appendLine("Open in Google Maps:")
                append(it)
            }
        }
    }

    private fun fetchWeatherForPlace(place: VisitingPlace, tourStartDate: String) {
        _weatherByPlace.value = _weatherByPlace.value + (
            place.id to PlaceWeatherState(
                placeId = place.id,
                placeName = place.name,
                isLoading = true
            )
        )
        viewModelScope.launch {
            val result = weatherRepository.fetchPlaceWeather(place, tourStartDate)
            _weatherByPlace.value = _weatherByPlace.value + (place.id to result)
        }
    }

    private fun fetchImageForPlace(place: VisitingPlace) {
        viewModelScope.launch {
            val url = planningRepository.fetchDestinationImageUrl(place.name)
            if (!url.isNullOrBlank()) {
                _placeImages.value = _placeImages.value + (place.id to url)
            }
        }
    }

    fun createTour(
        name: String,
        currencySymbol: String,
        startDate: String,
        endDate: String,
        attendeeEntries: List<Pair<String, Double>>,
        initialPlaces: List<Triple<String, Int, Int>>,
        startingPoint: String = "",
        endingPoint: String = ""
    ) {
        val savedMap = _appSettings.value.savedAttendees.associateBy { it.name.lowercase() }
        val preferredColors = savedMap.mapValues { it.value.avatarColorHex }
        viewModelScope.launch {
            val id = repository.createTour(
                name = name,
                currencySymbol = currencySymbol,
                startDate = startDate,
                endDate = endDate,
                attendeeEntries = attendeeEntries,
                initialPlaces = initialPlaces,
                startingPoint = startingPoint,
                endingPoint = endingPoint,
                preferredColors = preferredColors
            )
            // Persist attendee details for future tours
            val templates = attendeeEntries.map { (rawName, weight) ->
                val savedColor = preferredColors[rawName.trim().split(Regex("\\s+")).firstOrNull()?.lowercase().orEmpty()] ?: 0L
                SavedAttendeeTemplate(name = rawName, avatarColorHex = savedColor, shareWeight = weight)
            }
            if (templates.isNotEmpty()) {
                _appSettings.value = appPreferences.upsertSavedAttendees(templates)
            }
            _selectedTourId.value = id
        }
    }

    fun updateTourEndpoints(startingPoint: String, endingPoint: String) {
        val tourId = activeTour.value?.id ?: return
        viewModelScope.launch {
            repository.updateTourEndpoints(tourId, startingPoint, endingPoint)
        }
    }

    fun createSampleTour() {
        viewModelScope.launch {
            val id = repository.createSampleTour()
            _selectedTourId.value = id
        }
    }

    fun updateTour(tour: TourSummary) {
        viewModelScope.launch {
            repository.updateTour(tour)
            fetchedWeatherKeys.clear()
            if (activeTour.value?.id == tour.id) {
                TripReminderScheduler.rescheduleTourReminders(getApplication(), tour, itineraryItems.value)
            }
        }
    }

    fun updateTourCurrency(tourId: Long, currencySymbol: String) {
        viewModelScope.launch {
            repository.updateTourCurrency(tourId, currencySymbol)
        }
    }

    fun deleteTour(tourId: Long) {
        viewModelScope.launch {
            repository.deleteTour(tourId)
            if (_selectedTourId.value == tourId) _selectedTourId.value = null
        }
    }

    fun saveAttendee(attendeeId: Long = 0, name: String, colorHex: Long, shareWeight: Double = 1.0) {
        val tourId = activeTour.value?.id ?: return
        viewModelScope.launch {
            repository.saveAttendee(attendeeId, tourId, name, colorHex, shareWeight)
            _appSettings.value = appPreferences.upsertSavedAttendees(
                listOf(SavedAttendeeTemplate(name = name, avatarColorHex = colorHex, shareWeight = shareWeight))
            )
        }
    }

    fun deleteAttendee(attendeeId: Long) {
        viewModelScope.launch {
            repository.deleteAttendee(attendeeId)
        }
    }

    fun savePlace(placeId: Long = 0, name: String, startDayOffset: Int, endDayOffset: Int, notes: String) {
        val tourId = activeTour.value?.id ?: return
        val existingOrder = places.value.firstOrNull { it.id == placeId }?.sortOrder ?: places.value.size
        viewModelScope.launch {
            repository.savePlace(placeId, tourId, name, startDayOffset, endDayOffset, notes, existingOrder)
        }
    }

    fun deletePlace(placeId: Long) {
        viewModelScope.launch {
            repository.deletePlace(placeId)
        }
    }

    fun observeAttendeesForTour(tourId: Long) = repository.observeAttendees(tourId)

    fun observePlacesForTour(tourId: Long) = repository.observePlaces(tourId)

    fun updateTourWithDetails(
        tour: TourSummary,
        initialAttendees: List<Attendee>,
        updatedAttendees: List<Attendee>,
        initialPlaces: List<VisitingPlace>,
        updatedPlaces: List<VisitingPlace>
    ) {
        viewModelScope.launch {
            repository.updateTour(tour)
            val keptAttendeeIds = updatedAttendees.filter { it.id > 0L }.map { it.id }.toSet()
            initialAttendees.filter { it.id !in keptAttendeeIds }.forEach { removed ->
                repository.deleteAttendee(removed.id)
            }
            val palette = listOf(
                0xFF38BDF8L,
                0xFF34D399L,
                0xFFFBBF24L,
                0xFFFB7185L,
                0xFFA78BFAL,
                0xFF60A5FAL,
                0xFFF472B6L,
                0xFF2DD4BFL
            )
            val originalAttendeeMap = initialAttendees.associateBy { it.id }
            updatedAttendees.forEachIndexed { idx, att ->
                val orig = originalAttendeeMap[att.id]
                if (att.id <= 0L || orig == null || orig.name != att.name || orig.shareWeight != att.shareWeight) {
                    repository.saveAttendee(
                        attendeeId = if (att.id > 0L) att.id else 0L,
                        tourId = tour.id,
                        name = att.name,
                        colorHex = if (att.avatarColorHex != 0L) att.avatarColorHex else palette[idx % palette.size],
                        shareWeight = att.shareWeight
                    )
                }
            }
            if (updatedAttendees.isNotEmpty()) {
                _appSettings.value = appPreferences.upsertSavedAttendees(
                    updatedAttendees.map { att ->
                        SavedAttendeeTemplate(
                            name = att.name,
                            avatarColorHex = att.avatarColorHex,
                            shareWeight = att.shareWeight
                        )
                    }
                )
            }

            val keptPlaceIds = updatedPlaces.filter { it.id > 0L }.map { it.id }.toSet()
            initialPlaces.filter { it.id !in keptPlaceIds }.forEach { removed ->
                repository.deletePlace(removed.id)
            }
            updatedPlaces.forEachIndexed { idx, place ->
                if (place.id <= 0L) {
                    repository.savePlace(
                        placeId = 0L,
                        tourId = tour.id,
                        name = place.name,
                        startDayOffset = place.startDayOffset,
                        endDayOffset = place.endDayOffset,
                        notes = place.notes,
                        sortOrder = idx
                    )
                }
            }

            fetchedWeatherKeys.clear()
            if (activeTour.value?.id == tour.id) {
                TripReminderScheduler.rescheduleTourReminders(getApplication(), tour, itineraryItems.value)
            }
        }
    }

    fun saveItineraryItem(
        itemId: Long = 0,
        dayOffset: Int,
        dayOffsets: List<Int> = listOf(dayOffset),
        timeLabel: String,
        title: String,
        placeId: Long?,
        notes: String,
        estimatedCost: Double = 0.0,
        category: ExpenseCategory = ExpenseCategory.ATTRACTION,
        reminderMinutesBefore: Int? = null,
        onReminderResult: ((ReminderScheduleResult) -> Unit)? = null
    ) {
        val tour = activeTour.value ?: return
        val cleanDays = dayOffsets.ifEmpty { listOf(dayOffset) }.distinct().sorted()
        viewModelScope.launch {
            val placeName = placeId?.let { id -> places.value.firstOrNull { it.id == id }?.name }
            var lastResult: ReminderScheduleResult? = null
            cleanDays.forEachIndexed { idx, targetDay ->
                val targetId = if (idx == 0) itemId else 0L
                val savedId = repository.saveItineraryItem(
                    itemId = targetId,
                    tourId = tour.id,
                    dayOffset = targetDay,
                    timeLabel = timeLabel,
                    title = title,
                    placeId = placeId,
                    notes = notes,
                    estimatedCost = estimatedCost,
                    category = category,
                    reminderMinutesBefore = reminderMinutesBefore
                )
                val savedStop = ItineraryItem(
                    id = savedId,
                    tourId = tour.id,
                    dayOffset = targetDay,
                    timeLabel = timeLabel.trim(),
                    title = title.trim(),
                    placeId = placeId,
                    placeName = placeName,
                    notes = notes.trim(),
                    estimatedCost = estimatedCost,
                    category = category,
                    reminderMinutesBefore = reminderMinutesBefore
                )
                val result = TripReminderScheduler.scheduleStopReminder(getApplication(), tour, savedStop)
                if (lastResult == null || result is ReminderScheduleResult.Scheduled) {
                    lastResult = result
                }
            }
            lastResult?.let { onReminderResult?.invoke(it) }
        }
    }

    fun setItineraryReminder(
        stop: ItineraryItem,
        reminderMinutesBefore: Int?,
        onReminderResult: ((ReminderScheduleResult) -> Unit)? = null
    ) {
        val tour = activeTour.value ?: return
        viewModelScope.launch {
            repository.updateItineraryReminder(stop.id, reminderMinutesBefore)
            val updated = stop.copy(reminderMinutesBefore = reminderMinutesBefore)
            val result = TripReminderScheduler.scheduleStopReminder(getApplication(), tour, updated)
            onReminderResult?.invoke(result)
        }
    }

    fun deleteItineraryItem(itemId: Long) {
        viewModelScope.launch {
            TripReminderScheduler.cancelStopReminder(getApplication(), itemId)
            repository.deleteItineraryItem(itemId)
        }
    }

    fun saveCategoryBudget(category: ExpenseCategory, estimatedAmount: Double) {
        val tourId = activeTour.value?.id ?: return
        viewModelScope.launch {
            repository.saveCategoryBudget(tourId, category, estimatedAmount)
        }
    }

    fun resetCategoryBudgetsToStops() {
        val tourId = activeTour.value?.id ?: return
        viewModelScope.launch {
            repository.clearCategoryBudgets(tourId)
        }
    }

    fun saveBudgetEstimateItem(
        itemId: Long = 0,
        title: String,
        category: ExpenseCategory,
        subCategory: String,
        unitCost: Double,
        quantity: Double,
        unitLabel: String,
        dayOffset: Int?,
        dayOffsets: List<Int> = dayOffset?.let { listOf(it) } ?: emptyList(),
        createPerDay: Boolean = false,
        placeId: Long?,
        notes: String,
        referenceUrl: String = ""
    ) {
        val tourId = activeTour.value?.id ?: return
        val cleanDays = dayOffsets.distinct().sorted()
        viewModelScope.launch {
            if (createPerDay && itemId == 0L && cleanDays.size > 1) {
                cleanDays.forEach { day ->
                    repository.saveBudgetEstimateItem(
                        itemId = 0L,
                        tourId = tourId,
                        title = title,
                        category = category,
                        subCategory = subCategory,
                        unitCost = unitCost,
                        quantity = quantity,
                        unitLabel = unitLabel,
                        dayOffset = day,
                        dayOffsets = listOf(day),
                        placeId = placeId,
                        notes = notes,
                        referenceUrl = referenceUrl
                    )
                }
            } else {
                repository.saveBudgetEstimateItem(
                    itemId = itemId,
                    tourId = tourId,
                    title = title,
                    category = category,
                    subCategory = subCategory,
                    unitCost = unitCost,
                    quantity = quantity,
                    unitLabel = unitLabel,
                    dayOffset = cleanDays.firstOrNull(),
                    dayOffsets = cleanDays,
                    placeId = placeId,
                    notes = notes,
                    referenceUrl = referenceUrl
                )
            }
        }
    }

    fun deleteBudgetEstimateItem(itemId: Long) {
        viewModelScope.launch {
            repository.deleteBudgetEstimateItem(itemId)
        }
    }

    fun saveExpense(
        expenseId: Long = 0,
        title: String,
        category: ExpenseCategory,
        subCategory: String,
        totalAmount: Double,
        tipAmount: Double = 0.0,
        dayOffset: Int,
        dayOffsets: List<Int> = listOf(dayOffset),
        createPerDay: Boolean = false,
        placeId: Long?,
        splitMode: SplitMode,
        paidFromPool: Boolean,
        notes: String,
        receiptPhotoPath: String? = null,
        referenceUrl: String = "",
        payers: List<Pair<Long, Double>>,
        shares: List<Triple<Long, Double, Double>>
    ) {
        val tourId = activeTour.value?.id ?: return
        val previousPath = expenses.value.firstOrNull { it.id == expenseId }?.receiptPhotoPath
        val cleanDays = dayOffsets.ifEmpty { listOf(dayOffset) }.distinct().sorted()
        viewModelScope.launch {
            if (createPerDay && expenseId == 0L && cleanDays.size > 1) {
                cleanDays.forEach { day ->
                    repository.saveExpense(
                        expenseId = 0L,
                        tourId = tourId,
                        title = title,
                        category = category,
                        subCategory = subCategory,
                        totalAmount = totalAmount,
                        tipAmount = tipAmount,
                        dayOffset = day,
                        dayOffsets = listOf(day),
                        placeId = placeId,
                        splitMode = splitMode,
                        paidFromPool = paidFromPool,
                        notes = notes,
                        receiptPhotoPath = receiptPhotoPath,
                        referenceUrl = referenceUrl,
                        payers = payers,
                        shares = shares
                    )
                }
            } else {
                repository.saveExpense(
                    expenseId = expenseId,
                    tourId = tourId,
                    title = title,
                    category = category,
                    subCategory = subCategory,
                    totalAmount = totalAmount,
                    tipAmount = tipAmount,
                    dayOffset = cleanDays.first(),
                    dayOffsets = cleanDays,
                    placeId = placeId,
                    splitMode = splitMode,
                    paidFromPool = paidFromPool,
                    notes = notes,
                    receiptPhotoPath = receiptPhotoPath,
                    referenceUrl = referenceUrl,
                    payers = payers,
                    shares = shares
                )
            }
            if (previousPath != null && previousPath != receiptPhotoPath &&
                expenses.value.none { it.id != expenseId && it.receiptPhotoPath == previousPath }
            ) {
                ReceiptStorageUtil.deleteReceiptFile(previousPath)
            }
        }
    }

    fun deleteExpense(expenseId: Long) {
        val currentList = expenses.value
        val path = currentList.firstOrNull { it.id == expenseId }?.receiptPhotoPath
        val isSharedElsewhere = path != null && currentList.any { it.id != expenseId && it.receiptPhotoPath == path }
        viewModelScope.launch {
            repository.deleteExpense(expenseId)
            if (!isSharedElsewhere) {
                ReceiptStorageUtil.deleteReceiptFile(path)
            }
        }
    }

    fun addContribution(
        fromAttendeeId: Long,
        toAttendeeId: Long?,
        amount: Double,
        dayOffset: Int,
        note: String,
        dayOffsets: List<Int> = listOf(dayOffset)
    ) {
        val tourId = activeTour.value?.id ?: return
        val cleanDays = dayOffsets.ifEmpty { listOf(dayOffset) }.distinct().sorted()
        viewModelScope.launch {
            cleanDays.forEach { day ->
                repository.addContribution(tourId, fromAttendeeId, toAttendeeId, amount, day, note)
            }
        }
    }

    fun deleteContribution(contributionId: Long) {
        viewModelScope.launch {
            repository.deleteContribution(contributionId)
        }
    }

    fun addChecklistItem(
        type: ChecklistType,
        title: String,
        categoryTag: String,
        quantity: String,
        assignedAttendeeId: Long?
    ) {
        val tourId = activeTour.value?.id ?: return
        viewModelScope.launch {
            repository.addChecklistItem(tourId, type, title, categoryTag, quantity, assignedAttendeeId)
        }
    }

    fun toggleChecklistItem(itemId: Long, isCompleted: Boolean) {
        viewModelScope.launch {
            repository.toggleChecklistItem(itemId, isCompleted)
        }
    }

    fun deleteChecklistItem(itemId: Long) {
        viewModelScope.launch {
            repository.deleteChecklistItem(itemId)
        }
    }

    fun saveNote(
        noteId: Long = 0,
        title: String,
        content: String,
        colorTag: NoteAccent,
        isPinned: Boolean
    ) {
        val tourId = activeTour.value?.id ?: return
        viewModelScope.launch {
            repository.saveNote(noteId, tourId, title, content, colorTag, isPinned)
        }
    }

    fun toggleNotePin(noteId: Long, isPinned: Boolean) {
        viewModelScope.launch {
            repository.toggleNotePin(noteId, isPinned)
        }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
        }
    }

    fun generateReport(format: ExportFormat) {
        val tour = activeTour.value ?: return
        _exportState.value = ExportUiState.Generating(format)
        viewModelScope.launch {
            try {
                val payload = TourReportPayload(
                    tour = tour,
                    places = places.value,
                    itinerary = itineraryItems.value,
                    budgetItems = budgetEstimateItems.value,
                    expenses = expenses.value,
                    contributions = contributions.value,
                    checklists = checklists.value,
                    notes = notes.value,
                    summary = financialSummary.value
                )
                val files = ReportExporter.generateReportFiles(getApplication(), format, payload)
                _exportState.value = ExportUiState.Ready(files, format)
            } catch (e: Exception) {
                _exportState.value = ExportUiState.Error(e.localizedMessage ?: "Export failed")
            }
        }
    }

    fun saveReportToUri(context: Context, sourceFile: File, targetUri: Uri, format: ExportFormat) {
        viewModelScope.launch {
            try {
                context.contentResolver.openOutputStream(targetUri)?.use { out ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(out)
                    }
                }
                _exportState.value = ExportUiState.SavedToDevice(format, 1)
            } catch (e: Exception) {
                _exportState.value = ExportUiState.Error(e.localizedMessage ?: "Failed to save file")
            }
        }
    }

    fun saveReportFilesToDownloads(context: Context, files: List<File>, format: ExportFormat) {
        viewModelScope.launch {
            try {
                val saved = OfficeDocBuilder.saveFilesToDownloads(context, files, format.mimeType)
                if (saved > 0) {
                    _exportState.value = ExportUiState.SavedToDevice(format, saved)
                } else {
                    _exportState.value = ExportUiState.Error("Unable to save files to Downloads.")
                }
            } catch (e: Exception) {
                _exportState.value = ExportUiState.Error(e.localizedMessage ?: "Failed to save files")
            }
        }
    }

    fun resetExportState() {
        _exportState.value = ExportUiState.Idle
    }

    fun buildBudgetShareText(): String? {
        val tour = activeTour.value ?: return null
        return BudgetReportExporter.buildShareText(
            BudgetReportPayload(
                tour = tour,
                attendeeCount = attendees.value.totalShareUnits().roundToInt().coerceAtLeast(attendees.value.size),
                budgetItems = budgetEstimateItems.value,
                summary = financialSummary.value
            )
        )
    }

    fun generateBudgetReport(format: ExportFormat) {
        val tour = activeTour.value ?: return
        _budgetExportState.value = ExportUiState.Generating(format)
        viewModelScope.launch {
            try {
                val payload = BudgetReportPayload(
                    tour = tour,
                    attendeeCount = attendees.value.totalShareUnits().roundToInt().coerceAtLeast(attendees.value.size),
                    budgetItems = budgetEstimateItems.value,
                    summary = financialSummary.value
                )
                val files = BudgetReportExporter.generateBudgetReportFiles(getApplication(), format, payload)
                _budgetExportState.value = ExportUiState.Ready(files, format)
            } catch (e: Exception) {
                _budgetExportState.value = ExportUiState.Error(e.localizedMessage ?: "Budget export failed")
            }
        }
    }

    fun saveBudgetReportToUri(context: Context, sourceFile: File, targetUri: Uri, format: ExportFormat) {
        viewModelScope.launch {
            try {
                context.contentResolver.openOutputStream(targetUri)?.use { out ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(out)
                    }
                }
                _budgetExportState.value = ExportUiState.SavedToDevice(format, 1)
            } catch (e: Exception) {
                _budgetExportState.value = ExportUiState.Error(e.localizedMessage ?: "Failed to save budget report")
            }
        }
    }

    fun saveBudgetFilesToDownloads(context: Context, files: List<File>, format: ExportFormat) {
        viewModelScope.launch {
            try {
                val saved = OfficeDocBuilder.saveFilesToDownloads(context, files, format.mimeType)
                if (saved > 0) {
                    _budgetExportState.value = ExportUiState.SavedToDevice(format, saved)
                } else {
                    _budgetExportState.value = ExportUiState.Error("Unable to save files to Downloads.")
                }
            } catch (e: Exception) {
                _budgetExportState.value = ExportUiState.Error(e.localizedMessage ?: "Failed to save files")
            }
        }
    }

    fun resetBudgetExportState() {
        _budgetExportState.value = ExportUiState.Idle
    }

    // Shared document exporter (To-Do, Shopping, Notes, Expenses & Ledgers)
    private val _docExportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val docExportState: StateFlow<ExportUiState> = _docExportState.asStateFlow()

    fun generateDocumentExport(target: DocShareTarget, format: ExportFormat) {
        _docExportState.value = ExportUiState.Generating(format)
        viewModelScope.launch {
            try {
                val files = ListNoteReportExporter.generateFiles(getApplication(), format, target)
                _docExportState.value = ExportUiState.Ready(files, format)
            } catch (e: Exception) {
                _docExportState.value = ExportUiState.Error(e.localizedMessage ?: "Export failed")
            }
        }
    }

    fun saveDocumentToUri(context: Context, sourceFile: File, targetUri: Uri, format: ExportFormat) {
        viewModelScope.launch {
            try {
                context.contentResolver.openOutputStream(targetUri)?.use { out ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(out)
                    }
                }
                _docExportState.value = ExportUiState.SavedToDevice(format, 1)
            } catch (e: Exception) {
                _docExportState.value = ExportUiState.Error(e.localizedMessage ?: "Failed to save file")
            }
        }
    }

    fun saveDocumentFilesToDownloads(context: Context, files: List<File>, format: ExportFormat) {
        viewModelScope.launch {
            try {
                val saved = OfficeDocBuilder.saveFilesToDownloads(context, files, format.mimeType)
                if (saved > 0) {
                    _docExportState.value = ExportUiState.SavedToDevice(format, saved)
                } else {
                    _docExportState.value = ExportUiState.Error("Unable to save files to Downloads.")
                }
            } catch (e: Exception) {
                _docExportState.value = ExportUiState.Error(e.localizedMessage ?: "Failed to save files")
            }
        }
    }

    fun resetDocExportState() {
        _docExportState.value = ExportUiState.Idle
    }

    // Checklist, Notes & Expenses/Ledgers share text helpers
    fun buildChecklistShareText(type: ChecklistType): String? {
        val tour = activeTour.value ?: return null
        return ListNoteShareUtil.buildChecklistShareText(tour.name, type, checklists.value)
    }

    fun buildNoteShareText(note: TripNote): String? {
        val tour = activeTour.value ?: return null
        return ListNoteShareUtil.buildSingleNoteShareText(tour.name, note)
    }

    fun buildAllNotesShareText(): String? {
        val tour = activeTour.value ?: return null
        return ListNoteShareUtil.buildAllNotesShareText(tour.name, notes.value)
    }

    fun buildExpensesLedgerShareText(): String? {
        val tour = activeTour.value ?: return null
        return ListNoteShareUtil.buildExpensesAndLedgerShareText(
            tour = tour,
            expenses = expenses.value,
            contributions = contributions.value,
            summary = financialSummary.value
        )
    }

    // Project backup / share / restore across devices
    private val _backupState = MutableStateFlow<BackupUiState>(BackupUiState.Idle)
    val backupState: StateFlow<BackupUiState> = _backupState.asStateFlow()

    fun prepareBackupForShare(tourId: Long) {
        _backupState.value = BackupUiState.Working("Preparing project backup...")
        viewModelScope.launch {
            try {
                val snapshot = repository.exportTourSnapshot(tourId)
                    ?: throw IllegalStateException("Tour not found.")
                val file = ProjectBackupUtil.generateBackupFile(getApplication(), snapshot)
                _backupState.value = BackupUiState.ReadyToShare(file, snapshot.tour.name)
            } catch (e: Exception) {
                _backupState.value = BackupUiState.Error(e.localizedMessage ?: "Failed to create backup.")
            }
        }
    }

    fun saveBackupToUri(context: Context, tourId: Long, targetUri: Uri) {
        _backupState.value = BackupUiState.Working("Saving backup file...")
        viewModelScope.launch {
            try {
                val snapshot = repository.exportTourSnapshot(tourId)
                    ?: throw IllegalStateException("Tour not found.")
                val json = ProjectBackupUtil.encodeToJson(snapshot)
                val out = context.contentResolver.openOutputStream(targetUri)
                    ?: throw IllegalStateException("Could not open destination file.")
                out.use { stream ->
                    stream.write(json.toByteArray(Charsets.UTF_8))
                }
                _backupState.value = BackupUiState.SavedToDevice(snapshot.tour.name)
            } catch (e: Exception) {
                _backupState.value = BackupUiState.Error(e.localizedMessage ?: "Failed to save backup file.")
            }
        }
    }

    fun importBackupFromUri(context: Context, sourceUri: Uri) {
        _backupState.value = BackupUiState.Working("Opening backup project...")
        viewModelScope.launch {
            try {
                val input = context.contentResolver.openInputStream(sourceUri)
                    ?: throw IllegalStateException("Could not open the selected file.")
                val rawBytes = input.use { stream ->
                    val buffer = java.io.ByteArrayOutputStream()
                    val chunk = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val read = stream.read(chunk)
                        if (read <= 0) break
                        total += read
                        if (total > ProjectBackupUtil.MAX_BACKUP_BYTES) {
                            throw IllegalArgumentException("Backup file is too large (max 10 MB).")
                        }
                        buffer.write(chunk, 0, read)
                    }
                    buffer.toByteArray()
                }
                val json = rawBytes.toString(Charsets.UTF_8)
                val snapshot = ProjectBackupUtil.decodeFromJson(json)
                val newTourId = repository.importTourSnapshot(snapshot)
                _selectedTourId.value = newTourId
                refreshAllWeather()
                _backupState.value = BackupUiState.Imported(newTourId, snapshot.tour.name)
            } catch (e: Exception) {
                _backupState.value = BackupUiState.Error(e.localizedMessage ?: "Could not import backup.")
            }
        }
    }

    fun resetBackupState() {
        _backupState.value = BackupUiState.Idle
    }
}
