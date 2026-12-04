@file:OptIn(ExperimentalMaterial3Api::class)

package com.hesaby.finance

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas

/* ------------------------------------------------------------------ */
/*  Transaction filtering                                              */
/* ------------------------------------------------------------------ */

data class TxFilter(
    val query: String = "",
    val type: String = "همه",
    val category: String = "همه دسته‌ها",
    val account: String = "همه حساب‌ها",
    val month: String = "همه زمان‌ها",
    val minAmount: Long? = null,
    val maxAmount: Long? = null
)

fun applyTxFilter(entries: List<MoneyEntry>, f: TxFilter, monthKeys: List<String>): List<MoneyEntry> {
    val q = normalizeDigits(f.query).trim()
    return entries.filter { e ->
        (f.type == "همه" || ((f.type == "درآمد") == e.income)) &&
            (f.category == "همه دسته‌ها" || e.category == f.category) &&
            (f.account == "همه حساب‌ها" || e.account == f.account) &&
            (monthKeys.isEmpty() || monthKey(e.date) in monthKeys) &&
            (f.minAmount == null || e.amount >= f.minAmount) &&
            (f.maxAmount == null || e.amount <= f.maxAmount) &&
            (q.isBlank() || e.title.contains(q) || e.category.contains(q) || e.account.contains(q))
    }
}

@Composable
fun FilterDropdown(label: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            selected, {}, readOnly = true, label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(), singleLine = true
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { o ->
                DropdownMenuItem(text = { Text(o) }, onClick = { onSelect(o); expanded = false })
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Home                                                               */
/* ------------------------------------------------------------------ */

val quickAddCategories = listOf("خوراک", "خرید", "قبض", "حمل‌ونقل")

@Composable
fun HomeScreen(
    income: Long, expense: Long, balance: Long, net: Long,
    entries: List<MoneyEntry>, currency: String, animationsOn: Boolean,
    budgets: Map<String, Long>, monthExpenseByCategory: Map<String, Long>,
    goals: List<Goal>, dueReminders: List<Reminder>,
    onIncome: () -> Unit, onExpense: () -> Unit, onAll: () -> Unit,
    onQuickAdd: (String) -> Unit,
    onManageBudgets: () -> Unit,
    onManageReminders: () -> Unit,
    onRecordReminder: (Reminder) -> Unit,
    onSnoozeReminder: (Reminder) -> Unit,
    onManageGoals: () -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Box(Modifier.fillMaxWidth()) {
                Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Green), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("مجموع موجودی محاسبه‌شده", color = Color.White.copy(.8f), fontSize = 13.sp)
                            Spacer(Modifier.weight(1f))
                            Icon(Icons.Default.Wallet, null, tint = Color.White)
                        }
                        AnimatedMoneyText(balance, currency, Color.White, 29.sp, animate = animationsOn, modifier = Modifier.padding(top = 8.dp))
                        Text("بر اساس تراکنش‌های ثبت‌شده", color = Color.White.copy(.7f), fontSize = 11.sp)
                        Spacer(Modifier.height(20.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MiniTotal("درآمد", income, true, Modifier.weight(1f), currency, animationsOn)
                            MiniTotal("هزینه", expense, false, Modifier.weight(1f), currency, animationsOn)
                        }
                    }
                }
                FloatingCoins(animationsOn, Modifier.matchParentSize())
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("ثبت سریع هزینه", fontWeight = FontWeight.Bold, color = Ink, fontSize = 14.sp)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    quickAddCategories.forEach { c ->
                        FilterChip(selected = false, onClick = { onQuickAdd(c) }, label = { Text(c) })
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ActionTile("ثبت درآمد", Icons.Default.ArrowDownward, GreenLight, Green, onIncome, Modifier.weight(1f))
                ActionTile("ثبت هزینه", Icons.Default.ArrowUpward, RedLight, Red, onExpense, Modifier.weight(1f))
            }
        }
        if (dueReminders.isNotEmpty()) item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF6E5))) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Notifications, null, tint = Amber)
                        Spacer(Modifier.width(8.dp))
                        Text("یادآورهای سررسیده", fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(Modifier.weight(1f))
                        TextButtonSmall("مدیریت یادآورها", onManageReminders)
                    }
                    dueReminders.forEach { r ->
                        Column(Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (r.income) Icons.Default.TrendingUp else Icons.Default.TrendingDown, null, tint = if (r.income) Green else Red, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(r.title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text("${r.category} · ${displayMoney(r.amount, currency)} $currency · ${r.interval.label}", color = Muted, fontSize = 11.sp)
                                }
                                TextButtonSmall("ثبت", { onRecordReminder(r) })
                                TextButtonSmall("بعداً", { onSnoozeReminder(r) })
                            }
                        }
                    }
                }
            }
        }
        if (budgets.isNotEmpty()) item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Payments, null, tint = Green)
                        Spacer(Modifier.width(8.dp))
                        Text("بودجه‌های این ماه", fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(Modifier.weight(1f))
                        TextButtonSmall("مدیریت", onManageBudgets)
                    }
                    val top = budgets.entries
                        .map { it.key to ((monthExpenseByCategory[it.key] ?: 0L).toFloat() / it.value) }
                        .sortedByDescending { it.second }
                        .take(3)
                    top.forEach { (cat, _) ->
                        BudgetRow(cat, monthExpenseByCategory[cat] ?: 0L, budgets[cat] ?: 1L, currency, animationsOn)
                    }
                }
            }
        }
        if (goals.isNotEmpty()) item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Flag, null, tint = Green)
                        Spacer(Modifier.width(8.dp))
                        Text("اهداف مالی", fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(Modifier.weight(1f))
                        TextButtonSmall("مدیریت اهداف", onManageGoals)
                    }
                    goals.take(2).forEach { GoalRow(it, currency) }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("نتیجه مالی", fontWeight = FontWeight.Bold, color = Ink)
                        Spacer(Modifier.weight(1f))
                        Text("امروز · ${todayJalali()}", color = Muted, fontSize = 12.sp)
                    }
                    ProfitAnimation(net, currency, animationsOn)
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("تراکنش‌های اخیر", fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onAll) { Text("مشاهده همه") }
            }
        }
        if (entries.isEmpty()) item { EmptyState("هنوز تراکنشی ثبت نکردی", "با دکمه‌های بالا اولین درآمد یا هزینه‌ات را اضافه کن.") }
        items(entries.take(5), key = { it.id }) { EntryRow(it, currency) }
        item { Spacer(Modifier.height(70.dp)) }
    }
}

