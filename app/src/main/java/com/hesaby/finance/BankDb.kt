package com.hesaby.finance

import androidx.compose.ui.graphics.Color

/**
 * Local offline BIN/IIN database for Iranian banks.
 * The bank is identified from the first 6 digits of the card number only —
 * no network request is made and no private banking information is accessed.
 */
object BankDb {

    data class Bank(val bin: String, val name: String, val color: Color)

    val list = listOf(
        Bank("603799", "بانک ملی ایران", Color(0xFF16538C)),
        Bank("603770", "بانک کشاورزی", Color(0xFF2E7D32)),
        Bank("639217", "بانک کشاورزی", Color(0xFF2E7D32)),
        Bank("603769", "بانک صادرات ایران", Color(0xFF1565C0)),
        Bank("589210", "بانک سپه", Color(0xFF37474F)),
        Bank("627353", "بانک تجارت", Color(0xFFC62828)),
        Bank("585983", "بانک تجارت", Color(0xFFC62828)),
        Bank("207177", "بانک توسعه صادرات", Color(0xFF00695C)),
        Bank("627648", "بانک توسعه صادرات", Color(0xFF00695C)),
        Bank("610433", "بانک ملت", Color(0xFFB71C1C)),
        Bank("991975", "بانک ملت", Color(0xFFB71C1C)),
        Bank("639347", "بانک پاسارگاد", Color(0xFFAD1457)),
        Bank("639346", "پست بانک ایران", Color(0xFF6A1B9A)),
        Bank("627760", "پست بانک ایران", Color(0xFF6A1B9A)),
        Bank("627488", "بانک کارآفرین", Color(0xFFEF6C00)),
        Bank("502938", "بانک کارآفرین", Color(0xFFEF6C00)),
        Bank("502806", "بانک شهر", Color(0xFF00838F)),
        Bank("628023", "بانک مسکن", Color(0xFF00695C)),
        Bank("622106", "بانک پارسیان", Color(0xFFE65100)),
        Bank("639194", "بانک پارسیان", Color(0xFFE65100)),
        Bank("502229", "بانک پارسیان", Color(0xFFE65100)),
        Bank("627412", "بانک اقتصاد نوین", Color(0xFF283593)),
        Bank("505801", "بانک کوثر", Color(0xFF7B1FA2)),
        Bank("606256", "بانک ملل", Color(0xFF4527A0)),
        Bank("603756", "بانک توسعه اعتباری", Color(0xFF33691E)),
        Bank("639599", "بانک قوامین", Color(0xFF00897B)),
        Bank("639607", "بانک سرمایه", Color(0xFF0277BD)),
        Bank("505416", "بانک گردشگری", Color(0xFF5E35B1)),
        Bank("636214", "بانک آینده", Color(0xFF2E7D32)),
        Bank("505785", "بانک ایرانیان", Color(0xFF00838F)),
        Bank("627381", "بانک انصار", Color(0xFF558B2F)),
        Bank("589463", "بانک رفاه کارگران", Color(0xFF1E5AA8)),
        Bank("502908", "بانک توسعه تعاون", Color(0xFF00695C)),
        Bank("621986", "بانک سامان", Color(0xFF00838F)),
        Bank("636749", "بانک مهر ایران", Color(0xFFEF6C00)),
        Bank("585949", "بانک خاورمیانه", Color(0xFF5D4037))
    )

    private val byBin: Map<String, Bank> = list.associateBy { it.bin }

    fun lookup(cardNumber: String): Bank? = byBin[cardNumber.take(6)]

    /** ISO/IEC 7812 Luhn (mod-10) check — catches typos in 16-digit card numbers. */
    fun luhnValid(digits: String): Boolean {
        if (digits.length != 16 || digits.any { !it.isDigit() }) return false
        var sum = 0
        digits.reversed().forEachIndexed { i, ch ->
            var d = ch - '0'
            if (i % 2 == 1) {
                d *= 2
                if (d > 9) d -= 9
            }
            sum += d
        }
        return sum % 10 == 0
    }

    /** Groups raw digits into the standard "0000 0000 0000 0000" display format. */
    fun formatCardDigits(digits: String): String = digits.chunked(4).joinToString(" ")

    /** Masked form used everywhere in the interface: only the last 4 digits are shown. */
    fun mask(last4: String): String = "**** **** **** $last4"
}
