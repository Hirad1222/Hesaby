@file:OptIn(ExperimentalMaterial3Api::class)

package com.hesaby.finance

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch
import java.io.File

private enum class PageTab(val label: String) { HOME("خانه"), TRANSACTIONS("تراکنش‌ها"), REPORTS("گزارش‌ها"), ACCOUNTS("حساب‌ها"), SETTINGS("تنظیمات") }

/** Prefilled values when the add dialog is opened from quick actions or reminders. */
data class EntryPrefill(
    val income: Boolean = false,
    val category: String? = null,
    val title: String? = null,
    val amount: Long? = null,
    val reminderId: Long? = null
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HesabyApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HesabyApp() {
    val context = LocalContext.current
    val view = LocalView.current
    val boot = remember { loadAppState(context) }

    val entries = remember { mutableStateListOf<MoneyEntry>().apply { addAll(boot.entries) } }
    val budgets = remember { mutableStateMapOf<String, Long>().apply { putAll(boot.budgets) } }
    val goals = remember { mutableStateListOf<Goal>().apply { addAll(boot.goals) } }
    val reminders = remember { mutableStateListOf<Reminder>().apply { addAll(boot.reminders) } }
    val cards = remember { mutableStateListOf<BankCard>().apply { addAll(boot.cards) } }

    var accounts by remember { mutableStateOf(boot.accounts) }
    var dark by remember { mutableStateOf(boot.dark) }
    var currency by remember { mutableStateOf(boot.currency) }
    var animationsOn by remember { mutableStateOf(boot.animations) }

    var tab by remember { mutableStateOf(PageTab.HOME) }
    var showAdd by remember { mutableStateOf(false) }
    var addIncome by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<MoneyEntry?>(null) }
    var prefill by remember { mutableStateOf<EntryPrefill?>(null) }
    var showAccount by remember { mutableStateOf(false) }
    var deleteAccount by remember { mutableStateOf<String?>(null) }
    var showCard by remember { mutableStateOf(false) }
    var deleteCard by remember { mutableStateOf<BankCard?>(null) }
    var showBudget by remember { mutableStateOf(false) }
    var showGoal by remember { mutableStateOf(false) }
    var goalFunds by remember { mutableStateOf<Goal?>(null) }
    var deleteGoal by remember { mutableStateOf<Goal?>(null) }
    var showReminderManager by remember { mutableStateOf(false) }
    var showAddReminder by remember { mutableStateOf(false) }
    var pendingRestoreFile by remember { mutableStateOf(false) }
    var restoreData by remember { mutableStateOf<BackupData?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val incomeTotal = entries.filter { it.income }.sumOf { it.amount }
    val expenseTotal = entries.filter { !it.income }.sumOf { it.amount }
    val net = incomeTotal - expenseTotal
    val totalBalance = net
    val curMonth = currentMonthKey()
    val monthExpenseByCategory = entries
        .filter { !it.income && monthKey(it.date) == curMonth }
        .groupBy { it.category }
        .mapValues { v -> v.value.sumOf { it.amount } }
    val dow = todayDow()
    val dueReminders = reminders.filter { isReminderDue(it, todayJalali(), dow) }
    val hasAutoBackup = File(context.filesDir, AUTO_BACKUP_FILE).exists()

    fun commit() {
        saveAll(context, entries.toList(), accounts, dark, currency, animationsOn, budgets, goals.toList(), reminders.toList(), cards.toList())
    }

    fun deleteEntryWithUndo(entry: MoneyEntry) {
        val idx = entries.indexOfFirst { it.id == entry.id }
        if (idx < 0) return
        entries.removeAt(idx)
        commit()
        scope.launch {
            val result = snackbarHostState.showSnackbar("تراکنش حذف شد", actionLabel = "بازگردانی", duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed && entries.none { it.id == entry.id }) {
                entries.add(idx.coerceAtMost(entries.size), entry)
                commit()
            }
        }
    }

    fun applyRestore(b: BackupData) {
        entries.clear()
        entries.addAll(b.entries)
        b.accounts?.let { if (it.isNotEmpty()) accounts = it }
        b.budgets?.let { budgets.clear(); budgets.putAll(it) }
        b.goals?.let { goals.clear(); goals.addAll(it) }
        b.reminders?.let { reminders.clear(); reminders.addAll(it) }
        b.cards?.let { cards.clear(); cards.addAll(it) }
        b.dark?.let { dark = it }
        b.currency?.let { currency = it }
        b.animations?.let { animationsOn = it }
        commit()
        restoreData = null
        Toast.makeText(context, "بازیابی کامل شد", Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(dark) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !dark
        @Suppress("DEPRECATION")
        window.statusBarColor = if (dark) android.graphics.Color.parseColor("#101A16") else android.graphics.Color.parseColor("#F5F8F5")
        @Suppress("DEPRECATION")
        window.navigationBarColor = if (dark) android.graphics.Color.parseColor("#18241E") else android.graphics.Color.parseColor("#F5F8F5")
    }

    LaunchedEffect(Unit) {
        val missing = entries.map { it.account }.filter { it.isNotBlank() && it !in accounts }
        if (missing.isNotEmpty()) accounts = accounts + missing
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val ok = runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { w ->
                    w.write(backupJsonV2(entries.toList(), accounts, budgets, goals.toList(), reminders.toList(), cards.toList(), dark, currency, animationsOn))
                }
            }.isSuccess
            Toast.makeText(context, if (ok) "پشتیبان کامل با موفقیت ذخیره شد" else "ذخیره‌سازی پشتیبان ناموفق بود", Toast.LENGTH_SHORT).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } }.getOrNull()
            val parsed = text?.let { parseBackup(it) }
            if (parsed != null && (parsed.entries.isNotEmpty() || parsed.accounts != null || parsed.budgets != null)) {
                restoreData = parsed
            } else {
                Toast.makeText(context, "فایل انتخاب‌شده یک پشتیبان معتبر نیست", Toast.LENGTH_SHORT).show()
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = if (dark) darkColorScheme(primary = Color(0xFF62D6A9), background = DarkBg, surface = DarkSurface)
            else lightColorScheme(primary = Green, background = Page, surface = Color.White)
        ) {
            Scaffold(
                containerColor = if (dark) DarkBg else Page,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text("حسابی", fontWeight = FontWeight.Bold, color = if (dark) Color.White else Ink)
                                Text("مدیریت مالی هوشمند", fontSize = 11.sp, color = Muted)
                            }
                        },
                        actions = { IconButton(onClick = { tab = PageTab.SETTINGS }) { Icon(Icons.Default.Settings, "تنظیمات", tint = Green) } },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = if (dark) DarkBg else Page)
                    )
                },
                floatingActionButton = {
                    FloatingActionButton(onClick = { editing = null; prefill = null; addIncome = false; showAdd = true }, containerColor = Green, contentColor = Color.White) {
                        Icon(Icons.Default.Add, "ثبت تراکنش")
                    }
                },
                bottomBar = {
                    NavigationBar(containerColor = if (dark) DarkSurface else Color.White) {
                        PageTab.values().forEach { p ->
                            NavigationBarItem(
                                selected = tab == p, onClick = { tab = p },
                                icon = { Icon(when (p) { PageTab.HOME -> Icons.Default.Home; PageTab.TRANSACTIONS -> Icons.Default.ReceiptLong; PageTab.REPORTS -> Icons.Default.BarChart; PageTab.ACCOUNTS -> Icons.Default.AccountBalance; PageTab.SETTINGS -> Icons.Default.Settings }, p.label) },
                                label = { Text(p.label, fontSize = 10.sp) },
                                colors = NavigationBarItemDefaults.colors(selectedIconColor = Green, selectedTextColor = Green, indicatorColor = GreenLight)
                            )
                        }
                    }
                }
            ) { padding ->
                AnimatedContent(tab, modifier = Modifier.padding(padding), label = "screen") { selected ->
                    when (selected) {
                        PageTab.HOME -> HomeScreen(
                            incomeTotal, expenseTotal, totalBalance, net, entries, currency, animationsOn,
                            budgets, monthExpenseByCategory, goals, dueReminders,
                            onIncome = { editing = null; prefill = null; addIncome = true; showAdd = true },
                            onExpense = { editing = null; prefill = null; addIncome = false; showAdd = true },
                            onAll = { tab = PageTab.TRANSACTIONS },
                            onQuickAdd = { cat -> editing = null; addIncome = false; prefill = EntryPrefill(income = false, category = cat); showAdd = true },
                            onManageBudgets = { tab = PageTab.REPORTS },
                            onManageReminders = { showReminderManager = true },
                            onRecordReminder = { r ->
                                editing = null; addIncome = r.income
                                prefill = EntryPrefill(income = r.income, category = r.category, title = r.title, amount = r.amount, reminderId = r.id)
                                showAdd = true
                            },
                            onSnoozeReminder = { r ->
                                val i = reminders.indexOfFirst { it.id == r.id }
                                if (i >= 0) { reminders[i] = reminders[i].copy(lastAdded = todayJalali()); commit() }
                            },
                            onManageGoals = { tab = PageTab.REPORTS }
                        )
                        PageTab.TRANSACTIONS -> TransactionsScreen(
                            entries, accounts, currency,
                            onDelete = { deleteEntryWithUndo(it) },
                            onEdit = { e -> editing = e; prefill = null; addIncome = e.income; showAdd = true }
                        )
                        PageTab.REPORTS -> ReportsScreen(
                            incomeTotal, expenseTotal, net, entries, currency, animationsOn,
                            budgets, monthExpenseByCategory, goals,
                            onAddBudget = { showBudget = true },
                            onDeleteBudget = { cat -> budgets.remove(cat); commit() },
                            onAddGoal = { showGoal = true },
                            onAddGoalFunds = { g -> goalFunds = g },
                            onDeleteGoal = { g -> deleteGoal = g }
                        )
                        PageTab.ACCOUNTS -> AccountsScreen(
                            accounts, entries, currency, cards,
                            onAdd = { showAccount = true },
                            onDeleteAccount = { name ->
                                if (accounts.size <= 1) Toast.makeText(context, "حداقل یک حساب باید باقی بماند", Toast.LENGTH_SHORT).show()
                                else deleteAccount = name
                            },
                            onAddCard = { showCard = true },
                            onDeleteCard = { c -> deleteCard = c }
                        )
                        PageTab.SETTINGS -> SettingsScreen(
                            dark, { dark = it }, currency, { currency = it }, animationsOn, { animationsOn = it },
                            onBackup = { exportLauncher.launch("hesaby-backup-${todayJalali().replace("/", "-")}.json") },
                            onRestoreFile = { pendingRestoreFile = true },
                            hasAutoBackup = hasAutoBackup,
                            onRestoreAuto = {
                                val text = runCatching { File(context.filesDir, AUTO_BACKUP_FILE).readText() }.getOrNull()
                                val parsed = text?.let { parseBackup(it) }
                                if (parsed != null) restoreData = parsed
                                else Toast.makeText(context, "پشتیبان خودکار قابل خواندن نیست", Toast.LENGTH_SHORT).show()
                            },
                            onClearAll = {
                                entries.clear(); budgets.clear(); goals.clear(); reminders.clear(); cards.clear()
                                accounts = listOf("حساب اصلی")
                                commit()
                                Toast.makeText(context, "همه اطلاعات حذف شد", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddEntryDialog(
            accounts, defaultIncome = addIncome, currency = currency, initial = editing, prefill = prefill,
            onDismiss = { showAdd = false; editing = null; prefill = null },
            onSave = { entry ->
                if (editing != null) {
                    val idx = entries.indexOfFirst { it.id == entry.id }
                    if (idx >= 0) entries[idx] = entry
                } else {
                    entries.add(0, entry.copy(id = (entries.maxOfOrNull { it.id } ?: 0L) + 1L))
                }
                prefill?.reminderId?.let { rid ->
                    val ri = reminders.indexOfFirst { it.id == rid }
                    if (ri >= 0) reminders[ri] = reminders[ri].copy(lastAdded = todayJalali())
                }
                prefill = null
                commit()
                showAdd = false
                editing = null
            }
        )
    }
    if (showAccount) {
        AddAccountDialog(accounts, onDismiss = { showAccount = false }, onSave = { name ->
            accounts = accounts + name
            commit()
            showAccount = false
        })
    }
    if (deleteAccount != null) {
        val name = deleteAccount!!
        val txCount = entries.count { it.account == name }
        val fallback = accounts.firstOrNull { it != name } ?: "حساب اصلی"
        AlertDialog(
            onDismissRequest = { deleteAccount = null },
            title = { Text("حذف حساب", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("آیا مطمئن هستید که می‌خواهید این بانک را حذف کنید؟")
                    if (txCount > 0) {
                        Text(
                            "هشدار: این حساب $txCount تراکنش ثبت‌شده دارد. تراکنش‌ها به حساب «$fallback» منتقل می‌شوند و همه موجودی‌ها به‌روزرسانی می‌شوند.",
                            color = Amber, fontSize = 13.sp
                        )
                    } else {
                        Text("این حساب تراکنشی ندارد و بدون تغییر تراکنش‌ها حذف می‌شود.", color = Muted, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    accounts = accounts - name
                    for (i in entries.indices) if (entries[i].account == name) entries[i] = entries[i].copy(account = fallback)
                    commit()
                    deleteAccount = null
                    scope.launch { snackbarHostState.showSnackbar("حساب حذف شد و موجودی‌ها به‌روزرسانی شد") }
                }) { Text("بله، حذف کن", color = Red) }
            },
            dismissButton = { TextButton(onClick = { deleteAccount = null }) { Text("خیر") } }
        )
    }
    if (showCard) {
        AddCardDialog(onDismiss = { showCard = false }, onSave = { card ->
            cards.add(card)
            commit()
            showCard = false
            Toast.makeText(context, "کارت «${card.bank}» ثبت شد", Toast.LENGTH_SHORT).show()
        })
    }
    if (deleteCard != null) {
        val card = deleteCard!!
        ConfirmDialog(
            "حذف کارت",
            "کارت «${card.bank}» با شماره ${BankDb.mask(card.last4)} حذف شود؟",
            onConfirm = { cards.remove(card); commit(); deleteCard = null },
            onDismiss = { deleteCard = null }
        )
    }
    if (showBudget) {
        BudgetDialog(
            budgets, (quickAddCategories + entries.map { it.category } + budgets.keys).distinct(),
            onDismiss = { showBudget = false },
            onSave = { cat, limit ->
                budgets[cat] = limit
                commit()
                showBudget = false
            }
        )
    }
    if (showGoal) {
        GoalDialog(onDismiss = { showGoal = false }, onSave = { title, target ->
            val id = (goals.maxOfOrNull { it.id } ?: 0L) + 1L
            goals.add(Goal(id, title, target))
            commit()
            showGoal = false
        })
    }
    if (goalFunds != null) {
        val g = goalFunds!!
        GoalFundsDialog(g, currency, onDismiss = { goalFunds = null }, onSave = { amount ->
            val i = goals.indexOfFirst { it.id == g.id }
            if (i >= 0) goals[i] = goals[i].copy(saved = goals[i].saved + amount)
            commit()
            goalFunds = null
        })
    }
    if (deleteGoal != null) {
        val g = deleteGoal!!
        ConfirmDialog(
            "حذف هدف",
            "هدف «${g.title}» و پیشرفت آن حذف شود؟",
            onConfirm = { goals.remove(g); commit(); deleteGoal = null },
            onDismiss = { deleteGoal = null }
        )
    }
    if (showReminderManager) {
        ReminderManagerDialog(
            reminders, currency,
            onAdd = { showAddReminder = true },
            onToggle = { r ->
                val i = reminders.indexOfFirst { it.id == r.id }
                if (i >= 0) { reminders[i] = reminders[i].copy(active = !reminders[i].active); commit() }
            },
            onDelete = { r -> reminders.remove(r); commit() },
            onDismiss = { showReminderManager = false; showAddReminder = false }
        )
    }
    if (showAddReminder) {
        AddReminderDialog(
            (listOf("اجاره", "قسط وام", "حقوق", "قبض") + entries.map { it.category }).distinct(),
            onDismiss = { showAddReminder = false },
            onSave = { r ->
                val id = (reminders.maxOfOrNull { it.id } ?: 0L) + 1L
                reminders.add(r.copy(id = id))
                commit()
                showAddReminder = false
            }
        )
    }
    if (pendingRestoreFile) {
        AlertDialog(
            onDismissRequest = { pendingRestoreFile = false },
            title = { Text("بازیابی پشتیبان") },
            text = { Text("همه اطلاعات فعلی با محتوای فایل پشتیبان جایگزین می‌شوند. ادامه می‌دهید؟") },
            confirmButton = { TextButton(onClick = { pendingRestoreFile = false; importLauncher.launch(arrayOf("application/json", "text/*")) }) { Text("بازیابی", color = Red) } },
            dismissButton = { TextButton(onClick = { pendingRestoreFile = false }) { Text("انصراف") } }
        )
    }
    if (restoreData != null) {
        val b = restoreData!!
        val parts = buildList {
            add("${b.entries.size} تراکنش")
            b.accounts?.let { add("${it.size} حساب") }
            b.budgets?.let { add("${it.size} بودجه") }
            b.goals?.let { add("${it.size} هدف") }
            b.reminders?.let { add("${it.size} یادآور") }
            b.cards?.let { add("${it.size} کارت") }
        }
        AlertDialog(
            onDismissRequest = { restoreData = null },
            title = { Text("تأیید بازیابی", fontWeight = FontWeight.Bold) },
            text = { Text("محتوای پشتیبان (${parts.joinToString("، ")}) جایگزین اطلاعات فعلی می‌شود. ادامه می‌دهید؟") },
            confirmButton = { TextButton(onClick = { applyRestore(b) }) { Text("بازیابی", color = Red) } },
            dismissButton = { TextButton(onClick = { restoreData = null }) { Text("انصراف") } }
        )
    }
}

/* ------------------------------------------------------------------ */
/*  Add / edit transaction                                             */
/* ------------------------------------------------------------------ */

@Composable
private fun AddEntryDialog(
    accounts: List<String>,
    defaultIncome: Boolean,
    currency: String,
    initial: MoneyEntry? = null,
    prefill: EntryPrefill? = null,
    onDismiss: () -> Unit,
    onSave: (MoneyEntry) -> Unit
) {
    var income by remember { mutableStateOf(initial?.income ?: prefill?.income ?: defaultIncome) }
    var title by remember { mutableStateOf(initial?.title ?: prefill?.title ?: "") }
    var amount by remember {
        mutableStateOf(
            initial?.amount?.takeIf { it > 0 }?.toString()
                ?: prefill?.amount?.takeIf { it > 0 }?.toString() ?: ""
        )
    }
    var category by remember { mutableStateOf(initial?.category ?: prefill?.category ?: if (income) "حقوق" else "خرید") }
    var account by remember { mutableStateOf(initial?.account ?: (accounts.firstOrNull() ?: "حساب اصلی")) }
    var error by remember { mutableStateOf("") }
    val categories = if (income) listOf("حقوق", "فروش", "هدیه", "سود بانکی", "یارانه", "سایر درآمد")
    else listOf("خرید", "خوراک", "قبض", "حمل‌ونقل", "آموزش", "درمان", "قسط وام", "هزینه دولتی", "سایر هزینه")
    LaunchedEffect(income) { if (category !in categories) category = categories.first() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial != null) "ویرایش تراکنش" else if (income) "ثبت درآمد" else "ثبت هزینه", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = income, onClick = { income = true }, label = { Text("درآمد") })
                    FilterChip(selected = !income, onClick = { income = false }, label = { Text("هزینه") })
                }
                OutlinedTextField(title, { title = it; error = "" }, label = { Text("عنوان") }, singleLine = true)
                OutlinedTextField(
                    amount, { amount = normalizeDigits(it).filter { c -> c.isDigit() }; error = "" },
                    label = { Text("مبلغ (تومان)") }, singleLine = true,
                    supportingText = { Text("مبالغ همیشه به تومان ذخیره می‌شوند", fontSize = 10.sp) }
                )
                FilterDropdown("دسته‌بندی", categories, category, { category = it })
                FilterDropdown("حساب", accounts, account, { account = it })
                if (error.isNotBlank()) Text(error, color = Red, fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val n = parseAmount(amount)
                    when {
                        title.isBlank() -> error = "عنوان را وارد کن"
                        n == null || n <= 0 -> error = "مبلغ معتبر وارد کن"
                        else -> onSave(
                            if (initial != null) initial.copy(title = title.trim(), amount = n, income = income, category = category, account = account)
                            else MoneyEntry(title = title.trim(), amount = n, income = income, category = category, account = account)
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Green)
            ) { Text(if (initial != null) "ذخیره تغییرات" else "ثبت") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("لغو") } }
    )
}

/* ------------------------------------------------------------------ */
/*  Accounts and bank cards                                            */
/* ------------------------------------------------------------------ */

@Composable
private fun AddAccountDialog(existing: List<String>, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("افزودن حساب", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it; error = "" }, label = { Text("نام حساب یا بانک") }, singleLine = true, isError = error.isNotBlank())
                if (error.isNotBlank()) Text(error, color = Red, fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val n = name.trim()
                when {
                    n.isBlank() -> error = "نام حساب را وارد کن"
                    existing.any { it == n } -> error = "این نام قبلاً ثبت شده است"
                    else -> onSave(n)
                }
            }) { Text("افزودن", color = Green) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("لغو") } }
    )
}

