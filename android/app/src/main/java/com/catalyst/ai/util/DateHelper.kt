package com.catalyst.ai.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val ID_TZ = TimeZone.getTimeZone("Asia/Jakarta")

fun currentMonthYM(): String {
    val cal = Calendar.getInstance(ID_TZ)
    return "%04d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
}

fun monthYMOf(isoDate: String): String {
    val parts = isoDate.split("-")
    return if (parts.size >= 2) "${parts[0]}-${parts[1]}" else currentMonthYM()
}

fun firstDayOfMonth(ym: String): String = "$ym-01"

fun lastDayOfMonth(ym: String): String {
    val parts = ym.split("-")
    val year = parts.getOrNull(0)?.toIntOrNull() ?: return "$ym-31"
    val month = parts.getOrNull(1)?.toIntOrNull() ?: return "$ym-31"
    val cal = Calendar.getInstance(ID_TZ).apply {
        clear()
        set(year, month - 1, 1)
    }
    val last = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    return "$ym-%02d".format(last)
}

/** Tambah / kurangi N bulan dari ym (YYYY-MM). */
fun addMonths(ym: String, delta: Int): String {
    val parts = ym.split("-")
    val year = parts.getOrNull(0)?.toIntOrNull() ?: return ym
    val month = parts.getOrNull(1)?.toIntOrNull() ?: return ym
    val cal = Calendar.getInstance(ID_TZ).apply {
        clear()
        set(year, month - 1, 1)
        add(Calendar.MONTH, delta)
    }
    return "%04d-%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
}

private val ISO = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = ID_TZ }

fun parseIsoDate(s: String): Date? = runCatching { ISO.parse(s) }.getOrNull()

fun formatIsoDate(d: Date): String = ISO.format(d)

fun monthsBetween(fromIso: String, toIso: String): Int {
    val f = parseIsoDate(fromIso) ?: return 0
    val t = parseIsoDate(toIso) ?: return 0
    val cal1 = Calendar.getInstance(ID_TZ).apply { time = f }
    val cal2 = Calendar.getInstance(ID_TZ).apply { time = t }
    val years = cal2.get(Calendar.YEAR) - cal1.get(Calendar.YEAR)
    val months = cal2.get(Calendar.MONTH) - cal1.get(Calendar.MONTH)
    return years * 12 + months
}

fun daysInMonth(year: Int, month1: Int): Int {
    val cal = Calendar.getInstance(ID_TZ).apply {
        clear()
        set(year, month1 - 1, 1)
    }
    return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
}

fun isLeap(year: Int): Boolean = (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

/** Hari + tanggal sekarang dalam Bahasa Indonesia, mis. "Jumat, 29 Mei 2026". */
fun todayReadable(): String {
    val fmt = SimpleDateFormat("EEEE, d MMMM yyyy", Locale("in", "ID")).apply { timeZone = ID_TZ }
    return fmt.format(Calendar.getInstance(ID_TZ).time)
}

/** Label bulan dari "YYYY-MM" jadi Bahasa Indonesia, mis. "Mei 2026". */
fun monthLabel(ym: String): String {
    val parts = ym.split("-")
    val year = parts.getOrNull(0)?.toIntOrNull() ?: return ym
    val month = parts.getOrNull(1)?.toIntOrNull() ?: return ym
    val cal = Calendar.getInstance(ID_TZ).apply { clear(); set(year, month - 1, 1) }
    val fmt = SimpleDateFormat("MMMM yyyy", Locale("in", "ID")).apply { timeZone = ID_TZ }
    return fmt.format(cal.time).replaceFirstChar { it.uppercase() }
}

private val ISO_DATE_YMD = Regex("""^(\d{4})[-/](\d{1,2})[-/](\d{1,2})(?:[T\s].*)?$""")
private val ISO_DATE_DMY = Regex("""^(\d{1,2})[-/](\d{1,2})[-/](\d{4})(?:\s.*)?$""")
private val YM_REGEX = Regex("""^(\d{4})[-/](\d{1,2})(?:[-/]\d{1,2}.*)?$""")
private val STRICT_ISO_DATE = Regex("""^\d{4}-\d{2}-\d{2}$""")
private val STRICT_ISO_FORMAT = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
    timeZone = ID_TZ
    isLenient = false
}

/** Normalisasi tanggal dari backend (mis. "2026-5-1", ISO timestamp, atau "01/05/2026") jadi "YYYY-MM-DD". */
fun normalizeIsoDate(raw: String): String {
    val s = raw.trim()
    if (s.isBlank()) return ""
    val low = s.lowercase()
    if (low == "null" || low == "undefined" || low == "nan" || low == "n/a" || low == "-") return ""
    ISO_DATE_YMD.matchEntire(s)?.let { m ->
        val (y, mo, d) = m.destructured
        val mInt = mo.toIntOrNull()
        val dInt = d.toIntOrNull()
        if (mInt != null && mInt in 1..12 && dInt != null && dInt in 1..31) {
            return "%s-%02d-%02d".format(y, mInt, dInt)
        }
        return ""
    }
    ISO_DATE_DMY.matchEntire(s)?.let { m ->
        val (d, mo, y) = m.destructured
        val mInt = mo.toIntOrNull()
        val dInt = d.toIntOrNull()
        if (mInt != null && mInt in 1..12 && dInt != null && dInt in 1..31) {
            return "%s-%02d-%02d".format(y, mInt, dInt)
        }
        return ""
    }
    return s
}

/** Pastikan tanggal selalu valid YYYY-MM-DD; fallback ke [fallback] bila kosong/"null"/tidak valid. */
fun sanitizeIsoDate(raw: String, fallback: String = todayIso()): String {
    val norm = normalizeIsoDate(raw)
    if (STRICT_ISO_DATE.matches(norm) && runCatching { STRICT_ISO_FORMAT.parse(norm) }.getOrNull() != null) {
        return norm
    }
    return fallback
}

/** Normalisasi bulan (mis. "2026-5", "2026-05-01T00:00Z") jadi "YYYY-MM". */
fun normalizeYearMonth(raw: String): String {
    val s = raw.trim()
    if (s.isBlank()) return ""
    YM_REGEX.matchEntire(s)?.let { m ->
        val (y, mo) = m.destructured
        return "%s-%02d".format(y, mo.toIntOrNull() ?: 1)
    }
    return s
}
