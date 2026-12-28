package com.example.ui.screens.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LumaButton
import com.example.ui.util.LumaFormatUtils
import com.example.data.model.ExpenseCategories
import com.example.ui.theme.LumaAmber
import com.example.ui.theme.LumaBorderGlowing
import com.example.ui.theme.LumaBorderSubtle
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaDeepNavy
import com.example.ui.theme.LumaMint
import com.example.ui.theme.LumaSurface
import com.example.ui.theme.LumaSurfaceElevated
import com.example.ui.theme.LumaTextMuted
import com.example.ui.theme.LumaTextPrimary
import com.example.ui.theme.LumaTextSecondary
import com.example.ui.theme.LumaViolet

/**
 * Signature Add Expense Flow (§9)
 * Preferred flow:
 * 1. Amount
 * 2. Category
 * 3. Optional context
 * 4. Save
 * Fast → fluid → expressive → satisfying
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignatureAddExpenseDialog(
    onDismiss: () -> Unit,
    onSaveExpense: (amount: Double, category: String, contextNote: String, isIncome: Boolean) -> Unit
) {
    var amountInput by rememberSaveable { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ExpenseCategories.standard.first()) }
    var contextNote by rememberSaveable { mutableStateOf("") }
    var isIncome by remember { mutableStateOf(false) }

    val categories = if (isIncome) listOf(ExpenseCategories.income) else ExpenseCategories.standard

    val quickAmounts = listOf(150, 420, 650, 1200, 2500)

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LumaDeepNavy,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(24.dp)
                .verticalScroll(rememberScrollState())
                .testTag("signature_add_expense_sheet")
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isIncome) "RECORD INFLOW" else "RECORD SIGNAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isIncome) LumaMint else LumaCyan,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isIncome) "Capture Income" else "Expense Capture",
                        style = MaterialTheme.typography.titleLarge,
                        color = LumaTextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Inflow/Outflow toggle
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(LumaSurface)
                            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(10.dp))
                            .clickable {
                                val turningIncomeOn = !isIncome
                                isIncome = turningIncomeOn
                                selectedCategory = if (turningIncomeOn) {
                                    ExpenseCategories.income
                                } else {
                                    ExpenseCategories.standard.first()
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = if (isIncome) "Expense" else "Income",
                            color = if (isIncome) LumaMint else LumaCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(36.dp).testTag("close_add_expense")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = LumaTextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Step 1: Amount Display & Input
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(LumaSurface)
                    .border(1.dp, LumaBorderGlowing.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "₹ ",
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Light,
                        color = if (isIncome) LumaMint else LumaCyan
                    )

                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { input ->
                            // Filter valid decimal numbers
                            if (input.isEmpty() || input.matches(Regex("^\\d*(\\.\\d{0,2})?$"))) {
                                amountInput = input
                            }
                        },
                        placeholder = {
                            Text("0", fontSize = 38.sp, color = LumaTextMuted)
                        },
                        textStyle = MaterialTheme.typography.displayMedium.copy(
                            color = LumaTextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 38.sp
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        ),
                        modifier = Modifier.width(220.dp).testTag("expense_amount_input")
                    )
                }
            }

            // Quick amount taps
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickAmounts.forEach { amt ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(LumaSurfaceElevated)
                            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(10.dp))
                            .clickable { amountInput = amt.toString() }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "+₹$amt",
                            color = LumaTextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Step 2: Category Selector
            Text(
                text = "CATEGORY",
                style = MaterialTheme.typography.labelSmall,
                color = LumaTextSecondary,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEach { cat ->
                    val isSelected = cat == selectedCategory
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) LumaCyan.copy(alpha = 0.18f) else LumaSurface)
                            .border(
                                1.dp,
                                if (isSelected) LumaCyan else LumaBorderSubtle,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("category_select_$cat")
                    ) {
                        Text(
                            text = cat,
                            color = if (isSelected) LumaCyan else LumaTextPrimary,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Step 3: Optional Context Note
            Text(
                text = "OPTIONAL CONTEXT",
                style = MaterialTheme.typography.labelSmall,
                color = LumaTextSecondary,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = contextNote,
                onValueChange = { contextNote = it },
                placeholder = {
                    Text("e.g. Dinner with team after 4 design syncs", color = LumaTextMuted, fontSize = 14.sp)
                },
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = LumaTextPrimary),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LumaCyan,
                    unfocusedBorderColor = LumaBorderSubtle,
                    focusedContainerColor = LumaSurface,
                    unfocusedContainerColor = LumaSurface
                ),
                modifier = Modifier.fillMaxWidth().testTag("expense_context_input")
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Step 4: Save Action
            val parsedAmount = amountInput.toDoubleOrNull() ?: 0.0
            val canSave = parsedAmount > 0

            LumaButton(
                text = if (canSave) "Save ${LumaFormatUtils.formatRupees(parsedAmount)}" else "Enter Amount",
                onClick = {
                    if (canSave) {
                        onSaveExpense(parsedAmount, selectedCategory, contextNote, isIncome)
                    }
                },
                isPrimary = canSave,
                accentColor = if (isIncome) LumaMint else LumaCyan,
                modifier = Modifier.fillMaxWidth().testTag("save_expense_button")
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
