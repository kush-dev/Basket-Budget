package com.example.grocerybudget.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.grocerybudget.ui.theme.LedOff
import com.example.grocerybudget.ui.theme.LedOk
import com.example.grocerybudget.ui.theme.LedOver
import com.example.grocerybudget.ui.theme.LedWarn
import com.example.grocerybudget.ui.theme.Till
import com.example.grocerybudget.ui.theme.TillDim
import com.example.grocerybudget.ui.theme.TillInk
import kotlin.math.roundToInt

enum class BudgetStatus { OK, WARN, OVER }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TillPanel(
    label: String,
    amount: String,
    statusText: String,
    status: BudgetStatus,
    progress: Float,
    modifier: Modifier = Modifier,
    thresholdPercent: Int = 90,
    footer: String? = null,
    headerContent: (@Composable RowScope.() -> Unit)? = null,
    footerContent: (@Composable FlowRowScope.() -> Unit)? = null
) {
    val statusColor = when (status) {
        BudgetStatus.OK -> LedOk
        BudgetStatus.WARN -> LedWarn
        BudgetStatus.OVER -> LedOver
    }
    val shape = RoundedCornerShape(24.dp)

    val borderColor by animateColorAsState(
        targetValue = if (status == BudgetStatus.OK) Color.Transparent else statusColor.copy(alpha = 0.85f),
        animationSpec = tween(400),
        label = "tillBorder"
    )
    val amountColor by animateColorAsState(
        targetValue = if (status == BudgetStatus.OK) TillInk else statusColor,
        animationSpec = tween(400),
        label = "tillAmount"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Till)
            .border(2.dp, borderColor, shape)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (headerContent != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                content = headerContent
            )
            Spacer(Modifier.height(6.dp))
        }
        Text(
            text = label.uppercase(),
            color = TillDim,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            letterSpacing = 1.5.sp
        )
        Text(
            text = amount,
            color = amountColor,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            fontSize = 42.sp
        )
        Text(
            text = statusText,
            color = statusColor,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp
        )
        Spacer(Modifier.height(6.dp))
        LedBar(progress = progress, status = status, thresholdPercent = thresholdPercent)
        if (footerContent != null) {
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                content = footerContent
            )
        }
        if (footer != null) {
            Spacer(Modifier.height(4.dp))
            Text(text = footer, color = TillDim, fontSize = 12.sp)
        }
    }
}

@Composable
fun TillPill(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
private fun LedBar(progress: Float, status: BudgetStatus, thresholdPercent: Int) {
    val segments = 24
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(700),
        label = "tillProgress"
    )
    val filled = if (status == BudgetStatus.OVER) segments else (animated * segments).roundToInt()
    val litColor = when (status) {
        BudgetStatus.OK -> LedOk
        BudgetStatus.WARN -> LedWarn
        BudgetStatus.OVER -> LedOver
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            repeat(segments) { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (index < filled) litColor else LedOff)
                )
            }
        }
        Box(
            modifier = Modifier
                .offset(x = maxWidth * (thresholdPercent / 100f) - 1.dp)
                .width(2.dp)
                .fillMaxHeight()
                .background(TillInk.copy(alpha = 0.7f))
        )
    }
}