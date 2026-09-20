package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.util.LumaFormatUtils
import com.example.data.model.ThoughtEntity
import com.example.service.InputCategory
import com.example.ui.theme.EditorialMonoFontFamily
import com.example.ui.theme.EditorialSansFontFamily
import com.example.ui.theme.EditorialSerifFontFamily
import com.example.ui.theme.LumaAmber
import com.example.ui.theme.LumaBorderGlowing
import com.example.ui.theme.LumaBorderSubtle
import com.example.ui.theme.LumaChampagne
import com.example.ui.theme.LumaCoral
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaDeepNavy
import com.example.ui.theme.LumaMint
import com.example.ui.theme.LumaObsidian
import com.example.ui.theme.LumaSurface
import com.example.ui.theme.LumaSurfaceElevated
import com.example.ui.theme.LumaSurfaceHighlight
import com.example.ui.theme.LumaTextMuted
import com.example.ui.theme.LumaTextPrimary
import com.example.ui.theme.LumaTextSecondary
import com.example.ui.theme.LumaViolet
import com.example.ui.theme.RisoInk
import com.example.ui.theme.RisoInkSoft
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * High-precision 2px solid ink rule divider with architectural print presence.
 */
@Composable
fun EditorialHairline(
    modifier: Modifier = Modifier,
    color: Color = RisoInk
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(color)
    )
}

/**
 * Editorial Section Header with numbering kicker, serif display title, and 2dp ink rule.
 * Replaces generic container headers with an authorial monograph structure.
 */
@Composable
fun EditorialSectionHeader(
    number: String,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = number.uppercase(),
                    style = TextStyle(
                        fontFamily = EditorialSansFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.8.sp,
                        color = RisoInkSoft
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = EditorialSerifFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 28.sp,
                        color = RisoInk
                    )
                )
            }
            if (action != null) {
                Box(modifier = Modifier.padding(start = 12.dp)) {
                    action()
                }
            }
        }
        if (subtitle != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = TextStyle(
                    fontFamily = EditorialSansFontFamily,
                    fontSize = 13.sp,
                    color = RisoInkSoft,
                    lineHeight = 18.sp
                )
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        EditorialHairline()
    }
}

/**
 * Monumental typographic stat figure — unboxed, high-contrast, confident editorial metric.
 * Fully responsive to screen density, column count, and accessibility font scaling.
 */
