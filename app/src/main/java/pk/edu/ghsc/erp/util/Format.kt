package pk.edu.ghsc.erp.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
private val LONG_DATE_FMT = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.ENGLISH)
private val SHORT_FMT = DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH)

fun fmtDate(d: LocalDate): String = d.format(DATE_FMT)
fun fmtLongDate(d: LocalDate): String = d.format(LONG_DATE_FMT)
fun fmtShortDate(d: LocalDate): String = d.format(SHORT_FMT)

/** Formats an ISO yyyy-MM-dd string; falls back to the raw text on bad input. */
fun fmtIso(iso: String): String = try {
    fmtDate(LocalDate.parse(iso))
} catch (e: Exception) {
    iso
}

fun parseIso(iso: String): LocalDate? = try {
    LocalDate.parse(iso.trim())
} catch (e: Exception) {
    null
}

fun fmtClock(millis: Long): String {
    val t = java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault())
    return "%02d:%02d".format(t.hour, t.minute)
}

fun fmtDateTime(millis: Long): String {
    val t = java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault())
    return fmtDate(t.toLocalDate()) + ", " + "%02d:%02d".format(t.hour, t.minute)
}

/** 03001234567 -> 0300-1234567 */
fun fmtPhone(p: String): String {
    val d = p.filter { it.isDigit() }
    return if (d.length == 11) d.substring(0, 4) + "-" + d.substring(4) else p
}

fun maskPhone(p: String): String {
    val d = p.filter { it.isDigit() }
    return if (d.length == 11) d.substring(0, 4) + "-***" + d.substring(8) else "***"
}

fun maskId(v: String): String = if (v.length > 6) v.take(5) + "-*******-" + v.takeLast(1) else "*****"

/** WhatsApp wants an international number without + or leading zeros. */
fun waPhone(p: String): String {
    var d = p.filter { it.isDigit() }
    if (d.startsWith("00")) d = d.substring(2)
    if (d.startsWith("0")) d = "92" + d.substring(1)
    return d
}

fun normalizeMobile(p: String): String {
    val d = p.filter { it.isDigit() }
    return when {
        d.startsWith("92") && d.length == 12 -> "0" + d.substring(2)
        d.length == 10 && d.startsWith("3") -> "0$d"
        else -> d
    }
}

fun validMobile(p: String): Boolean {
    val n = normalizeMobile(p)
    return n.length == 11 && n.startsWith("03")
}

fun validCnic(c: String): Boolean = Regex("^\\d{5}-\\d{7}-\\d$").matches(c.trim())

fun initials(name: String): String =
    name.split(" ").filter { it.isNotBlank() && it[0].isLetter() }.take(2).joinToString("") { it.first().uppercase() }

fun pct(n: Int, d: Int): Int = if (d == 0) 0 else n * 100 / d

/** 2048 -> 2,048 (always Latin digits regardless of device locale). */
fun fmtNum(n: Int): String = java.text.NumberFormat.getIntegerInstance(Locale.ENGLISH).format(n)

/** Minimal CSV cell escaping. */
fun csvCell(v: String): String = if (v.contains(',') || v.contains('"') || v.contains('\n')) "\"" + v.replace("\"", "\"\"") + "\"" else v
