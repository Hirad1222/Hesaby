package com.hesaby.finance

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/* ------------------------------------------------------------------ */
/*  Palette (emerald green + white, dark variants)                     */
/* ------------------------------------------------------------------ */

val Green = Color(0xFF087F5B)
val GreenLight = Color(0xFFE2F4EC)
val Ink = Color(0xFF182A24)
val Muted = Color(0xFF718078)
val Page = Color(0xFFF5F8F5)
val Red = Color(0xFFD94B55)
val RedLight = Color(0xFFFFE9E9)
val Amber = Color(0xFFE8A13A)
val Gold = Color(0xFFFFC94D)
val Track = Color(0xFFEFF2EF)
val DarkBg = Color(0xFF101A16)
val DarkSurface = Color(0xFF18241E)

/* ------------------------------------------------------------------ */
/*  Animated money counter                                             */
/* ------------------------------------------------------------------ */

@Composable
fun AnimatedMoneyText(
    amount: Long,
    currency: String,
    color: Color,
    fontSize: TextUnit,
    fontWeight: FontWeight = FontWeight.Bold,
    animate: Boolean = true,
    modifier: Modifier = Modifier,
    prefix: String = ""
) {
    val target = if (currency == "ریال") amount * 10L else amount
    val progress = remember { Animatable(0f) }
    LaunchedEffect(target, animate) {
        if (animate) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        } else {
            progress.snapTo(1f)
        }
    }
    Text(
        "$prefix${money((target * progress.value).toLong())} $currency",
        color = color, fontSize = fontSize, fontWeight = fontWeight, modifier = modifier
    )
}

/* ------------------------------------------------------------------ */
/*  Floating coins (balance card background)                           */
/* ------------------------------------------------------------------ */

