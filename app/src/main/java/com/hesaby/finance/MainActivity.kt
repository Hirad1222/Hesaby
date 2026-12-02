@file:OptIn(ExperimentalMaterial3Api::class)

package com.hesaby.finance

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import org.json.JSONArray
import org.json.JSONObject
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale

private val Green = Color(0xFF087F5B)
private val GreenLight = Color(0xFFE2F4EC)
private val Ink = Color(0xFF182A24)
private val Muted = Color(0xFF718078)
private val Page = Color(0xFFF5F8F5)
private val Red = Color(0xFFD94B55)
private val DarkBg = Color(0xFF101A16)
private val DarkSurface = Color(0xFF18241E)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HesabyApp() }
    }
}

data class MoneyEntry(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val amount: Long,
    val income: Boolean,
    val category: String,
    val account: String = "حساب اصلی",
    val date: String = todayJalali()
)

/** Jalali (Solar Hijri) date for today, e.g. 1405/09/11. Amounts are always stored in Toman. */
private fun todayJalali(): String {
    val c = Calendar.getInstance()
    val (jy, jm, jd) = gregorianToJalali(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    return "$jy/${jm.toString().padStart(2, '0')}/${jd.toString().padStart(2, '0')}"
}

/** Gregorian to Jalali conversion, verified against the reference calendar for 1900..2100. */
private fun gregorianToJalali(gyIn: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
    val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
    var gy = gyIn
    var jy = if (gy <= 1600) 0 else 979
    gy -= if (gy <= 1600) 621 else 1600
    val gy2 = if (gm > 2) gy + 1 else gy
    var days = 365 * gy + (gy2 + 3) / 4 - (gy2 + 99) / 100 + (gy2 + 399) / 400 - 80 + gd + gdm[gm - 1]
    jy += 33 * (days / 12053)
    days %= 12053
    jy += 4 * (days / 1461)
    days %= 1461
    if (days > 365) {
        jy += (days - 1) / 365
        days = (days - 1) % 365
    }
    val jm = if (days < 186) 1 + days / 31 else 7 + (days - 186) / 30
    val jd = 1 + (if (days < 186) days % 31 else (days - 186) % 30)
    return Triple(jy, jm, jd)
}

/** Parses a JSON array of entries; corrupt records are skipped and duplicate/invalid ids repaired. */
private fun parseEntriesJson(raw: String): List<MoneyEntry> {
    return try {
        val arr = JSONArray(raw)
        val parsed = (0 until arr.length()).mapNotNull { i ->
            runCatching {
                val o = arr.getJSONObject(i)
                MoneyEntry(
                    id = o.optLong("id"),
                    title = o.optString("title"),
                    amount = o.optLong("amount"),
                    income = o.optBoolean("income"),
                    category = o.optString("category"),
                    account = o.optString("account", "حساب اصلی"),
                    date = o.optString("date")
                )
            }.getOrNull()
        }.filter { it.title.isNotBlank() && it.amount > 0 }
        var next = parsed.maxOfOrNull { it.id } ?: 0L
        val used = mutableSetOf<Long>()
        parsed.map { e ->
            var id = e.id
            if (id <= 0L || !used.add(id)) { next += 1L; id = next; used.add(id) }
            e.copy(id = id)
        }
    } catch (_: Exception) { emptyList() }
}

private fun loadEntries(context: Context): MutableList<MoneyEntry> {
    val raw = context.getSharedPreferences("hesaby_data", Context.MODE_PRIVATE).getString("entries", "[]") ?: "[]"
    return parseEntriesJson(raw).toMutableList()
}

private fun entriesJson(entries: List<MoneyEntry>, indent: Int = 0): String {
    val arr = JSONArray()
    entries.forEach { e ->
        arr.put(JSONObject().put("id", e.id).put("title", e.title).put("amount", e.amount).put("income", e.income).put("category", e.category).put("account", e.account).put("date", e.date))
    }
    return if (indent > 0) arr.toString(indent) else arr.toString()
}

private fun saveEntries(context: Context, entries: List<MoneyEntry>) {
    context.getSharedPreferences("hesaby_data", Context.MODE_PRIVATE).edit().putString("entries", entriesJson(entries)).apply()
}

/** Persists app preferences: account list, dark mode and display currency. */
private fun saveMeta(context: Context, accounts: List<String>, dark: Boolean, currency: String) {
    val arr = JSONArray()
    accounts.forEach { arr.put(it) }
    context.getSharedPreferences("hesaby_data", Context.MODE_PRIVATE).edit()
        .putString("accounts", arr.toString())
        .putBoolean("dark", dark)
        .putString("currency", currency)
        .apply()
}

private fun nextId(entries: List<MoneyEntry>): Long = (entries.maxOfOrNull { it.id } ?: 0L) + 1L

private val moneyFormat = DecimalFormat("#,###", DecimalFormatSymbols(Locale.US))
private fun money(n: Long): String = moneyFormat.format(n)
private fun displayMoney(n: Long, currency: String): String = money(if (currency == "ریال") n * 10L else n)

private enum class PageTab(val label: String) { HOME("خانه"), TRANSACTIONS("تراکنش‌ها"), REPORTS("گزارش‌ها"), ACCOUNTS("حساب‌ها"), SETTINGS("تنظیمات") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HesabyApp() {
    val context = LocalContext.current
    val view = LocalView.current
    val prefs = remember { context.getSharedPreferences("hesaby_data", Context.MODE_PRIVATE) }
    val entries = remember { mutableStateListOf<MoneyEntry>().apply { addAll(loadEntries(context)) } }
    var tab by remember { mutableStateOf(PageTab.HOME) }
    var showAdd by remember { mutableStateOf(false) }
    var addIncome by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<MoneyEntry?>(null) }
    var showAccount by remember { mutableStateOf(false) }
    var accountName by remember { mutableStateOf("") }
    var pendingRestore by remember { mutableStateOf(false) }
    var accounts by remember {
        val saved = runCatching {
            val a = JSONArray(prefs.getString("accounts", "[]") ?: "[]")
            (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }
        }.getOrNull().orEmpty()
        mutableStateOf(if (saved.isEmpty()) listOf("حساب اصلی") else saved)
    }
    var dark by remember { mutableStateOf(prefs.getBoolean("dark", false)) }
    var currency by remember { mutableStateOf(prefs.getString("currency", "تومان") ?: "تومان") }
    val incomeTotal = entries.filter { it.income }.sumOf { it.amount }
    val expenseTotal = entries.filter { !it.income }.sumOf { it.amount }
    val net = incomeTotal - expenseTotal
    val totalBalance = net

    LaunchedEffect(dark) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !dark
        window.statusBarColor = if (dark) android.graphics.Color.parseColor("#101A16") else android.graphics.Color.parseColor("#F5F8F5")
        window.navigationBarColor = if (dark) android.graphics.Color.parseColor("#18241E") else android.graphics.Color.parseColor("#F5F8F5")
    }
    LaunchedEffect(accounts, dark, currency) { saveMeta(context, accounts, dark, currency) }
    LaunchedEffect(entries) {
        val missing = entries.map { it.account }.filter { it.isNotBlank() && it !in accounts }
        if (missing.isNotEmpty()) accounts = accounts + missing
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { w -> w.write(entriesJson(entries, 2)) }
            }.isSuccess
            Toast.makeText(context, if (ok) "پشتیبان با موفقیت ذخیره شد" else "ذخیره‌سازی پشتیبان ناموفق بود", Toast.LENGTH_SHORT).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
            val imported = text?.let { parseEntriesJson(it) }.orEmpty()
            if (imported.isNotEmpty()) {
                entries.clear()
                entries.addAll(imported)
                saveEntries(context, entries)
                Toast.makeText(context, "${imported.size} تراکنش از پشتیبان بازیابی شد", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "فایل انتخاب‌شده یک پشتیبان معتبر نیست", Toast.LENGTH_SHORT).show()
            }
        }
    }

    MaterialTheme(colorScheme = if (dark) darkColorScheme(primary = Color(0xFF62D6A9), background = DarkBg, surface = DarkSurface) else lightColorScheme(primary = Green, background = Page, surface = Color.White)) {
        Scaffold(
            containerColor = if (dark) DarkBg else Page,
            topBar = { TopAppBar(title = { Column { Text("حسابی", fontWeight = FontWeight.Bold, color = if (dark) Color.White else Ink); Text("مدیریت مالی هوشمند", fontSize = 11.sp, color = Muted) } }, actions = { IconButton(onClick = { tab = PageTab.SETTINGS }) { Icon(Icons.Default.Settings, "تنظیمات", tint = Green) } }, colors = TopAppBarDefaults.topAppBarColors(containerColor = if (dark) DarkBg else Page)) },
            floatingActionButton = { FloatingActionButton(onClick = { editing = null; addIncome = false; showAdd = true }, containerColor = Green, contentColor = Color.White) { Icon(Icons.Default.Add, "ثبت تراکنش") } },
            bottomBar = { NavigationBar(containerColor = if (dark) DarkSurface else Color.White) {
                PageTab.values().forEach { p -> NavigationBarItem(selected = tab == p, onClick = { tab = p }, icon = { Icon(when(p){PageTab.HOME->Icons.Default.Home;PageTab.TRANSACTIONS->Icons.Default.ReceiptLong;PageTab.REPORTS->Icons.Default.BarChart;PageTab.ACCOUNTS->Icons.Default.AccountBalance;PageTab.SETTINGS->Icons.Default.Settings}, p.label) }, label = { Text(p.label, fontSize = 10.sp) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Green, selectedTextColor = Green, indicatorColor = GreenLight)) }
            } }
        ) { padding ->
            AnimatedContent(tab, modifier = Modifier.padding(padding), label = "screen") { selected ->
                when(selected) {
                    PageTab.HOME -> HomeScreen(incomeTotal, expenseTotal, totalBalance, net, entries, currency, onIncome = { editing = null; addIncome = true; showAdd = true }, onExpense = { editing = null; addIncome = false; showAdd = true }, onAll = { tab = PageTab.TRANSACTIONS })
                    PageTab.TRANSACTIONS -> TransactionsScreen(entries, currency, onDelete = { id -> entries.removeAll { it.id == id }; saveEntries(context, entries) }, onEdit = { e -> editing = e; addIncome = e.income; showAdd = true })
                    PageTab.REPORTS -> ReportsScreen(incomeTotal, expenseTotal, net, currency)
                    PageTab.ACCOUNTS -> AccountsScreen(accounts, entries, currency, onAdd = { showAccount = true })
                    PageTab.SETTINGS -> SettingsScreen(dark, { dark = it }, currency, { currency = it }, onBackup = { exportLauncher.launch("hesaby-backup-${todayJalali().replace("/", "-")}.json") }, onRestore = { pendingRestore = true }, onClear = { entries.clear(); saveEntries(context, entries) })
                }
            }
        }
    }

    if (showAdd) AddEntryDialog(accounts, defaultIncome = addIncome, currency = currency, initial = editing, onDismiss = { showAdd = false; editing = null }, onSave = { entry ->
        if (editing != null) {
            val idx = entries.indexOfFirst { it.id == entry.id }
            if (idx >= 0) entries[idx] = entry
        } else {
            entries.add(0, entry.copy(id = nextId(entries)))
        }
        saveEntries(context, entries)
        showAdd = false
        editing = null
    })
    if (pendingRestore) AlertDialog(onDismissRequest = { pendingRestore = false }, title = { Text("بازیابی پشتیبان") }, text = { Text("همه تراکنش‌های فعلی با محتوای فایل پشتیبان جایگزین می‌شوند. ادامه می‌دهید؟") }, confirmButton = { TextButton(onClick = { pendingRestore = false; importLauncher.launch(arrayOf("application/json", "text/*")) }) { Text("بازیابی", color = Red) } }, dismissButton = { TextButton(onClick = { pendingRestore = false }) { Text("انصراف") } })
    if (showAccount) AlertDialog(onDismissRequest = { showAccount = false }, title = { Text("افزودن حساب") }, text = { OutlinedTextField(accountName, { accountName = it }, label = { Text("نام حساب یا بانک") }, singleLine = true) }, confirmButton = { TextButton(onClick = { val name = accountName.trim(); if (name.isNotBlank() && name !in accounts) accounts = accounts + name; accountName = ""; showAccount = false }) { Text("افزودن") } }, dismissButton = { TextButton(onClick = { showAccount = false }) { Text("لغو") } })
}

