package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.TripOrigin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.preferences.SavedAttendeeTemplate
import com.example.domain.model.Attendee
import com.example.domain.model.BudgetEstimateItem
import com.example.util.DocShareTarget
import com.example.domain.model.CategoryBudget
import com.example.domain.model.CategoryEstimateComparison
import com.example.domain.model.ChecklistType
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.ExpenseDetail
import com.example.domain.model.ItineraryItem
import com.example.domain.model.NoteAccent
import com.example.domain.model.ReminderLeadOption
import com.example.domain.model.TourSummary
import com.example.domain.model.TripNote
import com.example.domain.model.VisitingPlace
import com.example.domain.model.formatShareWeight
import com.example.domain.model.sanitizeShareWeight
import kotlin.math.abs
import com.example.ui.components.FrostedActionChip
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.categoryColor
import com.example.ui.components.formatMoney
import com.example.ui.components.noteAccentColor
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.CoralRose
import com.example.ui.theme.DeepOceanBg
import com.example.ui.theme.GlassBorderDim
import com.example.ui.theme.GlassBorderLight
import com.example.ui.theme.GlassInputFocused
import com.example.ui.theme.GlassInputUnfocused
import com.example.ui.theme.GlassSubtleFill
import com.example.ui.theme.IceCyan
import com.example.ui.theme.MonoNumberStyle
import com.example.ui.theme.OnAccent
import com.example.ui.theme.SunsetAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TwilightNavy
import com.example.ui.viewmodel.BackupUiState
import com.example.ui.viewmodel.ExportUiState
import com.example.util.BudgetReportAction
import com.example.util.ExportFormat
import com.example.util.TripDateUtil
import com.example.util.WebLinkUtil
import com.example.util.capitalizeFirstLetter
import com.example.util.extractFirstName
import com.example.util.toFirstNameInput
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
private fun dialogFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = IceCyan,
    unfocusedBorderColor = GlassBorderDim,
    focusedContainerColor = GlassInputFocused,
    unfocusedContainerColor = GlassInputUnfocused,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedLabelColor = IceCyan,
    unfocusedLabelColor = TextSecondary
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateTourDialog(
    defaultAdminName: String = "",
    defaultStartLocation: String = "",
    defaultEndLocation: String = "",
    savedAttendees: List<SavedAttendeeTemplate> = emptyList(),
    onDismiss: () -> Unit,
    onCreate: (
        name: String,
        currency: String,
        startDate: String,
        endDate: String,
        attendees: List<Pair<String, Double>>,
        places: List<Triple<String, Int, Int>>,
        startingPoint: String,
        endingPoint: String
    ) -> Unit
) {
    val cleanDefaultAdmin = remember(defaultAdminName) { defaultAdminName.extractFirstName() }
    val cleanDefaultStart = remember(defaultStartLocation) { defaultStartLocation.trim().capitalizeFirstLetter() }
    val cleanDefaultEnd = remember(defaultEndLocation) { defaultEndLocation.trim().capitalizeFirstLetter() }
    val hasDefaults = cleanDefaultAdmin.isNotBlank() ||
        cleanDefaultStart.isNotBlank() ||
        cleanDefaultEnd.isNotBlank() ||
        savedAttendees.isNotEmpty()

    var tourName by remember { mutableStateOf("") }
    var startingPoint by remember { mutableStateOf(cleanDefaultStart) }
    var endingPoint by remember { mutableStateOf(cleanDefaultEnd) }
    var currency by remember { mutableStateOf("LKR") }
    var startDate by remember { mutableStateOf(TripDateUtil.todayIso()) }
    var durationDays by remember { mutableIntStateOf(3) }
    var attendeeInput by remember { mutableStateOf("") }
    var attendeeShareInput by remember { mutableStateOf("1") }
    val attendeeList = remember {
        mutableStateListOf<Pair<String, Double>>().apply {
            val seen = mutableSetOf<String>()
            if (cleanDefaultAdmin.isNotBlank()) {
                val savedAdminShare = savedAttendees
                    .firstOrNull { it.name.equals(cleanDefaultAdmin, ignoreCase = true) }
                    ?.shareWeight ?: 1.0
                add(cleanDefaultAdmin to sanitizeShareWeight(savedAdminShare))
                seen.add(cleanDefaultAdmin.lowercase())
            }
            savedAttendees.forEach { tpl ->
                val first = tpl.name.extractFirstName()
                if (first.isNotBlank() && seen.add(first.lowercase())) {
                    add(first to sanitizeShareWeight(tpl.shareWeight))
                }
            }
        }
    }
    var placeInput by remember { mutableStateOf("") }
    val placeList = remember { mutableStateListOf<Triple<String, Int, Int>>() }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val endDate = TripDateUtil.addDaysIso(startDate, (durationDays - 1).coerceAtLeast(0))

    if (showDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            startDate = sdf.format(Date(millis))
                        }
                        showDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TwilightNavy,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("Create Holiday Tour") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (hasDefaults) {
                    Text(
                        text = "Pre-filled from Settings & saved attendees — you can edit anytime.",
                        style = MaterialTheme.typography.labelSmall,
                        color = AuroraMint
                    )
                }
                // 1. Tour name
                OutlinedTextField(
                    value = tourName,
                    onValueChange = { tourName = it.capitalizeFirstLetter(); errorMsg = null },
                    label = { Text("Tour name") },
                    placeholder = { Text("e.g. Ella & Mirissa Getaway", color = TextMuted) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("tour_name_input")
                )

                // 2. Start date
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Start: ${TripDateUtil.formatShortDate(startDate)}", color = TextPrimary)
                        Text("$durationDays days (until ${TripDateUtil.formatShortDate(endDate)})", style = MaterialTheme.typography.labelSmall, color = IceCyan)
                    }
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderLight),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, null, tint = IceCyan)
                        Spacer(Modifier.width(4.dp))
                        Text("Date", color = TextPrimary)
                    }
                }

                // 3. Number of days
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Number of days:", color = TextSecondary, modifier = Modifier.weight(1f))
                    OutlinedButton(
                        onClick = { if (durationDays > 1) durationDays-- },
                        border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderLight),
                        modifier = Modifier.height(48.dp)
                    ) { Text("-", color = TextPrimary) }
                    Text("$durationDays", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    OutlinedButton(
                        onClick = { if (durationDays < 30) durationDays++ },
                        border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderLight),
                        modifier = Modifier.height(48.dp)
                    ) { Text("+", color = TextPrimary) }
                }

                // 4. Attendees (first name + share count)
                Text("Attendees (first name & shares)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Text(
                    text = "Set shares > 1 if someone covers multiple people (e.g. 4 for a family).",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = attendeeInput,
                        onValueChange = { attendeeInput = it.toFirstNameInput() },
                        placeholder = { Text("First name", color = TextMuted) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        singleLine = true,
                        colors = dialogFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("create_tour_attendee_input")
                    )
                    OutlinedTextField(
                        value = attendeeShareInput,
                        onValueChange = { input ->
                            attendeeShareInput = input.filter { it.isDigit() || it == '.' }
                        },
                        label = { Text("Shares") },
                        placeholder = { Text("1", color = TextMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = dialogFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.width(78.dp).testTag("create_tour_attendee_share_input")
                    )
                    Button(
                        onClick = {
                            val first = attendeeInput.extractFirstName()
                            val parsedShare = attendeeShareInput.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 1.0
                            val cleanShare = sanitizeShareWeight(parsedShare)
                            if (first.isNotBlank()) {
                                val existingIdx = attendeeList.indexOfFirst { it.first.equals(first, ignoreCase = true) }
                                if (existingIdx >= 0) {
                                    attendeeList[existingIdx] = first to cleanShare
                                } else {
                                    attendeeList.add(first to cleanShare)
                                }
                                attendeeInput = ""
                                attendeeShareInput = "1"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = OnAccent),
                        modifier = Modifier.height(48.dp)
                    ) { Icon(Icons.Rounded.Add, contentDescription = "Add attendee") }
                }
                if (attendeeList.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        attendeeList.forEachIndexed { idx, (name, share) ->
                            val chipLabel = if (abs(share - 1.0) > 0.001) {
                                "$name (${formatShareWeight(share)} shares) ×"
                            } else {
                                "$name ×"
                            }
                            FrostedActionChip(
                                label = chipLabel,
                                selected = true,
                                onClick = { attendeeList.removeAt(idx) }
                            )
                        }
                    }
                }
                val unselectedSaved = savedAttendees.filter { tpl ->
                    attendeeList.none { it.first.equals(tpl.name, ignoreCase = true) }
                }
                if (unselectedSaved.isNotEmpty()) {
                    Text("Saved — tap to add:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        unselectedSaved.forEach { tpl ->
                            val label = if (abs(tpl.shareWeight - 1.0) > 0.001) {
                                "+ ${tpl.name} (${formatShareWeight(tpl.shareWeight)}x)"
                            } else "+ ${tpl.name}"
                            FrostedActionChip(
                                label = label,
                                selected = false,
                                accentColor = AuroraMint,
                                onClick = { attendeeList.add(tpl.name to sanitizeShareWeight(tpl.shareWeight)) }
                            )
                        }
                    }
                }

                // 5. Places
                Text("Places (optional)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = placeInput,
                        onValueChange = { placeInput = it.capitalizeFirstLetter() },
                        placeholder = { Text("e.g. Tokyo, Kyoto", color = TextMuted) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        singleLine = true,
                        colors = dialogFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("create_tour_place_input")
                    )
                    Button(
                        onClick = {
                            if (placeInput.isNotBlank()) {
                                val nextDay = placeList.size.coerceAtMost(durationDays - 1)
                                placeList.add(Triple(placeInput.trim().capitalizeFirstLetter(), nextDay, (nextDay + 1).coerceAtMost(durationDays - 1)))
                                placeInput = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AuroraMint, contentColor = DeepOceanBg),
                        modifier = Modifier.height(48.dp)
                    ) { Icon(Icons.Rounded.Add, contentDescription = "Add place") }
                }
                if (placeList.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        placeList.forEachIndexed { idx, (pName, _, _) ->
                            FrostedActionChip(
                                label = "$pName ×",
                                selected = true,
                                accentColor = AuroraMint,
                                onClick = { placeList.removeAt(idx) }
                            )
                        }
                    }
                }

                // 6. Starting point
                OutlinedTextField(
                    value = startingPoint,
                    onValueChange = { startingPoint = it.capitalizeFirstLetter(); errorMsg = null },
                    label = { Text("Starting point") },
                    placeholder = { Text("e.g. Colombo, Airport, Home", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Rounded.TripOrigin, contentDescription = null, tint = AuroraMint) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("tour_starting_point_input")
                )

                // 7. End point
                OutlinedTextField(
                    value = endingPoint,
                    onValueChange = { endingPoint = it.capitalizeFirstLetter() },
                    label = { Text("End point (optional)") },
                    placeholder = { Text("Leave blank or tap Same as start", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null, tint = SunsetAmber) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("tour_ending_point_input")
                )
                if (startingPoint.isNotBlank()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FrostedActionChip(
                            label = "Same as start (Round trip)",
                            selected = endingPoint.equals(startingPoint.trim(), ignoreCase = true),
                            accentColor = AuroraMint,
                            onClick = { endingPoint = startingPoint.trim().capitalizeFirstLetter() },
                            modifier = Modifier.testTag("create_tour_same_as_start_chip")
                        )
                    }
                }

                Text("Currency", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("LKR", "$", "€", "£", "¥").forEach { sym ->
                        FrostedActionChip(
                            label = sym,
                            selected = currency == sym,
                            onClick = { currency = sym }
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, color = CoralRose, style = MaterialTheme.typography.labelMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (tourName.isBlank()) {
                        errorMsg = "Please enter a tour name."
                        return@Button
                    }
                    val pendingFirst = attendeeInput.extractFirstName()
                    val pendingShare = sanitizeShareWeight(attendeeShareInput.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 1.0)
                    val finalAttendees = if (pendingFirst.isNotBlank() && attendeeList.none { it.first.equals(pendingFirst, ignoreCase = true) }) {
                        attendeeList + (pendingFirst to pendingShare)
                    } else attendeeList.toList()
                    val finalPlaces = if (placeInput.isNotBlank()) {
                        placeList + Triple(placeInput.trim().capitalizeFirstLetter(), 0, (durationDays - 1).coerceAtLeast(0))
                    } else placeList.toList()
                    onCreate(
                        tourName.trim().capitalizeFirstLetter(),
                        currency,
                        startDate,
                        endDate,
                        finalAttendees,
                        finalPlaces,
                        startingPoint.trim().capitalizeFirstLetter(),
                        endingPoint.trim().capitalizeFirstLetter()
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = OnAccent),
                modifier = Modifier.testTag("confirm_create_tour_button")
            ) { Text("Create Tour", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TourSwitcherSheet(
    tours: List<TourSummary>,
    activeTourId: Long?,
    onSelectTour: (Long) -> Unit,
    onEditTour: (TourSummary) -> Unit,
    onBackupTour: (TourSummary) -> Unit,
    onSetCurrency: (Long, String) -> Unit,
    onCreateNew: () -> Unit,
    onCreateSample: () -> Unit,
    onImportBackup: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onDeleteTour: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = TwilightNavy,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Your Holiday Tours",
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { onDismiss(); onOpenSettings() },
                    modifier = Modifier.testTag("switcher_settings_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(GlassSubtleFill)
                            .border(1.dp, GlassBorderLight, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = IceCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            tours.forEach { t ->
                val isCurrent = t.id == activeTourId
                FrostedGlassCard(
                    onClick = { onSelectTour(t.id); onDismiss() },
                    tintColor = if (isCurrent) IceCyan else null,
                    contentPadding = 12.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    t.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${TripDateUtil.formatDateRange(t.startDate, t.endDate)} • ${t.currencySymbol}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isCurrent) {
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Active tour",
                                    tint = IceCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (t.currencySymbol != "LKR") {
                                TextButton(onClick = { onSetCurrency(t.id, "LKR") }) {
                                    Text("Set LKR", color = IceCyan)
                                }
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(
                                onClick = { onDismiss(); onBackupTour(t) },
                                modifier = Modifier.testTag("backup_tour_${t.id}")
                            ) {
                                Icon(
                                    Icons.Rounded.Share,
                                    contentDescription = "Backup or share tour",
                                    tint = AuroraMint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { onDismiss(); onEditTour(t) }) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Edit tour",
                                    tint = IceCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { onDeleteTour(t.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete tour",
                                    tint = CoralRose,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = { onDismiss(); onCreateNew() },
                colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = DeepOceanBg),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.Add, null)
                Spacer(Modifier.width(6.dp))
                Text("New Holiday Tour", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { onDismiss(); onCreateSample() },
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderLight),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = SunsetAmber)
                Spacer(Modifier.width(6.dp))
                Text("Load Sample Tour", color = TextPrimary)
            }
            OutlinedButton(
                onClick = { onDismiss(); onImportBackup() },
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, AuroraMint.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("import_backup_button")
            ) {
                Icon(Icons.Rounded.FileUpload, null, tint = AuroraMint)
                Spacer(Modifier.width(6.dp))
                Text("Import Project Backup", color = TextPrimary)
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddContributionDialog(
    tour: TourSummary,
    attendees: List<Attendee>,
    onDismiss: () -> Unit,
    onSave: (fromId: Long, toId: Long?, amount: Double, dayOffsets: List<Int>, note: String) -> Unit
) {
    val totalDays = TripDateUtil.totalDaysInclusive(tour.startDate, tour.endDate)
    var fromId by remember { mutableStateOf(attendees.firstOrNull()?.id) }
    var toId by remember { mutableStateOf<Long?>(null) } // null = Shared Pool
    var amountText by remember { mutableStateOf("") }
    var selectedDayOffsets by remember { mutableStateOf(listOf(0)) }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TwilightNavy,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("Record Payment / Deposit") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Paid By", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    attendees.forEach { a ->
                        FrostedActionChip(
                            label = a.name,
                            selected = fromId == a.id,
                            onClick = { fromId = a.id }
                        )
                    }
                }
                Text("Paid To", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FrostedActionChip(
                        label = "Shared Tour Pool",
                        selected = toId == null,
                        onClick = { toId = null },
                        accentColor = AuroraMint
                    )
                    attendees.filter { it.id != fromId }.forEach { a ->
                        FrostedActionChip(
                            label = a.name,
                            selected = toId == a.id,
                            onClick = { toId = a.id },
                            accentColor = AuroraMint
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; errorMsg = null },
                    label = { Text("Amount (${tour.currencySymbol})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (totalDays > 1) "Trip Dates (Select 1 or more)" else "Trip Date",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    if (selectedDayOffsets.size > 1) {
                        Text(
                            text = "${selectedDayOffsets.size} dates",
                            style = MaterialTheme.typography.labelSmall,
                            color = IceCyan
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0 until totalDays).forEach { offset ->
                        val isSelected = offset in selectedDayOffsets
                        FrostedActionChip(
                            label = TripDateUtil.formatDayLabel(tour.startDate, offset),
                            selected = isSelected,
                            onClick = {
                                selectedDayOffsets = if (isSelected) {
                                    if (selectedDayOffsets.size > 1) selectedDayOffsets - offset else selectedDayOffsets
                                } else {
                                    (selectedDayOffsets + offset).distinct().sorted()
                                }
                            },
                            modifier = Modifier.testTag("contribution_day_chip_$offset")
                        )
                    }
                    if (totalDays > 1) {
                        val allSelected = selectedDayOffsets.size == totalDays
                        FrostedActionChip(
                            label = if (allSelected) "Day 1 Only" else "All $totalDays Days",
                            selected = allSelected,
                            accentColor = AuroraMint,
                            onClick = {
                                selectedDayOffsets = if (allSelected) listOf(0) else (0 until totalDays).toList()
                            },
                            modifier = Modifier.testTag("contribution_all_days_chip")
                        )
                    }
                }
                if (selectedDayOffsets.size > 1) {
                    Text(
                        text = "Records a separate payment for each date: ${TripDateUtil.formatDayLabels(tour.startDate, selectedDayOffsets)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AuroraMint
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.capitalizeFirstLetter() },
                    label = { Text("Note (optional)") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) Text(errorMsg!!, color = CoralRose, style = MaterialTheme.typography.labelMedium)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    val payer = fromId
                    if (payer == null || amt == null || amt <= 0.0) {
                        errorMsg = "Select a payer and enter a valid amount."
                        return@Button
                    }
                    onSave(payer, toId, amt, selectedDayOffsets, note)
                },
                colors = ButtonDefaults.buttonColors(containerColor = AuroraMint, contentColor = DeepOceanBg)
            ) {
                Text(
                    if (selectedDayOffsets.size > 1) "Save (${selectedDayOffsets.size} dates)" else "Save Payment",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditTourDialog(
    tour: TourSummary,
    existingAttendees: List<Attendee> = emptyList(),
    existingPlaces: List<VisitingPlace> = emptyList(),
    savedAttendees: List<SavedAttendeeTemplate> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (
        updatedTour: TourSummary,
        updatedAttendees: List<Attendee>,
        updatedPlaces: List<VisitingPlace>
    ) -> Unit
) {
    var name by remember { mutableStateOf(tour.name) }
    var startingPoint by remember { mutableStateOf(tour.startingPoint) }
    var endingPoint by remember { mutableStateOf(tour.endingPoint) }
    var currency by remember { mutableStateOf(tour.currencySymbol) }
    var startDate by remember { mutableStateOf(tour.startDate) }
    var durationDays by remember {
        mutableIntStateOf(TripDateUtil.totalDaysInclusive(tour.startDate, tour.endDate).coerceIn(1, 30))
    }
    var attendeeInput by remember { mutableStateOf("") }
    var attendeeShareInput by remember { mutableStateOf("1") }
    val attendeeList = remember(existingAttendees) {
        mutableStateListOf<Attendee>().apply { addAll(existingAttendees) }
    }
    var placeInput by remember { mutableStateOf("") }
    val placeList = remember(existingPlaces) {
        mutableStateListOf<VisitingPlace>().apply { addAll(existingPlaces) }
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val endDate = TripDateUtil.addDaysIso(startDate, (durationDays - 1).coerceAtLeast(0))

    if (showDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                                timeZone = TimeZone.getTimeZone("UTC")
                            }
                            startDate = sdf.format(Date(millis))
                        }
                        showDatePicker = false
                    }
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TwilightNavy,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("Edit Tour Details & Dates") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Tour name
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.capitalizeFirstLetter(); errorMsg = null },
                    label = { Text("Tour name") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("edit_tour_name_input")
                )

                // 2. Start date
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Start: ${TripDateUtil.formatShortDate(startDate)}", color = TextPrimary)
                        Text("$durationDays days (until ${TripDateUtil.formatShortDate(endDate)})", style = MaterialTheme.typography.labelSmall, color = IceCyan)
                    }
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderLight),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, null, tint = IceCyan)
                        Spacer(Modifier.width(4.dp))
                        Text("Date", color = TextPrimary)
                    }
                }

                // 3. Number of days
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Number of days:", color = TextSecondary, modifier = Modifier.weight(1f))
                    OutlinedButton(
                        onClick = { if (durationDays > 1) durationDays-- },
                        border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderLight),
                        modifier = Modifier.height(48.dp)
                    ) { Text("-", color = TextPrimary) }
                    Text("$durationDays", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    OutlinedButton(
                        onClick = { if (durationDays < 30) durationDays++ },
                        border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderLight),
                        modifier = Modifier.height(48.dp)
                    ) { Text("+", color = TextPrimary) }
                }

                // 4. Attendees (first name + share count)
                Text("Attendees (first name & shares)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Text(
                    text = "Set shares > 1 if someone covers multiple people (e.g. 4 for a family).",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = attendeeInput,
                        onValueChange = { attendeeInput = it.toFirstNameInput() },
                        placeholder = { Text("First name", color = TextMuted) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        singleLine = true,
                        colors = dialogFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("edit_tour_attendee_input")
                    )
                    OutlinedTextField(
                        value = attendeeShareInput,
                        onValueChange = { input ->
                            attendeeShareInput = input.filter { it.isDigit() || it == '.' }
                        },
                        label = { Text("Shares") },
                        placeholder = { Text("1", color = TextMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = dialogFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.width(78.dp).testTag("edit_tour_attendee_share_input")
                    )
                    Button(
                        onClick = {
                            val first = attendeeInput.extractFirstName()
                            val parsedShare = attendeeShareInput.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 1.0
                            val cleanShare = sanitizeShareWeight(parsedShare)
                            if (first.isNotBlank()) {
                                val existingIdx = attendeeList.indexOfFirst { it.name.equals(first, ignoreCase = true) }
                                if (existingIdx >= 0) {
                                    attendeeList[existingIdx] = attendeeList[existingIdx].copy(
                                        name = first,
                                        shareWeight = cleanShare
                                    )
                                } else {
                                    attendeeList.add(
                                        Attendee(
                                            id = 0L,
                                            tourId = tour.id,
                                            name = first,
                                            avatarColorHex = 0L,
                                            shareWeight = cleanShare
                                        )
                                    )
                                }
                                attendeeInput = ""
                                attendeeShareInput = "1"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = OnAccent),
                        modifier = Modifier.height(48.dp)
                    ) { Icon(Icons.Rounded.Add, contentDescription = "Add attendee") }
                }
                if (attendeeList.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        attendeeList.forEachIndexed { idx, att ->
                            val chipLabel = if (abs(att.shareWeight - 1.0) > 0.001) {
                                "${att.name} (${formatShareWeight(att.shareWeight)} shares) ×"
                            } else {
                                "${att.name} ×"
                            }
                            FrostedActionChip(
                                label = chipLabel,
                                selected = true,
                                onClick = { attendeeList.removeAt(idx) }
                            )
                        }
                    }
                }
                val unselectedSavedEdit = savedAttendees.filter { tpl ->
                    attendeeList.none { it.name.equals(tpl.name, ignoreCase = true) }
                }
                if (unselectedSavedEdit.isNotEmpty()) {
                    Text("Saved — tap to add:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        unselectedSavedEdit.forEach { tpl ->
                            val label = if (abs(tpl.shareWeight - 1.0) > 0.001) {
                                "+ ${tpl.name} (${formatShareWeight(tpl.shareWeight)}x)"
                            } else "+ ${tpl.name}"
                            FrostedActionChip(
                                label = label,
                                selected = false,
                                accentColor = AuroraMint,
                                onClick = {
                                    attendeeList.add(
                                        Attendee(
                                            id = 0L,
                                            tourId = tour.id,
                                            name = tpl.name,
                                            avatarColorHex = tpl.avatarColorHex,
                                            shareWeight = sanitizeShareWeight(tpl.shareWeight)
                                        )
                                    )
                                }
                            )
                        }
                    }
                }

                // 5. Places
                Text("Places (optional)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = placeInput,
                        onValueChange = { placeInput = it.capitalizeFirstLetter() },
                        placeholder = { Text("e.g. Tokyo, Kyoto", color = TextMuted) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        singleLine = true,
                        colors = dialogFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("edit_tour_place_input")
                    )
                    Button(
                        onClick = {
                            if (placeInput.isNotBlank()) {
                                val nextDay = placeList.size.coerceAtMost((durationDays - 1).coerceAtLeast(0))
                                placeList.add(
                                    VisitingPlace(
                                        id = 0L,
                                        tourId = tour.id,
                                        name = placeInput.trim().capitalizeFirstLetter(),
                                        startDayOffset = nextDay,
                                        endDayOffset = (nextDay + 1).coerceAtMost((durationDays - 1).coerceAtLeast(0)),
                                        notes = "",
                                        sortOrder = placeList.size
                                    )
                                )
                                placeInput = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AuroraMint, contentColor = DeepOceanBg),
                        modifier = Modifier.height(48.dp)
                    ) { Icon(Icons.Rounded.Add, contentDescription = "Add place") }
                }
                if (placeList.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        placeList.forEachIndexed { idx, place ->
                            FrostedActionChip(
                                label = "${place.name} ×",
                                selected = true,
                                accentColor = AuroraMint,
                                onClick = { placeList.removeAt(idx) }
                            )
                        }
                    }
                }

                // 6. Starting point
                OutlinedTextField(
                    value = startingPoint,
                    onValueChange = { startingPoint = it.capitalizeFirstLetter() },
                    label = { Text("Starting point") },
                    placeholder = { Text("e.g. Colombo, Airport, Home", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Rounded.TripOrigin, contentDescription = null, tint = AuroraMint) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("edit_tour_starting_point_input")
                )

                // 7. End point
                OutlinedTextField(
                    value = endingPoint,
                    onValueChange = { endingPoint = it.capitalizeFirstLetter() },
                    label = { Text("End point (optional)") },
                    placeholder = { Text("Leave blank or tap Same as start", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null, tint = SunsetAmber) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("edit_tour_ending_point_input")
                )
                if (startingPoint.isNotBlank() || endingPoint.isNotBlank()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (startingPoint.isNotBlank()) {
                            FrostedActionChip(
                                label = "Same as start",
                                selected = endingPoint.equals(startingPoint.trim(), ignoreCase = true),
                                accentColor = AuroraMint,
                                onClick = { endingPoint = startingPoint.trim().capitalizeFirstLetter() }
                            )
                        }
                        if (endingPoint.isNotBlank()) {
                            FrostedActionChip(
                                label = "Clear end",
                                selected = false,
                                accentColor = CoralRose,
                                onClick = { endingPoint = "" }
                            )
                        }
                    }
                }

                Text("Currency", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("LKR", "$", "€", "£", "¥").forEach { sym ->
                        FrostedActionChip(
                            label = sym,
                            selected = currency == sym,
                            onClick = { currency = sym }
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, color = CoralRose, style = MaterialTheme.typography.labelMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        errorMsg = "Tour name cannot be blank."
                        return@Button
                    }
                    val pendingFirst = attendeeInput.extractFirstName()
                    val pendingShare = sanitizeShareWeight(attendeeShareInput.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 1.0)
                    val finalAttendees = if (pendingFirst.isNotBlank()) {
                        val existingIdx = attendeeList.indexOfFirst { it.name.equals(pendingFirst, ignoreCase = true) }
                        if (existingIdx >= 0) {
                            attendeeList.mapIndexed { idx, att ->
                                if (idx == existingIdx) att.copy(name = pendingFirst, shareWeight = pendingShare) else att
                            }
                        } else {
                            attendeeList + Attendee(0L, tour.id, pendingFirst, 0L, pendingShare)
                        }
                    } else {
                        attendeeList.toList()
                    }
                    val finalPlaces = if (placeInput.isNotBlank()) {
                        val nextDay = placeList.size.coerceAtMost((durationDays - 1).coerceAtLeast(0))
                        placeList + VisitingPlace(
                            id = 0L,
                            tourId = tour.id,
                            name = placeInput.trim().capitalizeFirstLetter(),
                            startDayOffset = nextDay,
                            endDayOffset = (nextDay + 1).coerceAtMost((durationDays - 1).coerceAtLeast(0)),
                            notes = "",
                            sortOrder = placeList.size
                        )
                    } else {
                        placeList.toList()
                    }
                    onSave(
                        tour.copy(
                            name = name.trim().capitalizeFirstLetter(),
                            currencySymbol = currency,
                            startDate = startDate,
                            endDate = endDate,
                            startingPoint = startingPoint.trim().capitalizeFirstLetter(),
                            endingPoint = endingPoint.trim().capitalizeFirstLetter()
                        ),
                        finalAttendees,
                        finalPlaces
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = OnAccent),
                modifier = Modifier.testTag("confirm_edit_tour_button")
            ) { Text("Save Tour", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
fun PlaceEditorDialog(
    tour: TourSummary,
    editingPlace: VisitingPlace?,
    onDismiss: () -> Unit,
    onSave: (placeId: Long, name: String, startDayOffset: Int, endDayOffset: Int, notes: String) -> Unit
) {
    val totalDays = TripDateUtil.totalDaysInclusive(tour.startDate, tour.endDate)
    var name by remember(editingPlace) { mutableStateOf(editingPlace?.name ?: "") }
    var startOffset by remember(editingPlace) {
        mutableIntStateOf((editingPlace?.startDayOffset ?: 0).coerceIn(0, (totalDays - 1).coerceAtLeast(0)))
    }
    var endOffset by remember(editingPlace) {
        mutableIntStateOf((editingPlace?.endDayOffset ?: 0).coerceIn(0, (totalDays - 1).coerceAtLeast(0)))
    }
    var notes by remember(editingPlace) { mutableStateOf(editingPlace?.notes ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TwilightNavy,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text(if (editingPlace == null) "Add Visiting Place" else "Edit Visiting Place") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.capitalizeFirstLetter(); errorMsg = null },
                    label = { Text("City / Destination name") },
                    placeholder = { Text("e.g. Ella, Galle, Kyoto", color = TextMuted) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("place_name_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Arrival: ${TripDateUtil.formatDayLabel(tour.startDate, startOffset)}",
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { if (startOffset > 0) startOffset-- },
                            border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderLight),
                            modifier = Modifier.height(48.dp)
                        ) { Text("-", color = IceCyan) }
                        OutlinedButton(
                            onClick = {
                                if (startOffset < totalDays - 1) {
                                    startOffset++
                                    if (endOffset < startOffset) endOffset = startOffset
                                }
                            },
                            border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderLight),
                            modifier = Modifier.height(48.dp)
                        ) { Text("+", color = IceCyan) }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Depart: ${TripDateUtil.formatDayLabel(tour.startDate, endOffset)}",
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { if (endOffset > startOffset) endOffset-- },
                            border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderLight),
                            modifier = Modifier.height(48.dp)
                        ) { Text("-", color = IceCyan) }
                        OutlinedButton(
                            onClick = { if (endOffset < totalDays - 1) endOffset++ },
                            border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderLight),
                            modifier = Modifier.height(48.dp)
                        ) { Text("+", color = IceCyan) }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.capitalizeFirstLetter() },
                    label = { Text("Notes (optional)") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) Text(errorMsg!!, color = CoralRose, style = MaterialTheme.typography.labelMedium)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        errorMsg = "Enter a place name for weather & itinerary."
                        return@Button
                    }
                    onSave(editingPlace?.id ?: 0L, name, startOffset, endOffset, notes)
                },
                colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = DeepOceanBg),
                modifier = Modifier.testTag("confirm_save_place_button")
            ) { Text(if (editingPlace == null) "Add Place" else "Update Place", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItineraryItemEditorDialog(
    tour: TourSummary,
    places: List<VisitingPlace>,
    initialDayOffset: Int,
    editingItem: ItineraryItem?,
    onDismiss: () -> Unit,
    onSave: (
        itemId: Long,
        dayOffsets: List<Int>,
        timeLabel: String,
        title: String,
        placeId: Long?,
        notes: String,
        estimatedCost: Double,
        category: ExpenseCategory,
        reminderMinutesBefore: Int?
    ) -> Unit
) {
    val totalDays = TripDateUtil.totalDaysInclusive(tour.startDate, tour.endDate)
    val initialDay = (editingItem?.dayOffset ?: initialDayOffset).coerceIn(0, (totalDays - 1).coerceAtLeast(0))
    var selectedDayOffsets by remember(editingItem, initialDayOffset) {
        mutableStateOf(listOf(initialDay))
    }
    var title by remember(editingItem) { mutableStateOf(editingItem?.title ?: "") }
    var timeLabel by remember(editingItem) { mutableStateOf(editingItem?.timeLabel ?: "09:00 AM") }
    var selectedPlaceId by remember(editingItem) { mutableStateOf(editingItem?.placeId) }
    var estimatedCostText by remember(editingItem) {
        mutableStateOf(
            editingItem?.estimatedCost?.takeIf { it > 0.0 }?.let {
                String.format(Locale.US, "%.2f", it)
            } ?: ""
        )
    }
    var category by remember(editingItem) { mutableStateOf(editingItem?.category ?: ExpenseCategory.ATTRACTION) }
    var reminderMinutesBefore by remember(editingItem) { mutableStateOf(editingItem?.reminderMinutesBefore) }
    var notes by remember(editingItem) { mutableStateOf(editingItem?.notes ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TwilightNavy,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text(if (editingItem == null) "Add Planner Activity" else "Edit Planner Activity") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.capitalizeFirstLetter(); errorMsg = null },
                    label = { Text("Activity / Stop title") },
                    placeholder = { Text("e.g. Nine Arch Bridge Walk", color = TextMuted) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("itinerary_title_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (totalDays > 1) "Trip Dates (Select 1 or more)" else "Trip Day",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    if (selectedDayOffsets.size > 1) {
                        Text(
                            text = "${selectedDayOffsets.size} dates",
                            style = MaterialTheme.typography.labelSmall,
                            color = IceCyan
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0 until totalDays).forEach { offset ->
                        val isSelected = offset in selectedDayOffsets
                        FrostedActionChip(
                            label = TripDateUtil.formatDayLabel(tour.startDate, offset),
                            selected = isSelected,
                            onClick = {
                                selectedDayOffsets = if (isSelected) {
                                    if (selectedDayOffsets.size > 1) selectedDayOffsets - offset else selectedDayOffsets
                                } else {
                                    (selectedDayOffsets + offset).distinct().sorted()
                                }
                            },
                            modifier = Modifier.testTag("itinerary_day_chip_$offset")
                        )
                    }
                    if (totalDays > 1) {
                        val allSelected = selectedDayOffsets.size == totalDays
                        FrostedActionChip(
                            label = if (allSelected) "Day 1 Only" else "All $totalDays Days",
                            selected = allSelected,
                            accentColor = AuroraMint,
                            onClick = {
                                selectedDayOffsets = if (allSelected) listOf(0) else (0 until totalDays).toList()
                            },
                            modifier = Modifier.testTag("itinerary_all_days_chip")
                        )
                    }
                }
                if (selectedDayOffsets.size > 1) {
                    Text(
                        text = if (editingItem == null) {
                            "Schedules this stop on: ${TripDateUtil.formatDayLabels(tour.startDate, selectedDayOffsets)}"
                        } else {
                            "Updates this stop and copies it to: ${TripDateUtil.formatDayLabels(tour.startDate, selectedDayOffsets)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = AuroraMint
                    )
                }

                OutlinedTextField(
                    value = timeLabel,
                    onValueChange = { timeLabel = it },
                    label = { Text("Time (optional)") },
                    placeholder = { Text("e.g. 09:00 AM", color = TextMuted) },
                    singleLine = true,
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("itinerary_time_input")
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("08:30 AM", "12:00 PM", "03:00 PM", "06:30 PM").forEach { preset ->
                        FrostedActionChip(
                            label = preset,
                            selected = timeLabel == preset,
                            onClick = { timeLabel = preset },
                            accentColor = AuroraMint
                        )
                    }
                }

                OutlinedTextField(
                    value = estimatedCostText,
                    onValueChange = { estimatedCostText = it },
                    label = { Text("Estimated Cost (${tour.currencySymbol}, optional)") },
                    placeholder = { Text("0.00", color = TextMuted) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("itinerary_estimate_input")
                )

                Text("Budget Category", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExpenseCategory.entries.forEach { cat ->
                        FrostedActionChip(
                            label = cat.displayName,
                            selected = category == cat,
                            onClick = { category = cat },
                            accentColor = categoryColor(cat)
                        )
                    }
                }

                if (places.isNotEmpty()) {
                    Text("Place (optional)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FrostedActionChip(
                            label = "General / Transit",
                            selected = selectedPlaceId == null,
                            onClick = { selectedPlaceId = null }
                        )
                        places.forEach { place ->
                            FrostedActionChip(
                                label = place.name,
                                selected = selectedPlaceId == place.id,
                                onClick = { selectedPlaceId = place.id }
                            )
                        }
                    }
                }

                Text("Reminder Notification", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReminderLeadOption.entries.forEach { option ->
                        FrostedActionChip(
                            label = option.shortLabel,
                            selected = reminderMinutesBefore == option.minutesBefore,
                            onClick = { reminderMinutesBefore = option.minutesBefore },
                            accentColor = if (option.minutesBefore == null) TextSecondary else SunsetAmber
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.capitalizeFirstLetter() },
                    label = { Text("Notes / Booking ref (optional)") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) Text(errorMsg!!, color = CoralRose, style = MaterialTheme.typography.labelMedium)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        errorMsg = "Enter an activity or stop title."
                        return@Button
                    }
                    val est = estimatedCostText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    onSave(
                        editingItem?.id ?: 0L,
                        selectedDayOffsets,
                        timeLabel,
                        title,
                        selectedPlaceId,
                        notes,
                        est,
                        category,
                        reminderMinutesBefore
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = AuroraMint, contentColor = DeepOceanBg),
                modifier = Modifier.testTag("confirm_save_itinerary_button")
            ) {
                Text(
                    when {
                        editingItem != null -> "Update Stop"
                        selectedDayOffsets.size > 1 -> "Add (${selectedDayOffsets.size} days)"
                        else -> "Add Stop"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttendeeEditorDialog(
    editingAttendee: Attendee?,
    savedAttendees: List<SavedAttendeeTemplate> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (attendeeId: Long, name: String, colorHex: Long, shareWeight: Double) -> Unit
) {
    val palette = listOf(0xFF38BDF8L, 0xFF34D399L, 0xFFFBBF24L, 0xFFFB7185L, 0xFFA78BFAL, 0xFF2DD4BFL)
    var name by remember(editingAttendee) { mutableStateOf(editingAttendee?.name?.extractFirstName() ?: "") }
    var shareText by remember(editingAttendee) {
        mutableStateOf(formatShareWeight(editingAttendee?.shareWeight ?: 1.0))
    }
    var selectedColor by remember(editingAttendee) {
        mutableStateOf(editingAttendee?.avatarColorHex ?: palette.first())
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TwilightNavy,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text(if (editingAttendee == null) "Add Tour Attendee" else "Edit Attendee") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (editingAttendee == null && savedAttendees.isNotEmpty()) {
                    Text("Quick-fill saved attendee:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        savedAttendees.forEach { tpl ->
                            val chipLabel = if (abs(tpl.shareWeight - 1.0) > 0.001) {
                                "${tpl.name} (${formatShareWeight(tpl.shareWeight)}x)"
                            } else tpl.name
                            FrostedActionChip(
                                label = chipLabel,
                                selected = name.equals(tpl.name, ignoreCase = true),
                                accentColor = AuroraMint,
                                onClick = {
                                    name = tpl.name
                                    shareText = formatShareWeight(tpl.shareWeight)
                                    if (tpl.avatarColorHex != 0L) selectedColor = tpl.avatarColorHex
                                    errorMsg = null
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.toFirstNameInput(); errorMsg = null },
                    label = { Text("First name") },
                    placeholder = { Text("e.g. Ruvi", color = TextMuted) },
                    supportingText = { Text("First name only", color = TextMuted) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("attendee_name_input")
                )
                OutlinedTextField(
                    value = shareText,
                    onValueChange = { input ->
                        shareText = input.filter { it.isDigit() || it == '.' }
                        errorMsg = null
                    },
                    label = { Text("Share count") },
                    placeholder = { Text("1", color = TextMuted) },
                    supportingText = {
                        Text(
                            "e.g. Enter 4 for a parent paying for a family of 4.",
                            color = TextMuted
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("attendee_share_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1.0, 2.0, 3.0, 4.0, 5.0).forEach { preset ->
                        val parsed = shareText.toDoubleOrNull()
                        FrostedActionChip(
                            label = if (preset == 1.0) "1 (Solo)" else "${preset.toInt()} shares",
                            selected = parsed != null && abs(parsed - preset) < 0.001,
                            accentColor = IceCyan,
                            onClick = {
                                shareText = formatShareWeight(preset)
                                errorMsg = null
                            }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    palette.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (selectedColor == hex) 3.dp else 1.dp,
                                    color = if (selectedColor == hex) TextPrimary else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = hex }
                        )
                    }
                }
                if (errorMsg != null) Text(errorMsg!!, color = CoralRose, style = MaterialTheme.typography.labelMedium)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val firstName = name.extractFirstName()
                    if (firstName.isBlank()) {
                        errorMsg = "Enter attendee's first name."
                        return@Button
                    }
                    val parsedShare = shareText.toDoubleOrNull()
                    if (parsedShare == null || !parsedShare.isFinite() || parsedShare <= 0.0) {
                        errorMsg = "Enter a share count greater than 0."
                        return@Button
                    }
                    onSave(
                        editingAttendee?.id ?: 0L,
                        firstName,
                        selectedColor,
                        sanitizeShareWeight(parsedShare)
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = OnAccent),
                modifier = Modifier.testTag("confirm_save_attendee_button")
            ) { Text(if (editingAttendee == null) "Add" else "Save", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
fun CategoryBudgetsDialog(
    tour: TourSummary,
    comparisons: List<CategoryEstimateComparison>,
    categoryBudgets: List<CategoryBudget>,
    onSaveBudget: (ExpenseCategory, Double) -> Unit,
    onResetToStops: () -> Unit,
    onDismiss: () -> Unit
) {
    val budgetMap = remember(categoryBudgets) { categoryBudgets.associateBy { it.category } }
    val compMap = remember(comparisons) { comparisons.associateBy { it.category } }
    val inputs = remember(categoryBudgets, comparisons) {
        ExpenseCategory.entries.associateWith { cat ->
            val valNum = budgetMap[cat]?.estimatedAmount ?: compMap[cat]?.stopEstimateSum ?: 0.0
            mutableStateOf(if (valNum > 0.0) String.format(Locale.US, "%.0f", valNum) else "")
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TwilightNavy,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("Cost Estimates (${tour.currencySymbol})") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Set planned budgets per category or leave blank to use your scheduled Tour Planner stop estimates.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                ExpenseCategory.entries.forEach { cat ->
                    val state = inputs[cat]!!
                    val stopSum = compMap[cat]?.stopEstimateSum ?: 0.0
                    OutlinedTextField(
                        value = state.value,
                        onValueChange = { state.value = it },
                        label = {
                            Text(
                                if (stopSum > 0.0) "${cat.displayName} (Stops: ${formatMoney(tour.currencySymbol, stopSum)})"
                                else cat.displayName
                            )
                        },
                        placeholder = { Text("0", color = TextMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = dialogFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                TextButton(onClick = {
                    onResetToStops()
                    onDismiss()
                }) {
                    Text("Sync all estimates from Tour Planner stops", color = AuroraMint)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    ExpenseCategory.entries.forEach { cat ->
                        val amt = inputs[cat]?.value?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        onSaveBudget(cat, amt)
                    }
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = DeepOceanBg),
                modifier = Modifier.testTag("save_budgets_button")
            ) { Text("Save Estimates", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetEstimateEditorDialog(
    tour: TourSummary,
    places: List<VisitingPlace>,
    attendeeCount: Int,
    initialCategory: ExpenseCategory,
    editingItem: BudgetEstimateItem?,
    onDismiss: () -> Unit,
    onSave: (
        itemId: Long,
        title: String,
        category: ExpenseCategory,
        subCategory: String,
        unitCost: Double,
        quantity: Double,
        unitLabel: String,
        dayOffsets: List<Int>,
        createPerDay: Boolean,
        placeId: Long?,
        notes: String,
        referenceUrl: String
    ) -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val totalDays = TripDateUtil.totalDaysInclusive(tour.startDate, tour.endDate)
    var title by remember(editingItem) { mutableStateOf(editingItem?.title ?: "") }
    var category by remember(editingItem, initialCategory) {
        mutableStateOf(editingItem?.category ?: initialCategory)
    }
    var subCategory by remember(editingItem, initialCategory) {
        mutableStateOf(
            editingItem?.subCategory ?: (editingItem?.category ?: initialCategory).subCategories.first()
        )
    }
    var unitCostText by remember(editingItem) {
        mutableStateOf(
            editingItem?.unitCost?.takeIf { it > 0.0 }?.let { String.format(Locale.US, "%.2f", it) } ?: ""
        )
    }
    var quantityText by remember(editingItem) {
        mutableStateOf(
            editingItem?.quantity?.let {
                if (it % 1.0 == 0.0) it.toInt().toString() else String.format(Locale.US, "%.1f", it)
            } ?: "1"
        )
    }
    var unitLabel by remember(editingItem) { mutableStateOf(editingItem?.unitLabel ?: "pax") }
    var selectedDayOffsets by remember(editingItem) {
        mutableStateOf(editingItem?.effectiveDayOffsets ?: emptyList())
    }
    var createPerDay by remember(editingItem) { mutableStateOf(false) }
    var placeId by remember(editingItem) { mutableStateOf(editingItem?.placeId) }
    var notes by remember(editingItem) { mutableStateOf(editingItem?.notes ?: "") }
    var referenceUrl by remember(editingItem) { mutableStateOf(editingItem?.referenceUrl ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedUnitCost = unitCostText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val parsedQty = quantityText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val computedTotal = com.example.domain.model.TourFinanceCalculator.round2(parsedUnitCost * parsedQty)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TwilightNavy,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text(if (editingItem == null) "Add Detailed Cost Estimate" else "Edit Cost Estimate") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.capitalizeFirstLetter(); errorMsg = null },
                    label = { Text("Budget Item Title") },
                    placeholder = { Text("e.g. Villa Stay, Train Tickets, Dinner", color = TextMuted) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("budget_item_title_input")
                )

                Text("Category", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExpenseCategory.entries.forEach { cat ->
                        FrostedActionChip(
                            label = cat.displayName,
                            selected = category == cat,
                            onClick = {
                                category = cat
                                if (subCategory !in cat.subCategories) {
                                    subCategory = cat.subCategories.first()
                                }
                            },
                            accentColor = categoryColor(cat)
                        )
                    }
                }

                Text("Subcategory", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    category.subCategories.forEach { sub ->
                        FrostedActionChip(
                            label = sub,
                            selected = subCategory == sub,
                            onClick = {
                                subCategory = sub
                                if (category == ExpenseCategory.TRANSPORTATION && sub == "Air Ticket") {
                                    unitLabel = "tickets"
                                    if (title.isBlank()) title = "Air Ticket"
                                }
                            },
                            accentColor = categoryColor(category)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = unitCostText,
                        onValueChange = { unitCostText = it; errorMsg = null },
                        label = {
                            Text(
                                if (category == ExpenseCategory.TRANSPORTATION && subCategory == "Air Ticket")
                                    "Ticket Price (${tour.currencySymbol})"
                                else
                                    "Unit Cost (${tour.currencySymbol})"
                            )
                        },
                        placeholder = { Text("0.00", color = TextMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = dialogFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.3f).testTag("budget_unit_cost_input")
                    )
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { quantityText = it; errorMsg = null },
                        label = { Text("Qty") },
                        placeholder = { Text("1", color = TextMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = dialogFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(0.7f).testTag("budget_qty_input")
                    )
                }

                Text("Unit & Quick Multipliers", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("pax", "nights", "days", "meals", "rides", "tickets", "bottles").forEach { unit ->
                        FrostedActionChip(
                            label = unit,
                            selected = unitLabel == unit,
                            onClick = { unitLabel = unit },
                            accentColor = IceCyan
                        )
                    }
                    if (attendeeCount > 1) {
                        FrostedActionChip(
                            label = "× Crew ($attendeeCount)",
                            selected = parsedQty.toInt() == attendeeCount && unitLabel == "pax",
                            onClick = {
                                quantityText = attendeeCount.toString()
                                unitLabel = "pax"
                            },
                            accentColor = AuroraMint
                        )
                    }
                    if (totalDays > 1) {
                        FrostedActionChip(
                            label = "× Days ($totalDays)",
                            selected = parsedQty.toInt() == totalDays && unitLabel == "days",
                            onClick = {
                                quantityText = totalDays.toString()
                                unitLabel = "days"
                            },
                            accentColor = SunsetAmber
                        )
                    }
                }

                if (computedTotal > 0.0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(AuroraMint.copy(alpha = 0.16f))
                            .border(1.dp, AuroraMint.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Estimated Total: ${formatMoney(tour.currencySymbol, computedTotal)}",
                            style = MaterialTheme.typography.titleMedium.merge(MonoNumberStyle),
                            color = AuroraMint
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (totalDays > 1) "Trip Dates (Optional • Multi-select)" else "Day (Optional)",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextSecondary
                    )
                    if (selectedDayOffsets.size > 1) {
                        Text(
                            text = "${selectedDayOffsets.size} dates",
                            style = MaterialTheme.typography.labelSmall,
                            color = IceCyan
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FrostedActionChip(
                        label = "Whole Trip",
                        selected = selectedDayOffsets.isEmpty(),
                        onClick = {
                            selectedDayOffsets = emptyList()
                            createPerDay = false
                        }
                    )
                    (0 until totalDays).forEach { offset ->
                        val isSelected = offset in selectedDayOffsets
                        FrostedActionChip(
                            label = TripDateUtil.formatDayLabel(tour.startDate, offset),
                            selected = isSelected,
                            onClick = {
                                selectedDayOffsets = if (isSelected) {
                                    selectedDayOffsets - offset
                                } else {
                                    (selectedDayOffsets + offset).distinct().sorted()
                                }
                            },
                            modifier = Modifier.testTag("budget_day_chip_$offset")
                        )
                    }
                    if (totalDays > 1) {
                        val allSelected = selectedDayOffsets.size == totalDays
                        FrostedActionChip(
                            label = if (allSelected) "Clear Days" else "All $totalDays Days",
                            selected = allSelected,
                            accentColor = AuroraMint,
                            onClick = {
                                selectedDayOffsets = if (allSelected) emptyList() else (0 until totalDays).toList()
                            },
                            modifier = Modifier.testTag("budget_all_days_chip")
                        )
                    }
                }
                if (selectedDayOffsets.size > 1) {
                    Text(
                        text = "Applies to: ${TripDateUtil.formatDayLabels(tour.startDate, selectedDayOffsets)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AuroraMint
                    )
                    if (editingItem == null) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FrostedActionChip(
                                label = "Single Estimate",
                                selected = !createPerDay,
                                onClick = { createPerDay = false }
                            )
                            FrostedActionChip(
                                label = "Repeat Per Date (${selectedDayOffsets.size}×)",
                                selected = createPerDay,
                                accentColor = SunsetAmber,
                                onClick = { createPerDay = true }
                            )
                        }
                    }
                }

                if (places.isNotEmpty()) {
                    Text("Place (Optional)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FrostedActionChip(
                            label = "General",
                            selected = placeId == null,
                            onClick = { placeId = null }
                        )
                        places.forEach { place ->
                            FrostedActionChip(
                                label = place.name,
                                selected = placeId == place.id,
                                onClick = { placeId = place.id }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.capitalizeFirstLetter() },
                    label = { Text("Notes (optional)") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = referenceUrl,
                    onValueChange = { referenceUrl = it; errorMsg = null },
                    label = { Text("Web Address / Quote Link (optional)") },
                    placeholder = { Text("https://booking.com/...", color = TextMuted) },
                    leadingIcon = {
                        Icon(Icons.Rounded.Link, contentDescription = null, tint = IceCyan)
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (WebLinkUtil.normalizeWebUrl(referenceUrl) != null) {
                                IconButton(
                                    onClick = { WebLinkUtil.openWebUrl(context, referenceUrl) },
                                    modifier = Modifier.testTag("budget_open_url_preview_button")
                                ) {
                                    Icon(Icons.Rounded.OpenInNew, contentDescription = "Open pasted web link", tint = AuroraMint)
                                }
                            }
                            IconButton(
                                onClick = {
                                    val clip = clipboardManager.getText()?.text?.trim().orEmpty()
                                    if (clip.isNotBlank()) {
                                        referenceUrl = clip
                                        errorMsg = null
                                    } else {
                                        Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.testTag("budget_paste_url_button")
                            ) {
                                Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste web address", tint = IceCyan)
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("budget_url_input")
                )
                if (errorMsg != null) Text(errorMsg!!, color = CoralRose, style = MaterialTheme.typography.labelMedium)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        errorMsg = "Enter a title for this budget item."
                        return@Button
                    }
                    if (parsedUnitCost <= 0.0 || parsedQty <= 0.0) {
                        errorMsg = "Enter valid positive unit cost and quantity."
                        return@Button
                    }
                    if (!WebLinkUtil.isValidOrBlank(referenceUrl)) {
                        errorMsg = "Enter a valid http:// or https:// web address."
                        return@Button
                    }
                    onSave(
                        editingItem?.id ?: 0L,
                        title,
                        category,
                        subCategory,
                        parsedUnitCost,
                        parsedQty,
                        unitLabel,
                        selectedDayOffsets,
                        createPerDay,
                        placeId,
                        notes,
                        WebLinkUtil.normalizeWebUrl(referenceUrl) ?: ""
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = AuroraMint, contentColor = DeepOceanBg),
                modifier = Modifier.testTag("confirm_save_budget_item_button")
            ) { Text(if (editingItem == null) "Add Estimate" else "Update", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@Composable
fun ReceiptViewerDialog(
    expense: ExpenseDetail,
    currency: String,
    onShareReceipt: () -> Unit,
    onOpenWebLink: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val file = expense.receiptPhotoPath?.let { File(it) }?.takeIf { it.exists() }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TwilightNavy,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text(expense.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${expense.category.displayName} • ${formatMoney(currency, expense.totalAmount)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = IceCyan
                )
                if (file != null) {
                    AsyncImage(
                        model = file,
                        contentDescription = "Receipt photo for ${expense.title}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x22000000))
                    )
                } else {
                    Text("Receipt image file not found.", color = CoralRose)
                }
                if (expense.referenceUrl.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AuroraMint.copy(alpha = 0.14f))
                            .border(1.dp, AuroraMint.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .clickable { onOpenWebLink(expense.referenceUrl) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = AuroraMint, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = WebLinkUtil.displayHostLabel(expense.referenceUrl),
                            style = MaterialTheme.typography.labelLarge,
                            color = AuroraMint,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Rounded.OpenInNew, contentDescription = "Open web link", tint = AuroraMint, modifier = Modifier.size(16.dp))
                    }
                }
            }
        },
        confirmButton = {
            if (file != null) {
                Button(
                    onClick = onShareReceipt,
                    colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = DeepOceanBg)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = TextSecondary) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddChecklistItemDialog(
    type: ChecklistType,
    attendees: List<Attendee>,
    onDismiss: () -> Unit,
    onSave: (title: String, tag: String, quantity: String, assigneeId: Long?) -> Unit
) {
    val presetTags = if (type == ChecklistType.TODO) {
        listOf("Bookings", "Packing", "Documents", "Transport", "General")
    } else {
        listOf("Liquor", "Chasers", "Bites", "Smokes", "Snacks", "Groceries", "Gear")
    }

    var title by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf(presetTags.first()) }
    var quantity by remember { mutableStateOf("") }
    var assigneeId by remember { mutableStateOf<Long?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TwilightNavy,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text(if (type == ChecklistType.TODO) "Add To-Do Task" else "Add Shopping Item") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.capitalizeFirstLetter(); errorMsg = null },
                    label = { Text("Item title") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("checklist_title_input")
                )
                if (type == ChecklistType.SHOPPING) {
                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { quantity = it.capitalizeFirstLetter() },
                        label = { Text("Quantity (optional)") },
                        placeholder = { Text("e.g. 4 bottles, 2 packs", color = TextMuted) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        singleLine = true,
                        colors = dialogFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text("Tag", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presetTags.forEach { t ->
                        FrostedActionChip(label = t, selected = tag == t, onClick = { tag = t })
                    }
                }
                if (attendees.isNotEmpty()) {
                    Text("Assign To", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FrostedActionChip(label = "Anyone", selected = assigneeId == null, onClick = { assigneeId = null })
                        attendees.forEach { a ->
                            FrostedActionChip(
                                label = a.name,
                                selected = assigneeId == a.id,
                                onClick = { assigneeId = a.id }
                            )
                        }
                    }
                }
                if (errorMsg != null) Text(errorMsg!!, color = CoralRose, style = MaterialTheme.typography.labelMedium)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        errorMsg = "Enter an item title."
                        return@Button
                    }
                    onSave(title, tag, quantity, assigneeId)
                },
                colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = DeepOceanBg),
                modifier = Modifier.testTag("confirm_checklist_item_button")
            ) { Text("Add", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditNoteDialog(
    editingNote: TripNote?,
    onDismiss: () -> Unit,
    onSave: (noteId: Long, title: String, content: String, accent: NoteAccent, pinned: Boolean) -> Unit
) {
    var title by remember { mutableStateOf(editingNote?.title ?: "") }
    var content by remember { mutableStateOf(editingNote?.content ?: "") }
    var accent by remember { mutableStateOf(editingNote?.colorTag ?: NoteAccent.CYAN) }
    var pinned by remember { mutableStateOf(editingNote?.isPinned ?: false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TwilightNavy,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text(if (editingNote == null) "New Trip Note" else "Edit Note") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.capitalizeFirstLetter(); errorMsg = null },
                    label = { Text("Note title") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    singleLine = true,
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("note_title_input")
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it.capitalizeFirstLetter() },
                    label = { Text("Details") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    minLines = 3,
                    maxLines = 6,
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("note_content_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pin note to top", color = TextPrimary)
                    Switch(checked = pinned, onCheckedChange = { pinned = it })
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    NoteAccent.entries.forEach { acc ->
                        FrostedActionChip(
                            label = acc.displayName,
                            selected = accent == acc,
                            onClick = { accent = acc },
                            accentColor = noteAccentColor(acc)
                        )
                    }
                }
                if (errorMsg != null) Text(errorMsg!!, color = CoralRose, style = MaterialTheme.typography.labelMedium)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        errorMsg = "Enter a note title."
                        return@Button
                    }
                    onSave(editingNote?.id ?: 0L, title, content, accent, pinned)
                },
                colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = DeepOceanBg),
                modifier = Modifier.testTag("confirm_save_note_button")
            ) { Text("Save Note", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportReportSheet(
    tourName: String,
    exportState: ExportUiState,
    onGenerate: (ExportFormat) -> Unit,
    onShareFile: (ExportUiState.Ready) -> Unit,
    onSaveToDevice: (ExportUiState.Ready) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = TwilightNavy,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Export Tour Report", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            Text(
                text = "Generate and share a complete summary for $tourName",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            val options = listOf(
                Triple(ExportFormat.PDF, Icons.Rounded.Description, IceCyan),
                Triple(ExportFormat.WORD, Icons.Rounded.Article, Color(0xFF60A5FA)),
                Triple(ExportFormat.EXCEL, Icons.Rounded.TableChart, AuroraMint),
                Triple(ExportFormat.PNG, Icons.Rounded.Image, SunsetAmber)
            )

            options.forEach { (format, icon, color) ->
                FrostedGlassCard(
                    onClick = { onGenerate(format) },
                    tintColor = color,
                    contentPadding = 14.dp,
                    modifier = Modifier.testTag("export_format_${format.extension}")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(format.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = when (format) {
                                    ExportFormat.PDF -> "Printable A4 report with balances, settlements & ledger"
                                    ExportFormat.WORD -> "Editable Word document with tables, notes & checklists"
                                    ExportFormat.EXCEL -> "Multi-sheet workbook (Summary, Expenses, Places & Checklists)"
                                    ExportFormat.PNG -> "Full multi-page frosted glass visual report cards"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            when (exportState) {
                is ExportUiState.Generating -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = IceCyan, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Generating ${exportState.format.label}...", color = TextPrimary)
                    }
                }
                is ExportUiState.Ready -> {
                    val pageSuffix = if (exportState.pageCount > 1) " (${exportState.pageCount} pages)" else ""
                    val saveLabel = if (exportState.pageCount > 1) "Save All (${exportState.pageCount})" else "Save"
                    FrostedGlassCard(tintColor = AuroraMint, contentPadding = 14.dp) {
                        Text(
                            text = "${exportState.format.label} ready$pageSuffix!",
                            style = MaterialTheme.typography.titleMedium,
                            color = AuroraMint
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onShareFile(exportState) },
                                colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = DeepOceanBg),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onSaveToDevice(exportState) },
                                border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderLight),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.SaveAlt, null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(saveLabel, color = TextPrimary)
                            }
                        }
                    }
                }
                is ExportUiState.SavedToDevice -> {
                    val suffix = if (exportState.count > 1) " (${exportState.count} pages to Downloads/TravelBuddy)" else ""
                    Text(
                        text = "${exportState.format.label} saved to device$suffix.",
                        style = MaterialTheme.typography.labelLarge,
                        color = AuroraMint
                    )
                }
                is ExportUiState.Error -> {
                    Text(
                        text = exportState.message,
                        style = MaterialTheme.typography.labelLarge,
                        color = CoralRose
                    )
                }
                ExportUiState.Idle -> Unit
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleReminderAndCalendarDialog(
    tour: TourSummary,
    stop: ItineraryItem,
    onDismiss: () -> Unit,
    onSaveReminder: (Int?) -> Unit,
    onAddToCalendar: () -> Unit
) {
    var selectedMinutes by remember(stop) { mutableStateOf(stop.reminderMinutesBefore) }
    val dayStr = TripDateUtil.formatFullDayDate(tour.startDate, stop.dayOffset)
    val timeStr = stop.timeLabel.ifBlank { "09:00 AM (default)" }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TwilightNavy,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    imageVector = if (selectedMinutes != null) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                    contentDescription = null,
                    tint = if (selectedMinutes != null) SunsetAmber else IceCyan
                )
                Text("Reminder & Calendar")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                FrostedGlassCard(tintColor = IceCyan, contentPadding = 12.dp) {
                    Text(stop.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(2.dp))
                    Text("$dayStr • $timeStr", style = MaterialTheme.typography.labelMedium, color = IceCyan)
                    if (!stop.placeName.isNullOrBlank()) {
                        Text(stop.placeName, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }

                Text("Alert me", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReminderLeadOption.entries.forEach { option ->
                        FrostedActionChip(
                            label = option.displayName,
                            selected = selectedMinutes == option.minutesBefore,
                            onClick = { selectedMinutes = option.minutesBefore },
                            accentColor = if (option.minutesBefore == null) TextSecondary else SunsetAmber,
                            modifier = Modifier.testTag("reminder_option_${option.name}")
                        )
                    }
                }

                OutlinedButton(
                    onClick = onAddToCalendar,
                    border = androidx.compose.foundation.BorderStroke(1.dp, IceCyan.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dialog_add_to_calendar_button")
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = IceCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open in Device Calendar App", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveReminder(selectedMinutes) },
                colors = ButtonDefaults.buttonColors(containerColor = SunsetAmber, contentColor = DeepOceanBg),
                modifier = Modifier.testTag("confirm_save_reminder_button")
            ) {
                Text(if (selectedMinutes == null) "Clear Reminder" else "Set Reminder", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = TextSecondary) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RouteEndpointsDialog(
    tour: TourSummary,
    places: List<VisitingPlace>,
    onDismiss: () -> Unit,
    onSave: (startingPoint: String, endingPoint: String) -> Unit
) {
    var startingPoint by remember(tour) { mutableStateOf(tour.startingPoint) }
    var endingPoint by remember(tour) { mutableStateOf(tour.endingPoint) }
    val distinctPlaceNames = remember(places) {
        places.map { it.name.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TwilightNavy,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = { Text("Route Start & End Points") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Set where your trip starts and ends. Routing and Google Maps directions will stay anchored to these points.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                OutlinedTextField(
                    value = startingPoint,
                    onValueChange = { startingPoint = it.capitalizeFirstLetter() },
                    label = { Text("Starting point") },
                    placeholder = { Text("e.g. Colombo, Airport, Home", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Rounded.TripOrigin, contentDescription = null, tint = AuroraMint) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("endpoints_start_input")
                )

                if (distinctPlaceNames.isNotEmpty()) {
                    Text("Quick pick start", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        distinctPlaceNames.forEach { placeName ->
                            FrostedActionChip(
                                label = placeName,
                                selected = startingPoint.equals(placeName, ignoreCase = true),
                                accentColor = AuroraMint,
                                onClick = { startingPoint = placeName.capitalizeFirstLetter() }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))

                OutlinedTextField(
                    value = endingPoint,
                    onValueChange = { endingPoint = it.capitalizeFirstLetter() },
                    label = { Text("End point (optional)") },
                    placeholder = { Text("Leave blank or choose round trip", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Flag, contentDescription = null, tint = SunsetAmber) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                    colors = dialogFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("endpoints_end_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (startingPoint.isNotBlank()) {
                        FrostedActionChip(
                            label = "Same as start (Round trip)",
                            selected = endingPoint.equals(startingPoint.trim(), ignoreCase = true),
                            accentColor = AuroraMint,
                            onClick = { endingPoint = startingPoint.trim().capitalizeFirstLetter() },
                            modifier = Modifier.testTag("endpoints_same_as_start_chip")
                        )
                    }
                    if (endingPoint.isNotBlank()) {
                        FrostedActionChip(
                            label = "Clear end",
                            selected = false,
                            accentColor = CoralRose,
                            onClick = { endingPoint = "" }
                        )
                    }
                    if (startingPoint.isNotBlank()) {
                        FrostedActionChip(
                            label = "Clear start",
                            selected = false,
                            accentColor = CoralRose,
                            onClick = { startingPoint = "" }
                        )
                    }
                }

                if (distinctPlaceNames.isNotEmpty()) {
                    Text("Quick pick end", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        distinctPlaceNames.forEach { placeName ->
                            FrostedActionChip(
                                label = placeName,
                                selected = endingPoint.equals(placeName, ignoreCase = true),
                                accentColor = SunsetAmber,
                                onClick = { endingPoint = placeName.capitalizeFirstLetter() }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        startingPoint.trim().capitalizeFirstLetter(),
                        endingPoint.trim().capitalizeFirstLetter()
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = DeepOceanBg),
                modifier = Modifier.testTag("confirm_save_endpoints_button")
            ) {
                Text("Save Route", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetReportSheet(
    tourName: String,
    exportState: ExportUiState,
    preferredAction: BudgetReportAction,
    onGenerate: (ExportFormat) -> Unit,
    onShareFile: (ExportUiState.Ready) -> Unit,
    onDownloadFile: (ExportUiState.Ready) -> Unit,
    onShareTextSummary: () -> Unit,
    onDismiss: () -> Unit
) {
    var pendingAutoAction by remember { mutableStateOf<BudgetReportAction?>(null) }

    androidx.compose.runtime.LaunchedEffect(exportState) {
        val action = pendingAutoAction
        if (action != null && exportState is ExportUiState.Ready) {
            pendingAutoAction = null
            when (action) {
                BudgetReportAction.SHARE -> onShareFile(exportState)
                BudgetReportAction.DOWNLOAD -> onDownloadFile(exportState)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = TwilightNavy,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (preferredAction == BudgetReportAction.DOWNLOAD) "Download Budget Report" else "Share Budget Report",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
            Text(
                text = "Export planned estimates, category variances & itemized costs for $tourName",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            val options = listOf(
                Triple(ExportFormat.PDF, Icons.Rounded.Description, IceCyan),
                Triple(ExportFormat.WORD, Icons.Rounded.Article, Color(0xFF60A5FA)),
                Triple(ExportFormat.EXCEL, Icons.Rounded.TableChart, AuroraMint),
                Triple(ExportFormat.PNG, Icons.Rounded.Image, SunsetAmber)
            )

            options.forEach { (format, icon, color) ->
                FrostedGlassCard(
                    onClick = {
                        pendingAutoAction = preferredAction
                        onGenerate(format)
                    },
                    tintColor = color,
                    contentPadding = 14.dp,
                    modifier = Modifier.testTag("budget_export_format_${format.extension}")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(format.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(
                                text = when (format) {
                                    ExportFormat.PDF -> "Printable A4 budget report with variances & line items"
                                    ExportFormat.WORD -> "Editable Word document with category & item tables"
                                    ExportFormat.EXCEL -> "2-sheet workbook (Budget Summary & Line Items)"
                                    ExportFormat.PNG -> "Full multi-page frosted glass budget visual cards"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Icon(
                            imageVector = if (preferredAction == BudgetReportAction.DOWNLOAD) Icons.Rounded.Download else Icons.Rounded.Share,
                            contentDescription = null,
                            tint = color,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onShareTextSummary,
                border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderLight),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("budget_share_text_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, tint = IceCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Quick Share Text Summary", color = TextPrimary, fontWeight = FontWeight.SemiBold)
            }

            when (exportState) {
                is ExportUiState.Generating -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = IceCyan, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Preparing ${exportState.format.label}...", color = TextPrimary)
                    }
                }
                is ExportUiState.Ready -> {
                    val pageSuffix = if (exportState.pageCount > 1) " (${exportState.pageCount} pages)" else ""
                    val dlLabel = if (exportState.pageCount > 1) "Save All (${exportState.pageCount})" else "Download"
                    FrostedGlassCard(tintColor = AuroraMint, contentPadding = 14.dp) {
                        Text(
                            text = "${exportState.format.label} ready$pageSuffix!",
                            style = MaterialTheme.typography.titleMedium,
                            color = AuroraMint
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onShareFile(exportState) },
                                colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = DeepOceanBg),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("budget_ready_share_button")
                            ) {
                                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onDownloadFile(exportState) },
                                border = androidx.compose.foundation.BorderStroke(1.dp, AuroraMint.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("budget_ready_download_button")
                            ) {
                                Icon(Icons.Rounded.Download, null, tint = AuroraMint, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(dlLabel, color = TextPrimary)
                            }
                        }
                    }
                }
                is ExportUiState.SavedToDevice -> {
                    val suffix = if (exportState.count > 1) " (${exportState.count} pages to Downloads/TravelBuddy)" else ""
                    Text(
                        text = "${exportState.format.label} saved to your device$suffix.",
                        style = MaterialTheme.typography.labelLarge,
                        color = AuroraMint
                    )
                }
                is ExportUiState.Error -> {
                    Text(
                        text = exportState.message,
                        style = MaterialTheme.typography.labelLarge,
                        color = CoralRose
                    )
                }
                ExportUiState.Idle -> Unit
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareDocumentSheet(
    target: DocShareTarget,
    exportState: ExportUiState,
    onGenerate: (ExportFormat) -> Unit,
    onShareFile: (ExportUiState.Ready) -> Unit,
    onSaveFile: (ExportUiState.Ready) -> Unit,
    onShareTextSummary: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = TwilightNavy,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Share ${target.displayTitle}",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
            Text(
                text = "Choose PDF, Word, Excel, multi-page Visual Card PNG, or quick text summary.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            val options = listOf(
                Triple(ExportFormat.PDF, Icons.Rounded.Description, IceCyan),
                Triple(ExportFormat.WORD, Icons.Rounded.Article, Color(0xFF60A5FA)),
                Triple(ExportFormat.EXCEL, Icons.Rounded.TableChart, AuroraMint),
                Triple(ExportFormat.PNG, Icons.Rounded.Image, SunsetAmber)
            )

            options.forEach { (format, icon, color) ->
                FrostedGlassCard(
                    onClick = { onGenerate(format) },
                    tintColor = color,
                    contentPadding = 13.dp,
                    modifier = Modifier.testTag("doc_export_format_${format.extension}")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(format.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = when (format) {
                                    ExportFormat.PDF -> "Formatted printable PDF document"
                                    ExportFormat.WORD -> "Editable Microsoft Word (.docx) document"
                                    ExportFormat.EXCEL -> "Structured Microsoft Excel (.xlsx) workbook"
                                    ExportFormat.PNG -> "Full multi-page frosted glass PNG cards"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                    }
                }
            }

            OutlinedButton(
                onClick = onShareTextSummary,
                border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderLight),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("doc_share_text_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, tint = IceCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Quick Share Text Summary", color = TextPrimary, fontWeight = FontWeight.SemiBold)
            }

            when (exportState) {
                is ExportUiState.Generating -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = IceCyan, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text("Generating ${exportState.format.label}...", color = TextPrimary)
                    }
                }
                is ExportUiState.Ready -> {
                    val pageSuffix = if (exportState.pageCount > 1) " (${exportState.pageCount} pages)" else ""
                    val saveLabel = if (exportState.pageCount > 1) "Save All (${exportState.pageCount})" else "Save"
                    FrostedGlassCard(tintColor = AuroraMint, contentPadding = 14.dp) {
                        Text(
                            text = "${exportState.format.label} ready$pageSuffix!",
                            style = MaterialTheme.typography.titleMedium,
                            color = AuroraMint
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onShareFile(exportState) },
                                colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = DeepOceanBg),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("doc_ready_share_button")
                            ) {
                                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onSaveFile(exportState) },
                                border = androidx.compose.foundation.BorderStroke(1.dp, AuroraMint.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("doc_ready_save_button")
                            ) {
                                Icon(Icons.Rounded.SaveAlt, null, tint = AuroraMint, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(saveLabel, color = TextPrimary)
                            }
                        }
                    }
                }
                is ExportUiState.SavedToDevice -> {
                    val suffix = if (exportState.count > 1) " (${exportState.count} pages to Downloads/TravelBuddy)" else ""
                    Text(
                        text = "${exportState.format.label} saved to device$suffix.",
                        style = MaterialTheme.typography.labelLarge,
                        color = AuroraMint
                    )
                }
                is ExportUiState.Error -> {
                    Text(
                        text = exportState.message,
                        style = MaterialTheme.typography.labelLarge,
                        color = CoralRose
                    )
                }
                ExportUiState.Idle -> Unit
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectBackupSheet(
    tour: TourSummary,
    backupState: BackupUiState,
    onShareBackup: () -> Unit,
    onSaveBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onDismiss: () -> Unit
) {
    val isBusy = backupState is BackupUiState.Working

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = TwilightNavy,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Backup & Share Project",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
            Text(
                text = "${tour.name} • ${TripDateUtil.formatDateRange(tour.startDate, tour.endDate)}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            FrostedGlassCard(tintColor = IceCyan, contentPadding = 14.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Open this project on another device",
                        style = MaterialTheme.typography.titleSmall,
                        color = IceCyan
                    )
                    Text(
                        text = "Exports your full tour (.travelbuddy.json) including attendees, places, itinerary, budget estimates, expenses, payments, shopping & to-do lists, and notes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "Note: Device-local receipt photos are not embedded in backup files.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            when (backupState) {
                is BackupUiState.Working -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = IceCyan, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(backupState.message, color = TextPrimary)
                    }
                }
                is BackupUiState.SavedToDevice -> {
                    Text(
                        text = "Backup saved for \"${backupState.tourName}\".",
                        style = MaterialTheme.typography.labelLarge,
                        color = AuroraMint
                    )
                }
                is BackupUiState.Imported -> {
                    Text(
                        text = "Imported \"${backupState.tourName}\".",
                        style = MaterialTheme.typography.labelLarge,
                        color = AuroraMint
                    )
                }
                is BackupUiState.Error -> {
                    Text(
                        text = backupState.message,
                        style = MaterialTheme.typography.labelLarge,
                        color = CoralRose
                    )
                }
                BackupUiState.Idle,
                is BackupUiState.ReadyToShare -> Unit
            }

            Button(
                onClick = onShareBackup,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = DeepOceanBg),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("backup_share_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Share Backup File", fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onSaveBackup,
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderLight),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("backup_save_button")
            ) {
                Icon(Icons.Rounded.SaveAlt, contentDescription = null, tint = IceCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Save Backup to Device", color = TextPrimary, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onImportBackup,
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, AuroraMint.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("backup_sheet_import_button")
            ) {
                Icon(Icons.Rounded.FileUpload, contentDescription = null, tint = AuroraMint, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Import Backup from File", color = TextPrimary, fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}