@Composable
private fun AddCardDialog(onDismiss: () -> Unit, onSave: (BankCard) -> Unit) {
    var number by remember { mutableStateOf("") }
    var holder by remember { mutableStateOf("") }
    var attempted by remember { mutableStateOf(false) }
    val digits = normalizeDigits(number).filter { it.isDigit() }.take(16)
    val bank = BankDb.lookup(digits)
    val luhnOk = BankDb.luhnValid(digits)
    val digitsOk = digits.length == 16 && luhnOk
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت کارت بانکی", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    number, {
                        number = BankDb.formatCardDigits(normalizeDigits(it).filter { c -> c.isDigit() }.take(16))
                    },
                    label = { Text("شماره کارت ۱۶ رقمی") },
                    placeholder = { Text("0000 0000 0000 0000") },
                    keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                    singleLine = true,
                    supportingText = { Text("فقط شماره کارت؛ CVV2، تاریخ انقضا، رمز یا کد یک‌بارمصرف هرگز دریافت نمی‌شود.", fontSize = 10.sp) }
                )
                if (digits.length == 16 && !luhnOk) {
                    Text("شماره کارت معتبر نیست؛ احتمالاً یک رقم اشتباه وارد شده است.", color = Red, fontSize = 12.sp)
                }
                BankPreview(bank, digits, luhnOk)
                OutlinedTextField(
                    holder, { holder = it },
                    label = { Text("نام صاحب کارت") }, singleLine = true,
                    supportingText = { Text("نام را خودت وارد کن؛ برنامه نام را حدس نمی‌زند و به هیچ اطلاعات خصوصی بانکی دسترسی ندارد.", fontSize = 10.sp) }
                )
                if (attempted && !digitsOk) Text("شماره کارت ۱۶ رقمی معتبر را وارد کن.", color = Red, fontSize = 12.sp)
                if (attempted && holder.isBlank()) Text("نام صاحب کارت را وارد کن.", color = Red, fontSize = 12.sp)
                Text("فقط ۴ رقم آخر کارت در دستگاه ذخیره می‌شود و نمایش کارت‌ها همیشه ماسک‌شده است.", color = Muted, fontSize = 11.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    attempted = true
                    if (digitsOk && holder.isNotBlank()) {
                        onSave(BankCard(bin = digits.take(6), last4 = digits.takeLast(4), holder = holder.trim(), bank = bank?.name ?: "بانک نامشخص"))
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Green)
            ) { Text("ثبت کارت") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("لغو") } }
    )
}