@Composable
fun FloatingCoins(enabled: Boolean, modifier: Modifier = Modifier) {
    if (!enabled) return
    val transition = rememberInfiniteTransition(label = "coins")
    val t by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart),
        label = "t"
    )
    Canvas(modifier) {
        val n = 6
        repeat(n) { i ->
            val phase = (t + i / n.toFloat()) % 1f
            val x = size.width * ((i + 0.5f) / n) + sin(phase * 2f * PI + i).toFloat() * 8.dp.toPx()
            val y = size.height * (1.15f - phase)
            val r = (4 + i % 3).dp.toPx()
            val a = 0.32f * (1f - phase) + 0.04f
            drawCircle(Gold.copy(alpha = a), radius = r, center = Offset(x, y))
            drawCircle(Gold.copy(alpha = a + 0.10f), radius = r * 0.55f, center = Offset(x, y))
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Success particle burst                                             */
/* ------------------------------------------------------------------ */

@Composable
fun SuccessBurst(trigger: Boolean, modifier: Modifier = Modifier) {
    if (!trigger) return
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
    }
    Canvas(modifier) {
        val p = progress.value
        if (p <= 0f || p >= 1f) return@Canvas
        val colors = listOf(Green, Gold, Color(0xFF62D6A9), Amber)
        val n = 14
        repeat(n) { i ->
            val angle = (i * (2.0 * PI / n) + 0.4).toFloat()
            val dist = size.minDimension * 0.55f * p
            val cx = center.x + cos(angle) * dist
            val cy = center.y + sin(angle) * dist
            drawCircle(
                colors[i % colors.size].copy(alpha = ((1f - p) * 0.8f).coerceIn(0f, 1f)),
                radius = 2.5.dp.toPx(),
                center = Offset(cx, cy)
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Charts                                                             */
/* ------------------------------------------------------------------ */

/** data: month label, income, expense — bars grow smoothly on first composition. */
@Composable
fun MonthlyBarChart(data: List<Triple<String, Long, Long>>) {
    val max = maxOf(data.maxOfOrNull { maxOf(it.second, it.third) } ?: 1L, 1L)
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        data.forEach { (label, income, expense) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                val incH by animateFloatAsState(
                    (income.toFloat() / max).coerceIn(0.02f, 1f),
                    tween(800, easing = FastOutSlowInEasing), label = "i"
                )
                val expH by animateFloatAsState(
                    (expense.toFloat() / max).coerceIn(0.02f, 1f),
                    tween(800, easing = FastOutSlowInEasing), label = "e"
                )
                Row(
                    Modifier.fillMaxWidth().height(110.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Box(Modifier.weight(1f).fillMaxHeight(incH).clip(RoundedCornerShape(6.dp)).background(Green))
                    Box(Modifier.weight(1f).fillMaxHeight(expH).clip(RoundedCornerShape(6.dp)).background(Red))
                }
                Text(label, fontSize = 10.sp, color = Muted, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

/** Simple animated donut chart for expense shares. segments: (label, fraction). */
@Composable
fun CategoryDonut(segments: List<Pair<String, Float>>, centerLabel: String) {
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(segments) {
        sweep.snapTo(0f)
        sweep.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
    }
    val colors = listOf(Green, Color(0xFF34A77F), Color(0xFF7CC6A5), Amber, Red, Color(0xFF9AA79E))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(110.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(110.dp)) {
                var start = -90f
                segments.forEachIndexed { i, (_, f) ->
                    val a = 360f * f * sweep.value
                    if (a > 0.5f) drawArc(colors[i % colors.size], start, a, false, style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Butt))
                    start += a
                }
            }
            Text(centerLabel, fontSize = 12.sp, color = Muted, fontWeight = FontWeight.SemiBold)
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            segments.forEachIndexed { i, (label, _) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(colors[i % colors.size]))
                    Spacer(Modifier.width(6.dp))
                    Text(label, fontSize = 11.sp, color = Ink, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Budget and goal progress rows                                      */
/* ------------------------------------------------------------------ */

@Composable
fun BudgetRow(category: String, spent: Long, limit: Long, currency: String, animate: Boolean = true) {
    val pct = if (limit > 0) spent.toFloat() / limit else 0f
    val color = when {
        pct >= 1f -> Red
        pct >= 0.8f -> Amber
        else -> Green
    }
    val shown by animateFloatAsState(pct.coerceIn(0f, 1f), tween(700, easing = FastOutSlowInEasing), label = "budget")
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(category, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Spacer(Modifier.weight(1f))
            Text(
                "${displayMoney(spent, currency)} از ${displayMoney(limit, currency)} $currency",
                color = Muted, fontSize = 11.sp
            )
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { if (animate) shown else pct.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
            color = color, trackColor = Track
        )
        Spacer(Modifier.height(4.dp))
        Text(
            when {
                pct >= 1f -> "از بودجه عبور کردی!"
                pct >= 0.8f -> "نزدیک سقف بودجه"
                else -> "در محدوده بودجه · ${displayMoney(limit - spent, currency)} مانده"
            },
            color = color, fontSize = 10.sp, fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun GoalRow(
    goal: Goal,
    currency: String,
    onAddFunds: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val pct = if (goal.target > 0) (goal.saved.toFloat() / goal.target).coerceIn(0f, 1f) else 0f
    val done = goal.target > 0 && goal.saved >= goal.target
    val shown by animateFloatAsState(pct, tween(700, easing = FastOutSlowInEasing), label = "goal")
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Box {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(if (done) Green else GreenLight), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Flag, null, tint = if (done) Color.White else Green, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(goal.title, color = Ink, fontWeight = FontWeight.Bold)
                        Text(
                            "${displayMoney(goal.saved, currency)} از ${displayMoney(goal.target, currency)} $currency",
                            color = Muted, fontSize = 11.sp
                        )
                    }
                    Text(
                        "${(pct * 100).toInt()}%",
                        color = if (done) Green else Muted, fontWeight = FontWeight.Bold, fontSize = 14.sp
                    )
                    if (onDelete != null) IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.DeleteOutline, "حذف هدف", tint = Muted, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { shown },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                    color = if (done) Green else Green.copy(alpha = 0.8f), trackColor = Track
                )
                if (done) {
                    Text(
                        "هدف محقق شد؛ آفرین!",
                        color = Green, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                if (onAddFunds != null && !done) {
                    TextButtonSmall("افزودن پس‌انداز", onAddFunds, Modifier.padding(top = 6.dp))
                }
            }
            SuccessBurst(trigger = done, modifier = Modifier.matchParentSize())
        }
    }
}

@Composable
fun TextButtonSmall(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    androidx.compose.material3.TextButton(onClick = onClick, modifier = modifier, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
        Text(label, color = Green, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

/* ------------------------------------------------------------------ */
/*  Shared building blocks                                             */
/* ------------------------------------------------------------------ */

@Composable
fun MiniTotal(label: String, amount: Long, positive: Boolean, modifier: Modifier, currency: String, animate: Boolean = true) {
    Row(
        modifier.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(.14f)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            if (positive) Icons.Default.TrendingUp else Icons.Default.TrendingDown, null,
            tint = Color.White, modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(label, color = Color.White.copy(.75f), fontSize = 11.sp)
            AnimatedMoneyText(amount, currency, Color.White, 14.sp, FontWeight.SemiBold, animate)
        }
    }
}

@Composable
fun ActionTile(
    title: String, icon: ImageVector, bg: Color, fg: Color,
    click: () -> Unit, modifier: Modifier
) {
    Card(modifier.clickable(onClick = click), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(38.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = fg)
            }
            Spacer(Modifier.width(10.dp))
            Text(title, fontWeight = FontWeight.SemiBold, color = Ink)
        }
    }
}

@Composable
fun EntryRow(entry: MoneyEntry, currency: String, onDelete: (() -> Unit)? = null, onEdit: (() -> Unit)? = null) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier.fillMaxWidth().clickable(enabled = onEdit != null) { onEdit?.invoke() }
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(42.dp).clip(CircleShape).background(if (entry.income) GreenLight else RedLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(if (entry.income) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward, null, tint = if (entry.income) Green else Red)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(entry.title, color = Ink, fontWeight = FontWeight.SemiBold)
                Text("${entry.category} · ${entry.date}", color = Muted, fontSize = 11.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "${if (entry.income) "+" else "−"}${displayMoney(entry.amount, currency)}",
                    color = if (entry.income) Green else Red, fontWeight = FontWeight.Bold, fontSize = 14.sp
                )
                Text(currency, color = Muted, fontSize = 10.sp)
            }
            if (onEdit != null) IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Edit, "ویرایش", tint = Muted, modifier = Modifier.size(18.dp)) }
            if (onDelete != null) IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.DeleteOutline, "حذف", tint = Muted, modifier = Modifier.size(18.dp)) }
        }
    }
}

@Composable
fun EmptyState(title: String, description: String) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 30.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.Inbox, null, tint = Muted, modifier = Modifier.size(42.dp))
        Text(title, color = Ink, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
        Text(description, color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
fun SettingRow(
    title: String, subtitle: String, icon: ImageVector,
    trailing: @Composable () -> Unit
) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Green)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Ink, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = Muted, fontSize = 11.sp)
            }
            trailing()
        }
    }
}