@Composable
private fun ProfitAnimation(net: Long, currency: String, animationsOn: Boolean) {
    val positive = net > 0
    val negative = net < 0
    val animated by animateFloatAsState(targetValue = if (net == 0L) 0f else 1f, label = "profit")
    val color = if (positive) Green else if (negative) Red else Muted
    Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(if (positive) GreenLight else if (negative) RedLight else Color(0xFFF0F2F0)), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(48.dp)) { drawArc(color, -90f, 360f * animated, false, style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)) }
            Icon(if (positive) Icons.Default.Celebration else if (negative) Icons.Default.Savings else Icons.Default.Balance, null, tint = color)
            SuccessBurst(trigger = animationsOn && positive, modifier = Modifier.matchParentSize())
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(if (positive) "مازاد درآمد" else if (negative) "بیشتر از درآمد هزینه کردی" else "درآمد و هزینه برابر", color = Muted, fontSize = 12.sp)
            AnimatedMoneyText(net, currency, color, 22.sp, animate = animationsOn, prefix = if (positive) "+" else if (negative) "−" else "")
            Text(if (positive) "آفرین، این روند را ادامه بده!" else if (negative) "نگاهی به هزینه‌ها می‌تواند کمک کند." else "امروز تراز مالی‌ات صفر است.", color = Muted, fontSize = 11.sp)
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Transactions (search + filters)                                    */
/* ------------------------------------------------------------------ */