@Composable
private fun BankPreview(bank: BankDb.Bank?, digits: String, luhnOk: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(bank?.color ?: Color(0xFFB9C4BE)), contentAlignment = Alignment.Center) {
            val letter = bank?.let { if (it.name.startsWith("بانک ")) it.name.drop(5).take(1) else it.name.take(1) }
            if (letter != null) Text(letter, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            else Icon(Icons.Default.CreditCard, null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Column {
            Text(
                bank?.name ?: if (digits.length >= 6) "بانک از روی این شماره شناسایی نشد" else "بانک به‌صورت خودکار شناسایی می‌شود",
                color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp
            )
            Text(
                when {
                    bank != null && luhnOk -> "شناسایی‌شده با پایگاه داده محلی BIN"
                    bank != null -> "بانک شناسایی شد؛ شماره کارت کامل نیست"
                    else -> "پردازش کاملاً آفلاین، بدون ارسال اطلاعات"
                },
                color = Muted, fontSize = 11.sp
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/*  Budgets, goals, reminders                                          */
/* ------------------------------------------------------------------ */

@Composable
private fun BudgetDialog(current: Map<String, Long>, knownCategories: List<String>, onDismiss: () -> Unit, onSave: (String, Long) -> Unit) {
    var category by remember { mutableStateOf(knownCategories.firstOrNull() ?: "خرید") }
    var limit by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (category in current) "ویرایش بودجه «$category»" else "بودجه جدید", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterDropdown("دسته‌بندی", knownCategories, category, { category = it })
                OutlinedTextField(
                    limit, { limit = normalizeDigits(it).filter { c -> c.isDigit() }; error = "" },
                    label = { Text("سقف ماهانه (تومان)") }, singleLine = true
                )
                if (error.isNotBlank()) Text(error, color = Red, fontSize = 12.sp)
                Text("وقتی هزینهٔ یک دسته به سقف نزدیک شود هشدار می‌بینی.", color = Muted, fontSize = 11.sp)
            }
        },
        confirmButton = {
            Button(onClick = {
                val n = parseAmount(limit)
                if (n == null || n <= 0) error = "سقف معتبر وارد کن" else onSave(category, n)
            }, colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("لغو") } }
    )
}

@Composable
private fun GoalDialog(onDismiss: () -> Unit, onSave: (String, Long) -> Unit) {
    var title by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("هدف مالی جدید", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(title, { title = it; error = "" }, label = { Text("نام هدف؛ مثلاً خرید لپ‌تاپ") }, singleLine = true)
                OutlinedTextField(
                    target, { target = normalizeDigits(it).filter { c -> c.isDigit() }; error = "" },
                    label = { Text("مبلغ هدف (تومان)") }, singleLine = true
                )
                if (error.isNotBlank()) Text(error, color = Red, fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(onClick = {
                val n = parseAmount(target)
                when {
                    title.isBlank() -> error = "نام هدف را وارد کن"
                    n == null || n <= 0 -> error = "مبلغ هدف معتبر وارد کن"
                    else -> onSave(title.trim(), n)
                }
            }, colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("ایجاد هدف") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("لغو") } }
    )
}

@Composable
private fun GoalFundsDialog(goal: Goal, currency: String, onDismiss: () -> Unit, onSave: (Long) -> Unit) {
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("افزودن پس‌انداز به «${goal.title}»", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("پیشرفت فعلی: ${displayMoney(goal.saved, currency)} از ${displayMoney(goal.target, currency)} $currency", color = Muted, fontSize = 12.sp)
                OutlinedTextField(
                    amount, { amount = normalizeDigits(it).filter { c -> c.isDigit() }; error = "" },
                    label = { Text("مبلغ پس‌انداز (تومان)") }, singleLine = true
                )
                if (error.isNotBlank()) Text(error, color = Red, fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(onClick = {
                val n = parseAmount(amount)
                if (n == null || n <= 0) error = "مبلغ معتبر وارد کن" else onSave(n)
            }, colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("افزودن") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("لغو") } }
    )
}

@Composable
private fun ReminderManagerDialog(
    reminders: List<Reminder>, currency: String,
    onAdd: () -> Unit, onToggle: (Reminder) -> Unit, onDelete: (Reminder) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("مدیریت یادآورها", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (reminders.isEmpty()) Text("هنوز یادآوری نساخته‌ای؛ مثلاً «اجاره خانه» ماهانه یا روز حقوق.", color = Muted, fontSize = 12.sp)
                Column(
                    Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    reminders.forEach { r ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = if (r.active) GreenLight else Track)) {
                            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(r.title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text(
                                        "${if (r.income) "درآمد" else "هزینه"} · ${displayMoney(r.amount, currency)} $currency · ${r.interval.label} · " +
                                            if (r.interval == RepeatInterval.MONTHLY) "روز ${r.day}" else weekdayNamesFa[r.day],
                                        color = Muted, fontSize = 10.sp
                                    )
                                }
                                Switch(checked = r.active, onCheckedChange = { onToggle(r) })
                                IconButton(onClick = { onDelete(r) }, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Default.DeleteOutline, "حذف", tint = Muted, modifier = Modifier.size(17.dp))
                                }
                            }
                        }
                    }
                }
                Button(onClick = onAdd, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Green)) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("یادآور جدید")
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("بستن") } }
    )
}