@Composable
private fun HomeScreen(income: Long, expense: Long, balance: Long, net: Long, entries: List<MoneyEntry>, currency: String, onIncome: () -> Unit, onExpense: () -> Unit, onAll: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Green), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) { Text("مجموع موجودی محاسبه‌شده", color = Color.White.copy(.8f), fontSize = 13.sp); Spacer(Modifier.weight(1f)); Icon(Icons.Default.Wallet, null, tint = Color.White) }
                Text("${displayMoney(balance, currency)} $currency", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                Text("بر اساس تراکنش‌های ثبت‌شده", color = Color.White.copy(.7f), fontSize = 11.sp)
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MiniTotal("درآمد", income, true, Modifier.weight(1f), currency)
                    MiniTotal("هزینه", expense, false, Modifier.weight(1f), currency)
                }
            }
        } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionTile("ثبت درآمد", Icons.Default.ArrowDownward, GreenLight, Green, onIncome, Modifier.weight(1f))
            ActionTile("ثبت هزینه", Icons.Default.ArrowUpward, Color(0xFFFFE9E9), Red, onExpense, Modifier.weight(1f))
        } }
        item { Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) { Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Text("نتیجه مالی", fontWeight = FontWeight.Bold, color = Ink); Spacer(Modifier.weight(1f)); Text("امروز · ${todayJalali()}", color = Muted, fontSize = 12.sp) }
            ProfitAnimation(net, currency)
        } } }
        item { Row(verticalAlignment = Alignment.CenterVertically) { Text("تراکنش‌های اخیر", fontWeight = FontWeight.Bold, color = Ink); Spacer(Modifier.weight(1f)); TextButton(onClick = onAll) { Text("مشاهده همه") } } }
        if (entries.isEmpty()) item { EmptyState("هنوز تراکنشی ثبت نکردی", "با دکمه‌های بالا اولین درآمد یا هزینه‌ات را اضافه کن.") }
        items(entries.take(5), key = { it.id }) { EntryRow(it, currency) }
        item { Spacer(Modifier.height(70.dp)) }
    }
}