@Composable
fun TransactionsScreen(
    entries: List<MoneyEntry>, accounts: List<String>, currency: String,
    onDelete: (MoneyEntry) -> Unit, onEdit: (MoneyEntry) -> Unit
) {
    var filter by remember { mutableStateOf(TxFilter()) }
    var showAdvanced by remember { mutableStateOf(false) }
    val monthOptions = remember {
        val keys = recentMonthKeys(2)
        listOf(
            "همه زمان‌ها" to emptyList(),
            "این ماه" to listOf(keys[0]),
            "ماه گذشته" to listOf(keys[1]),
            "۳ ماه اخیر" to keys
        )
    }
    val categories = entries.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
    val activeKeys = monthOptions.firstOrNull { it.first == filter.month }?.second ?: emptyList()
    val filtered = applyTxFilter(entries, filter, activeKeys)
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text("تراکنش‌ها", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(top = 16.dp, bottom = 12.dp))
        OutlinedTextField(
            filter.query, { filter = filter.copy(query = it) },
            label = { Text("جست‌وجو در عنوان، دسته یا حساب") },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = Muted) },
            trailingIcon = { if (filter.query.isNotBlank()) IconButton(onClick = { filter = filter.copy(query = "") }) { Icon(Icons.Default.Close, "پاک کردن", tint = Muted) } },
            singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("همه", "درآمد", "هزینه").forEach { label ->
                FilterChip(selected = filter.type == label, onClick = { filter = filter.copy(type = label) }, label = { Text(label) })
            }
            FilterChip(selected = showAdvanced, onClick = { showAdvanced = !showAdvanced }, label = { Text("فیلتر بیشتر") }, leadingIcon = { Icon(Icons.Default.FilterList, null, modifier = Modifier.size(16.dp)) })
        }
        AnimatedVisibility(visible = showAdvanced) {
            Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterDropdown("دسته‌بندی", listOf("همه دسته‌ها") + categories, filter.category, { filter = filter.copy(category = it) })
                FilterDropdown("حساب / بانک", listOf("همه حساب‌ها") + accounts, filter.account, { filter = filter.copy(account = it) })
                FilterDropdown("بازه زمانی", monthOptions.map { it.first }, filter.month, { filter = filter.copy(month = it) })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        filter.minAmount?.toString() ?: "", {
                            filter = filter.copy(minAmount = parseAmount(it))
                        },
                        label = { Text("حداقل مبلغ") }, singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        filter.maxAmount?.toString() ?: "", {
                            filter = filter.copy(maxAmount = parseAmount(it))
                        },
                        label = { Text("حداکثر مبلغ") }, singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        Text("${filtered.size} تراکنش یافت شد", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp))
        if (filtered.isEmpty()) {
            EmptyState("تراکنشی پیدا نشد", "عبارت جست‌وجو یا فیلترها را تغییر بده.")
        } else {
            LazyColumn(contentPadding = PaddingValues(top = 10.dp, bottom = 90.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filtered, key = { it.id }) { e ->
                    EntryRow(e, currency, onDelete = { onDelete(e) }, onEdit = { onEdit(e) })
                }
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Reports (charts + budgets + goals)                                 */
/* ------------------------------------------------------------------ */

@Composable
fun ReportsScreen(
    income: Long, expense: Long, net: Long, entries: List<MoneyEntry>,
    currency: String, animationsOn: Boolean,
    budgets: Map<String, Long>, monthExpenseByCategory: Map<String, Long>,
    goals: List<Goal>,
    onAddBudget: () -> Unit, onDeleteBudget: (String) -> Unit,
    onAddGoal: () -> Unit, onAddGoalFunds: (Goal) -> Unit, onDeleteGoal: (Goal) -> Unit
) {
    val monthly = recentMonthKeys(6).reversed().map { k ->
        Triple(
            jalaliMonthName("$k/01"),
            entries.filter { monthKey(it.date) == k && it.income }.sumOf { it.amount },
            entries.filter { monthKey(it.date) == k && !it.income }.sumOf { it.amount }
        )
    }
    val donut = run {
        val byCat = entries.filter { !it.income && it.category.isNotBlank() }
            .groupBy { it.category }.mapValues { v -> v.value.sumOf { it.amount } }
            .filterValues { it > 0 }
        val total = byCat.values.sum()
        if (total <= 0) emptyList() else {
            val top = byCat.entries.sortedByDescending { it.value }.take(5)
            val others = byCat.entries.sortedByDescending { it.value }.drop(5).sumOf { it.value }
            top.map { it.key to it.value.toFloat() / total } +
                if (others > 0) listOf("سایر" to others.toFloat() / total) else emptyList()
        }
    }
    LazyColumn(contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 90.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("گزارش مالی", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink) }
        item {
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(18.dp)) {
                    Text("جمع کل ثبت‌شده", color = Muted, fontSize = 12.sp)
                    AnimatedMoneyText(net, currency, if (net >= 0) Green else Red, 26.sp, animate = animationsOn)
                    Spacer(Modifier.height(16.dp))
                    ReportBar("درآمد", income, maxOf(income, expense, 1), Green, currency)
                    Spacer(Modifier.height(12.dp))
                    ReportBar("هزینه", expense, maxOf(income, expense, 1), Red, currency)
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("درآمد و هزینه در ۶ ماه گذشته", fontWeight = FontWeight.Bold, color = Ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(9.dp).clip(CircleShape).background(Green)); Spacer(Modifier.width(5.dp)); Text("درآمد", fontSize = 11.sp, color = Muted) }
                        Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(9.dp).clip(CircleShape).background(Red)); Spacer(Modifier.width(5.dp)); Text("هزینه", fontSize = 11.sp, color = Muted) }
                    }
                    MonthlyBarChart(monthly)
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("هزینه‌ها بر اساس دسته‌بندی", fontWeight = FontWeight.Bold, color = Ink)
                    if (donut.isEmpty()) Text("هنوز هزینه‌ای ثبت نشده است.", color = Muted, fontSize = 12.sp)
                    else CategoryDonut(donut, "هزینه‌ها")
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("بودجه‌بندی ماهانه", fontWeight = FontWeight.Bold, color = Ink)
                            Text("سقف هزینه برای هر دسته در ماه جاری", color = Muted, fontSize = 11.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        Button(onClick = onAddBudget, colors = ButtonDefaults.buttonColors(containerColor = Green)) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("بودجه جدید")
                        }
                    }
                    if (budgets.isEmpty()) Text("هنوز بودجه‌ای تعیین نکردی؛ با «بودجه جدید» شروع کن.", color = Muted, fontSize = 12.sp)
                    budgets.forEach { (cat, limit) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { BudgetRow(cat, monthExpenseByCategory[cat] ?: 0L, limit, currency, animationsOn) }
                            IconButton(onClick = { onDeleteBudget(cat) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.DeleteOutline, "حذف بودجه", tint = Muted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
        item {
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("اهداف مالی", fontWeight = FontWeight.Bold, color = Ink)
                            Text("پس‌انداز هدف‌دار با نمایش درصد پیشرفت", color = Muted, fontSize = 11.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        Button(onClick = onAddGoal, colors = ButtonDefaults.buttonColors(containerColor = Green)) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("هدف جدید")
                        }
                    }
                    if (goals.isEmpty()) Text("هنوز هدفی نساخته‌ای؛ مثلاً «خرید لپ‌تاپ» یا «سفر».", color = Muted, fontSize = 12.sp)
                    goals.forEach { g ->
                        GoalRow(g, currency, onAddFunds = { onAddGoalFunds(g) }, onDelete = { onDeleteGoal(g) })
                    }
                }
            }
        }
        item { Text("این گزارش بر اساس تراکنش‌هایی است که در برنامه ثبت کرده‌ای.", color = Muted, fontSize = 12.sp) }
    }
}