@Composable
fun EditorialStatDisplay(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    deltaNote: String? = null,
    accentColor: Color = LumaTextPrimary,
    valueFontSize: TextUnit = 28.sp,
    compact: Boolean = false
) {
    val actualFontSize = if (compact) 18.sp else valueFontSize

    Column(
        modifier = modifier.padding(vertical = 4.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = TextStyle(
                fontFamily = EditorialSansFontFamily,
                fontSize = if (compact) 10.sp else 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = if (compact) 0.6.sp else 1.1.sp,
                color = LumaTextMuted
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(if (compact) 3.dp else 5.dp))
        Text(
            text = value,
            style = TextStyle(
                fontFamily = EditorialMonoFontFamily,
                fontSize = actualFontSize,
                fontWeight = FontWeight.Normal,
                letterSpacing = (-0.5).sp,
                color = accentColor
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (deltaNote != null) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = deltaNote,
                style = TextStyle(
                    fontFamily = EditorialSansFontFamily,
                    fontSize = if (compact) 10.sp else 12.sp,
                    color = LumaTextSecondary
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Editorial Ledger Line Item.
 * High-typography tabular row without elevated card clutter.
 */
@Composable
fun EditorialLedgerRow(
    amount: Double,
    isIncome: Boolean,
    title: String,
    subtitle: String,
    timestamp: Long,
    category: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val haptics = rememberLumaHaptics()
    val timeFormat = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
    val formattedTime = remember(timestamp) { timeFormat.format(Date(timestamp)) }

    val sign = if (isIncome) "+" else "-"
    val amountColor = if (isIncome) LumaMint else LumaTextPrimary

    val clickableMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = LumaBorderGlowing),
            onClick = {
                haptics.tick()
                onClick()
            }
        )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(clickableMod)
            .padding(vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = EditorialSansFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = LumaTextPrimary
                    )
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = category.uppercase(),
                        style = TextStyle(
                            fontFamily = EditorialMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.8.sp,
                            color = LumaViolet
                        )
                    )
                    Text(
                        text = "  ·  $subtitle  ·  $formattedTime",
                        style = TextStyle(
                            fontFamily = EditorialSansFontFamily,
                            fontSize = 12.sp,
                            color = LumaTextMuted
                        ),
                        maxLines = 1
                    )
                }
            }
            Text(
                text = "$sign₹${String.format(Locale("en", "IN"), "%.2f", amount)}",
                style = TextStyle(
                    fontFamily = EditorialMonoFontFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = amountColor
                ),
                modifier = Modifier.padding(start = 12.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        EditorialHairline(color = LumaBorderSubtle.copy(alpha = 0.7f))
    }
}

/**
 * Editorial Literary Pull-Quote Thought Item.
 * High-typography serif quote styling, tag markers in monospace, zero plastic card wrapper.
 */
@Composable
fun EditorialThoughtItem(
    thought: ThoughtEntity,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val haptics = rememberLumaHaptics()
    val timeFormat = remember { SimpleDateFormat("h:mm a · MMMM d", Locale.getDefault()) }
    val formattedTime = remember(thought.timestamp) { timeFormat.format(Date(thought.timestamp)) }

    val clickableMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = LumaViolet.copy(alpha = 0.2f)),
            onClick = {
                haptics.tick()
                onClick()
            }
        )
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(clickableMod)
            .padding(vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = thought.thoughtType.uppercase(),
                style = TextStyle(
                    fontFamily = EditorialMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.2.sp,
                    color = LumaViolet
                )
            )
            Text(
                text = formattedTime,
                style = TextStyle(
                    fontFamily = EditorialMonoFontFamily,
                    fontSize = 11.sp,
                    color = LumaTextMuted
                )
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(38.dp)
                    .background(LumaVioletSoftColor)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = "“${thought.content}”",
                style = TextStyle(
                    fontFamily = EditorialSerifFontFamily,
                    fontSize = 18.sp,
                    fontStyle = FontStyle.Italic,
                    lineHeight = 25.sp,
                    color = LumaTextPrimary
                ),
                modifier = Modifier.weight(1f)
            )
        }
        if (thought.tags.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.padding(start = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                thought.tags.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { tag ->
                    Text(
                        text = "#$tag",
                        style = TextStyle(
                            fontFamily = EditorialMonoFontFamily,
                            fontSize = 11.sp,
                            color = LumaTextSecondary
                        )
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        EditorialHairline(color = LumaBorderSubtle.copy(alpha = 0.6f))
    }
}

private val LumaVioletSoftColor = Color(0xFF825CE0)

/**
 * Editorial Broadsheet Pattern Callout.
 * Features top and bottom framing hairlines, authoritative synthesis paragraph,
 * and deliberate, tactile exploration controls.
 */
@Composable
fun EditorialPatternCallout(
    title: String,
    observation: String,
    hypothesis: String,
    domain: String,
    modifier: Modifier = Modifier,
    confidenceScore: Float = 0.90f,
    onExploreAction: (() -> Unit)? = null
) {
    val haptics = rememberLumaHaptics()
    val domainColor = when (domain.lowercase()) {
        "money", "financial" -> LumaMint
        "mind", "thought" -> LumaViolet
        "time" -> LumaAmber
        else -> LumaCyan
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        EditorialHairline(color = domainColor.copy(alpha = 0.5f))
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(domainColor, CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = domain.uppercase(),
                    style = TextStyle(
                        fontFamily = EditorialMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.4.sp,
                        color = domainColor
                    )
                )
            }
            Text(
                text = "${(confidenceScore * 100).toInt()}% CONFIDENCE",
                style = TextStyle(
                    fontFamily = EditorialMonoFontFamily,
                    fontSize = 10.sp,
                    color = LumaTextMuted
                )
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = title,
            style = TextStyle(
                fontFamily = EditorialSerifFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 25.sp,
                color = LumaTextPrimary
            )
        )

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = observation,
            style = TextStyle(
                fontFamily = EditorialSansFontFamily,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = LumaTextSecondary
            )
        )

        if (hypothesis.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LumaDeepNavy, RoundedCornerShape(8.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = "Hypothesis: $hypothesis",
                    style = TextStyle(
                        fontFamily = EditorialSansFontFamily,
                        fontSize = 12.sp,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 17.sp,
                        color = LumaChampagne
                    )
                )
            }
        }

        if (onExploreAction != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .clickable(
                        role = Role.Button,
                        onClick = {
                            haptics.confirm()
                            onExploreAction()
                        }
                    )
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Explore this pattern →",
                    style = TextStyle(
                        fontFamily = EditorialSansFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = domainColor
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        EditorialHairline(color = LumaBorderSubtle)
    }
}

/**
 * Natural Language Input Bar powered by Luma's NLP Engine.
 * Features real-time category pill detection, high-typography input, and tactile haptic submission.
 */
@Composable
fun EditorialNaturalLanguageBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onCategorizeAndSubmit: (String) -> Unit,
    modifier: Modifier = Modifier,
    isSubmitting: Boolean = false,
    predictedCategory: InputCategory? = null
) {
    val haptics = rememberLumaHaptics()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(LumaDeepNavy)
            .border(1.dp, LumaBorderGlowing, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .testTag("natural_language_input"),
                textStyle = TextStyle(
                    fontFamily = EditorialSansFontFamily,
                    fontSize = 15.sp,
                    color = LumaTextPrimary,
                    lineHeight = 21.sp
                ),
                cursorBrush = SolidColor(LumaCyan),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (query.isNotBlank() && !isSubmitting) {
                            haptics.confirm()
                            onCategorizeAndSubmit(query)
                        }
                    }
                ),
                decorationBox = { innerTextField ->
                    Box {
                        if (query.isEmpty()) {
                            Text(
                                text = "Log expense, reflection, or goal (e.g., 'Spent ₹340 at Swiggy' or 'Save ₹50k for Trip')...",
                                style = TextStyle(
                                    fontFamily = EditorialSansFontFamily,
                                    fontSize = 14.sp,
                                    color = LumaTextMuted,
                                    lineHeight = 20.sp
                                )
                            )
                        }
                        innerTextField()
                    }
                }
            )

            Spacer(modifier = Modifier.width(10.dp))

            // Tactile Submit Action Button
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (query.isNotBlank()) LumaCyan else LumaSurfaceElevated)
                    .clickable(
                        enabled = query.isNotBlank() && !isSubmitting,
                        role = Role.Button,
                        onClick = {
                            haptics.confirm()
                            onCategorizeAndSubmit(query)
                        }
                    )
                    .testTag("natural_language_submit_button"),
                contentAlignment = Alignment.Center
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "↵",
                        style = TextStyle(
                            fontFamily = EditorialMonoFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (query.isNotBlank()) Color.White else LumaTextMuted
                        )
                    )
                }
            }
        }

        // Live Category Classification Indicator Chip
        AnimatedVisibility(
            visible = query.isNotBlank(),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            val category = predictedCategory ?: InputCategory.REFLECTION
            val (badgeText, badgeColor) = when (category) {
                InputCategory.EXPENSE -> "PARSED AS EXPENSE" to LumaMint
                InputCategory.REFLECTION -> "PARSED AS REFLECTION" to LumaViolet
                InputCategory.GOAL -> "PARSED AS GOAL" to LumaAmber
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(badgeColor, CircleShape)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = badgeText,
                    style = TextStyle(
                        fontFamily = EditorialMonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.1.sp,
                        color = badgeColor
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "· Press return to file",
                    style = TextStyle(
                        fontFamily = EditorialSansFontFamily,
                        fontSize = 11.sp,
                        color = LumaTextMuted
                    )
                )
            }
        }
    }
}