@Composable
private fun MiniTotal(label: String, amount: Long, positive: Boolean, modifier: Modifier, currency: String) {
    Row(modifier.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(.14f)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(if (positive) Icons.Default.TrendingUp else Icons.Default.TrendingDown, null, tint = Color.White, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)); Column { Text(label, color = Color.White.copy(.75f), fontSize = 11.sp); Text(displayMoney(amount, currency), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp) }
    }
}

@Composable
private fun ActionTile(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, bg: Color, fg: Color, click: () -> Unit, modifier: Modifier) {
    Card(modifier.clickable(onClick = click), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) { Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(38.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) { Icon(icon, null, tint = fg) }; Spacer(Modifier.width(10.dp)); Text(title, fontWeight = FontWeight.SemiBold, color = Ink) } }
}

@Composable
private fun ProfitAnimation(net: Long, currency: String) {
    val positive = net > 0
    val negative = net < 0
    val animated by animateFloatAsState(targetValue = if (net == 0L) 0f else 1f, label = "profit")
    val color = if (positive) Green else if (negative) Red else Muted
    Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(64.dp).clip(CircleShape).background(if (positive) GreenLight else if (negative) Color(0xFFFFE9E9) else Color(0xFFF0F2F0)), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(48.dp)) { drawArc(color, -90f, 360f * animated, false, style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)) }
            Icon(if (positive) Icons.Default.Celebration else if (negative) Icons.Default.Savings else Icons.Default.Balance, null, tint = color)
        }
        Spacer(Modifier.width(14.dp)); Column(Modifier.weight(1f)) {
            Text(if (positive) "مازاد درآمد" else if (negative) "بیشتر از درآمد هزینه کردی" else "درآمد و هزینه برابر", color = Muted, fontSize = 12.sp)
            Text("${if (positive) "+" else if (negative) "−" else ""}${displayMoney(kotlin.math.abs(net), currency)} $currency", color = color, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text(if (positive) "آفرین، این روند را ادامه بده!" else if (negative) "نگاهی به هزینه‌ها می‌تواند کمک کند." else "امروز تراز مالی‌ات صفر است.", color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun TransactionsScreen(entries: List<MoneyEntry>, currency: String, onDelete: (Long) -> Unit, onEdit: (MoneyEntry) -> Unit) {
    var filter by remember { mutableStateOf("همه") }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Text("تراکنش‌ها", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(top = 16.dp, bottom = 12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { listOf("همه", "درآمد", "هزینه").forEach { label -> FilterChip(selected = filter == label, onClick = { filter = label }, label = { Text(label) }) } }
        val filtered = entries.filter { filter == "همه" || (filter == "درآمد" && it.income) || (filter == "هزینه" && !it.income) }
        if (filtered.isEmpty()) EmptyState("تراکنشی پیدا نشد", "تراکنش‌های جدید اینجا نمایش داده می‌شوند.") else LazyColumn(contentPadding = PaddingValues(top = 10.dp, bottom = 90.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { items(filtered, key = { it.id }) { EntryRow(it, currency, onDelete = { onDelete(it.id) }, onEdit = { onEdit(it) }) } }
    }
}

@Composable
private fun EntryRow(entry: MoneyEntry, currency: String, onDelete: (() -> Unit)? = null, onEdit: (() -> Unit)? = null) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White), modifier = Modifier.fillMaxWidth().clickable(enabled = onEdit != null) { onEdit?.invoke() }) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(if (entry.income) GreenLight else Color(0xFFFFE9E9)), contentAlignment = Alignment.Center) { Icon(if (entry.income) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward, null, tint = if (entry.income) Green else Red) }
            Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(entry.title, color = Ink, fontWeight = FontWeight.SemiBold); Text("${entry.category} · ${entry.date}", color = Muted, fontSize = 11.sp) }
            Column(horizontalAlignment = Alignment.End) { Text("${if (entry.income) "+" else "−"}${displayMoney(entry.amount, currency)}", color = if (entry.income) Green else Red, fontWeight = FontWeight.Bold, fontSize = 14.sp); Text(currency, color = Muted, fontSize = 10.sp) }
            if (onEdit != null) IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Edit, "ویرایش", tint = Muted, modifier = Modifier.size(18.dp)) }
            if (onDelete != null) IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.DeleteOutline, "حذف", tint = Muted, modifier = Modifier.size(18.dp)) }
        }
    }
}

