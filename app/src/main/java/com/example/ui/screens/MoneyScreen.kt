package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ExpenseCategories
import com.example.data.model.ExpenseEntity
import com.example.data.model.GoalEntity
import com.example.ui.components.LumaButton
import com.example.ui.theme.EditorialMonoFontFamily
import com.example.ui.theme.EditorialSerifFontFamily
import com.example.ui.theme.LocalLumaAdaptiveScale
import com.example.ui.theme.LumaAmber
import com.example.ui.theme.LumaBorderGlowing
import com.example.ui.theme.LumaBorderSubtle
import com.example.ui.theme.LumaCoral
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaMint
import com.example.ui.theme.LumaSurface
import com.example.ui.theme.LumaSurfaceElevated
import com.example.ui.theme.LumaTextMuted
import com.example.ui.theme.LumaTextPrimary
import com.example.ui.theme.LumaTextSecondary
import com.example.ui.theme.LumaViolet
import com.example.ui.viewmodel.LumaUiState
import com.example.ui.util.LumaFormatUtils
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Luma Money Experience (§8)
 * "The first sensor of the Personal OS. Understand where money goes."
 */
@Composable
fun MoneyScreen(
    uiState: LumaUiState,
    onOpenAddExpense: () -> Unit,
    onContributeGoal: (Long, Double) -> Unit,
    onOpenIntegrationsHub: () -> Unit = {},
    onInspectExpense: ((ExpenseEntity) -> Unit)? = null,
    onInspectGoal: ((GoalEntity) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var selectedCategoryFilter by remember { mutableStateOf("All") }
    // Every standard category, plus "All"/"Income", plus any category actually
    // present on a recorded expense so no entry can become un-filterable.
    val categories = remember(uiState.expenses) {
        val presentExtras = uiState.expenses
            .filter { !it.isIncome }
            .map { it.category }
            .filter { it.isNotBlank() }
            .distinct()
            .filter { cat ->
                !ExpenseCategories.standard.any { it.equals(cat, ignoreCase = true) } &&
                    !cat.equals(ExpenseCategories.income, ignoreCase = true)
            }
            .sorted()
        listOf("All") + ExpenseCategories.standard + ExpenseCategories.income + presentExtras
    }

    val filteredExpenses = remember(uiState.expenses, selectedCategoryFilter) {
        if (selectedCategoryFilter == "All") {
            uiState.expenses
        } else if (selectedCategoryFilter == "Income") {
            uiState.expenses.filter { it.isIncome }
        } else {
            uiState.expenses.filter { it.category.equals(selectedCategoryFilter, ignoreCase = true) }
        }
    }

    val totalSpent = uiState.expenses.filter { !it.isIncome }.sumOf { it.amount }
    val totalIncome = uiState.expenses.filter { it.isIncome }.sumOf { it.amount }
    val adaptiveScale = LocalLumaAdaptiveScale.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("luma_money_screen_container")
    ) {
        val maxWidthDp = maxWidth
        val contentModifier = if (maxWidthDp > adaptiveScale.spacing.maxContentWidth) {
            Modifier
                .widthIn(max = adaptiveScale.spacing.maxContentWidth)
                .align(Alignment.TopCenter)
                .fillMaxSize()
        } else {
            Modifier.fillMaxSize()
        }

        LazyColumn(
            modifier = contentModifier.testTag("luma_money_screen"),
            contentPadding = PaddingValues(
                start = adaptiveScale.spacing.horizontalScreenPadding,
                end = adaptiveScale.spacing.horizontalScreenPadding,
                top = 16.dp,
                bottom = adaptiveScale.spacing.bottomDockClearance
            ),
            verticalArrangement = Arrangement.spacedBy(adaptiveScale.spacing.sectionSpacing)
        ) {
        // 1. Header & Title
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FINANCIAL OVERVIEW",
                        style = TextStyle(
                            fontFamily = EditorialMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.1.sp,
                            color = LumaTextMuted
                        )
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(LumaSurfaceElevated)
                                .border(1.dp, LumaMint.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenIntegrationsHub)
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                                .testTag("money_sms_conduit_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Sms,
                                    contentDescription = null,
                                    tint = LumaMint,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "SMS Ingest",
                                    color = LumaMint,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        LumaButton(
                            text = "+ Log",
                            onClick = onOpenAddExpense,
                            isPrimary = true,
                            accentColor = LumaCyan,
                            modifier = Modifier.testTag("money_add_button")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Cash & Expenses",
                    style = TextStyle(
                        fontFamily = EditorialSerifFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = LumaTextPrimary
                    )
                )
            }
        }

        // 2. Inflow vs Outflow Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Inflow
                FlowStatCard(
                    title = "Total Inflow",
                    amount = LumaFormatUtils.formatRupees(totalIncome),
                    icon = Icons.Default.ArrowDownward,
                    color = LumaMint,
                    modifier = Modifier.weight(1f)
                )

                // Outflow
                FlowStatCard(
                    title = "Total Outflow",
                    amount = LumaFormatUtils.formatRupees(totalSpent),
                    icon = Icons.Default.ArrowUpward,
                    color = LumaCoral,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. Category Distribution Flow
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LumaSurface)
                    .border(1.dp, LumaBorderSubtle, RoundedCornerShape(16.dp))
                    .padding(18.dp)
            ) {
                Text(
                    text = "Category Breakdown",
                    style = MaterialTheme.typography.titleMedium,
                    color = LumaTextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(14.dp))

                val nonIncomeExps = uiState.expenses.filter { !it.isIncome }
                val grandTotal = nonIncomeExps.sumOf { it.amount }.coerceAtLeast(1.0)
                val catMap = nonIncomeExps.groupBy { it.category }
                    .mapValues { it.value.sumOf { exp -> exp.amount } }
                    .toList()
                    .sortedByDescending { it.second }

                catMap.take(4).forEach { (category, amt) ->
                    val ratio = (amt / grandTotal).toFloat()
                    CategoryProgressRow(
                        category = category,
                        amount = amt,
                        ratio = ratio
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }

        // 4. Savings Goals & Milestones
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Savings Milestones",
                    style = MaterialTheme.typography.titleMedium,
                    color = LumaTextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${uiState.goals.size} Active",
                    style = MaterialTheme.typography.bodySmall,
                    color = LumaTextMuted
                )
            }
        }

        if (uiState.goals.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(LumaSurface)
                        .border(1.dp, LumaBorderSubtle, RoundedCornerShape(14.dp))
                        .padding(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No active savings milestones yet. Set financial targets in your mirror or agent.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LumaTextMuted
                    )
                }
            }
        } else {
            items(uiState.goals, key = { it.id }) { goal ->
                GoalMilestoneCard(
                    goal = goal,
                    onContribute = { onContributeGoal(goal.id, 1000.0) },
                    onCardClick = { onInspectGoal?.invoke(goal) }
                )
            }
        }

        // 5. Filter Chips & Ledger Stream
        item {
            Column {
                Text(
                    text = "Recent Transactions",
                    style = MaterialTheme.typography.titleMedium,
                    color = LumaTextPrimary,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val isSelected = cat == selectedCategoryFilter
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) LumaSurfaceElevated else LumaSurface)
                                .border(
                                    1.dp,
                                    if (isSelected) LumaBorderGlowing else LumaBorderSubtle,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable { selectedCategoryFilter = cat }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .testTag("filter_$cat")
                        ) {
                            Text(
                                text = cat,
                                color = if (isSelected) LumaTextPrimary else LumaTextSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        // Transactions list
        if (filteredExpenses.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(LumaSurface)
                        .border(1.dp, LumaBorderSubtle, RoundedCornerShape(14.dp))
                        .padding(22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (selectedCategoryFilter == "All") "No transactions recorded yet." else "No transactions in category \"$selectedCategoryFilter\".",
                        style = MaterialTheme.typography.bodySmall,
                        color = LumaTextMuted
                    )
                }
            }
        } else {
            items(filteredExpenses, key = { it.id }) { expense ->
                TransactionRow(
                    expense = expense,
                    onClick = { onInspectExpense?.invoke(expense) }
                )
            }
        }
    }
    }
}

