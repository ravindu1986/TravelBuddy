package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.Attendee
import com.example.domain.model.ChecklistItem
import com.example.domain.model.PlaceWeatherState
import com.example.domain.model.SettlementTransfer
import com.example.domain.model.TourFinancialSummary
import com.example.domain.model.TourRoutePlan
import com.example.domain.model.TourSummary
import com.example.domain.model.TripNote
import com.example.domain.model.VisitingPlace
import com.example.domain.model.formatShareWeight
import com.example.domain.model.sanitizeShareWeight
import com.example.domain.model.totalShareUnits
import kotlin.math.abs
import com.example.ui.components.AttendeeAvatar
import com.example.ui.components.Floating3DArtFrame
import com.example.ui.components.Frosted3DHeroCard
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.WeatherConditionIcon
import com.example.ui.components.categoryColor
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
import com.example.ui.theme.OnAccent
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.TripDateUtil
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    activeTour: TourSummary?,
    attendees: List<Attendee>,
    places: List<VisitingPlace>,
    placeImages: Map<Long, String>,
    routePlan: TourRoutePlan,
    summary: TourFinancialSummary,
    weatherByPlace: Map<Long, PlaceWeatherState>,
    checklists: List<ChecklistItem>,
    notes: List<TripNote>,
    onOpenTourSwitcher: () -> Unit,
    onCreateTour: () -> Unit,
    onCreateSampleTour: () -> Unit,
    onAddExpense: () -> Unit,
    onAddContribution: () -> Unit,
    onOpenExport: () -> Unit,
    onRefreshWeather: () -> Unit,
    onSettleTransfer: (SettlementTransfer) -> Unit,
    onSelectBackdropPlace: (Long) -> Unit,
    onEditAttendee: (Attendee) -> Unit,
    onNavigateToPlanner: () -> Unit,
    onNavigateToChecklists: () -> Unit,
    onNavigateToNotes: () -> Unit,
    onImportBackup: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onShareExpensesAndLedger: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (activeTour == null) {
        EmptyTourDashboard(
            onCreateTour = onCreateTour,
            onCreateSampleTour = onCreateSampleTour,
            onImportBackup = onImportBackup,
            onOpenSettings = onOpenSettings,
            modifier = modifier
        )
        return
    }

    val cur = activeTour.currencySymbol
    val totalDays = TripDateUtil.totalDaysInclusive(activeTour.startDate, activeTour.endDate)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Interactive 3D Hero Summary Card
        item {
            Frosted3DHeroCard(
                tintColor = IceCyan,
                contentPadding = 18.dp
            ) {
                // Zone 1: Top Action Bar (Tours pill + Settings & Share) + Tour Title
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onOpenTourSwitcher,
                        shape = RoundedCornerShape(50),
                        color = GlassSubtleFill,
                        border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderDim),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("switch_tour_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = null,
                                tint = IceCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Tours",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("dashboard_settings_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(GlassSubtleFill)
                                    .border(1.dp, GlassBorderDim, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Settings",
                                    tint = TextPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenExport,
                            modifier = Modifier.testTag("export_report_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(IceCyan.copy(alpha = 0.18f))
                                    .border(1.dp, IceCyan.copy(alpha = 0.42f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Export and share report",
                                    tint = IceCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = activeTour.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(IceCyan.copy(alpha = 0.14f))
                            .border(1.dp, IceCyan.copy(alpha = 0.28f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = null,
                            tint = IceCyan,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = TripDateUtil.formatDateRange(activeTour.startDate, activeTour.endDate),
                            style = MaterialTheme.typography.labelSmall,
                            color = IceCyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Zone 2: Recessed Spend Summary Panel
                val showPoolMetric = summary.totalPoolDeposited > 0.0 || summary.totalPoolSpent > 0.0
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(GlassRecessedFill)
                        .border(1.dp, GlassBorderDim, RoundedCornerShape(18.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TOTAL TOUR SPEND",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary
                        )
                        if (summary.totalTips > 0.0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(SunsetAmber.copy(alpha = 0.16f))
                                    .border(1.dp, SunsetAmber.copy(alpha = 0.35f), RoundedCornerShape(50))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "Tips ${formatMoney(cur, summary.totalTips)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SunsetAmber,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatMoney(cur, summary.totalSpend),
                        style = MaterialTheme.typography.headlineLarge.merge(MonoNumberStyle),
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = GlassBorderDim, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Avg per person",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = formatMoney(cur, summary.perPersonAverage),
                                style = MaterialTheme.typography.titleMedium.merge(MonoNumberStyle),
                                fontWeight = FontWeight.SemiBold,
                                color = AuroraMint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (showPoolMetric) {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 12.dp)
                                    .width(1.dp)
                                    .height(30.dp)
                                    .background(GlassBorderDim)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "Pool remaining",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = formatMoney(cur, summary.unspentPoolBalance),
                                    style = MaterialTheme.typography.titleMedium.merge(MonoNumberStyle),
                                    fontWeight = FontWeight.SemiBold,
                                    color = IceCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else if (summary.totalEstimatedCost > 0.0) {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 12.dp)
                                    .width(1.dp)
                                    .height(30.dp)
                                    .background(GlassBorderDim)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "Planned budget",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = formatMoney(cur, summary.totalEstimatedCost),
                                    style = MaterialTheme.typography.titleMedium.merge(MonoNumberStyle),
                                    fontWeight = FontWeight.SemiBold,
                                    color = IceCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Zone 3: Balanced 3-Column Snapshot Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val totalShares = attendees.totalShareUnits()
                    val hasCustomShares = attendees.any { abs(sanitizeShareWeight(it.shareWeight) - 1.0) > 0.001 }
                    HeroMetricTile(
                        icon = Icons.Rounded.Group,
                        value = if (hasCustomShares) formatShareWeight(totalShares) else "${attendees.size}",
                        label = when {
                            hasCustomShares -> "Total Shares"
                            attendees.size == 1 -> "Traveler"
                            else -> "Travelers"
                        },
                        modifier = Modifier.weight(1f)
                    )
                    HeroMetricTile(
                        icon = Icons.Rounded.Map,
                        value = "${places.size}",
                        label = if (places.size == 1) "Place" else "Places",
                        modifier = Modifier.weight(1f)
                    )
                    if (routePlan.totalDistanceKm > 0.0) {
                        HeroMetricTile(
                            icon = Icons.Rounded.Route,
                            value = "${routePlan.totalDistanceKm.roundToInt()} km",
                            label = "Route",
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        HeroMetricTile(
                            icon = Icons.Rounded.Schedule,
                            value = "${totalDays}d",
                            label = if (totalDays == 1) "Day" else "Days",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Zone 4: Primary Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onAddExpense,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IceCyan,
                            contentColor = DeepOceanBg
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dashboard_add_expense_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Expense", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onAddContribution,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderLight),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dashboard_add_payment_button")
                    ) {
                        Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Payment", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }

        // Estimated vs Actual Cost Comparison snapshot
        if (summary.totalEstimatedCost > 0.0 || summary.estimateComparisons.isNotEmpty()) {
            item {
                val est = summary.totalEstimatedCost
                val act = summary.totalSpend
                val diff = act - est
                val isOver = est > 0.0 && diff > 0.01
                val barColor = when {
                    est <= 0.0 -> IceCyan
                    isOver -> CoralRose
                    else -> AuroraMint
                }
                val animRatio by animateFloatAsState(
                    targetValue = if (est > 0.0) (act / est).toFloat().coerceIn(0f, 1f) else 0f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
                    label = "dash_budget_ratio"
                )
                FrostedGlassCard(
                    tintColor = barColor,
                    onClick = onNavigateToPlanner,
                    contentPadding = 16.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Floating3DArtFrame(
                                drawableResId = R.drawable.img_3d_budget_vault_1797566139112,
                                contentDescription = "3D Budget Vault",
                                borderColor = barColor,
                                modifier = Modifier.size(46.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Estimate vs Actual", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = when {
                                        est <= 0.0 -> "Tap Tour Planner to build detailed cost estimates"
                                        isOver -> "Over estimate by ${formatMoney(cur, diff)}"
                                        diff < -0.01 -> "Under estimate by ${formatMoney(cur, -diff)}"
                                        else -> "Exactly on planned budget"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = barColor
                                )
                            }
                        }
                        Text(
                            text = if (est > 0.0) "${((act / est) * 100).roundToInt()}%" else "Plan",
                            style = MaterialTheme.typography.titleMedium.merge(MonoNumberStyle),
                            color = barColor
                        )
                    }
                    if (est > 0.0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { animRatio },
                            color = barColor,
                            trackColor = GlassTrackColor,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Est: ${formatMoney(cur, est)} (${formatMoney(cur, summary.perPersonEstimatedCost)}/pax)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text("Actual: ${formatMoney(cur, act)}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                    }
                }
            }
        }

        // Destination Weather Strip
        item {
            FrostedGlassCard(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Destination Weather",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Relative tour dates forecast",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onRefreshWeather) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh weather",
                                tint = IceCyan
                            )
                        }
                        OutlinedButton(
                            onClick = onNavigateToPlanner,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderLight),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Planner", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (places.isEmpty()) {
                    Text(
                        text = "Add visiting places in the Tour Planner tab to load live weather and destination photos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(places, key = { "dash_place_${it.id}" }) { place ->
                            val weather = weatherByPlace[place.id]
                            val firstDay = weather?.dailyForecasts?.firstOrNull()
                            val photoUrl = placeImages[place.id]
                            Box(
                                modifier = Modifier
                                    .width(184.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(GlassSubtleFill)
                                    .border(1.dp, GlassBorderDim, RoundedCornerShape(18.dp))
                                    .clickable { onSelectBackdropPlace(place.id) }
                                    .padding(12.dp)
                            ) {
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (!photoUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = photoUrl,
                                                contentDescription = "${place.name} preview",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = place.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (place.startDayOffset == place.endDayOffset) {
                                                    TripDateUtil.formatDayLabel(activeTour.startDate, place.startDayOffset)
                                                } else {
                                                    "Day ${place.startDayOffset + 1}–${place.endDayOffset + 1}"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = IceCyan
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    when {
                                        weather == null || weather.isLoading -> {
                                            LinearProgressIndicator(
                                                color = IceCyan,
                                                trackColor = GlassTrackColor,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text("Loading forecast...", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                        }
                                        weather.errorMessage != null -> {
                                            Text(
                                                text = weather.errorMessage,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CoralRose,
                                                maxLines = 2
                                            )
                                        }
                                        firstDay != null -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                WeatherConditionIcon(weatherCode = firstDay.weatherCode, size = 26.dp)
                                                Column {
                                                    val minT = firstDay.tempMinC.takeIf { it.isFinite() }?.roundToInt() ?: 0
                                                    val maxT = firstDay.tempMaxC.takeIf { it.isFinite() }?.roundToInt() ?: 0
                                                    Text(
                                                        text = "$minT° / $maxT°C",
                                                        style = MaterialTheme.typography.titleMedium.merge(MonoNumberStyle),
                                                        color = TextPrimary
                                                    )
                                                    Text(
                                                        text = firstDay.conditionLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextSecondary,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    Icons.Rounded.WaterDrop,
                                                    contentDescription = null,
                                                    tint = IceCyan,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(
                                                    text = "${firstDay.rainProbabilityPct}% rain",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextMuted
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Category Spend Breakdown Chart
        item {
            FrostedGlassCard(contentPadding = 16.dp) {
                Text(
                    text = "Cost Breakdown",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (summary.categoryBreakdowns.isEmpty()) {
                    Text(
                        text = "No expenses logged yet. Tap 'Add Expense' to start tracking accommodation, transport, attractions, entertainment, and food.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Frosted Donut Ring
                        Box(
                            modifier = Modifier.size(124.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.size(116.dp)) {
                                val strokeWidth = 18.dp.toPx()
                                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                                drawArc(
                                    color = GlassTrackColor,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth)
                                )
                                var startAngle = -90f
                                summary.categoryBreakdowns.forEach { cat ->
                                    val sweep = (cat.percentage * 360f).coerceAtLeast(4f)
                                    drawArc(
                                        color = categoryColor(cat.category),
                                        startAngle = startAngle,
                                        sweepAngle = (sweep - 2f).coerceAtLeast(2f),
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                    startAngle += sweep
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${summary.categoryBreakdowns.size}",
                                    style = MaterialTheme.typography.titleLarge.merge(MonoNumberStyle),
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Categories",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            summary.categoryBreakdowns.forEach { cat ->
                                val c = categoryColor(cat.category)
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(c)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = cat.category.displayName,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = formatMoney(cur, cat.totalAmount),
                                            style = MaterialTheme.typography.labelLarge.merge(MonoNumberStyle),
                                            color = TextSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    LinearProgressIndicator(
                                        progress = { cat.percentage.coerceIn(0f, 1f) },
                                        color = c,
                                        trackColor = GlassTrackColor,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Attendee Contributions & Auto Cost Split
        item {
            FrostedGlassCard(contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Attendee Contributions & Split",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Calculated from individual payments, pool deposits & expense shares",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted
                        )
                    }
                    IconButton(
                        onClick = onShareExpensesAndLedger,
                        modifier = Modifier.testTag("share_ledgers_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(IceCyan.copy(alpha = 0.14f))
                                .border(1.dp, IceCyan.copy(alpha = 0.36f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share expenses and ledgers",
                                tint = IceCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                if (summary.attendeeLedgers.isEmpty()) {
                    Text(
                        text = "Add attendees in the Tour Planner tab to split costs automatically.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        summary.attendeeLedgers.forEach { ledger ->
                            val netColor = when {
                                ledger.netBalance > 0.01 -> AuroraMint
                                ledger.netBalance < -0.01 -> CoralRose
                                else -> IceCyan
                            }
                            val netText = when {
                                ledger.netBalance > 0.01 -> "+${formatMoney(cur, ledger.netBalance)}"
                                ledger.netBalance < -0.01 -> "-${formatMoney(cur, -ledger.netBalance)}"
                                else -> "Settled"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(GlassSubtleFill)
                                    .clickable { onEditAttendee(ledger.attendee) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AttendeeAvatar(
                                    name = ledger.attendee.name,
                                    colorHex = ledger.attendee.avatarColorHex,
                                    size = 38.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = ledger.attendee.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        if (abs(sanitizeShareWeight(ledger.attendee.shareWeight) - 1.0) > 0.001) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(IceCyan.copy(alpha = 0.16f))
                                                    .border(1.dp, IceCyan.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "×${formatShareWeight(ledger.attendee.shareWeight)}",
                                                    style = MaterialTheme.typography.labelSmall.merge(MonoNumberStyle),
                                                    color = IceCyan
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            Icons.Rounded.Edit,
                                            contentDescription = "Edit attendee",
                                            tint = TextMuted,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Text(
                                        text = "Paid ${formatMoney(cur, ledger.totalContributed)}  •  Share ${formatMoney(cur, ledger.totalFairShare)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(netColor.copy(alpha = 0.18f))
                                        .border(1.dp, netColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = netText,
                                        style = MaterialTheme.typography.labelLarge.merge(MonoNumberStyle),
                                        color = netColor
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Settlement Plan
        if (summary.settlements.isNotEmpty()) {
            item {
                FrostedGlassCard(tintColor = AuroraMint, contentPadding = 16.dp) {
                    Text(
                        text = "Recommended Settlements",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Minimum transfers needed to balance the tour",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        summary.settlements.forEach { tr ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(GlassSubtleFill)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr.fromAttendee.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = CoralRose
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "pays",
                                    tint = TextMuted,
                                    modifier = Modifier
                                        .padding(horizontal = 6.dp)
                                        .size(16.dp)
                                )
                                Text(
                                    text = tr.toAttendee.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AuroraMint,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = formatMoney(cur, tr.amount),
                                    style = MaterialTheme.typography.titleMedium.merge(MonoNumberStyle),
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                IconButton(
                                    onClick = { onSettleTransfer(tr) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Mark settled",
                                        tint = AuroraMint
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Snapshot: Checklists & Notes
        item {
            val pendingTodos = checklists.count { !it.isCompleted }
            val pinnedNotes = notes.count { it.isPinned }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FrostedGlassCard(
                    onClick = onNavigateToChecklists,
                    modifier = Modifier.weight(1f),
                    contentPadding = 14.dp
                ) {
                    Text("Checklists", style = MaterialTheme.typography.labelMedium, color = IceCyan)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$pendingTodos Pending",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "${checklists.size} total tasks & items",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                FrostedGlassCard(
                    onClick = onNavigateToNotes,
                    modifier = Modifier.weight(1f),
                    contentPadding = 14.dp
                ) {
                    Text("Trip Notes", style = MaterialTheme.typography.labelMedium, color = SunsetAmber)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${notes.size} Notes",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "$pinnedNotes pinned",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetricTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(GlassSubtleFill)
            .border(1.dp, GlassBorderDim, RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = IceCyan,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.merge(MonoNumberStyle),
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EmptyTourDashboard(
    onCreateTour: () -> Unit,
    onCreateSampleTour: () -> Unit,
    onImportBackup: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Frosted3DHeroCard(
            tintColor = IceCyan,
            contentPadding = 22.dp,
            modifier = Modifier.widthIn(max = 520.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(AuroraMint.copy(alpha = 0.16f))
                        .border(1.dp, AuroraMint.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Created by Ruvi",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = AuroraMint,
                        modifier = Modifier.testTag("welcome_creator_badge")
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("welcome_settings_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(GlassSubtleFill)
                            .border(1.dp, GlassBorderLight, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = TextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Floating3DArtFrame(
                drawableResId = R.drawable.img_welcome_travel_hero_1797933928208,
                contentDescription = "Travel Buddy frosted-glass globe with routes, airplane, budget split coin, receipt, weather, and checklist tiles",
                borderColor = IceCyan,
                cornerRadius = 22.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Welcome to Travel Buddy",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Plan multi-day holiday tours, track accommodation, air tickets, bus/train/taxi rides, attractions, entertainment & food, split costs automatically, check relative-date weather, and export Excel, PNG & PDF reports.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(22.dp))
            Button(
                onClick = onCreateTour,
                colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = OnAccent),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("empty_create_tour_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Create Holiday Tour", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onCreateSampleTour,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderLight),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("empty_sample_tour_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = SunsetAmber)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Explore Sample Tour", fontWeight = FontWeight.SemiBold)
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onImportBackup,
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, IceCyan.copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = IceCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("empty_import_backup_button")
            ) {
                Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = IceCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Import Project Backup", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