@Composable
private fun ReportsScreen(income: Long, expense: Long, net: Long, currency: String) {
    LazyColumn(contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 90.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("گزارش مالی", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink) }
        item { Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) { Column(Modifier.padding(18.dp)) {
            Text("جمع کل ثبت‌شده", color = Muted, fontSize = 12.sp); Text("${displayMoney(net, currency)} $currency", color = if (net >= 0) Green else Red, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp)); ReportBar("درآمد", income, maxOf(income, expense, 1), Green, currency); Spacer(Modifier.height(12.dp)); ReportBar("هزینه", expense, maxOf(income, expense, 1), Red, currency)
        } } }
        item { SummaryCard("مجموع درآمد", income, Green, currency) }
        item { SummaryCard("مجموع هزینه", expense, Red, currency) }
        item { SummaryCard("سود / زیان", net, if (net >= 0) Green else Red, currency) }
        item { Text("این گزارش بر اساس تراکنش‌هایی است که در برنامه ثبت کرده‌ای.", color = Muted, fontSize = 12.sp) }
    }
}

@Composable
private fun ReportBar(label: String, amount: Long, max: Long, color: Color, currency: String) {
    Column { Row { Text(label, color = Ink); Spacer(Modifier.weight(1f)); Text(displayMoney(amount, currency), color = color, fontWeight = FontWeight.Bold) }; Spacer(Modifier.height(7.dp)); Box(Modifier.fillMaxWidth().height(9.dp).clip(CircleShape).background(Color(0xFFEFF2EF))) { Box(Modifier.fillMaxWidth((amount.toFloat() / max).coerceIn(0f, 1f)).fillMaxHeight().clip(CircleShape).background(color)) } }
}