@Composable
private fun FlowStatCard(
    title: String,
    amount: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(LumaSurface)
            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = LumaTextMuted,
                    fontSize = 10.sp,
                    letterSpacing = 0.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = amount,
                style = MaterialTheme.typography.titleLarge,
                color = LumaTextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CategoryProgressRow(
    category: String,
    amount: Double,
    ratio: Float
) {
    val categoryColor = when (category.lowercase()) {
        "food" -> LumaCyan
        "travel" -> LumaMint
        "shopping" -> LumaViolet
        "health" -> LumaCoral
        "learning" -> LumaAmber
        else -> LumaTextSecondary
    }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = category,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = LumaTextPrimary
            )
            Text(
                text = "${LumaFormatUtils.formatRupees(amount)}  (${(ratio * 100).toInt()}%)",
                style = MaterialTheme.typography.bodySmall,
                color = LumaTextSecondary
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        val safeRatio = if (ratio.isNaN()) 0f else ratio.coerceIn(0.05f, 1f)
        LinearProgressIndicator(
            progress = { safeRatio },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = categoryColor,
            trackColor = LumaSurfaceElevated
        )
    }
}

@Composable
private fun GoalMilestoneCard(
    goal: GoalEntity,
    onContribute: () -> Unit,
    onCardClick: (() -> Unit)? = null
) {
    val progressRatio = if (goal.targetAmount > 0.0) {
        val calc = (goal.currentAmount / goal.targetAmount).toFloat()
        if (calc.isNaN()) 0f else calc.coerceIn(0f, 1f)
    } else 0f

    val clickMod = if (onCardClick != null) {
        Modifier.clickable(onClick = onCardClick)
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(LumaSurface)
            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(18.dp))
            .padding(16.dp)
            .testTag("goal_card_${goal.id}")
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .then(clickMod)
                ) {
                    Text(
                        text = goal.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = LumaTextPrimary
                    )
                    Text(
                        text = "Target: ${LumaFormatUtils.formatRupees(goal.targetAmount)} · Saved: ${LumaFormatUtils.formatRupees(goal.currentAmount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = LumaTextSecondary
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(LumaMint.copy(alpha = 0.2f))
                        .border(1.dp, LumaMint.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .clickable(
                            role = Role.Button,
                            onClick = onContribute
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "+ ₹1,000",
                        color = LumaMint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(
                modifier = Modifier
                    .height(12.dp)
                    .then(clickMod)
            )

            LinearProgressIndicator(
                progress = { if (progressRatio.isNaN()) 0f else progressRatio.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .then(clickMod),
                color = LumaMint,
                trackColor = LumaSurfaceElevated
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${(progressRatio * 100).toInt()}% achieved",
                    fontSize = 11.sp,
                    color = LumaMint,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Category: ${goal.category}",
                    fontSize = 11.sp,
                    color = LumaTextMuted
                )
            }
        }
    }
}

@Composable
private fun TransactionRow(
    expense: ExpenseEntity,
    onClick: (() -> Unit)? = null
) {
    val dateFormat = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
    val formattedDate = dateFormat.format(Date(expense.timestamp))

    val clickMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(LumaSurface)
            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(16.dp))
            .then(clickMod)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (expense.isIncome) LumaMint.copy(alpha = 0.15f) else LumaCyan.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = expense.category.take(1).uppercase(),
                color = if (expense.isIncome) LumaMint else LumaCyan,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = expense.category,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = LumaTextPrimary
            )
            Text(
                text = expense.contextNote.ifBlank { formattedDate },
                style = MaterialTheme.typography.bodySmall,
                color = LumaTextSecondary,
                fontSize = 12.sp
            )
        }

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${if (expense.isIncome) "+" else ""}${LumaFormatUtils.formatRupees(expense.amount)}",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = if (expense.isIncome) LumaMint else LumaTextPrimary
            )
            Text(
                text = expense.connectedSource,
                fontSize = 10.sp,
                color = LumaTextMuted
            )
        }
    }
}