/**
 * Editorial Goal Progress Row with high-typography tabular metrics.
 */
@Composable
fun EditorialGoalProgressRow(
    title: String,
    currentAmount: Double,
    targetAmount: Double,
    category: String,
    modifier: Modifier = Modifier,
    onAddProgress: (() -> Unit)? = null
) {
    val haptics = rememberLumaHaptics()
    val progress = if (targetAmount > 0.0) (currentAmount / targetAmount).toFloat().coerceIn(0f, 1f) else 0f
    val percentInt = (progress * 100).toInt()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = EditorialSerifFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = LumaTextPrimary
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$category · ${LumaFormatUtils.formatRupees(currentAmount.toInt())} of ${LumaFormatUtils.formatRupees(targetAmount.toInt())}",
                    style = TextStyle(
                        fontFamily = EditorialMonoFontFamily,
                        fontSize = 12.sp,
                        color = LumaTextSecondary
                    )
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "$percentInt%",
                    style = TextStyle(
                        fontFamily = EditorialMonoFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (progress >= 1f) LumaMint else LumaAmber
                    ),
                    modifier = Modifier.padding(end = 12.dp)
                )

                if (onAddProgress != null) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(LumaSurfaceElevated)
                            .border(1.dp, LumaBorderSubtle, CircleShape)
                            .clickable(
                                role = Role.Button,
                                onClick = {
                                    haptics.toggle()
                                    onAddProgress()
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "+",
                            style = TextStyle(
                                fontFamily = EditorialMonoFontFamily,
                                fontSize = 16.sp,
                                color = LumaTextPrimary
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { if (progress.isNaN()) 0f else progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = if (progress >= 1f) LumaMint else LumaAmber,
            trackColor = LumaBorderSubtle
        )

        Spacer(modifier = Modifier.height(12.dp))
        EditorialHairline(color = LumaBorderSubtle.copy(alpha = 0.6f))
    }
}

/**
 * Editorial Tactile Toggle with subtle click haptic feedback.
 */
@Composable
fun EditorialToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    description: String? = null
) {
    val haptics = rememberLumaHaptics()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                role = Role.Switch,
                onClick = {
                    haptics.toggle()
                    onCheckedChange(!checked)
                }
            )
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = EditorialSansFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = LumaTextPrimary
                )
            )
            if (description != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = TextStyle(
                        fontFamily = EditorialSansFontFamily,
                        fontSize = 12.sp,
                        color = LumaTextMuted,
                        lineHeight = 17.sp
                    )
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Tactile Minimalist Switch
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(24.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (checked) LumaCyan else LumaDeepNavy)
                .border(1.dp, if (checked) LumaCyan else LumaBorderGlowing, RoundedCornerShape(12.dp))
                .padding(2.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}
