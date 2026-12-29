package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.ContributionRecord
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.ExpenseDetail
import com.example.domain.model.TourSummary
import com.example.ui.components.Floating3DArtFrame
import com.example.ui.components.FrostedActionChip
import com.example.ui.components.FrostedGlassCard
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryIcon
import com.example.ui.components.formatMoney
import com.example.ui.theme.AuroraMint
import com.example.ui.theme.CoralRose
import com.example.ui.theme.DeepOceanBg
import com.example.ui.theme.IceCyan
import com.example.ui.theme.MonoNumberStyle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.TripDateUtil

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.util.WebLinkUtil
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpensesScreen(
    activeTour: TourSummary?,
    expenses: List<ExpenseDetail>,
    contributions: List<ContributionRecord>,
    onAddExpense: () -> Unit,
    onEditExpense: (ExpenseDetail) -> Unit,
    onViewReceipt: (ExpenseDetail) -> Unit,
    onOpenWebLink: (String) -> Unit,
    onDeleteExpense: (Long) -> Unit,
    onAddContribution: () -> Unit,
    onDeleteContribution: (Long) -> Unit,
    onOpenExport: () -> Unit,
    onShareExpensesAndLedger: () -> Unit = onOpenExport,
    modifier: Modifier = Modifier
) {
    if (activeTour == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Create or select a tour on the Dashboard first.", color = TextSecondary)
        }
        return
    }

    var showPaymentsTab by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<ExpenseCategory?>(null) }
    val cur = activeTour.currencySymbol

    val filteredExpenses = remember(expenses, selectedCategory) {
        if (selectedCategory == null) expenses else expenses.filter { it.category == selectedCategory }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Expenses & Ledger",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${expenses.size} expenses • ${contributions.size} payments",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onShareExpensesAndLedger,
                    modifier = Modifier.testTag("share_expenses_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(AuroraMint.copy(alpha = 0.16f))
                            .border(1.dp, AuroraMint.copy(alpha = 0.40f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share expenses and ledgers",
                            tint = AuroraMint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(onClick = onOpenExport) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(IceCyan.copy(alpha = 0.16f))
                            .border(1.dp, IceCyan.copy(alpha = 0.40f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Export full tour report",
                            tint = IceCyan,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = if (showPaymentsTab) onAddContribution else onAddExpense,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (showPaymentsTab) AuroraMint else IceCyan,
                contentColor = DeepOceanBg
            ),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("expenses_primary_add_button")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (showPaymentsTab) "Add Payment" else "Add Expense",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Sub-tab switch: Expenses vs Payment History
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FrostedActionChip(
                label = "Expenses (${expenses.size})",
                selected = !showPaymentsTab,
                onClick = { showPaymentsTab = false },
                leadingIcon = Icons.Rounded.ReceiptLong,
                modifier = Modifier.weight(1f)
            )
            FrostedActionChip(
                label = "Payment History (${contributions.size})",
                selected = showPaymentsTab,
                onClick = { showPaymentsTab = true },
                leadingIcon = Icons.Rounded.Payments,
                accentColor = AuroraMint,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (!showPaymentsTab) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                item(key = "cat_all") {
                    FrostedActionChip(
                        label = "All",
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null }
                    )
                }
                items(ExpenseCategory.entries, key = { "cat_${it.name}" }) { cat ->
                    FrostedActionChip(
                        label = cat.displayName,
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        accentColor = categoryColor(cat)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filteredExpenses.isEmpty()) {
                    item(key = "expenses_empty_state") {
                        FrostedGlassCard(contentPadding = 18.dp) {
                            Floating3DArtFrame(
                                drawableResId = R.drawable.img_3d_receipt_camera_1797566138014,
                                contentDescription = "3D Receipt Camera Art",
                                cornerRadius = 18.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "No expenses in this view yet.",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap Add Expense to photograph receipts, track tips, and split accommodation, air tickets, transport, attraction, entertainment, food, and grocery bills across one or multiple days.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                } else {
                    items(filteredExpenses, key = { "exp_${it.id}" }) { exp ->
                        val catColor = categoryColor(exp.category)
                        val icon = categoryIcon(exp.category, exp.subCategory)
                        FrostedGlassCard(
                            onClick = { onEditExpense(exp) },
                            contentPadding = 14.dp,
                            modifier = Modifier.animateItem()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(catColor.copy(alpha = 0.22f))
                                        .border(1.dp, catColor.copy(alpha = 0.65f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = null, tint = catColor, modifier = Modifier.size(20.dp))
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = exp.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = buildString {
                                            append("${exp.category.displayName} • ${exp.subCategory}")
                                            append(" • ${TripDateUtil.formatDayLabels(activeTour.startDate, exp.effectiveDayOffsets)}")
                                            if (!exp.placeName.isNullOrBlank()) append(" • ${exp.placeName}")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = formatMoney(cur, exp.totalAmount),
                                    style = MaterialTheme.typography.titleMedium.merge(MonoNumberStyle),
                                    color = TextPrimary
                                )
                                IconButton(onClick = { onDeleteExpense(exp.id) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete expense",
                                        tint = CoralRose.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            val payerText = if (exp.paidFromPool) {
                                "Paid from Shared Pool"
                            } else {
                                "Paid by " + exp.payers.joinToString(", ") {
                                    "${it.attendeeName} (${formatMoney(cur, it.amountPaid)})"
                                }
                            }
                            val shareText = "Split (${exp.splitMode.displayName}): " +
                                exp.shares.joinToString(", ") {
                                    "${it.attendeeName} ${formatMoney(cur, it.shareAmount)}"
                                }
                            if (exp.tipAmount > 0.0) {
                                Text(
                                    text = "Includes Tip: ${formatMoney(cur, exp.tipAmount)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF2DD4BF)
                                )
                            }
                            Text(text = payerText, style = MaterialTheme.typography.labelSmall, color = AuroraMint)
                            Text(text = shareText, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            val receiptFile = exp.receiptPhotoPath?.let { File(it) }?.takeIf { it.exists() }
                            val hasWebUrl = exp.referenceUrl.isNotBlank()
                            if (receiptFile != null || hasWebUrl) {
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (receiptFile != null) {
                                        Row(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(IceCyan.copy(alpha = 0.14f))
                                                .border(1.dp, IceCyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                                .clickable { onViewReceipt(exp) }
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AsyncImage(
                                                model = receiptFile,
                                                contentDescription = "Receipt thumbnail",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Icon(Icons.Rounded.Receipt, contentDescription = null, tint = IceCyan, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "View Receipt",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = IceCyan
                                            )
                                        }
                                    }
                                    if (hasWebUrl) {
                                        Row(
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(AuroraMint.copy(alpha = 0.14f))
                                                .border(1.dp, AuroraMint.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                                .clickable { onOpenWebLink(exp.referenceUrl) }
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                                .testTag("expense_open_link_${exp.id}"),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.Language, contentDescription = null, tint = AuroraMint, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = WebLinkUtil.displayHostLabel(exp.referenceUrl),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = AuroraMint,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(Icons.Rounded.OpenInNew, contentDescription = "Open expense web link", tint = AuroraMint, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (contributions.isEmpty()) {
                    item {
                        FrostedGlassCard(contentPadding = 20.dp) {
                            Text(
                                text = "No payment history entries yet.",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Record group pool deposits or direct transfers between attendees to automatically adjust balances.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                } else {
                    items(contributions, key = { "contrib_${it.id}" }) { c ->
                        FrostedGlassCard(contentPadding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (c.toAttendeeName == null) {
                                            "${c.fromAttendeeName} → Shared Tour Pool"
                                        } else {
                                            "${c.fromAttendeeName} → ${c.toAttendeeName}"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${TripDateUtil.formatDayLabel(activeTour.startDate, c.dayOffset)}${if (c.note.isNotBlank()) " • ${c.note}" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                Text(
                                    text = formatMoney(cur, c.amount),
                                    style = MaterialTheme.typography.titleMedium.merge(MonoNumberStyle),
                                    color = AuroraMint
                                )
                                IconButton(onClick = { onDeleteContribution(c.id) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete payment record",
                                        tint = CoralRose.copy(alpha = 0.85f)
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