@Composable
private fun AddReminderDialog(categories: List<String>, onDismiss: () -> Unit, onSave: (Reminder) -> Unit) {
    var income by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(categories.firstOrNull() ?: "سایر") }
    var interval by remember { mutableStateOf(RepeatInterval.MONTHLY) }
    var monthlyDay by remember { mutableStateOf(1) }
    var weeklyDay by remember { mutableStateOf(1) }
    var error by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("یادآور جدید", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = income, onClick = { income = true }, label = { Text("درآمد") })
                    FilterChip(selected = !income, onClick = { income = false }, label = { Text("هزینه") })
                }
                OutlinedTextField(title, { title = it; error = "" }, label = { Text("عنوان") }, singleLine = true)
                OutlinedTextField(
                    amount, { amount = normalizeDigits(it).filter { c -> c.isDigit() }; error = "" },
                    label = { Text("مبلغ (تومان)") }, singleLine = true
                )
                FilterDropdown("دسته‌بندی", categories, category, { category = it })
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = interval == RepeatInterval.MONTHLY, onClick = { interval = RepeatInterval.MONTHLY }, label = { Text("ماهانه") })
                    FilterChip(selected = interval == RepeatInterval.WEEKLY, onClick = { interval = RepeatInterval.WEEKLY }, label = { Text("هفتگی") })
                }
                if (interval == RepeatInterval.MONTHLY) {
                    FilterDropdown("روز ماه", (1..31).map { it.toString() }, monthlyDay.toString(), { monthlyDay = it.toIntOrNull() ?: 1 })
                } else {
                    FilterDropdown("روز هفته", weekdayNamesFa.drop(1), weekdayNamesFa[weeklyDay], { weeklyDay = weekdayNamesFa.indexOf(it).coerceAtLeast(1) })
                }
                if (error.isNotBlank()) Text(error, color = Red, fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(onClick = {
                val n = parseAmount(amount)
                when {
                    title.isBlank() -> error = "عنوان را وارد کن"
                    n == null || n <= 0 -> error = "مبلغ معتبر وارد کن"
                    else -> onSave(
                        Reminder(
                            id = 0L, title = title.trim(), amount = n, income = income,
                            category = category, interval = interval,
                            day = if (interval == RepeatInterval.MONTHLY) monthlyDay else weeklyDay,
                            active = true, lastAdded = ""
                        )
                    )
                }
            }, colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("ذخیره") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("لغو") } }
    )
}

/* ------------------------------------------------------------------ */
/*  Generic confirm                                                    */
/* ------------------------------------------------------------------ */

@Composable
private fun ConfirmDialog(
    title: String, message: String,
    confirmLabel: String = "بله، حذف کن",
    onConfirm: () -> Unit, onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel, color = Red) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } }
    )
}
