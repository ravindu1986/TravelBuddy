package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TripOrigin
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.repository.TourPlanningRepository
import com.example.domain.model.Attendee
import com.example.domain.model.BudgetEstimateItem
import com.example.domain.model.CategoryEstimateComparison
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.ItineraryItem
import com.example.domain.model.PlaceWeatherState
import com.example.domain.model.ReminderLeadOption
import com.example.domain.model.RouteLeg
import com.example.domain.model.SubCategoryEstimateComparison
import com.example.domain.model.TourFinancialSummary
import com.example.domain.model.TourRoutePlan
import com.example.domain.model.TourSummary
import com.example.domain.model.VisitingPlace
import com.example.domain.model.formatShareWeight
import com.example.domain.model.sanitizeShareWeight
import com.example.domain.model.totalShareUnits
import com.example.ui.components.AttendeeAvatar
import com.example.ui.components.Floating3DArtFrame
import com.example.ui.components.Frosted3DFlipCard
import com.example.ui.components.Frosted3DHeroCard
import com.example.ui.components.FrostedActionChip
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.WeatherConditionIcon
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryIcon
import com.example.ui.components.formatMoney
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.CoralRose
import com.example.ui.theme.DeepOceanBg
import com.example.ui.theme.GlassBorderDim
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassRecessedFill
import com.example.ui.theme.GlassSubtleFill
import com.example.ui.theme.GlassTrackColor
import com.example.ui.theme.IceCyan
import com.example.ui.theme.MonoNumberStyle
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.TripDateUtil
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TourPlannerScreen(
    activeTour: TourSummary?,
    places: List<VisitingPlace>,
    placeImages: Map<Long, String>,
    activeBackdropImageUrl: String?,
    routePlan: TourRoutePlan,
    itineraryItems: List<ItineraryItem>,
    attendees: List<Attendee>,
    budgetEstimateItems: List<BudgetEstimateItem>,
    summary: TourFinancialSummary,
    weatherByPlace: Map<Long, PlaceWeatherState>,
    onEditTour: () -> Unit,
    onEditEndpoints: () -> Unit,
    onAddPlace: () -> Unit,
    onEditPlace: (VisitingPlace) -> Unit,
    onDeletePlace: (Long) -> Unit,
    onMovePlace: (Long, Int) -> Unit,
    onSelectBackdropPlace: (Long) -> Unit,
    onOptimizeRoute: () -> Unit,
    onRefreshRoute: () -> Unit,
    onOpenGoogleMaps: (String?) -> Unit,
    onShareRoute: (TourRoutePlan) -> Unit,
    onAddItineraryItem: (Int) -> Unit,
    onEditItineraryItem: (ItineraryItem) -> Unit,
    onDeleteItineraryItem: (Long) -> Unit,
    onSetStopReminder: (ItineraryItem) -> Unit,
    onAddStopToCalendar: (ItineraryItem) -> Unit,
    onExportScheduleToCalendar: () -> Unit,
    onShareSchedule: () -> Unit,
    onAddAttendee: () -> Unit,
    onEditAttendee: (Attendee) -> Unit,
    onDeleteAttendee: (Long) -> Unit,
    onAddBudgetItem: (ExpenseCategory) -> Unit,
    onEditBudgetItem: (BudgetEstimateItem) -> Unit,
    onDeleteBudgetItem: (Long) -> Unit,
    onConvertBudgetItemToExpense: (BudgetEstimateItem) -> Unit,
    onOpenWebLink: (String) -> Unit,
    onOpenBudgetsDialog: () -> Unit,
    onShareBudgetReport: () -> Unit,
    onDownloadBudgetReport: () -> Unit,
    onOpenExport: () -> Unit,
    onRefreshWeather: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeTour == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Create or select a tour on the Dashboard first.", color = TextSecondary)
        }
        return
    }

    // 0 = Route & Crew, 1 = Schedule, 2 = Cost & Compare
    var selectedSubTab by remember { mutableIntStateOf(0) }
    var isBudgetFlipped by remember { mutableStateOf(false) }
    val cur = activeTour.currencySymbol
    val totalDays = TripDateUtil.totalDaysInclusive(activeTour.startDate, activeTour.endDate)
    val ledgerMap = remember(summary.attendeeLedgers) { summary.attendeeLedgers.associateBy { it.attendee.id } }
    val itemsByDay = remember(itineraryItems) { itineraryItems.groupBy { it.dayOffset } }
    val unscheduledItems = remember(itineraryItems, totalDays) {
        itineraryItems.filter { it.dayOffset < 0 || it.dayOffset >= totalDays }
    }
    val budgetItemsByCategory = remember(budgetEstimateItems) {
        budgetEstimateItems.groupBy { it.category }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "planner_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tour Planner",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = TripDateUtil.formatDateRange(activeTour.startDate, activeTour.endDate),
                            style = MaterialTheme.typography.labelMedium,
                            color = IceCyan
                        )
                    }
                    IconButton(onClick = onEditTour, modifier = Modifier.testTag("edit_tour_dates_button")) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = "Edit tour dates", tint = TextPrimary)
                    }
                    IconButton(
                        onClick = {
                            onRefreshWeather()
                            onRefreshRoute()
                        },
                        modifier = Modifier.testTag("refresh_planner_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh weather and route", tint = IceCyan)
                    }
                    Button(
                        onClick = {
                            when (selectedSubTab) {
                                0 -> onAddPlace()
                                1 -> onAddItineraryItem(0)
                                else -> onAddBudgetItem(ExpenseCategory.ACCOMMODATION)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = DeepOceanBg),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("planner_primary_action_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when (selectedSubTab) {
                                0 -> "Place"
                                1 -> "Stop"
                                else -> "Budget"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FrostedActionChip(
                        label = "Route (${places.size})",
                        selected = selectedSubTab == 0,
                        onClick = { selectedSubTab = 0 },
                        leadingIcon = Icons.Rounded.Route,
                        accentColor = IceCyan,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_planner_route")
                    )
                    FrostedActionChip(
                        label = "Schedule (${itineraryItems.size})",
                        selected = selectedSubTab == 1,
                        onClick = { selectedSubTab = 1 },
                        leadingIcon = Icons.Rounded.Schedule,
                        accentColor = AuroraMint,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_planner_schedule")
                    )
                    FrostedActionChip(
                        label = "Budget",
                        selected = selectedSubTab == 2,
                        onClick = { selectedSubTab = 2 },
                        leadingIcon = Icons.Rounded.AutoGraph,
                        accentColor = SunsetAmber,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tab_planner_budget")
                    )
                }
            }
        }

        when (selectedSubTab) {
            0 -> {
                // 3D Route Optimizer & Google Maps Card
                item(key = "route_overview_3d_card") {
                    Frosted3DHeroCard(tintColor = IceCyan, contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Floating3DArtFrame(
                                drawableResId = R.drawable.img_3d_compass_hero_1797566138778,
                                contentDescription = "3D route compass artwork",
                                cornerRadius = 16.dp,
                                borderColor = IceCyan,
                                modifier = Modifier.size(54.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Multi-Stop Route & Map",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (routePlan.orderedPlaces.size < 2) "Set start/end & add stops to compute route distance & time"
                                    else "Interactive 3D card • Tap any stop below to preview backdrop",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            if (routePlan.totalDistanceKm > 0.0) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${routePlan.totalDistanceKm} km",
                                        style = MaterialTheme.typography.titleLarge.merge(MonoNumberStyle),
                                        color = IceCyan
                                    )
                                    Text(
                                        text = TourPlanningRepository.formatDuration(routePlan.totalDurationMinutes),
                                        style = MaterialTheme.typography.labelMedium.merge(MonoNumberStyle),
                                        color = AuroraMint
                                    )
                                }
                            }
                        }

                        if (routePlan.isLoading) {
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                color = IceCyan,
                                trackColor = GlassTrackColor,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Editable Starting Point -> Ending Point summary bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(GlassSubtleFill)
                                .border(1.dp, GlassBorderDim, RoundedCornerShape(14.dp))
                                .clickable(onClick = onEditEndpoints)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("edit_route_endpoints_bar"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.TripOrigin,
                                contentDescription = null,
                                tint = AuroraMint,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Start", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(
                                    text = activeTour.startingPoint.ifBlank { "Set start" },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (activeTour.startingPoint.isNotBlank()) TextPrimary else IceCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text("→", color = TextMuted, style = MaterialTheme.typography.titleMedium)
                            Icon(
                                Icons.Rounded.Flag,
                                contentDescription = null,
                                tint = SunsetAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("End", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(
                                    text = activeTour.endingPoint.ifBlank { "Optional" },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (activeTour.endingPoint.isNotBlank()) TextPrimary else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = onEditEndpoints,
                                modifier = Modifier.testTag("edit_route_endpoints_button")
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Change start and end points",
                                    tint = IceCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = onOptimizeRoute,
                                enabled = routePlan.canOptimizeOrder && !routePlan.isLoading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AuroraMint,
                                    contentColor = DeepOceanBg,
                                    disabledContainerColor = GlassTrackColor,
                                    disabledContentColor = TextMuted
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("optimize_route_button")
                            ) {
                                Icon(Icons.Rounded.Route, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (routePlan.canOptimizeOrder) "Best Route" else "Route Optimal",
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = { onOpenGoogleMaps(routePlan.googleMapsUrl) },
                                enabled = routePlan.orderedPlaces.isNotEmpty() || places.isNotEmpty(),
                                border = BorderStroke(1.dp, GlassBorderLight),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("open_google_maps_button")
                            ) {
                                Icon(Icons.Rounded.Map, contentDescription = null, tint = IceCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Google Maps", color = TextPrimary)
                            }

                            OutlinedButton(
                                onClick = { onShareRoute(routePlan) },
                                enabled = routePlan.orderedPlaces.isNotEmpty() || places.isNotEmpty(),
                                border = BorderStroke(1.dp, GlassBorderLight),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("share_route_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = SunsetAmber, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share Route", color = TextPrimary)
                            }
                        }
                    }
                }

                val startEndpointNode = routePlan.orderedPlaces.firstOrNull {
                    it.id == TourPlanningRepository.STARTING_POINT_ID
                }
                val endEndpointNode = routePlan.orderedPlaces.firstOrNull {
                    it.id == TourPlanningRepository.ENDING_POINT_ID
                }

                if (startEndpointNode != null) {
                    item(key = "route_start_endpoint") {
                        val startLeg = routePlan.legs.firstOrNull { it.fromPlace.id == startEndpointNode.id }
                        Column(
                            modifier = Modifier.animateItem(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RouteEndpointCard(
                                label = "Starting Point",
                                placeName = startEndpointNode.name,
                                accentColor = AuroraMint,
                                isStart = true,
                                onEdit = onEditEndpoints
                            )
                            if (startLeg != null) {
                                RouteLegConnector(leg = startLeg)
                            }
                        }
                    }
                }

                if (places.isEmpty()) {
                    item(key = "places_empty") {
                        FrostedGlassCard(contentPadding = 18.dp, modifier = Modifier.animateItem()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Floating3DArtFrame(
                                    drawableResId = R.drawable.img_3d_compass_hero_1797566138778,
                                    contentDescription = "Add destinations illustration",
                                    modifier = Modifier.size(64.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("No visiting places yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Add destinations to calculate road distance & drive time, plan the best Google Maps route, preview destination backgrounds, and fetch live weather.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    itemsIndexed(places, key = { _, p -> "place_${p.id}" }) { idx, place ->
                        val weather = weatherByPlace[place.id]
                        val thumbUrl = placeImages[place.id]
                        val isActiveBg = !thumbUrl.isNullOrBlank() && thumbUrl == activeBackdropImageUrl

                        Column(
                            modifier = Modifier.animateItem(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FrostedGlassCard(
                                tintColor = if (isActiveBg) AuroraMint else IceCyan,
                                onClick = { onSelectBackdropPlace(place.id) },
                                contentPadding = 14.dp
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Destination thumbnail with route step badge
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(IceCyan.copy(alpha = 0.16f))
                                            .border(
                                                1.dp,
                                                if (isActiveBg) AuroraMint else GlassBorderDim,
                                                RoundedCornerShape(16.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!thumbUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = thumbUrl,
                                                contentDescription = "${place.name} photo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                Icons.Rounded.LocationOn,
                                                contentDescription = null,
                                                tint = IceCyan,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(3.dp)
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xCC091526)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${idx + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = IceCyan
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = place.name,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isActiveBg) {
                                                Icon(
                                                    Icons.Rounded.Wallpaper,
                                                    contentDescription = "Active background",
                                                    tint = AuroraMint,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        val dateSpan = if (place.startDayOffset == place.endDayOffset) {
                                            TripDateUtil.formatDayLabel(activeTour.startDate, place.startDayOffset)
                                        } else {
                                            "${TripDateUtil.formatDayLabel(activeTour.startDate, place.startDayOffset)} → ${TripDateUtil.formatDayLabel(activeTour.startDate, place.endDayOffset)}"
                                        }
                                        Text(
                                            text = dateSpan,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = IceCyan
                                        )
                                        if (place.notes.isNotBlank()) {
                                            Text(
                                                text = place.notes,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                // Reorder & edit controls row (48dp touch targets)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (idx > 0) {
                                        IconButton(onClick = { onMovePlace(place.id, -1) }) {
                                            Icon(
                                                Icons.Rounded.ArrowUpward,
                                                contentDescription = "Move place up",
                                                tint = TextSecondary
                                            )
                                        }
                                    }
                                    if (idx < places.lastIndex) {
                                        IconButton(onClick = { onMovePlace(place.id, +1) }) {
                                            Icon(
                                                Icons.Rounded.ArrowDownward,
                                                contentDescription = "Move place down",
                                                tint = TextSecondary
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onEditPlace(place) }) {
                                        Icon(
                                            Icons.Rounded.Edit,
                                            contentDescription = "Edit place",
                                            tint = IceCyan
                                        )
                                    }
                                    IconButton(onClick = { onDeletePlace(place.id) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete place",
                                            tint = CoralRose.copy(alpha = 0.85f)
                                        )
                                    }
                                }

                                // Weather Forecast Strip
                                when {
                                    weather == null || weather.isLoading -> {
                                        LinearProgressIndicator(
                                            color = IceCyan,
                                            trackColor = GlassTrackColor,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("Fetching Open-Meteo forecast...", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                    weather.errorMessage != null -> {
                                        Text(
                                            text = "Weather unavailable: ${weather.errorMessage}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CoralRose
                                        )
                                    }
                                    else -> {
                                        if (!weather.resolvedLocationName.isNullOrBlank()) {
                                            Text(
                                                text = weather.resolvedLocationName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextMuted
                                            )
                                        }
                                        if (!weather.note.isNullOrBlank()) {
                                            Text(
                                                text = weather.note,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SunsetAmber
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            itemsIndexed(
                                                items = weather.dailyForecasts,
                                                key = { wIdx, day -> "weather_${place.id}_${wIdx}_${day.isoDate}" }
                                            ) { _, day ->
                                                val minTemp = day.tempMinC.takeIf { it.isFinite() }?.roundToInt() ?: 0
                                                val maxTemp = day.tempMaxC.takeIf { it.isFinite() }?.roundToInt() ?: 0
                                                val windVal = day.windMaxKmh.takeIf { it.isFinite() }?.roundToInt() ?: 0
                                                Box(
                                                    modifier = Modifier
                                                        .width(134.dp)
                                                        .clip(RoundedCornerShape(16.dp))
                                                        .background(GlassSubtleFill)
                                                        .border(1.dp, GlassBorderDim, RoundedCornerShape(16.dp))
                                                        .padding(10.dp)
                                                ) {
                                                    Column {
                                                        Text(
                                                            text = TripDateUtil.formatShortDate(day.isoDate),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = IceCyan
                                                        )
                                                        Spacer(modifier = Modifier.height(5.dp))
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            WeatherConditionIcon(day.weatherCode, size = 22.dp)
                                                            Text(
                                                                text = "$minTemp°/$maxTemp°",
                                                                style = MaterialTheme.typography.titleMedium.merge(MonoNumberStyle),
                                                                color = TextPrimary
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(
                                                            text = day.conditionLabel,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = TextSecondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Row(
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                Icon(Icons.Rounded.WaterDrop, null, tint = IceCyan, modifier = Modifier.size(11.dp))
                                                                Spacer(Modifier.width(2.dp))
                                                                Text("${day.rainProbabilityPct}%", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                                            }
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                Icon(Icons.Rounded.Air, null, tint = TextSecondary, modifier = Modifier.size(11.dp))
                                                                Spacer(Modifier.width(2.dp))
                                                                Text("${windVal}km/h", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Leg Connector showing distance & drive duration to next destination/endpoint
                            val leg = routePlan.legs.firstOrNull { it.fromPlace.id == place.id }
                            if (leg != null) {
                                RouteLegConnector(leg = leg)
                            }
                        }
                    }
                }

                if (endEndpointNode != null) {
                    item(key = "route_end_endpoint") {
                        RouteEndpointCard(
                            label = "End Point",
                            placeName = endEndpointNode.name,
                            accentColor = SunsetAmber,
                            isStart = false,
                            onEdit = onEditEndpoints,
                            modifier = Modifier.animateItem()
                        )
                    }
                }

                // Attendees / Crew Section (Editable & Removable anytime)
                item(key = "attendees_header") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            val totalShares = attendees.totalShareUnits()
                            val hasCustomShares = attendees.any { abs(sanitizeShareWeight(it.shareWeight) - 1.0) > 0.001 }
                            Text(
                                text = if (hasCustomShares) {
                                    "Tour Crew (${attendees.size} • ${formatShareWeight(totalShares)} shares)"
                                } else {
                                    "Tour Crew (${attendees.size})"
                                },
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Add, edit, or remove attendees anytime",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }
                        OutlinedButton(
                            onClick = onAddAttendee,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GlassBorderLight),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("add_attendee_button")
                        ) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add")
                        }
                    }
                }

                items(attendees, key = { "attendee_${it.id}" }) { person ->
                    val led = ledgerMap[person.id]
                    FrostedGlassCard(
                        onClick = { onEditAttendee(person) },
                        contentPadding = 12.dp,
                        modifier = Modifier.animateItem()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AttendeeAvatar(name = person.name, colorHex = person.avatarColorHex, size = 40.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(person.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    if (abs(sanitizeShareWeight(person.shareWeight) - 1.0) > 0.001) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(IceCyan.copy(alpha = 0.16f))
                                                .border(1.dp, IceCyan.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "${formatShareWeight(person.shareWeight)} shares",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = IceCyan
                                            )
                                        }
                                    }
                                }
                                if (led != null) {
                                    Text(
                                        text = "Paid ${formatMoney(cur, led.totalContributed)}  •  Share ${formatMoney(cur, led.totalFairShare)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            if (led != null) {
                                val color = if (led.netBalance >= 0) AuroraMint else CoralRose
                                Text(
                                    text = (if (led.netBalance >= 0) "+" else "-") + formatMoney(cur, abs(led.netBalance)),
                                    style = MaterialTheme.typography.labelLarge.merge(MonoNumberStyle),
                                    color = color
                                )
                            }
                            IconButton(onClick = { onEditAttendee(person) }) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Edit attendee",
                                    tint = IceCyan
                                )
                            }
                            IconButton(onClick = { onDeleteAttendee(person.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove attendee",
                                    tint = CoralRose.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                // Schedule Calendar Sync & Reminder Summary Card
                item(key = "schedule_calendar_actions") {
                    val activeRemindersCount = itineraryItems.count { it.reminderMinutesBefore != null }
                    Frosted3DHeroCard(tintColor = AuroraMint, contentPadding = 16.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Calendar & Reminders",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = buildString {
                                        append("${itineraryItems.size} scheduled ")
                                        append(if (itineraryItems.size == 1) "activity" else "activities")
                                        append(" • ")
                                        append("$activeRemindersCount ")
                                        append(if (activeRemindersCount == 1) "reminder active" else "reminders active")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (activeRemindersCount > 0) SunsetAmber else TextSecondary
                                )
                            }
                            Icon(
                                imageVector = if (activeRemindersCount > 0) Icons.Rounded.NotificationsActive else Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = if (activeRemindersCount > 0) SunsetAmber else AuroraMint,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onExportScheduleToCalendar,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AuroraMint,
                                    contentColor = DeepOceanBg
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_schedule_calendar_button")
                            ) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add to Calendar", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }

                            OutlinedButton(
                                onClick = onShareSchedule,
                                border = BorderStroke(1.dp, GlassBorderLight),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_schedule_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = IceCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share Schedule", color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                // Day-by-Day Schedule & Stop Cost Estimates
                items(totalDays, key = { dayOffset -> "itin_day_$dayOffset" }) { dayOffset ->
                    val dayPlaces = places.filter { dayOffset in it.startDayOffset..it.endDayOffset }
                    val dayStops = itemsByDay[dayOffset].orEmpty()
                    val dayEstTotal = dayStops.sumOf { it.estimatedCost }

                    FrostedGlassCard(tintColor = AuroraMint, contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = TripDateUtil.formatDayLabel(activeTour.startDate, dayOffset),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = TripDateUtil.formatFullDayDate(activeTour.startDate, dayOffset) +
                                        if (dayEstTotal > 0.0) " • Est. ${formatMoney(cur, dayEstTotal)}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IceCyan
                                )
                            }
                            OutlinedButton(
                                onClick = { onAddItineraryItem(dayOffset) },
                                border = BorderStroke(1.dp, GlassBorderLight),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("add_stop_day_$dayOffset")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = AuroraMint, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Stop", color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        if (dayPlaces.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                dayPlaces.forEach { place ->
                                    val dayWeather = weatherByPlace[place.id]
                                        ?.dailyForecasts
                                        ?.firstOrNull { it.dayOffset == dayOffset }
                                    val weatherTag = dayWeather?.let {
                                        val minT = it.tempMinC.takeIf { v -> v.isFinite() }?.roundToInt() ?: 0
                                        val maxT = it.tempMaxC.takeIf { v -> v.isFinite() }?.roundToInt() ?: 0
                                        " • $minT°/$maxT°C"
                                    }.orEmpty()
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(IceCyan.copy(alpha = 0.16f))
                                            .border(1.dp, IceCyan.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                            .clickable { onEditPlace(place) }
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = "${place.name}$weatherTag",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IceCyan
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (dayStops.isEmpty()) {
                            Text(
                                text = "No activities scheduled yet. Tap + Stop to plan stops, estimated fees, or bookings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                dayStops.forEach { stop ->
                                    PlannerStopRow(
                                        stop = stop,
                                        currency = cur,
                                        onEdit = { onEditItineraryItem(stop) },
                                        onSetReminder = { onSetStopReminder(stop) },
                                        onAddToCalendar = { onAddStopToCalendar(stop) },
                                        onDelete = { onDeleteItineraryItem(stop.id) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (unscheduledItems.isNotEmpty()) {
                    item(key = "itin_unscheduled_header") {
                        FrostedGlassCard(tintColor = SunsetAmber, contentPadding = 14.dp) {
                            Text(
                                text = "Outside Current Tour Dates",
                                style = MaterialTheme.typography.titleMedium,
                                color = SunsetAmber
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                unscheduledItems.forEach { stop ->
                                    PlannerStopRow(
                                        stop = stop,
                                        currency = cur,
                                        onEdit = { onEditItineraryItem(stop) },
                                        onSetReminder = { onSetStopReminder(stop) },
                                        onAddToCalendar = { onAddStopToCalendar(stop) },
                                        onDelete = { onDeleteItineraryItem(stop.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // Interactive 3D Flip Card: Planned Estimate vs Actual Spend + Quick Category Breakdown
                item(key = "budget_overview_3d") {
                    val estTotal = summary.totalEstimatedCost
                    val actTotal = summary.totalSpend
                    val diff = actTotal - estTotal
                    val isOver = diff > 0.01
                    val statusColor = when {
                        estTotal <= 0.0 -> IceCyan
                        isOver -> CoralRose
                        else -> AuroraMint
                    }
                    val targetRatio = if (estTotal > 0.0) (actTotal / estTotal).toFloat().coerceIn(0f, 1.3f) else 0f
                    val animatedRatio by animateFloatAsState(
                        targetValue = targetRatio.coerceIn(0f, 1f),
                        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
                        label = "overall_budget_ratio"
                    )

                    Frosted3DFlipCard(
                        isFlipped = isBudgetFlipped,
                        onToggleFlip = { isBudgetFlipped = !isBudgetFlipped },
                        tintColor = statusColor,
                        contentPadding = 18.dp,
                        modifier = Modifier
                            .animateItem()
                            .testTag("budget_3d_flip_card"),
                        frontContent = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Floating3DArtFrame(
                                    drawableResId = R.drawable.img_3d_budget_vault_1797566139112,
                                    contentDescription = "3D budget planner vault",
                                    cornerRadius = 16.dp,
                                    borderColor = statusColor,
                                    modifier = Modifier.size(56.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Detailed Cost & Budget", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        text = "${budgetEstimateItems.size} itemized lines • Tap card to flip 3D breakdown",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                IconButton(
                                    onClick = onShareBudgetReport,
                                    modifier = Modifier.testTag("budget_header_share_button")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share budget report", tint = IceCyan)
                                }
                                IconButton(
                                    onClick = onDownloadBudgetReport,
                                    modifier = Modifier.testTag("budget_header_download_button")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = "Download budget report", tint = AuroraMint)
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Planned Estimate", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Text(
                                        text = formatMoney(cur, estTotal),
                                        style = MaterialTheme.typography.titleLarge.merge(MonoNumberStyle),
                                        color = IceCyan
                                    )
                                    if (summary.perPersonEstimatedCost > 0.0) {
                                        Text(
                                            text = "${formatMoney(cur, summary.perPersonEstimatedCost)} / pax",
                                            style = MaterialTheme.typography.labelSmall.merge(MonoNumberStyle),
                                            color = TextMuted
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Actual Spend", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Text(
                                        text = formatMoney(cur, actTotal),
                                        style = MaterialTheme.typography.titleLarge.merge(MonoNumberStyle),
                                        color = TextPrimary
                                    )
                                    if (summary.perPersonAverage > 0.0) {
                                        Text(
                                            text = "${formatMoney(cur, summary.perPersonAverage)} / pax",
                                            style = MaterialTheme.typography.labelSmall.merge(MonoNumberStyle),
                                            color = TextMuted
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            LinearProgressIndicator(
                                progress = { animatedRatio },
                                color = statusColor,
                                trackColor = GlassTrackColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            val varianceText = when {
                                estTotal <= 0.0 -> "No cost estimates added yet"
                                isOver -> "Over estimate by ${formatMoney(cur, diff)}"
                                diff < -0.01 -> "Under estimate by ${formatMoney(cur, -diff)}"
                                else -> "Exactly on estimate"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = varianceText,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = statusColor,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { onAddBudgetItem(ExpenseCategory.ACCOMMODATION) },
                                    colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = DeepOceanBg),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("add_budget_item_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add Item", fontWeight = FontWeight.Bold)
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onShareBudgetReport,
                                    border = BorderStroke(1.dp, IceCyan.copy(alpha = 0.55f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("budget_share_report_button")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, tint = IceCyan, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Share Report", color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = onDownloadBudgetReport,
                                    border = BorderStroke(1.dp, AuroraMint.copy(alpha = 0.55f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("budget_download_report_button")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, tint = AuroraMint, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Download", color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        },
                        backContent = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Category Estimate Matrix", style = MaterialTheme.typography.titleMedium, color = IceCyan)
                                    Text(
                                        text = "${budgetEstimateItems.size} itemized entries • Tap card to flip back",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                Text(
                                    text = formatMoney(cur, estTotal),
                                    style = MaterialTheme.typography.titleMedium.merge(MonoNumberStyle),
                                    color = TextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                ExpenseCategory.entries.forEach { cat ->
                                    val comp = summary.estimateComparisons.firstOrNull { it.category == cat }
                                    val estVal = comp?.estimatedAmount ?: 0.0
                                    val actVal = comp?.actualAmount ?: 0.0
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = cat.displayName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = categoryColor(cat),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "Est ${formatMoney(cur, estVal)} / Act ${formatMoney(cur, actVal)}",
                                            style = MaterialTheme.typography.labelSmall.merge(MonoNumberStyle),
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onOpenBudgetsDialog,
                                    border = BorderStroke(1.dp, GlassBorderLight),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("edit_category_budgets_button")
                                ) {
                                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = IceCyan, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Caps", color = TextPrimary)
                                }
                                OutlinedButton(
                                    onClick = onShareBudgetReport,
                                    border = BorderStroke(1.dp, GlassBorderLight),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("budget_back_share_button")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, tint = IceCyan, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Share", color = TextPrimary)
                                }
                                OutlinedButton(
                                    onClick = onDownloadBudgetReport,
                                    border = BorderStroke(1.dp, GlassBorderLight),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("budget_back_download_button")
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, tint = AuroraMint, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Save", color = TextPrimary)
                                }
                            }
                        }
                    )
                }

                // Quick-Add Category Chips for Itemized Cost Building
                item(key = "budget_quick_add_row") {
                    Column(
                        modifier = Modifier.animateItem(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Quick-Add Cost Line Item",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                            Text(
                                text = "Unit Cost × Qty",
                                style = MaterialTheme.typography.labelSmall,
                                color = IceCyan
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(ExpenseCategory.entries, key = { "qadd_${it.name}" }) { cat ->
                                FrostedActionChip(
                                    label = "+ ${cat.displayName}",
                                    selected = false,
                                    onClick = { onAddBudgetItem(cat) },
                                    accentColor = categoryColor(cat),
                                    modifier = Modifier.testTag("quick_add_budget_${cat.name}")
                                )
                            }
                        }
                    }
                }

                if (summary.estimateComparisons.isEmpty()) {
                    item(key = "budget_empty") {
                        FrostedGlassCard(contentPadding = 18.dp, modifier = Modifier.animateItem()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Floating3DArtFrame(
                                    drawableResId = R.drawable.img_3d_budget_vault_1797566139112,
                                    contentDescription = "Detailed budget builder art",
                                    modifier = Modifier.size(64.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Build your itemized trip budget", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Add unit-based estimates (e.g. Room nights × rate, Meals × crew × days, Transport legs) to compare subcategories against actual expenses.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(summary.estimateComparisons, key = { "comp_${it.category.name}" }) { comp ->
                        val catItems = budgetItemsByCategory[comp.category].orEmpty()
                        CategoryComparisonCard(
                            comparison = comp,
                            budgetItems = catItems,
                            currency = cur,
                            startDate = activeTour.startDate,
                            onAddCategoryItem = { onAddBudgetItem(comp.category) },
                            onEditBudgetItem = onEditBudgetItem,
                            onDeleteBudgetItem = onDeleteBudgetItem,
                            onConvertToExpense = onConvertBudgetItemToExpense,
                            onOpenWebLink = onOpenWebLink,
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteLegConnector(leg: RouteLeg) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(GlassRecessedFill)
                .border(1.dp, IceCyan.copy(alpha = 0.45f), RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.DirectionsCar,
                contentDescription = null,
                tint = IceCyan,
                modifier = Modifier.size(16.dp)
            )
            val distStr = if (leg.distanceKm > 0.0) "${leg.distanceKm} km" else "Distance N/A"
            val durStr = TourPlanningRepository.formatDuration(leg.durationMinutes)
            Text(
                text = "$distStr  •  $durStr",
                style = MaterialTheme.typography.labelMedium.merge(MonoNumberStyle),
                color = TextPrimary
            )
            Text(
                text = if (leg.isRoadRouted) "Road" else "Est.",
                style = MaterialTheme.typography.labelSmall,
                color = if (leg.isRoadRouted) AuroraMint else TextMuted
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlannerStopRow(
    stop: ItineraryItem,
    currency: String,
    onEdit: () -> Unit,
    onSetReminder: () -> Unit,
    onAddToCalendar: () -> Unit,
    onDelete: () -> Unit
) {
    val catColor = categoryColor(stop.category)
    val hasReminder = stop.reminderMinutesBefore != null
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GlassSubtleFill)
            .border(
                1.dp,
                if (hasReminder) SunsetAmber.copy(alpha = 0.45f) else GlassBorderDim,
                RoundedCornerShape(14.dp)
            )
            .clickable { onEdit() }
            .padding(start = 12.dp, top = 10.dp, bottom = 4.dp, end = 6.dp)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (stop.timeLabel.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AuroraMint.copy(alpha = 0.18f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = AuroraMint, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(stop.timeLabel, style = MaterialTheme.typography.labelSmall, color = AuroraMint)
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(catColor.copy(alpha = 0.18f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(stop.category.displayName, style = MaterialTheme.typography.labelSmall, color = catColor)
            }
            if (hasReminder) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(SunsetAmber.copy(alpha = 0.2f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = SunsetAmber, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        ReminderLeadOption.labelForMinutes(stop.reminderMinutesBefore),
                        style = MaterialTheme.typography.labelSmall,
                        color = SunsetAmber
                    )
                }
            }
            if (!stop.placeName.isNullOrBlank()) {
                Text(
                    text = stop.placeName,
                    style = MaterialTheme.typography.labelSmall,
                    color = IceCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stop.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            if (stop.estimatedCost > 0.0) {
                Text(
                    text = "~${formatMoney(currency, stop.estimatedCost)}",
                    style = MaterialTheme.typography.labelMedium.merge(MonoNumberStyle),
                    color = SunsetAmber
                )
            }
        }
        if (stop.notes.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stop.notes,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(end = 6.dp)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onSetReminder,
                modifier = Modifier.testTag("stop_reminder_button_${stop.id}")
            ) {
                Icon(
                    imageVector = if (hasReminder) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                    contentDescription = "Set activity reminder",
                    tint = if (hasReminder) SunsetAmber else TextSecondary
                )
            }
            IconButton(
                onClick = onAddToCalendar,
                modifier = Modifier.testTag("stop_calendar_button_${stop.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = "Add activity to device calendar",
                    tint = IceCyan
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit planner stop", tint = TextPrimary)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete planner stop", tint = CoralRose.copy(alpha = 0.85f))
            }
        }
    }
}

@Composable
private fun CategoryComparisonCard(
    comparison: CategoryEstimateComparison,
    budgetItems: List<BudgetEstimateItem>,
    currency: String,
    startDate: String,
    onAddCategoryItem: () -> Unit,
    onEditBudgetItem: (BudgetEstimateItem) -> Unit,
    onDeleteBudgetItem: (Long) -> Unit,
    onConvertToExpense: (BudgetEstimateItem) -> Unit,
    onOpenWebLink: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(budgetItems.isNotEmpty() || comparison.subCategoryComparisons.isNotEmpty()) }
    val catColor = categoryColor(comparison.category)
    val maxScale = max(comparison.estimatedAmount, comparison.actualAmount).coerceAtLeast(1.0)
    val estFraction by animateFloatAsState(
        targetValue = (comparison.estimatedAmount / maxScale).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "est_bar_${comparison.category.name}"
    )
    val actFraction by animateFloatAsState(
        targetValue = (comparison.actualAmount / maxScale).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "act_bar_${comparison.category.name}"
    )

    val diff = comparison.difference
    val deltaColor = when {
        comparison.estimatedAmount <= 0.0 -> TextSecondary
        diff > 0.01 -> CoralRose
        diff < -0.01 -> AuroraMint
        else -> IceCyan
    }
    val deltaLabel = when {
        comparison.estimatedAmount <= 0.0 -> "Unbudgeted"
        diff > 0.01 -> "+${formatMoney(currency, diff)} over"
        diff < -0.01 -> "${formatMoney(currency, -diff)} saved"
        else -> "On budget"
    }

    FrostedGlassCard(
        tintColor = catColor,
        contentPadding = 14.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(catColor.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(categoryIcon(comparison.category), contentDescription = null, tint = catColor, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(comparison.category.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                val subtitle = buildString {
                    if (budgetItems.isNotEmpty()) {
                        append("${budgetItems.size} itemized")
                    }
                    if (comparison.stopEstimateSum > 0.0) {
                        if (isNotEmpty()) append(" • ")
                        append("Stops ${formatMoney(currency, comparison.stopEstimateSum)}")
                    }
                }
                if (subtitle.isNotBlank()) {
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(deltaColor.copy(alpha = 0.16f))
                    .border(1.dp, deltaColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = deltaLabel,
                    style = MaterialTheme.typography.labelSmall.merge(MonoNumberStyle),
                    color = deltaColor
                )
            }
            IconButton(onClick = { expanded = !expanded }) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse category" else "Expand category",
                    tint = TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Estimate", style = MaterialTheme.typography.labelSmall, color = IceCyan)
            Text(
                formatMoney(currency, comparison.estimatedAmount),
                style = MaterialTheme.typography.labelMedium.merge(MonoNumberStyle),
                color = IceCyan
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        LinearProgressIndicator(
            progress = { estFraction },
            color = IceCyan.copy(alpha = 0.78f),
            trackColor = GlassTrackColor,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Actual", style = MaterialTheme.typography.labelSmall, color = catColor)
            Text(
                formatMoney(currency, comparison.actualAmount),
                style = MaterialTheme.typography.labelMedium.merge(MonoNumberStyle),
                color = TextPrimary
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        LinearProgressIndicator(
            progress = { actFraction },
            color = if (diff > 0.01 && comparison.estimatedAmount > 0.0) CoralRose else catColor,
            trackColor = GlassTrackColor,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(220)) + fadeIn(tween(220)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(160))
        ) {
            Column(
                modifier = Modifier.padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (comparison.subCategoryComparisons.isNotEmpty()) {
                    Text(
                        text = "Subcategory Variance",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(GlassSubtleFill)
                            .border(1.dp, GlassBorderDim, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        comparison.subCategoryComparisons.forEach { subComp ->
                            SubCategoryVarianceRow(subComp = subComp, currency = currency)
                        }
                    }
                }

                if (budgetItems.isNotEmpty()) {
                    Text(
                        text = "Itemized Cost Lines",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        budgetItems.forEach { item ->
                            BudgetEstimateItemRow(
                                item = item,
                                currency = currency,
                                startDate = startDate,
                                accentColor = catColor,
                                onEdit = { onEditBudgetItem(item) },
                                onLogExpense = { onConvertToExpense(item) },
                                onOpenWebLink = { onOpenWebLink(item.referenceUrl) },
                                onDelete = { onDeleteBudgetItem(item.id) }
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onAddCategoryItem,
                    border = BorderStroke(1.dp, catColor.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = catColor, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add ${comparison.category.displayName} Item", color = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun SubCategoryVarianceRow(
    subComp: SubCategoryEstimateComparison,
    currency: String
) {
    val subColor = when {
        subComp.estimatedAmount <= 0.0 -> TextSecondary
        subComp.difference > 0.01 -> CoralRose
        subComp.difference < -0.01 -> AuroraMint
        else -> IceCyan
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = subComp.subCategory,
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Est ${formatMoney(currency, subComp.estimatedAmount)} • Act ${formatMoney(currency, subComp.actualAmount)}",
            style = MaterialTheme.typography.labelSmall.merge(MonoNumberStyle),
            color = subColor
        )
    }
}

@Composable
private fun BudgetEstimateItemRow(
    item: BudgetEstimateItem,
    currency: String,
    startDate: String,
    accentColor: Color,
    onEdit: () -> Unit,
    onLogExpense: () -> Unit,
    onOpenWebLink: () -> Unit,
    onDelete: () -> Unit
) {
    val qtyFormatted = if (item.quantity % 1.0 == 0.0) {
        item.quantity.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", item.quantity)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GlassSubtleFill)
            .border(1.dp, accentColor.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
            .clickable { onEdit() }
            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${item.subCategory} • ${formatMoney(currency, item.unitCost)} × $qtyFormatted ${item.unitLabel}",
                style = MaterialTheme.typography.labelSmall.merge(MonoNumberStyle),
                color = TextSecondary
            )
            val tagParts = buildList {
                val days = item.effectiveDayOffsets
                if (days.isNotEmpty()) add(TripDateUtil.formatDayLabels(startDate, days))
                item.placeName?.let { add(it) }
                if (item.notes.isNotBlank()) add(item.notes)
                if (item.referenceUrl.isNotBlank()) add(com.example.util.WebLinkUtil.displayHostLabel(item.referenceUrl))
            }
            if (tagParts.isNotEmpty()) {
                Text(
                    text = tagParts.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.referenceUrl.isNotBlank()) AuroraMint else TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = formatMoney(currency, item.estimatedTotal),
            style = MaterialTheme.typography.labelLarge.merge(MonoNumberStyle),
            color = IceCyan
        )
        if (item.referenceUrl.isNotBlank()) {
            IconButton(onClick = onOpenWebLink) {
                Icon(
                    imageVector = Icons.Rounded.OpenInNew,
                    contentDescription = "Open budget estimate web link",
                    tint = IceCyan
                )
            }
        }
        IconButton(onClick = onLogExpense) {
            Icon(
                imageVector = Icons.Rounded.ReceiptLong,
                contentDescription = "Log expense from budget item",
                tint = AuroraMint
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete budget item",
                tint = CoralRose.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun RouteEndpointCard(
    label: String,
    placeName: String,
    accentColor: Color,
    isStart: Boolean,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    FrostedGlassCard(
        tintColor = accentColor,
        onClick = onEdit,
        contentPadding = 12.dp,
        modifier = modifier.testTag(if (isStart) "route_start_card" else "route_end_card")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor.copy(alpha = 0.2f))
                    .border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isStart) Icons.Rounded.TripOrigin else Icons.Rounded.Flag,
                    contentDescription = label,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label.uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = placeName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag(if (isStart) "edit_route_start_card_button" else "edit_route_end_card_button")
            ) {
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription = "Edit $label",
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