@Composable
private fun ReportBar(label: String, amount: Long, max: Long, color: Color, currency: String) {
    val frac by animateFloatAsState((amount.toFloat() / max).coerceIn(0f, 1f), tween(700, easing = FastOutSlowInEasing), label = "bar")
    Column {
        Row {
            Text(label, color = Ink)
            Spacer(Modifier.weight(1f))
            Text(displayMoney(amount, currency), color = color, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(7.dp))
        Box(Modifier.fillMaxWidth().height(9.dp).clip(CircleShape).background(Track)) {
            Box(Modifier.fillMaxWidth(frac).fillMaxHeight().clip(CircleShape).background(color))
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Accounts + bank cards                                              */
/* ------------------------------------------------------------------ */

@Composable
fun AccountsScreen(
    accounts: List<String>, entries: List<MoneyEntry>, currency: String,
    cards: List<BankCard>,
    onAdd: () -> Unit, onDeleteAccount: (String) -> Unit,
    onAddCard: () -> Unit, onDeleteCard: (BankCard) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 90.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("حساب‌های من", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.weight(1f))
                Button(onClick = onAdd, colors = ButtonDefaults.buttonColors(containerColor = Green)) {
                    Icon(Icons.Default.Add, null); Text("افزودن")
                }
            }
        }
        items(accounts.size) { idx ->
            val name = accounts[idx]
            val accountIncome = entries.filter { it.account == name && it.income }.sumOf { it.amount }
            val accountExpense = entries.filter { it.account == name && !it.income }.sumOf { it.amount }
            val balance = accountIncome - accountExpense
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(GreenLight), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.AccountBalance, null, tint = Green)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, color = Ink, fontWeight = FontWeight.Bold)
                        Text("${entries.count { it.account == name }} تراکنش · موجودی محاسبه‌شده", color = Muted, fontSize = 11.sp)
                    }
                    Text("${displayMoney(balance, currency)} $currency", color = if (balance >= 0) Green else Red, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    IconButton(onClick = { onDeleteAccount(name) }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Default.DeleteOutline, "حذف حساب", tint = Muted, modifier = Modifier.size(19.dp))
                    }
                }
            }
        }
        item { Text("موجودی‌ها بر اساس تراکنش‌های ثبت‌شده محاسبه می‌شوند؛ موجودی اولیه هر حساب در حال حاضر صفر است.", color = Muted, fontSize = 12.sp) }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                Text("کارت‌های بانکی", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                Spacer(Modifier.weight(1f))
                Button(onClick = onAddCard, colors = ButtonDefaults.buttonColors(containerColor = Green)) {
                    Icon(Icons.Default.CreditCard, null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("افزودن کارت")
                }
            }
        }
        if (cards.isEmpty()) item { Text("شماره کارت و نام صاحب کارت را ثبت کن؛ بانک به‌صورت خودکار از روی شماره کارت شناسایی می‌شود.", color = Muted, fontSize = 12.sp) }
        items(cards) { card -> BankCardRow(card, onDeleteCard) }
        item { Text("فقط ۴ رقم آخر کارت ذخیره می‌شود و شماره کارت در همه‌جا به‌صورت ماسک‌شده نمایش داده می‌شود. هیچ‌گاه CVV2، تاریخ انقضا، رمز یا کد یک‌بارمصرف دریافت نمی‌شود.", color = Muted, fontSize = 11.sp) }
        item { Spacer(Modifier.height(6.dp)) }
    }
}

