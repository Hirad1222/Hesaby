package com.hesaby.finance

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale

/* ------------------------------------------------------------------ */
/*  Domain models                                                      */
/* ------------------------------------------------------------------ */

data class MoneyEntry(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val amount: Long,
    val income: Boolean,
    val category: String,
    val account: String = "حساب اصلی",
    val date: String = todayJalali()
)

data class Goal(
    val id: Long,
    val title: String,
    val target: Long,
    val saved: Long = 0L
)

enum class RepeatInterval(val label: String) { MONTHLY("ماهانه"), WEEKLY("هفتگی") }

data class Reminder(
    val id: Long,
    val title: String,
    val amount: Long,
    val income: Boolean,
    val category: String,
    val interval: RepeatInterval,
    /** MONTHLY: Jalali day of month (1..31). WEEKLY: 1=شنبه .. 7=جمعه */
    val day: Int,
    val active: Boolean = true,
    val lastAdded: String = ""
)

/** Only masked card data is stored; the full number is never saved. */
data class BankCard(
    val bin: String,
    val last4: String,
    val holder: String,
    val bank: String
)

/* ------------------------------------------------------------------ */
/*  Jalali (Solar Hijri) calendar helpers                              */
/* ------------------------------------------------------------------ */

/** Jalali date for today, e.g. 1405/09/11. */
fun todayJalali(): String {
    val c = Calendar.getInstance()
    val (jy, jm, jd) = gregorianToJalali(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    return "$jy/${jm.toString().padStart(2, '0')}/${jd.toString().padStart(2, '0')}"
}

/** Gregorian to Jalali conversion, verified against the reference calendar for 1900..2100. */
fun gregorianToJalali(gyIn: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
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

private val jalaliMonthNames = arrayOf(
    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
)

val weekdayNamesFa = arrayOf("", "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")

/** e.g. "1405/09/11" -> "آذر" */
fun jalaliMonthName(date: String): String {
    val m = date.drop(5).take(2).toIntOrNull() ?: return ""
    return jalaliMonthNames.getOrNull(m - 1) ?: ""
}

/** Jalali day-of-week for today: 1=شنبه .. 7=جمعه */
fun todayDow(): Int {
    val c = Calendar.getInstance()
    return if (c.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY) 1 else c.get(Calendar.DAY_OF_WEEK) + 1
}

/** "1405/09/11" -> "1405/09" */
fun monthKey(date: String): String = if (date.length >= 7) date.take(7) else ""

fun currentMonthKey(): String = todayJalali().take(7)

/** Keys of the last n Jalali months, newest first (e.g. ["1405/09","1405/08",...]). */
fun recentMonthKeys(n: Int): List<String> {
    val c = Calendar.getInstance()
    val out = ArrayList<String>(n)
    repeat(n) { k ->
        val g = (c.clone() as Calendar).apply { add(Calendar.MONTH, -k) }
        val (jy, jm, _) = gregorianToJalali(g.get(Calendar.YEAR), g.get(Calendar.MONTH) + 1, 1)
        out.add(String.format(Locale.US, "%d/%02d", jy, jm))
    }
    return out
}

fun isJalaliLeap(jy: Int): Boolean {
    val m = jy % 33
    return m in intArrayOf(1, 5, 9, 13, 17, 22, 26, 30)
}

fun jalaliMonthLength(jy: Int, jm: Int): Int = when {
    jm <= 6 -> 31
    jm <= 11 -> 30
    else -> if (isJalaliLeap(jy)) 30 else 29
}

/** True when the reminder should be shown now (overdue or due today, not yet recorded this period). */
fun isReminderDue(r: Reminder, today: String, dow: Int): Boolean {
    if (!r.active) return false
    return when (r.interval) {
        RepeatInterval.MONTHLY -> {
            val jy = today.take(4).toIntOrNull() ?: return false
            val jm = today.drop(5).take(2).toIntOrNull() ?: return false
            val day = today.takeLast(2).toIntOrNull() ?: return false
            val effDay = minOf(r.day, jalaliMonthLength(jy, jm))
            day >= effDay && !r.lastAdded.startsWith(monthKey(today))
        }
        RepeatInterval.WEEKLY -> dow == r.day && r.lastAdded != today
    }
}

/* ------------------------------------------------------------------ */
/*  Numbers and formatting                                             */
/* ------------------------------------------------------------------ */

/** Converts Persian (۰-۹) and Arabic (٠-٩) digits to Latin so parsing never fails. */
fun normalizeDigits(input: String): String {
    val fa = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    val ar = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return buildString(input.length) {
        input.forEach { c ->
            val f = fa.indexOf(c)
            val a = ar.indexOf(c)
            append(if (f >= 0) ('0' + f) else if (a >= 0) ('0' + a) else c)
        }
    }
}

/** Robust amount parsing: ignores non-digits and normalizes Persian digits. */
fun parseAmount(raw: String): Long? =
    normalizeDigits(raw).filter { it.isDigit() }.takeIf { it.isNotEmpty() }?.toLongOrNull()

private val moneyFormat = DecimalFormat("#,###", DecimalFormatSymbols(Locale.US))
fun money(n: Long): String = moneyFormat.format(n)
fun displayMoney(n: Long, currency: String): String = money(if (currency == "ریال") n * 10L else n)

/* ------------------------------------------------------------------ */
/*  Persistence (SharedPreferences + JSON)                             */
/* ------------------------------------------------------------------ */

const val PREFS = "hesaby_data"
const val AUTO_BACKUP_FILE = "hesaby-auto-backup.json"

/** Parses a JSON array of entries; corrupt records are skipped and duplicate/invalid ids repaired. */
fun parseEntriesJson(raw: String): List<MoneyEntry> {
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

fun entriesJsonArray(entries: List<MoneyEntry>): JSONArray {
    val arr = JSONArray()
    entries.forEach { e ->
        arr.put(
            JSONObject().put("id", e.id).put("title", e.title).put("amount", e.amount)
                .put("income", e.income).put("category", e.category)
                .put("account", e.account).put("date", e.date)
        )
    }
    return arr
}

private fun goalsJson(goals: List<Goal>): JSONArray {
    val arr = JSONArray()
    goals.forEach { g ->
        arr.put(JSONObject().put("id", g.id).put("title", g.title).put("target", g.target).put("saved", g.saved))
    }
    return arr
}

private fun remindersJson(reminders: List<Reminder>): JSONArray {
    val arr = JSONArray()
    reminders.forEach { r ->
        arr.put(
            JSONObject().put("id", r.id).put("title", r.title).put("amount", r.amount)
                .put("income", r.income).put("category", r.category)
                .put("interval", r.interval.name).put("day", r.day)
                .put("active", r.active).put("lastAdded", r.lastAdded)
        )
    }
    return arr
}

private fun cardsJson(cards: List<BankCard>): JSONArray {
    val arr = JSONArray()
    cards.forEach { c ->
        arr.put(JSONObject().put("bin", c.bin).put("last4", c.last4).put("holder", c.holder).put("bank", c.bank))
    }
    return arr
}

private fun budgetsJson(budgets: Map<String, Long>): JSONObject {
    val o = JSONObject()
    budgets.forEach { (k, v) -> o.put(k, v) }
    return o
}

data class AppState(
    val entries: List<MoneyEntry>,
    val accounts: List<String>,
    val dark: Boolean,
    val currency: String,
    val animations: Boolean,
    val budgets: Map<String, Long>,
    val goals: List<Goal>,
    val reminders: List<Reminder>,
    val cards: List<BankCard>,
    val hasAutoBackup: Boolean
)

/** Loads everything the app persists. Old versions of the app keep working: all legacy keys are read. */
fun loadAppState(context: Context): AppState {
    val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val accounts = runCatching {
        val a = JSONArray(p.getString("accounts", "[]") ?: "[]")
        (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }
    }.getOrNull().orEmpty().ifEmpty { listOf("حساب اصلی") }
    val budgets = runCatching {
        val o = JSONObject(p.getString("budgets", "{}") ?: "{}")
        buildMap {
            o.keys().forEach { k ->
                val v = o.optLong(k)
                if (k.isNotBlank() && v > 0) put(k, v)
            }
        }
    }.getOrNull().orEmpty()

    fun <T> loadList(key: String, parse: (JSONObject) -> T?): List<T> = runCatching {
        val a = JSONArray(p.getString(key, "[]") ?: "[]")
        (0 until a.length()).mapNotNull { i -> runCatching { parse(a.getJSONObject(i)) }.getOrNull() }
    }.getOrNull().orEmpty()

    val goals = loadList("goals") { o ->
        val title = o.optString("title"); val target = o.optLong("target")
        if (title.isNotBlank() && target > 0)
            Goal(o.optLong("id"), title, target, o.optLong("saved", 0L).coerceAtLeast(0L))
        else null
    }
    val reminders = loadList("reminders") { o ->
        val title = o.optString("title"); val amount = o.optLong("amount")
        if (title.isNotBlank() && amount > 0) {
            val iv = if (o.optString("interval") == "WEEKLY") RepeatInterval.WEEKLY else RepeatInterval.MONTHLY
            Reminder(
                o.optLong("id"), title, amount, o.optBoolean("income"),
                o.optString("category", "سایر").ifBlank { "سایر" }, iv,
                o.optInt("day", 1).let { if (iv == RepeatInterval.WEEKLY) it.coerceIn(1, 7) else it.coerceIn(1, 31) },
                o.optBoolean("active", true), o.optString("lastAdded", "")
            )
        } else null
    }
    val cards = loadList("cards") { o ->
        val bin = o.optString("bin"); val last4 = o.optString("last4")
        if (bin.length == 6 && last4.length == 4)
            BankCard(bin, last4, o.optString("holder").trim(), o.optString("bank", "بانک نامشخص").ifBlank { "بانک نامشخص" })
        else null
    }

    return AppState(
        entries = parseEntriesJson(p.getString("entries", "[]") ?: "[]"),
        accounts = accounts,
        dark = p.getBoolean("dark", false),
        currency = p.getString("currency", "تومان") ?: "تومان",
        animations = p.getBoolean("animations", true),
        budgets = budgets,
        goals = goals,
        reminders = reminders,
        cards = cards,
        hasAutoBackup = File(context.filesDir, AUTO_BACKUP_FILE).exists()
    )
}

/** Persists everything in one write and refreshes the automatic local backup file. */
fun saveAll(
    context: Context,
    entries: List<MoneyEntry>,
    accounts: List<String>,
    dark: Boolean,
    currency: String,
    animations: Boolean,
    budgets: Map<String, Long>,
    goals: List<Goal>,
    reminders: List<Reminder>,
    cards: List<BankCard>
) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
        .putString("entries", entriesJsonArray(entries).toString())
        .putString("accounts", JSONArray(accounts).toString())
        .putString("budgets", budgetsJson(budgets).toString())
        .putString("goals", goalsJson(goals).toString())
        .putString("reminders", remindersJson(reminders).toString())
        .putString("cards", cardsJson(cards).toString())
        .putBoolean("dark", dark)
        .putString("currency", currency)
        .putBoolean("animations", animations)
        .apply()
    runCatching {
        File(context.filesDir, AUTO_BACKUP_FILE)
            .writeText(backupJsonV2(entries, accounts, budgets, goals, reminders, cards, dark, currency, animations))
    }
}

/* ------------------------------------------------------------------ */
/*  Backup / restore (version 2, still reads version 1 files)          */
/* ------------------------------------------------------------------ */

fun backupJsonV2(
    entries: List<MoneyEntry>,
    accounts: List<String>,
    budgets: Map<String, Long>,
    goals: List<Goal>,
    reminders: List<Reminder>,
    cards: List<BankCard>,
    dark: Boolean,
    currency: String,
    animations: Boolean
): String = JSONObject()
    .put("app", "HESABY")
    .put("version", 2)
    .put("exportedAt", todayJalali())
    .put("entries", entriesJsonArray(entries))
    .put("accounts", JSONArray(accounts))
    .put("budgets", budgetsJson(budgets))
    .put("goals", goalsJson(goals))
    .put("reminders", remindersJson(reminders))
    .put("cards", cardsJson(cards))
    .put("settings", JSONObject().put("dark", dark).put("currency", currency).put("animations", animations))
    .toString(2)

data class BackupData(
    val entries: List<MoneyEntry> = emptyList(),
    val accounts: List<String>? = null,
    val budgets: Map<String, Long>? = null,
    val goals: List<Goal>? = null,
    val reminders: List<Reminder>? = null,
    val cards: List<BankCard>? = null,
    val dark: Boolean? = null,
    val currency: String? = null,
    val animations: Boolean? = null
)

/** Accepts a v2 object or a plain v1 array (old backups keep working). */
fun parseBackup(raw: String): BackupData? = runCatching {
    val t = raw.trim()
    if (t.startsWith("[")) return@runCatching BackupData(entries = parseEntriesJson(t))
    val o = JSONObject(t)
    if (!o.has("entries") && !o.has("accounts")) return@runCatching null
    val budgets = o.optJSONObject("budgets")?.let { bo ->
        buildMap {
            bo.keys().forEach { k ->
                bo.optLong(k).takeIf { it > 0 }?.let { put(k, it) }
            }
        }
    }
    fun <T> list(key: String, parse: (JSONObject) -> T?): List<T>? =
        o.optJSONArray(key)?.let { a ->
            (0 until a.length()).mapNotNull { i -> runCatching { parse(a.getJSONObject(i)) }.getOrNull() }
        }
    val st = o.optJSONObject("settings")
    BackupData(
        entries = parseEntriesJson(o.optJSONArray("entries")?.toString() ?: "[]"),
        accounts = o.optJSONArray("accounts")?.let { a ->
            (0 until a.length()).map { a.optString(it) }.filter { it.isNotBlank() }
        },
        budgets = budgets,
        goals = list("goals") { g ->
            g.optString("title").takeIf { it.isNotBlank() && g.optLong("target") > 0 }?.let {
                Goal(g.optLong("id"), it, g.optLong("target"), g.optLong("saved", 0L).coerceAtLeast(0L))
            }
        },
        reminders = list("reminders") { r ->
            r.optString("title").takeIf { it.isNotBlank() && r.optLong("amount") > 0 }?.let {
                val iv = if (r.optString("interval") == "WEEKLY") RepeatInterval.WEEKLY else RepeatInterval.MONTHLY
                Reminder(
                    r.optLong("id"), it, r.optLong("amount"), r.optBoolean("income"),
                    r.optString("category", "سایر").ifBlank { "سایر" }, iv,
                    r.optInt("day", 1).let { if (iv == RepeatInterval.WEEKLY) it.coerceIn(1, 7) else it.coerceIn(1, 31) },
                    r.optBoolean("active", true), r.optString("lastAdded", "")
                )
            }
        },
        cards = list("cards") { c ->
            val bin = c.optString("bin"); val last4 = c.optString("last4")
            if (bin.length == 6 && last4.length == 4)
                BankCard(bin, last4, c.optString("holder").trim(), c.optString("bank", "بانک نامشخص").ifBlank { "بانک نامشخص" })
            else null
        },
        dark = st?.let { if (it.has("dark")) it.optBoolean("dark") else null },
        currency = st?.optString("currency")?.takeIf { it.isNotBlank() },
        animations = st?.let { if (it.has("animations")) it.optBoolean("animations") else null }
    )
}.getOrNull()