@Composable
private fun SummaryCard(title: String, amount: Long, color: Color, currency: String) { Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) { Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Text(title, color = Ink, fontWeight = FontWeight.Medium); Spacer(Modifier.weight(1f)); Text("${displayMoney(amount, currency)} $currency", color = color, fontWeight = FontWeight.Bold) } } }

@Composable
private fun AccountsScreen(accounts: List<String>, entries: List<MoneyEntry>, currency: String, onAdd: () -> Unit) {
    LazyColumn(contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 90.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Row(verticalAlignment = Alignment.CenterVertically) { Text("حساب‌های من", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink); Spacer(Modifier.weight(1f)); Button(onClick = onAdd, colors = ButtonDefaults.buttonColors(containerColor = Green)) { Icon(Icons.Default.Add, null); Text("افزودن") } } }
        items(accounts) { name ->
            val accountIncome = entries.filter { it.account == name && it.income }.sumOf { it.amount }
            val accountExpense = entries.filter { it.account == name && !it.income }.sumOf { it.amount }
            val balance = accountIncome - accountExpense
            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) { Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(GreenLight), contentAlignment = Alignment.Center) { Icon(Icons.Default.AccountBalance, null, tint = Green) }; Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(name, color = Ink, fontWeight = FontWeight.Bold); Text("موجودی محاسبه‌شده", color = Muted, fontSize = 11.sp) }; Text("${displayMoney(balance, currency)} $currency", color = if (balance >= 0) Green else Red, fontWeight = FontWeight.Bold, fontSize = 14.sp) } }
        }
        item { Text("موجودی‌ها بر اساس تراکنش‌های ثبت‌شده محاسبه می‌شوند؛ موجودی اولیه هر حساب در حال حاضر صفر است.", color = Muted, fontSize = 12.sp) }
    }
}

