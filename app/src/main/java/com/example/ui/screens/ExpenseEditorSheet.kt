package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.util.capitalizeFirstLetter
import com.example.R
import com.example.domain.model.Attendee
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.ExpenseDetail
import com.example.domain.model.SplitMode
import com.example.domain.model.TourFinanceCalculator
import com.example.domain.model.TourSummary
import com.example.domain.model.VisitingPlace
import com.example.domain.model.formatShareWeight
import com.example.domain.model.sanitizeShareWeight
import com.example.domain.model.totalShareUnits
import kotlin.math.roundToInt
import com.example.ui.components.FrostedActionChip
import com.example.ui.components.categoryColor
import com.example.ui.components.formatMoney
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
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TwilightNavy
import com.example.util.ReceiptStorageUtil
import com.example.util.TripDateUtil
import com.example.util.WebLinkUtil
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.abs

private enum class PayerMode(val label: String) {
    SINGLE("Single Payer"),
    MULTIPLE("Multi-Payer"),
    POOL("Shared Pool")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExpenseEditorSheet(
    tour: TourSummary,
    attendees: List<Attendee>,
    places: List<VisitingPlace>,
    editingExpense: ExpenseDetail?,
    onDismiss: () -> Unit,
    onSave: (
        expenseId: Long,
        title: String,
        category: ExpenseCategory,
        subCategory: String,
        totalAmount: Double,
        tipAmount: Double,
        dayOffsets: List<Int>,
        createPerDay: Boolean,
        placeId: Long?,
        splitMode: SplitMode,
        paidFromPool: Boolean,
        notes: String,
        receiptPhotoPath: String?,
        referenceUrl: String,
        payers: List<Pair<Long, Double>>,
        shares: List<Triple<Long, Double, Double>>
    ) -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val totalDays = TripDateUtil.totalDaysInclusive(tour.startDate, tour.endDate)

    var title by remember { mutableStateOf(editingExpense?.title ?: "") }
    var receiptPhotoPath by remember { mutableStateOf(editingExpense?.receiptPhotoPath) }
    var referenceUrl by remember { mutableStateOf(editingExpense?.referenceUrl ?: "") }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCameraFile
        pendingCameraFile = null
        if (success && file != null) {
            coroutineScope.launch {
                val normalized = ReceiptStorageUtil.normalizeCapturedPhoto(file)
                if (normalized != null) {
                    receiptPhotoPath = normalized
                }
            }
        } else if (file != null) {
            ReceiptStorageUtil.deleteReceiptFile(file.absolutePath)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val savedPath = ReceiptStorageUtil.copyPickedImageToInternalStorage(context, uri)
                if (savedPath != null) {
                    receiptPhotoPath = savedPath
                }
            }
        }
    }

    fun launchCameraCapture() {
        try {
            val (file, uri) = ReceiptStorageUtil.createCameraCaptureTarget(context)
            pendingCameraFile = file
            cameraLauncher.launch(uri)
        } catch (_: Exception) {
            pendingCameraFile = null
            Toast.makeText(context, "Camera unavailable on this device.", Toast.LENGTH_SHORT).show()
        }
    }
    var amountText by remember {
        mutableStateOf(
            editingExpense?.let {
                val base = (it.totalAmount - it.tipAmount).coerceAtLeast(0.0)
                String.format(Locale.US, "%.2f", base)
            } ?: ""
        )
    }
    var tipText by remember {
        mutableStateOf(
            editingExpense?.tipAmount?.takeIf { it > 0.0 }?.let {
                String.format(Locale.US, "%.2f", it)
            } ?: ""
        )
    }
    var category by remember { mutableStateOf(editingExpense?.category ?: ExpenseCategory.FOOD) }
    var subCategory by remember {
        mutableStateOf(
            editingExpense?.subCategory ?: (editingExpense?.category ?: ExpenseCategory.FOOD).subCategories.first()
        )
    }
    var ticketFareText by remember { mutableStateOf("") }
    var ticketCountText by remember {
        mutableStateOf(attendees.totalShareUnits().roundToInt().coerceAtLeast(1).toString())
    }
    var ticketTaxesText by remember { mutableStateOf("") }
    var selectedDayOffsets by remember {
        mutableStateOf(
            editingExpense?.effectiveDayOffsets ?: listOf(0)
        )
    }
    var createPerDay by remember { mutableStateOf(false) }
    var selectedPlaceId by remember { mutableStateOf(editingExpense?.placeId ?: places.firstOrNull()?.id) }
    var notes by remember { mutableStateOf(editingExpense?.notes ?: "") }

    var payerMode by remember {
        mutableStateOf(
            when {
                editingExpense?.paidFromPool == true -> PayerMode.POOL
                (editingExpense?.payers?.size ?: 0) > 1 -> PayerMode.MULTIPLE
                else -> PayerMode.SINGLE
            }
        )
    }
    var singlePayerId by remember {
        mutableStateOf(editingExpense?.payers?.firstOrNull()?.attendeeId ?: attendees.firstOrNull()?.id)
    }
    val multiPayerAmounts = remember {
        mutableStateMapOf<Long, String>().apply {
            attendees.forEach { a ->
                val existing = editingExpense?.payers?.firstOrNull { it.attendeeId == a.id }?.amountPaid
                put(a.id, if (existing != null && existing > 0.0) String.format(Locale.US, "%.2f", existing) else "")
            }
        }
    }

    val hasCustomDefaultShares = remember(attendees) {
        attendees.any { abs(sanitizeShareWeight(it.shareWeight) - 1.0) > 0.001 }
    }
    var splitMode by remember {
        mutableStateOf(
            editingExpense?.splitMode ?: if (hasCustomDefaultShares) SplitMode.WEIGHTED else SplitMode.EQUAL
        )
    }
    val selectedForEqual = remember {
        mutableStateMapOf<Long, Boolean>().apply {
            val existingIds = editingExpense?.shares?.map { it.attendeeId }?.toSet()
            attendees.forEach { a ->
                put(a.id, existingIds?.contains(a.id) ?: true)
            }
        }
    }
    val weightInputs = remember {
        mutableStateMapOf<Long, String>().apply {
            attendees.forEach { a ->
                val existing = editingExpense?.shares?.firstOrNull { it.attendeeId == a.id }?.weight
                put(a.id, formatShareWeight(existing ?: a.shareWeight))
            }
        }
    }
    val exactShareInputs = remember {
        mutableStateMapOf<Long, String>().apply {
            attendees.forEach { a ->
                val existing = editingExpense?.shares?.firstOrNull { it.attendeeId == a.id }?.shareAmount
                put(a.id, if (existing != null && existing > 0.0) String.format(Locale.US, "%.2f", existing) else "")
            }
        }
    }

    var showMoreSection by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = IceCyan,
        unfocusedBorderColor = GlassBorderDim,
        focusedContainerColor = GlassInputFocused,
        unfocusedContainerColor = GlassInputUnfocused,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedLabelColor = IceCyan,
        unfocusedLabelColor = TextSecondary
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
                text = if (editingExpense == null || editingExpense.id == 0L) "Log Tour Expense" else "Edit Expense",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )

            // 1. Expense title
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.capitalizeFirstLetter(); validationError = null },
                label = { Text("Expense title") },
                placeholder = { Text("e.g. Scenic Train, Hotel Night, Drinks", color = TextMuted) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                singleLine = true,
                colors = textFieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_title_input")
            )

            val baseAmount = amountText.toDoubleOrNull() ?: 0.0
            val parsedTip = if (category == ExpenseCategory.TIPPING) 0.0 else (tipText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0)
            val effectiveTotal = TourFinanceCalculator.round2(baseAmount + parsedTip)

            // 2. Bill amount
            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; validationError = null },
                label = {
                    Text(
                        if (category == ExpenseCategory.TIPPING) "Tip amount (${tour.currencySymbol})"
                        else "Bill amount (${tour.currencySymbol})"
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                colors = textFieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_amount_input")
            )

            // 3. Category
            Text("Category", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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

            // 4. Who paid?
            Text("Who Paid?", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PayerMode.entries.forEach { mode ->
                    FrostedActionChip(
                        label = mode.label,
                        selected = payerMode == mode,
                        onClick = { payerMode = mode },
                        accentColor = AuroraMint
                    )
                }
            }

            when (payerMode) {
                PayerMode.SINGLE -> {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        attendees.forEach { att ->
                            FrostedActionChip(
                                label = att.name,
                                selected = singlePayerId == att.id,
                                onClick = { singlePayerId = att.id },
                                accentColor = AuroraMint
                            )
                        }
                    }
                }
                PayerMode.MULTIPLE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(GlassSubtleFill)
                            .border(1.dp, GlassBorderDim, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        attendees.forEach { att ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(att.name, modifier = Modifier.weight(1f), color = TextPrimary)
                                OutlinedTextField(
                                    value = multiPayerAmounts[att.id] ?: "",
                                    onValueChange = { multiPayerAmounts[att.id] = it },
                                    placeholder = { Text("0.00", color = TextMuted) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    colors = textFieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.width(120.dp)
                                )
                            }
                        }
                    }
                }
                PayerMode.POOL -> {
                    Text(
                        text = "Deducted from the Shared Tour Pool funded by attendee deposits.",
                        style = MaterialTheme.typography.labelMedium,
                        color = AuroraMint
                    )
                }
            }

            // Collapsible "More" section containing all other options
            val moreSummary = remember(
                subCategory,
                parsedTip,
                selectedDayOffsets,
                splitMode,
                receiptPhotoPath,
                referenceUrl,
                notes
            ) {
                buildList {
                    add(subCategory)
                    if (parsedTip > 0.0) add("Tip")
                    add(
                        if (selectedDayOffsets.size > 1) "${selectedDayOffsets.size} dates"
                        else TripDateUtil.formatDayLabel(tour.startDate, selectedDayOffsets.firstOrNull() ?: 0)
                    )
                    add(splitMode.displayName)
                    if (!receiptPhotoPath.isNullOrBlank()) add("Receipt")
                    if (referenceUrl.isNotBlank()) add("Link")
                    if (notes.isNotBlank()) add("Notes")
                }.joinToString(" • ")
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(GlassSubtleFill)
                    .border(
                        1.dp,
                        if (showMoreSection) IceCyan.copy(alpha = 0.5f) else GlassBorderDim,
                        RoundedCornerShape(14.dp)
                    )
                    .clickable { showMoreSection = !showMoreSection }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .testTag("expense_more_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "More",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (showMoreSection) IceCyan else TextPrimary
                    )
                    Text(
                        text = moreSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1
                    )
                }
                Icon(
                    imageVector = if (showMoreSection) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (showMoreSection) "Collapse more options" else "Expand more options",
                    tint = if (showMoreSection) IceCyan else TextSecondary
                )
            }

            AnimatedVisibility(
                visible = showMoreSection,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Subcategory chips
                    Text("Type / Subcategory", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        category.subCategories.forEach { sub ->
                            FrostedActionChip(
                                label = sub,
                                selected = subCategory == sub,
                                onClick = {
                                    subCategory = sub
                                    if (category == ExpenseCategory.TRANSPORTATION && sub == "Air Ticket" && title.isBlank()) {
                                        title = "Air Ticket"
                                    }
                                },
                                accentColor = categoryColor(category)
                            )
                        }
                    }

                    if (category == ExpenseCategory.TRANSPORTATION && subCategory == "Air Ticket") {
                        val unitFare = ticketFareText.toDoubleOrNull() ?: 0.0
                        val ticketCount = (ticketCountText.toIntOrNull() ?: 1).coerceAtLeast(1)
                        val taxes = ticketTaxesText.toDoubleOrNull() ?: 0.0
                        val calculatedFlightTotal = TourFinanceCalculator.round2(unitFare * ticketCount + taxes)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(AuroraMint.copy(alpha = 0.12f))
                                .border(1.dp, AuroraMint.copy(alpha = 0.42f), RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Flight,
                                    contentDescription = null,
                                    tint = AuroraMint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Air Ticket Price Calculator",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AuroraMint
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = ticketFareText,
                                    onValueChange = { ticketFareText = it },
                                    label = { Text("Fare / Ticket") },
                                    placeholder = { Text("0.00", color = TextMuted) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    colors = textFieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .testTag("air_ticket_unit_fare_input")
                                )
                                OutlinedTextField(
                                    value = ticketCountText,
                                    onValueChange = { ticketCountText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Tickets") },
                                    placeholder = { Text("1", color = TextMuted) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    colors = textFieldColors,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(0.8f)
                                        .testTag("air_ticket_count_input")
                                )
                            }
                            OutlinedTextField(
                                value = ticketTaxesText,
                                onValueChange = { ticketTaxesText = it },
                                label = { Text("Taxes / Baggage / Fees (Optional)") },
                                placeholder = { Text("0.00", color = TextMuted) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                colors = textFieldColors,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("air_ticket_taxes_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Air Total: ${formatMoney(tour.currencySymbol, calculatedFlightTotal)}",
                                    style = MaterialTheme.typography.labelLarge.merge(MonoNumberStyle),
                                    color = TextPrimary
                                )
                                Button(
                                    onClick = {
                                        if (calculatedFlightTotal > 0.0) {
                                            amountText = String.format(Locale.US, "%.2f", calculatedFlightTotal)
                                            if (title.isBlank()) title = "Air Ticket"
                                            val routeSummary = "Air ticket: $ticketCount × ${formatMoney(tour.currencySymbol, unitFare)}" +
                                                if (taxes > 0.0) " + ${formatMoney(tour.currencySymbol, taxes)} taxes/fees" else ""
                                            if (notes.isBlank()) {
                                                notes = routeSummary
                                            } else if (!notes.contains("Air ticket:")) {
                                                notes = "$notes\n$routeSummary"
                                            }
                                            validationError = null
                                        }
                                    },
                                    enabled = calculatedFlightTotal > 0.0,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AuroraMint,
                                        contentColor = DeepOceanBg
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("apply_air_ticket_total_button")
                                ) {
                                    Text("Apply Fare", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Tip / Gratuity
                    if (category != ExpenseCategory.TIPPING) {
                        Text("Tip / Gratuity (Optional)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FrostedActionChip(
                                label = "No Tip",
                                selected = tipText.isBlank() || (tipText.toDoubleOrNull() ?: 0.0) == 0.0,
                                onClick = { tipText = "" },
                                accentColor = Color(0xFF2DD4BF)
                            )
                            listOf(5, 10, 15).forEach { pct ->
                                val computed = TourFinanceCalculator.round2(baseAmount * pct / 100.0)
                                val isMatch = baseAmount > 0.0 && abs((tipText.toDoubleOrNull() ?: -1.0) - computed) < 0.01
                                FrostedActionChip(
                                    label = "$pct%",
                                    selected = isMatch,
                                    onClick = {
                                        tipText = if (baseAmount > 0.0) String.format(Locale.US, "%.2f", computed) else ""
                                    },
                                    accentColor = Color(0xFF2DD4BF)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = tipText,
                            onValueChange = { tipText = it; validationError = null },
                            label = { Text("Tip amount (${tour.currencySymbol})") },
                            placeholder = { Text("0.00", color = TextMuted) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = textFieldColors,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("expense_tip_input")
                        )
                        if (parsedTip > 0.0 && baseAmount > 0.0) {
                            Text(
                                text = "Total (Bill + Tip): ${formatMoney(tour.currencySymbol, effectiveTotal)}",
                                style = MaterialTheme.typography.labelLarge.merge(MonoNumberStyle),
                                color = Color(0xFF2DD4BF)
                            )
                        }
                    }

                    // Multi-Date Trip Selection
                    val isNewExpense = editingExpense == null || editingExpense.id == 0L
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
                                text = "${selectedDayOffsets.size} dates selected",
                                style = MaterialTheme.typography.labelSmall,
                                color = IceCyan
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                                modifier = Modifier.testTag("expense_day_chip_$offset")
                            )
                        }
                        if (totalDays > 1) {
                            val allSelected = selectedDayOffsets.size == totalDays
                            FrostedActionChip(
                                label = if (allSelected) "Day 1 Only" else "All $totalDays Days",
                                selected = allSelected,
                                onClick = {
                                    selectedDayOffsets = if (allSelected) listOf(0) else (0 until totalDays).toList()
                                },
                                accentColor = AuroraMint,
                                modifier = Modifier.testTag("expense_all_days_chip")
                            )
                        }
                    }
                    if (selectedDayOffsets.size > 1) {
                        Text(
                            text = "Applies to: ${TripDateUtil.formatDayLabels(tour.startDate, selectedDayOffsets)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AuroraMint
                        )
                        if (isNewExpense) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FrostedActionChip(
                                    label = "Single Combined Expense",
                                    selected = !createPerDay,
                                    onClick = { createPerDay = false },
                                    accentColor = IceCyan,
                                    modifier = Modifier.testTag("multi_date_combined_chip")
                                )
                                FrostedActionChip(
                                    label = "Log Per Day (${selectedDayOffsets.size}×)",
                                    selected = createPerDay,
                                    onClick = { createPerDay = true },
                                    accentColor = AuroraMint,
                                    modifier = Modifier.testTag("multi_date_per_day_chip")
                                )
                            }
                        }
                    }

                    // Visiting Place
                    if (places.isNotEmpty()) {
                        Text("Visiting Place", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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

                    // Expense Share Split
                    Text("Split Among Attendees", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SplitMode.entries.forEach { mode ->
                            FrostedActionChip(
                                label = mode.displayName,
                                selected = splitMode == mode,
                                onClick = { splitMode = mode },
                                accentColor = IceCyan
                            )
                        }
                    }

                    val parsedAmount = effectiveTotal
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(GlassSubtleFill)
                            .border(1.dp, GlassBorderDim, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when (splitMode) {
                            SplitMode.EQUAL -> {
                                val selectedCount = attendees.count { selectedForEqual[it.id] == true }.coerceAtLeast(1)
                                val each = if (parsedAmount > 0.0) parsedAmount / selectedCount else 0.0
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    attendees.forEach { att ->
                                        val checked = selectedForEqual[att.id] == true
                                        FrostedActionChip(
                                            label = "${att.name}${if (checked && parsedAmount > 0) " (${formatMoney(tour.currencySymbol, each)})" else ""}",
                                            selected = checked,
                                            onClick = { selectedForEqual[att.id] = !checked }
                                        )
                                    }
                                }
                            }
                            SplitMode.WEIGHTED -> {
                                val totalWeights = attendees.sumOf {
                                    (weightInputs[it.id]?.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                                }
                                if (totalWeights > 0.0) {
                                    Text(
                                        text = "Total shares: ${formatShareWeight(totalWeights)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = IceCyan
                                    )
                                }
                                attendees.forEach { att ->
                                    val w = (weightInputs[att.id]?.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                                    val previewAmt = if (parsedAmount > 0.0 && totalWeights > 0.0 && w > 0.0) {
                                        parsedAmount * (w / totalWeights)
                                    } else {
                                        0.0
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(att.name, color = TextPrimary)
                                            if (previewAmt > 0.0) {
                                                Text(
                                                    text = formatMoney(tour.currencySymbol, previewAmt),
                                                    style = MaterialTheme.typography.labelSmall.merge(MonoNumberStyle),
                                                    color = AuroraMint
                                                )
                                            }
                                        }
                                        OutlinedTextField(
                                            value = weightInputs[att.id] ?: formatShareWeight(att.shareWeight),
                                            onValueChange = { input ->
                                                weightInputs[att.id] = input.filter { it.isDigit() || it == '.' }
                                            },
                                            label = { Text("Shares") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            colors = textFieldColors,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.width(110.dp)
                                        )
                                    }
                                }
                            }
                            SplitMode.EXACT -> {
                                val enteredSum = attendees.sumOf { exactShareInputs[it.id]?.toDoubleOrNull() ?: 0.0 }
                                val diff = TourFinanceCalculator.round2(parsedAmount - enteredSum)
                                Text(
                                    text = if (abs(diff) <= 0.02) "Shares match total!" else "Remaining to assign: ${formatMoney(tour.currencySymbol, diff)}",
                                    style = MaterialTheme.typography.labelMedium.merge(MonoNumberStyle),
                                    color = if (abs(diff) <= 0.02) AuroraMint else CoralRose
                                )
                                attendees.forEach { att ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(att.name, modifier = Modifier.weight(1f), color = TextPrimary)
                                        OutlinedTextField(
                                            value = exactShareInputs[att.id] ?: "",
                                            onValueChange = { exactShareInputs[att.id] = it },
                                            placeholder = { Text("0.00", color = TextMuted) },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            colors = textFieldColors,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.width(120.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it.capitalizeFirstLetter() },
                        label = { Text("Notes (optional)") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        colors = textFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Web Address / Booking Link with Paste support
                    OutlinedTextField(
                        value = referenceUrl,
                        onValueChange = { referenceUrl = it; validationError = null },
                        label = { Text("Web Address / Booking Link (optional)") },
                        placeholder = { Text("https://booking.com/...", color = TextMuted) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Link, contentDescription = null, tint = IceCyan)
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (WebLinkUtil.normalizeWebUrl(referenceUrl) != null) {
                                    IconButton(
                                        onClick = { WebLinkUtil.openWebUrl(context, referenceUrl) },
                                        modifier = Modifier.testTag("expense_open_url_preview_button")
                                    ) {
                                        Icon(Icons.Rounded.OpenInNew, contentDescription = "Open pasted web link", tint = AuroraMint)
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val clip = clipboardManager.getText()?.text?.trim().orEmpty()
                                        if (clip.isNotBlank()) {
                                            referenceUrl = clip
                                            validationError = null
                                        } else {
                                            Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.testTag("expense_paste_url_button")
                                ) {
                                    Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste web address", tint = IceCyan)
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        colors = textFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("expense_url_input")
                    )

                    // Receipt Photo Attachment (Camera Capture + Zero-permission Photo Picker)
                    Text("Receipt Photo (Optional)", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    val existingReceiptFile = receiptPhotoPath?.let { File(it) }?.takeIf { it.exists() }
                    if (existingReceiptFile != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(GlassSubtleFill)
                                .border(1.dp, GlassBorderLight, RoundedCornerShape(16.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = existingReceiptFile,
                                    contentDescription = "Attached receipt preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Receipt attached", style = MaterialTheme.typography.titleSmall, color = AuroraMint)
                                    Text("Stored privately & ready to share", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                IconButton(onClick = { receiptPhotoPath = null }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove receipt", tint = CoralRose)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { launchCameraCapture() },
                                    border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderLight),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("retake_receipt_camera_button")
                                ) {
                                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = IceCyan, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Retake", color = TextPrimary)
                                }
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderLight),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("change_receipt_gallery_button")
                                ) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = AuroraMint, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Gallery", color = TextPrimary)
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(GlassSubtleFill)
                                .border(1.dp, GlassBorderDim, RoundedCornerShape(16.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_3d_receipt_camera_1797566138014),
                                    contentDescription = "Receipt camera illustration",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Snap or Attach Receipt", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text("Capture bills immediately with camera or pick a saved photo.", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { launchCameraCapture() },
                                    colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = DeepOceanBg),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("take_receipt_photo_button")
                                ) {
                                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Take Photo", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    border = androidx.compose.foundation.BorderStroke(1.dp, GlassBorderLight),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("attach_receipt_button")
                                ) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = IceCyan, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Gallery", color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.labelLarge,
                    color = CoralRose
                )
            }

            Button(
                onClick = {
                    val bill = amountText.toDoubleOrNull()
                    val tipVal = if (category == ExpenseCategory.TIPPING) 0.0 else (tipText.toDoubleOrNull() ?: 0.0)
                    if (title.isBlank()) {
                        validationError = "Please enter an expense title."
                        return@Button
                    }
                    if (bill == null || bill <= 0.0 || tipVal < 0.0) {
                        validationError = "Please enter a valid positive amount."
                        return@Button
                    }
                    if (!WebLinkUtil.isValidOrBlank(referenceUrl)) {
                        showMoreSection = true
                        validationError = "Please enter a valid http:// or https:// web address."
                        return@Button
                    }
                    val total = TourFinanceCalculator.round2(bill + tipVal)
                    if (attendees.isEmpty()) {
                        validationError = "Add at least one attendee in Places & Crew first."
                        return@Button
                    }

                    val payers: List<Pair<Long, Double>> = when (payerMode) {
                        PayerMode.POOL -> emptyList()
                        PayerMode.SINGLE -> {
                            val pid = singlePayerId ?: attendees.first().id
                            listOf(pid to TourFinanceCalculator.round2(total))
                        }
                        PayerMode.MULTIPLE -> {
                            val list = attendees.mapNotNull { att ->
                                val v = multiPayerAmounts[att.id]?.toDoubleOrNull() ?: 0.0
                                if (v > 0.0) att.id to TourFinanceCalculator.round2(v) else null
                            }
                            val paidSum = list.sumOf { it.second }
                            if (abs(paidSum - total) > 0.05) {
                                validationError = "Multi-payer amounts (${formatMoney(tour.currencySymbol, paidSum)}) must equal ${formatMoney(tour.currencySymbol, total)}."
                                return@Button
                            }
                            list
                        }
                    }

                    val shares: List<Triple<Long, Double, Double>> = when (splitMode) {
                        SplitMode.EQUAL -> {
                            val active = attendees.filter { selectedForEqual[it.id] == true }
                            if (active.isEmpty()) {
                                showMoreSection = true
                                validationError = "Select at least one attendee to share this expense."
                                return@Button
                            }
                            val per = TourFinanceCalculator.round2(total / active.size)
                            val remainder = TourFinanceCalculator.round2(total - per * active.size)
                            active.mapIndexed { idx, att ->
                                val amt = if (idx == 0) TourFinanceCalculator.round2(per + remainder) else per
                                Triple(att.id, amt, 1.0)
                            }
                        }
                        SplitMode.WEIGHTED -> {
                            val weighted = attendees.map { att ->
                                val w = (weightInputs[att.id]?.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
                                att to w
                            }.filter { it.second > 0.0 }
                            val totalW = weighted.sumOf { it.second }
                            if (totalW <= 0.0) {
                                showMoreSection = true
                                validationError = "Enter positive share weights for at least one attendee."
                                return@Button
                            }
                            var running = 0.0
                            weighted.mapIndexed { idx, (att, w) ->
                                val amt = if (idx == weighted.lastIndex) {
                                    TourFinanceCalculator.round2(total - running)
                                } else {
                                    val calc = TourFinanceCalculator.round2(total * (w / totalW))
                                    running += calc
                                    calc
                                }
                                Triple(att.id, amt, w)
                            }
                        }
                        SplitMode.EXACT -> {
                            val list = attendees.mapNotNull { att ->
                                val v = exactShareInputs[att.id]?.toDoubleOrNull() ?: 0.0
                                if (v > 0.0) Triple(att.id, TourFinanceCalculator.round2(v), 1.0) else null
                            }
                            val sum = list.sumOf { it.second }
                            if (abs(sum - total) > 0.05) {
                                showMoreSection = true
                                validationError = "Custom shares (${formatMoney(tour.currencySymbol, sum)}) must equal ${formatMoney(tour.currencySymbol, total)}."
                                return@Button
                            }
                            list
                        }
                    }

                    onSave(
                        editingExpense?.id ?: 0L,
                        title,
                        category,
                        subCategory,
                        total,
                        TourFinanceCalculator.round2(tipVal),
                        selectedDayOffsets.ifEmpty { listOf(0) }.distinct().sorted(),
                        createPerDay,
                        selectedPlaceId,
                        splitMode,
                        payerMode == PayerMode.POOL,
                        notes,
                        receiptPhotoPath,
                        WebLinkUtil.normalizeWebUrl(referenceUrl) ?: "",
                        payers,
                        shares
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = IceCyan, contentColor = DeepOceanBg),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_expense_button")
            ) {
                Text(if (editingExpense == null || editingExpense.id == 0L) "Save Expense" else "Update Expense", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
