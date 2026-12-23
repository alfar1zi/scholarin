package com.lockin.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.regex.Pattern

object WibTimeConverter {

    val WIB_ZONE: ZoneId = ZoneId.of("Asia/Jakarta")

    private val DATE_TIME_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm 'WIB'", Locale("id", "ID"))
    private val DATE_ONLY_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale("id", "ID"))

    // Exact fixed UTC offsets for explicit standard vs DST abbreviations (never off by 1h in winter/summer)
    private val FOREIGN_ZONES: Map<String, ZoneId> = mapOf(
        "CET" to ZoneOffset.ofHours(1),
        "CEST" to ZoneOffset.ofHours(2),
        "EET" to ZoneOffset.ofHours(2),
        "EEST" to ZoneOffset.ofHours(3),
        "TRT" to ZoneOffset.ofHours(3),
        "KST" to ZoneOffset.ofHours(9),
        "JST" to ZoneOffset.ofHours(9),
        "SGT" to ZoneOffset.ofHours(8),
        "CST" to ZoneOffset.ofHours(8),
        "AEST" to ZoneOffset.ofHours(10),
        "AEDT" to ZoneOffset.ofHours(11),
        "EST" to ZoneOffset.ofHours(-5),
        "EDT" to ZoneOffset.ofHours(-4),
        "PST" to ZoneOffset.ofHours(-8),
        "PDT" to ZoneOffset.ofHours(-7),
        "GMT" to ZoneOffset.UTC,
        "BST" to ZoneOffset.ofHours(1),
        "UTC" to ZoneOffset.UTC
    )

    private val MONTH_MAP = mapOf(
        "jan" to 1, "januari" to 1, "january" to 1,
        "feb" to 2, "februari" to 2, "february" to 2,
        "mar" to 3, "maret" to 3, "march" to 3,
        "apr" to 4, "april" to 4,
        "mei" to 5, "may" to 5,
        "jun" to 6, "juni" to 6, "june" to 6,
        "jul" to 7, "juli" to 7, "july" to 7,
        "agu" to 8, "aug" to 8, "agustus" to 8, "august" to 8,
        "sep" to 9, "sept" to 9, "september" to 9,
        "okt" to 10, "oct" to 10, "oktober" to 10, "october" to 10,
        "nov" to 11, "november" to 11,
        "des" to 12, "dec" to 12, "desember" to 12, "december" to 12
    )

    fun toWibDate(epochMillis: Long): LocalDate {
        return Instant.ofEpochMilli(epochMillis).atZone(WIB_ZONE).toLocalDate()
    }

    fun formatEpochWib(epochMillis: Long, includeClock: Boolean = true): String {
        if (epochMillis <= 0L) return "Belum ditentukan (WIB)"
        val zdt = Instant.ofEpochMilli(epochMillis).atZone(WIB_ZONE)
        return if (includeClock) zdt.format(DATE_TIME_FMT) else zdt.format(DATE_ONLY_FMT)
    }

    fun formatMinuteWib(minuteOfDay: Int): String {
        val nextDay = minuteOfDay >= 1440
        val norm = ((minuteOfDay % 1440) + 1440) % 1440
        val suffix = if (nextDay) " WIB (+1h)" else " WIB"
        return String.format(Locale.US, "%02d:%02d%s", norm / 60, norm % 60, suffix)
    }

    /**
     * Converts date/clock strings tagged with CET, CEST, TRT, KST, JST, SGT, EST, GMT, UTC
     * directly into WIB (Asia/Jakarta, UTC+7), preserving any approximate prefix '~'.
     */
    fun convertWindowToWib(raw: String): String {
        val text = raw.trim()
        if (text.isBlank()) return "WIB"
        if (text.contains("WIB", ignoreCase = true)) return text

        // Pattern: optional ~, day (1-31), month word, year (20xx), optional separator, HH:MM, optional AM/PM, TZ
        val regex = Pattern.compile(
            "(~?)(\\d{1,2})\\s+([A-Za-z]+)\\s+(20\\d{2})[,\\s]+(\\d{1,2})[:.](\\d{2})\\s*(AM|PM)?\\s*(CET|CEST|EET|EEST|TRT|KST|JST|SGT|CST|AEST|AEDT|EST|EDT|PST|PDT|GMT|BST|UTC)",
            Pattern.CASE_INSENSITIVE
        )
        val m = regex.matcher(text)
        if (m.find()) {
            val tilde = m.group(1) ?: ""
            val day = m.group(2)?.toIntOrNull() ?: 1
            val monthStr = m.group(3)?.lowercase() ?: "jan"
            val year = m.group(4)?.toIntOrNull() ?: 2027
            var hour = m.group(5)?.toIntOrNull() ?: 12
            val minute = m.group(6)?.toIntOrNull() ?: 0
            val amPm = m.group(7)?.uppercase()
            if (amPm == "PM" && hour < 12) hour += 12
            else if (amPm == "AM" && hour == 12) hour = 0
            val tzCode = m.group(8)?.uppercase() ?: "UTC"

            val month = MONTH_MAP[monthStr] ?: 1
            val maxDay = YearMonth.of(year, month).lengthOfMonth()
            val sourceZone = FOREIGN_ZONES[tzCode] ?: ZoneOffset.UTC
            val baseDate = LocalDate.of(year, month, day.coerceIn(1, maxDay))
            val sourceLdt = if (hour == 24 && minute == 0) {
                baseDate.plusDays(1).atStartOfDay()
            } else {
                LocalDateTime.of(baseDate.year, baseDate.monthValue, baseDate.dayOfMonth, hour.coerceIn(0, 23), minute.coerceIn(0, 59))
            }
            val sourceTime = ZonedDateTime.of(sourceLdt, sourceZone)
            val wibTime = sourceTime.withZoneSameInstant(WIB_ZONE)
            val prefix = text.substring(0, m.start()).trim()
            val suffix = text.substring(m.end()).trim()
            val formatted = "${tilde}${wibTime.format(DATE_TIME_FMT)}"
            val core = when {
                prefix.isNotEmpty() && !prefix.endsWith(":") -> "$prefix $formatted ($tzCode)"
                prefix.endsWith(":") -> "$prefix $formatted"
                else -> formatted
            }
            return if (suffix.isNotEmpty()) "$core $suffix" else core
        }

        // Convert EVERY standalone "14:00 CET" / "11:59 PM EST" clock token individually
        val clockRegex = Pattern.compile("(\\d{1,2})[:.](\\d{2})\\s*(AM|PM)?\\s*(CET|CEST|EET|EEST|TRT|KST|JST|SGT|CST|AEST|AEDT|EST|EDT|PST|PDT|GMT|BST|UTC)", Pattern.CASE_INSENSITIVE)
        val cm = clockRegex.matcher(text)
        if (cm.find()) {
            val sb = StringBuffer()
            do {
                var hour = cm.group(1)?.toIntOrNull() ?: 12
                val minute = cm.group(2)?.toIntOrNull() ?: 0
                val amPm = cm.group(3)?.uppercase()
                if (amPm == "PM" && hour < 12) hour += 12
                else if (amPm == "AM" && hour == 12) hour = 0
                val tzCode = cm.group(4)?.uppercase() ?: "UTC"
                val srcZone = FOREIGN_ZONES[tzCode] ?: ZoneOffset.UTC
                val srcLdt = if (hour == 24 && minute == 0) {
                    LocalDateTime.of(2027, 1, 16, 0, 0)
                } else {
                    LocalDateTime.of(2027, 1, 15, hour.coerceIn(0, 23), minute.coerceIn(0, 59))
                }
                val wibTime = ZonedDateTime.of(srcLdt, srcZone).withZoneSameInstant(WIB_ZONE)
                val dayShift = if (wibTime.dayOfMonth > 15) " (+1 hari)" else if (wibTime.dayOfMonth < 15) " (-1 hari)" else ""
                val wibClock = String.format(Locale.US, "%02d:%02d WIB%s", wibTime.hour, wibTime.minute, dayShift)
                cm.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(wibClock))
            } while (cm.find())
            cm.appendTail(sb)
            return sb.toString()
        }

        return "$text (WIB)"
    }
}