@Composable
private fun SettingsScreen(dark: Boolean, onDark: (Boolean) -> Unit, currency: String, onCurrency: (String) -> Unit, onBackup: () -> Unit, onRestore: () -> Unit, onClear: () -> Unit) {
    var confirmClear by remember { mutableStateOf(false) }
    LazyColumn(contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 90.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("تنظیمات", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink) }
        item { SettingRow("حالت تاریک", "تغییر ظاهر برنامه (ذخیره می‌شود)", Icons.Default.DarkMode) { Switch(dark, onDark) } }
        item { SettingRow("واحد پول", "نمایش تومان یا ریال (ذخیره‌سازی همیشه به تومان)", Icons.Default.CurrencyExchange) { Row { TextButton(onClick = { onCurrency("تومان") }) { Text("تومان", color = if (currency == "تومان") Green else Muted) }; TextButton(onClick = { onCurrency("ریال") }) { Text("ریال", color = if (currency == "ریال") Green else Muted) } } } }
        item { SettingRow("پشتیبان‌گیری", "خروجی JSON از تراکنش‌ها", Icons.Default.Backup) { Button(onClick = onBackup, colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("ذخیره") } } }
        item { SettingRow("بازیابی پشتیبان", "بازگرداندن تراکنش‌ها از فایل JSON", Icons.Default.Restore) { TextButton(onClick = onRestore) { Text("انتخاب فایل", color = Green) } } }
        item { SettingRow("حذف همه تراکنش‌ها", "این کار قابل بازگشت نیست", Icons.Default.DeleteForever) { TextButton(onClick = { confirmClear = true }) { Text("حذف", color = Red) } } }
        item { Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = GreenLight)) { Column(Modifier.padding(16.dp)) { Text("HESABY · نسخه 1.1.0", color = Green, fontWeight = FontWeight.Bold); Text("متن‌باز با مجوز MIT · اطلاعات روی دستگاه شما", color = Green, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)) } } }
    }
    if (confirmClear) AlertDialog(onDismissRequest = { confirmClear = false }, title = { Text("حذف همه اطلاعات؟") }, text = { Text("تمام تراکنش‌های ذخیره‌شده حذف می‌شوند.") }, confirmButton = { TextButton(onClick = { onClear(); confirmClear = false }) { Text("حذف همه", color = Red) } }, dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("انصراف") } })
}