@Composable
private fun BankCardRow(card: BankCard, onDeleteCard: (BankCard) -> Unit) {
    val color = BankDb.lookup(card.bin)?.color ?: Color(0xFF9AA79E)
    Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(color), contentAlignment = Alignment.Center) {
                Text(if (card.bank.startsWith("بانک ")) card.bank.drop(5).take(1) else card.bank.take(1), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(card.bank, color = Ink, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Default.CreditCard, null, tint = Muted, modifier = Modifier.size(15.dp))
                }
                Text(card.holder.ifBlank { "نام صاحب کارت ثبت نشده" }, color = Muted, fontSize = 12.sp)
                Text(BankDb.mask(card.last4), color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
            IconButton(onClick = { onDeleteCard(card) }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.DeleteOutline, "حذف کارت", tint = Muted, modifier = Modifier.size(19.dp))
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Settings                                                           */
/* ------------------------------------------------------------------ */

@Composable
fun SettingsScreen(
    dark: Boolean, onDark: (Boolean) -> Unit,
    currency: String, onCurrency: (String) -> Unit,
    animationsOn: Boolean, onAnimations: (Boolean) -> Unit,
    onBackup: () -> Unit, onRestoreFile: () -> Unit,
    hasAutoBackup: Boolean, onRestoreAuto: () -> Unit,
    onClearAll: () -> Unit
) {
    var confirmClear by remember { mutableStateOf(false) }
    LazyColumn(contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 90.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("تنظیمات", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink) }
        item { SettingRow("حالت تاریک", "تغییر ظاهر برنامه (ذخیره می‌شود)", Icons.Default.DarkMode) { Switch(checked = dark, onCheckedChange = onDark) } }
        item { SettingRow("واحد پول", "نمایش تومان یا ریال (ذخیره‌سازی همیشه به تومان)", Icons.Default.CurrencyExchange) { Row { TextButton(onClick = { onCurrency("تومان") }) { Text("تومان", color = if (currency == "تومان") Green else Muted) }; TextButton(onClick = { onCurrency("ریال") }) { Text("ریال", color = if (currency == "ریال") Green else Muted) } } } }
        item { SettingRow("انیمیشن‌ها", "شمارنده‌های متحرک، سکه‌ها و افکت‌های موفقیت", Icons.Default.Animation) { Switch(checked = animationsOn, onCheckedChange = onAnimations) } }
        item { SettingRow("پشتیبان‌گیری کامل", "خروجی JSON از تراکنش‌ها، حساب‌ها، بودجه‌ها، اهداف، یادآورها و کارت‌ها", Icons.Default.Backup) { Button(onClick = onBackup, colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("ذخیره") } } }
        item { SettingRow("بازیابی از فایل", "بازگرداندن اطلاعات از فایل پشتیبان JSON", Icons.Default.Restore) { TextButton(onClick = onRestoreFile) { Text("انتخاب فایل", color = Green) } } }
        if (hasAutoBackup) item { SettingRow("پشتیبان خودکار", "آخرین نسخه ذخیره‌شده در حافظه داخلی برنامه", Icons.Default.CloudSync) { TextButton(onClick = onRestoreAuto) { Text("بازیابی", color = Green) } } }
        item { SettingRow("حذف همه اطلاعات", "تراکنش‌ها، بودجه‌ها، اهداف، یادآورها و کارت‌ها پاک می‌شوند", Icons.Default.DeleteForever) { TextButton(onClick = { confirmClear = true }) { Text("حذف", color = Red) } } }
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = GreenLight)) {
                Column(Modifier.padding(16.dp)) {
                    Text("حسابی (HESABY) · نسخه 1.0.0", color = Green, fontWeight = FontWeight.Bold)
                    Text("دستیار هوشمند مدیریت مالی شخصی شما؛ ثبت سریع درآمد و هزینه، مدیریت حساب‌ها و کارت‌های بانکی، بودجه‌بندی ماهانه، اهداف مالی، یادآورها و گزارش‌های تصویری. همه اطلاعات فقط روی همین دستگاه ذخیره می‌شود و هیچ‌گاه به جایی ارسال نمی‌شود.", color = Green, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("حذف همه اطلاعات؟") },
            text = { Text("تمام تراکنش‌ها، بودجه‌ها، اهداف، یادآورها و کارت‌های ذخیره‌شده حذف می‌شوند. این کار قابل بازگشت نیست؛ قبل از حذف می‌توانی پشتیبان بگیری.") },
            confirmButton = { TextButton(onClick = { confirmClear = false; onClearAll() }) { Text("حذف همه", color = Red) } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("انصراف") } }
        )
    }
}
