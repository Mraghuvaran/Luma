package com.example.ui.screens.dialogs

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.LumaDao
import com.example.data.model.*
import com.example.service.AgentUndoRegistry
import com.example.ui.theme.*
import com.example.ui.util.LumaFormatUtils
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.*

sealed interface InspectableItem {
    data class Expense(val entity: ExpenseEntity) : InspectableItem
    data class Thought(val entity: ThoughtEntity) : InspectableItem
    data class Decision(val entity: DecisionEntity) : InspectableItem
    data class Goal(val entity: GoalEntity) : InspectableItem
    data class Activity(val entity: TimeActivityEntity) : InspectableItem
    data class Chapter(val entity: LifeChapterEntity) : InspectableItem
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemInspectorDialog(
    item: InspectableItem,
    dao: LumaDao,
    onDismiss: () -> Unit,
    onConsultAi: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var isEditing by remember { mutableStateOf(false) }

    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = LumaDeepNavy,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(LumaTextMuted.copy(alpha = 0.4f))
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("item_inspector_dialog")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val (badgeText, badgeColor) = when (item) {
                        is InspectableItem.Expense -> (if (item.entity.isIncome) "INFLOW" else "EXPENSE") to LumaCyan
                        is InspectableItem.Thought -> "MIND REFLECTION" to LumaViolet
                        is InspectableItem.Decision -> "DECISION" to LumaMint
                        is InspectableItem.Goal -> "GOAL TARGET" to LumaCoral
                        is InspectableItem.Activity -> "TIME CADENCE" to LumaAmber
                        is InspectableItem.Chapter -> "LIFE CHAPTER" to LumaCyan
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = badgeColor.copy(alpha = 0.15f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = badgeText,
                            color = badgeColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    val itemId = when (item) {
                        is InspectableItem.Expense -> item.entity.id
                        is InspectableItem.Thought -> item.entity.id
                        is InspectableItem.Decision -> item.entity.id
                        is InspectableItem.Goal -> item.entity.id
                        is InspectableItem.Activity -> item.entity.id
                        is InspectableItem.Chapter -> item.entity.id
                    }
                    Text(
                        text = "#$itemId",
                        color = LumaTextMuted,
                        fontSize = 12.sp,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { isEditing = !isEditing },
                        modifier = Modifier.size(36.dp).testTag("inspector_toggle_edit")
                    ) {
                        Icon(
                            imageVector = if (isEditing) Icons.Default.Visibility else Icons.Default.Edit,
                            contentDescription = if (isEditing) "View" else "Edit",
                            tint = if (isEditing) LumaCyan else LumaTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(36.dp).testTag("inspector_close")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = LumaTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Content Body per Type
            when (item) {
                is InspectableItem.Expense -> {
                    ExpenseInspectorView(
                        expense = item.entity,
                        isEditing = isEditing,
                        dateFormat = dateFormat,
                        onSave = { updated ->
                            coroutineScope.launch {
                                dao.updateExpense(updated)
                                Toast.makeText(context, "Expense #${updated.id} updated", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        },
                        onDelete = {
                            coroutineScope.launch {
                                AgentUndoRegistry.lastDeletedExpense = item.entity
                                dao.deleteExpenseById(item.entity.id)
                                Toast.makeText(context, "Deleted expense (Saved to Undo stack)", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        },
                        onConsult = {
                            onConsultAi("Analyze my expense #${item.entity.id} (${LumaFormatUtils.formatRupees(item.entity.amount)} in ${item.entity.category}) against my budget trends.")
                            onDismiss()
                        }
                    )
                }

                is InspectableItem.Thought -> {
                    ThoughtInspectorView(
                        thought = item.entity,
                        isEditing = isEditing,
                        dateFormat = dateFormat,
                        onSave = { updated ->
                            coroutineScope.launch {
                                dao.updateThought(updated)
                                Toast.makeText(context, "Thought #${updated.id} updated", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        },
                        onDelete = {
                            coroutineScope.launch {
                                AgentUndoRegistry.lastDeletedThought = item.entity
                                dao.deleteThoughtById(item.entity.id)
                                Toast.makeText(context, "Deleted thought (Saved to Undo stack)", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        },
                        onConsult = {
                            onConsultAi("Help me reflect deeper on this thought: \"${item.entity.content}\" (Tags: ${item.entity.tags})")
                            onDismiss()
                        }
                    )
                }

                is InspectableItem.Decision -> {
                    DecisionInspectorView(
                        decision = item.entity,
                        isEditing = isEditing,
                        dateFormat = dateFormat,
                        onSave = { updated ->
                            coroutineScope.launch {
                                dao.updateDecision(updated)
                                Toast.makeText(context, "Decision #${updated.id} calibrated", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        },
                        onDelete = {
                            coroutineScope.launch {
                                AgentUndoRegistry.lastDeletedDecision = item.entity
                                dao.deleteDecisionById(item.entity.id)
                                Toast.makeText(context, "Deleted decision (Saved to Undo stack)", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        },
                        onConsult = {
                            onConsultAi("Analyze decision #${item.entity.id}: \"${item.entity.decisionText}\" with ${item.entity.confidencePercent}% conviction.")
                            onDismiss()
                        }
                    )
                }

                is InspectableItem.Goal -> {
                    GoalInspectorView(
                        goal = item.entity,
                        isEditing = isEditing,
                        onSave = { updated ->
                            coroutineScope.launch {
                                dao.updateGoal(updated)
                                Toast.makeText(context, "Goal \"${updated.title}\" updated", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        },
                        onDeposit = { delta ->
                            coroutineScope.launch {
                                val updated = item.entity.copy(
                                    currentAmount = (item.entity.currentAmount + delta).coerceAtMost(item.entity.targetAmount),
                                    isCompleted = (item.entity.currentAmount + delta) >= item.entity.targetAmount
                                )
                                dao.updateGoal(updated)
                                Toast.makeText(context, "${LumaFormatUtils.formatRupees(delta)} added to ${updated.title}", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        },
                        onDelete = {
                            coroutineScope.launch {
                                AgentUndoRegistry.lastDeletedGoal = item.entity
                                dao.deleteGoalById(item.entity.id)
                                Toast.makeText(context, "Deleted goal (Saved to Undo stack)", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        },
                        onConsult = {
                            onConsultAi("Evaluate my progress for milestone goal: \"${item.entity.title}\" (${LumaFormatUtils.formatRupees(item.entity.currentAmount)}/${LumaFormatUtils.formatRupees(item.entity.targetAmount)})")
                            onDismiss()
                        }
                    )
                }

                is InspectableItem.Activity -> {
                    ActivityInspectorView(
                        activity = item.entity,
                        isEditing = isEditing,
                        dateFormat = dateFormat,
                        onSave = { updated ->
                            coroutineScope.launch {
                                dao.updateActivity(updated)
                                Toast.makeText(context, "Activity updated", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        },
                        onDelete = {
                            coroutineScope.launch {
                                dao.deleteActivityById(item.entity.id)
                                Toast.makeText(context, "Activity deleted", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        },
                        onConsult = {
                            onConsultAi("Review my focus cadence for ${item.entity.activityType}: ${item.entity.title} (${item.entity.durationMinutes}m)")
                            onDismiss()
                        }
                    )
                }

                is InspectableItem.Chapter -> {
                    ChapterInspectorView(
                        chapter = item.entity,
                        isEditing = isEditing,
                        dateFormat = dateFormat,
                        onSave = { updated ->
                            coroutineScope.launch {
                                dao.updateChapter(updated)
                                Toast.makeText(context, "Life Chapter updated", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        },
                        onDelete = {
                            coroutineScope.launch {
                                AgentUndoRegistry.lastDeletedChapter = item.entity
                                dao.deleteChapterById(item.entity.id)
                                Toast.makeText(context, "Deleted Life Chapter", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                        },
                        onConsult = {
                            onConsultAi("Reflect on my life chapter: \"${item.entity.title}\" - ${item.entity.description}")
                            onDismiss()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ==========================================
// 1. EXPENSE INSPECTOR VIEW
// ==========================================
@Composable
private fun ExpenseInspectorView(
    expense: ExpenseEntity,
    isEditing: Boolean,
    dateFormat: SimpleDateFormat,
    onSave: (ExpenseEntity) -> Unit,
    onDelete: () -> Unit,
    onConsult: () -> Unit
) {
    var amountText by remember { mutableStateOf(expense.amount.toString()) }
    var category by remember { mutableStateOf(expense.category) }
    var note by remember { mutableStateOf(expense.contextNote) }
    var isIncome by remember { mutableStateOf(expense.isIncome) }

    // Unified category list + the record's current value so it stays reachable.
    val categories = remember(expense.category) {
        val current = expense.category
        val base = ExpenseCategories.standard + ExpenseCategories.income
        if (current.isNotBlank() && base.none { it.equals(current, ignoreCase = true) }) {
            base + current
        } else {
            base
        }
    }

    if (!isEditing) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (expense.isIncome) "Total Inflow" else "Total Outflow",
                        color = LumaTextSecondary,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "${if (expense.isIncome) "+" else ""}${LumaFormatUtils.formatRupees(expense.amount)}",
                        color = if (expense.isIncome) LumaMint else LumaCyan,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = LumaSurfaceElevated,
                    border = androidx.compose.foundation.BorderStroke(1.dp, LumaBorderSubtle)
                ) {
                    Text(
                        text = expense.category,
                        color = LumaTextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            if (expense.contextNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = LumaSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, LumaBorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(text = "Context Note", color = LumaTextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = expense.contextNote, color = LumaTextPrimary, fontSize = 14.sp)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Logged: ${dateFormat.format(Date(expense.timestamp))}", color = LumaTextMuted, fontSize = 12.sp)
                Text(text = "Source: ${expense.connectedSource}", color = LumaTextMuted, fontSize = 12.sp)
            }

            InspectorActionButtons(
                onConsult = onConsult,
                onDelete = onDelete
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            var amountErrorVisible by remember { mutableStateOf(false) }
            val parsedAmount = amountText.toDoubleOrNull()
            val amountInvalid = parsedAmount == null || parsedAmount <= 0.0
            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d*(\\.\\d{0,2})?$"))) {
                        amountText = input
                        amountErrorVisible = false
                    }
                },
                label = { Text("Amount (₹)") },
                isError = amountErrorVisible && amountInvalid,
                supportingText = {
                    if (amountErrorVisible && amountInvalid) {
                        Text("Enter an amount greater than 0, up to 2 decimals")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().testTag("edit_expense_amount"),
                colors = defaultTextFieldColors()
            )

            Text(text = "Category", color = LumaTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val isSelected = category.equals(cat, ignoreCase = true)
                    Surface(
                        onClick = {
                            category = cat
                            isIncome = cat.equals(ExpenseCategories.income, ignoreCase = true)
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) LumaCyan.copy(alpha = 0.2f) else LumaSurfaceElevated,
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) LumaCyan else LumaBorderSubtle)
                    ) {
                        Text(
                            text = cat,
                            color = if (isSelected) LumaCyan else LumaTextSecondary,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note / Merchant Description") },
                modifier = Modifier.fillMaxWidth().testTag("edit_expense_note"),
                colors = defaultTextFieldColors()
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = isIncome,
                    onCheckedChange = { isIncome = it },
                    colors = CheckboxDefaults.colors(checkedColor = LumaMint)
                )
                Text(text = "This is an Income / Inflow", color = LumaTextPrimary, fontSize = 14.sp)
            }

            Button(
                onClick = {
                    if (amountInvalid) {
                        amountErrorVisible = true
                    } else {
                        onSave(
                            expense.copy(
                                amount = parsedAmount,
                                category = category,
                                contextNote = note,
                                isIncome = isIncome
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("save_expense_button"),
                colors = ButtonDefaults.buttonColors(containerColor = LumaCyan, contentColor = Color.Black),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(text = "Save Changes", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ==========================================
// 2. THOUGHT INSPECTOR VIEW
// ==========================================
@Composable
private fun ThoughtInspectorView(
    thought: ThoughtEntity,
    isEditing: Boolean,
    dateFormat: SimpleDateFormat,
    onSave: (ThoughtEntity) -> Unit,
    onDelete: () -> Unit,
    onConsult: () -> Unit
) {
    var content by remember { mutableStateOf(thought.content) }
    var tags by remember { mutableStateOf(thought.tags) }

    if (!isEditing) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LumaSurfaceElevated,
                border = androidx.compose.foundation.BorderStroke(1.dp, LumaBorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "“${thought.content}”",
                    color = LumaTextPrimary,
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    modifier = Modifier.padding(16.dp)
                )
            }

            if (thought.tags.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    thought.tags.split(" ").filter { it.isNotBlank() }.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = LumaViolet.copy(alpha = 0.12f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, LumaViolet.copy(alpha = 0.3f))
                        ) {
                            Text(
                                text = if (tag.startsWith("#")) tag else "#$tag",
                                color = LumaViolet,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Text(text = "Recorded: ${dateFormat.format(Date(thought.timestamp))}", color = LumaTextMuted, fontSize = 12.sp)

            InspectorActionButtons(
                onConsult = onConsult,
                onDelete = onDelete
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Reflection Note") },
                minLines = 4,
                modifier = Modifier.fillMaxWidth().testTag("edit_thought_content"),
                colors = defaultTextFieldColors()
            )

            OutlinedTextField(
                value = tags,
                onValueChange = { tags = it },
                label = { Text("Tags (e.g. #focus #clarity #architecture)") },
                modifier = Modifier.fillMaxWidth().testTag("edit_thought_tags"),
                colors = defaultTextFieldColors()
            )

            Button(
                onClick = {
                    onSave(thought.copy(content = content, tags = tags))
                },
                modifier = Modifier.fillMaxWidth().testTag("save_thought_button"),
                colors = ButtonDefaults.buttonColors(containerColor = LumaViolet, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(text = "Save Thought", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ==========================================
// 3. DECISION INSPECTOR VIEW
// ==========================================
@Composable
private fun DecisionInspectorView(
    decision: DecisionEntity,
    isEditing: Boolean,
    dateFormat: SimpleDateFormat,
    onSave: (DecisionEntity) -> Unit,
    onDelete: () -> Unit,
    onConsult: () -> Unit
) {
    var decisionText by remember { mutableStateOf(decision.decisionText) }
    var conviction by remember { mutableFloatStateOf(decision.confidencePercent.toFloat()) }
    var expectedOutcome by remember { mutableStateOf(decision.expectedOutcome) }
    var actualOutcome by remember { mutableStateOf(decision.actualOutcome ?: "") }
    var isResolved by remember { mutableStateOf(decision.isResolved) }

    if (!isEditing) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LumaSurfaceElevated,
                border = androidx.compose.foundation.BorderStroke(1.dp, LumaBorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = "Decision", color = LumaTextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = decision.decisionText, color = LumaTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Initial Conviction", color = LumaTextSecondary, fontSize = 13.sp)
                        Text(
                            text = "${decision.confidencePercent}%",
                            color = LumaMint,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }

                    LinearProgressIndicator(
                        progress = {
                            val ratio = decision.confidencePercent / 100f
                            if (ratio.isNaN()) 0f else ratio.coerceIn(0f, 1f)
                        },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = LumaMint,
                        trackColor = LumaBorderSubtle
                    )
                }
            }

            if (decision.expectedOutcome.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = LumaSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, LumaBorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(text = "Predicted Outcome", color = LumaTextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = decision.expectedOutcome, color = LumaTextPrimary, fontSize = 13.sp)
                    }
                }
            }

            if (decision.isResolved && !decision.actualOutcome.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = LumaMint.copy(alpha = 0.08f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, LumaMint.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(text = "✓ Actual Calibrated Outcome", color = LumaMint, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = decision.actualOutcome, color = LumaTextPrimary, fontSize = 13.sp)
                    }
                }
            }

            InspectorActionButtons(
                onConsult = onConsult,
                onDelete = onDelete
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedTextField(
                value = decisionText,
                onValueChange = { decisionText = it },
                label = { Text("Decision Premise") },
                modifier = Modifier.fillMaxWidth().testTag("edit_decision_text"),
                colors = defaultTextFieldColors()
            )

            Text(text = "Conviction Level: ${conviction.toInt()}%", color = LumaTextSecondary, fontSize = 13.sp)
            Slider(
                value = conviction,
                onValueChange = { conviction = it },
                valueRange = 0f..100f,
                steps = 19,
                colors = SliderDefaults.colors(thumbColor = LumaMint, activeTrackColor = LumaMint)
            )

            OutlinedTextField(
                value = expectedOutcome,
                onValueChange = { expectedOutcome = it },
                label = { Text("Predicted Hypothesis") },
                modifier = Modifier.fillMaxWidth().testTag("edit_decision_expected"),
                colors = defaultTextFieldColors()
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = isResolved,
                    onCheckedChange = { isResolved = it },
                    colors = CheckboxDefaults.colors(checkedColor = LumaMint)
                )
                Text(text = "Mark as Resolved & Calibrated", color = LumaTextPrimary, fontSize = 14.sp)
            }

            if (isResolved) {
                OutlinedTextField(
                    value = actualOutcome,
                    onValueChange = { actualOutcome = it },
                    label = { Text("Actual Outcome (What actually happened?)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("edit_decision_actual"),
                    colors = defaultTextFieldColors()
                )
            }

            Button(
                onClick = {
                    onSave(
                        decision.copy(
                            decisionText = decisionText,
                            confidencePercent = conviction.toInt(),
                            expectedOutcome = expectedOutcome,
                            actualOutcome = if (isResolved) actualOutcome.ifBlank { "Resolved" } else "",
                            isResolved = isResolved
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth().testTag("save_decision_button"),
                colors = ButtonDefaults.buttonColors(containerColor = LumaMint, contentColor = Color.Black),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(text = "Save Decision", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ==========================================
// 4. GOAL INSPECTOR VIEW
// ==========================================
@Composable
private fun GoalInspectorView(
    goal: GoalEntity,
    isEditing: Boolean,
    onSave: (GoalEntity) -> Unit,
    onDeposit: (Double) -> Unit,
    onDelete: () -> Unit,
    onConsult: () -> Unit
) {
    var title by remember { mutableStateOf(goal.title) }
    var targetText by remember { mutableStateOf(BigDecimal.valueOf(goal.targetAmount).stripTrailingZeros().toPlainString()) }
    var currentText by remember { mutableStateOf(BigDecimal.valueOf(goal.currentAmount).stripTrailingZeros().toPlainString()) }
    var category by remember { mutableStateOf(goal.category) }

    val progress = if (goal.targetAmount > 0.0) {
        val calc = (goal.currentAmount / goal.targetAmount).toFloat()
        if (calc.isNaN()) 0f else calc.coerceIn(0f, 1f)
    } else 0f

    if (!isEditing) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LumaSurfaceElevated,
                border = androidx.compose.foundation.BorderStroke(1.dp, LumaBorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = goal.title, color = LumaTextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${LumaFormatUtils.formatRupees(goal.currentAmount)} of ${LumaFormatUtils.formatRupees(goal.targetAmount)}",
                        color = LumaCoral,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { if (progress.isNaN()) 0f else progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = LumaCoral,
                        trackColor = LumaBorderSubtle
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${(progress * 100).toInt()}% achieved · Category: ${goal.category}",
                        color = LumaTextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            // Quick Deposit Row
            Text(text = "Quick Contribution towards Milestone", color = LumaTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(500.0, 1000.0, 5000.0).forEach { amt ->
                    Button(
                        onClick = { onDeposit(amt) },
                        modifier = Modifier.weight(1f).testTag("deposit_chip_${amt.toInt()}"),
                        colors = ButtonDefaults.buttonColors(containerColor = LumaSurfaceElevated, contentColor = LumaCoral),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, LumaCoral.copy(alpha = 0.4f))
                    ) {
                        Text(text = "+${LumaFormatUtils.formatRupees(amt)}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            InspectorActionButtons(
                onConsult = onConsult,
                onDelete = onDelete
            )
        }
    } else {
        var targetErrorVisible by remember { mutableStateOf(false) }
        var currentErrorVisible by remember { mutableStateOf(false) }
        val parsedTarget = targetText.toDoubleOrNull()
        val parsedCurrent = currentText.toDoubleOrNull()
        val targetInvalid = parsedTarget == null || parsedTarget <= 0.0
        val currentInvalid = parsedCurrent == null || parsedCurrent < 0.0

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Goal Title") },
                modifier = Modifier.fillMaxWidth().testTag("edit_goal_title"),
                colors = defaultTextFieldColors()
            )

            OutlinedTextField(
                value = targetText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d*(\\.\\d{0,2})?$"))) {
                        targetText = input
                        targetErrorVisible = false
                    }
                },
                label = { Text("Target Amount (₹)") },
                isError = targetErrorVisible && targetInvalid,
                supportingText = {
                    if (targetErrorVisible && targetInvalid) {
                        Text("Enter a target greater than 0")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().testTag("edit_goal_target"),
                colors = defaultTextFieldColors()
            )

            OutlinedTextField(
                value = currentText,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d*(\\.\\d{0,2})?$"))) {
                        currentText = input
                        currentErrorVisible = false
                    }
                },
                label = { Text("Saved / Current Amount (₹)") },
                isError = currentErrorVisible && currentInvalid,
                supportingText = {
                    if (currentErrorVisible && currentInvalid) {
                        Text("Enter 0 or more, up to 2 decimals")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth().testTag("edit_goal_current"),
                colors = defaultTextFieldColors()
            )

            Button(
                onClick = {
                    if (targetInvalid || currentInvalid) {
                        targetErrorVisible = targetInvalid
                        currentErrorVisible = currentInvalid
                    } else {
                        onSave(
                            goal.copy(
                                title = title,
                                targetAmount = parsedTarget,
                                currentAmount = parsedCurrent,
                                isCompleted = parsedCurrent >= parsedTarget
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("save_goal_button"),
                colors = ButtonDefaults.buttonColors(containerColor = LumaCoral, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(text = "Save Goal", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ==========================================
// 5. ACTIVITY INSPECTOR VIEW
// ==========================================
@Composable
private fun ActivityInspectorView(
    activity: TimeActivityEntity,
    isEditing: Boolean,
    dateFormat: SimpleDateFormat,
    onSave: (TimeActivityEntity) -> Unit,
    onDelete: () -> Unit,
    onConsult: () -> Unit
) {
    var title by remember { mutableStateOf(activity.title) }
    var durationText by remember { mutableStateOf(activity.durationMinutes.toString()) }
    var activityType by remember { mutableStateOf(activity.activityType) }

    val types = listOf("Deep Work", "Meeting", "Workout", "Learning", "Rest")

    if (!isEditing) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LumaSurfaceElevated,
                border = androidx.compose.foundation.BorderStroke(1.dp, LumaBorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = activity.title, color = LumaTextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${activity.durationMinutes} minutes · ${activity.activityType}",
                        color = LumaAmber,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Logged: ${dateFormat.format(Date(activity.timestamp))}", color = LumaTextMuted, fontSize = 12.sp)
                }
            }

            InspectorActionButtons(
                onConsult = onConsult,
                onDelete = onDelete
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Activity Description") },
                modifier = Modifier.fillMaxWidth().testTag("edit_activity_title"),
                colors = defaultTextFieldColors()
            )

            OutlinedTextField(
                value = durationText,
                onValueChange = { durationText = it },
                label = { Text("Duration (Minutes)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().testTag("edit_activity_duration"),
                colors = defaultTextFieldColors()
            )

            Text(text = "Activity Type", color = LumaTextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                types.forEach { t ->
                    val isSelected = activityType.equals(t, ignoreCase = true)
                    Surface(
                        onClick = { activityType = t },
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) LumaAmber.copy(alpha = 0.2f) else LumaSurfaceElevated,
                        border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) LumaAmber else LumaBorderSubtle)
                    ) {
                        Text(
                            text = t,
                            color = if (isSelected) LumaAmber else LumaTextSecondary,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val mins = durationText.toIntOrNull() ?: activity.durationMinutes
                    onSave(activity.copy(title = title, durationMinutes = mins, activityType = activityType))
                },
                modifier = Modifier.fillMaxWidth().testTag("save_activity_button"),
                colors = ButtonDefaults.buttonColors(containerColor = LumaAmber, contentColor = Color.Black),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(text = "Save Activity", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ==========================================
// 6. CHAPTER INSPECTOR VIEW
// ==========================================
@Composable
private fun ChapterInspectorView(
    chapter: LifeChapterEntity,
    isEditing: Boolean,
    dateFormat: SimpleDateFormat,
    onSave: (LifeChapterEntity) -> Unit,
    onDelete: () -> Unit,
    onConsult: () -> Unit
) {
    var title by remember { mutableStateOf(chapter.title) }
    var description by remember { mutableStateOf(chapter.description) }

    if (!isEditing) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LumaSurfaceElevated,
                border = androidx.compose.foundation.BorderStroke(1.dp, LumaBorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(text = chapter.title, color = LumaTextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = chapter.description, color = LumaTextSecondary, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = "Started: ${dateFormat.format(Date(chapter.startDate))}", color = LumaTextMuted, fontSize = 12.sp)
                }
            }

            InspectorActionButtons(
                onConsult = onConsult,
                onDelete = onDelete
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Chapter Title") },
                modifier = Modifier.fillMaxWidth().testTag("edit_chapter_title"),
                colors = defaultTextFieldColors()
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Core Narrative / Priorities") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("edit_chapter_desc"),
                colors = defaultTextFieldColors()
            )

            Button(
                onClick = {
                    onSave(chapter.copy(title = title, description = description))
                },
                modifier = Modifier.fillMaxWidth().testTag("save_chapter_button"),
                colors = ButtonDefaults.buttonColors(containerColor = LumaCyan, contentColor = Color.Black),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(text = "Save Chapter", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// ==========================================
// COMMON HELPERS
// ==========================================
@Composable
private fun InspectorActionButtons(
    onConsult: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = onConsult,
            modifier = Modifier.weight(1f).testTag("inspector_consult_ai"),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = LumaCyan),
            border = androidx.compose.foundation.BorderStroke(1.dp, LumaCyan.copy(alpha = 0.5f))
        ) {
            Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = "Consult AI", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }

        Button(
            onClick = onDelete,
            modifier = Modifier.weight(1f).testTag("inspector_delete_button"),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF331414), contentColor = Color(0xFFFF6B6B)),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF6B6B).copy(alpha = 0.4f))
        ) {
            Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = "Delete", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun defaultTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = LumaSurface,
    unfocusedContainerColor = LumaSurface,
    focusedBorderColor = LumaCyan,
    unfocusedBorderColor = LumaBorderSubtle,
    focusedTextColor = LumaTextPrimary,
    unfocusedTextColor = LumaTextPrimary,
    focusedLabelColor = LumaCyan,
    unfocusedLabelColor = LumaTextSecondary
)