@Composable
private fun SettingRow(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, trailing: @Composable () -> Unit) {
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) { Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, tint = Green); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(title, color = Ink, fontWeight = FontWeight.SemiBold); Text(subtitle, color = Muted, fontSize = 11.sp) }; trailing() } }
}

@Composable
private fun AddEntryDialog(accounts: List<String>, defaultIncome: Boolean, currency: String, initial: MoneyEntry? = null, onDismiss: () -> Unit, onSave: (MoneyEntry) -> Unit) {
    var income by remember { mutableStateOf(initial?.income ?: defaultIncome) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var amount by remember { mutableStateOf(initial?.amount?.takeIf { it > 0 }?.toString() ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: if (income) "حقوق" else "خرید") }
    var account by remember { mutableStateOf(initial?.account ?: (accounts.firstOrNull() ?: "حساب اصلی")) }
    var error by remember { mutableStateOf("") }
    val categories = if (income) listOf("حقوق", "فروش", "هدیه", "سود بانکی", "یارانه", "سایر درآمد") else listOf("خرید", "خوراک", "قبض", "حمل‌ونقل", "آموزش", "درمان", "قسط وام", "هزینه دولتی", "سایر هزینه")
    LaunchedEffect(income) { if (category !in categories) category = categories.first() }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (initial != null) "ویرایش تراکنش" else if (income) "ثبت درآمد" else "ثبت هزینه", fontWeight = FontWeight.Bold) }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { FilterChip(selected = income, onClick = { income = true }, label = { Text("درآمد") }); FilterChip(selected = !income, onClick = { income = false }, label = { Text("هزینه") }) }
            OutlinedTextField(title, { title = it }, label = { Text("عنوان") }, singleLine = true)
            OutlinedTextField(amount, { amount = it.filter { c -> c.isDigit() } }, label = { Text("مبلغ (تومان)") }, singleLine = true, supportingText = { Text("مبالغ همیشه به تومان ذخیره می‌شوند", fontSize = 10.sp) })
            var catExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = it }) { OutlinedTextField(category, {}, readOnly = true, label = { Text("دسته‌بندی") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(catExpanded) }, modifier = Modifier.menuAnchor().fillMaxWidth()); ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) { categories.forEach { c -> DropdownMenuItem(text = { Text(c) }, onClick = { category = c; catExpanded = false }) } } }
            var accExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(expanded = accExpanded, onExpandedChange = { accExpanded = it }) { OutlinedTextField(account, {}, readOnly = true, label = { Text("حساب") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(accExpanded) }, modifier = Modifier.menuAnchor().fillMaxWidth()); ExposedDropdownMenu(expanded = accExpanded, onDismissRequest = { accExpanded = false }) { accounts.forEach { a -> DropdownMenuItem(text = { Text(a) }, onClick = { account = a; accExpanded = false }) } } }
            if (error.isNotBlank()) Text(error, color = Red, fontSize = 12.sp)
        }
    }, confirmButton = { Button(onClick = {
        val n = amount.toLongOrNull()
        when {
            title.isBlank() -> error = "عنوان را وارد کن"
            n == null || n <= 0 -> error = "مبلغ معتبر وارد کن"
            else -> onSave(if (initial != null) initial.copy(title = title.trim(), amount = n, income = income, category = category, account = account) else MoneyEntry(title = title.trim(), amount = n, income = income, category = category, account = account))
        }
    }, colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text(if (initial != null) "ذخیره تغییرات" else "ثبت") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("لغو") } })
}

@Composable
private fun EmptyState(title: String, description: String) { Column(Modifier.fillMaxWidth().padding(vertical = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.Inbox, null, tint = Muted, modifier = Modifier.size(42.dp)); Text(title, color = Ink, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp)); Text(description, color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp)) } }
