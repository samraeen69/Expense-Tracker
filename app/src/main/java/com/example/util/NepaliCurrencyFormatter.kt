package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object NepaliCurrencyFormatter {

    private val nepaliDigits = charArrayOf('०', '१', '२', '३', '४', '५', '६', '७', '८', '९')

    private val timeFmtEn = ThreadLocal.withInitial { SimpleDateFormat("h:mm a", Locale.US) }
    private val timeFmtNe = ThreadLocal.withInitial { SimpleDateFormat("h:mm", Locale.US) }
    private val shortDateFmtEn = ThreadLocal.withInitial { SimpleDateFormat("MMM d", Locale.US) }
    private val fullDateFmtEn = ThreadLocal.withInitial { SimpleDateFormat("MMM d, yyyy", Locale.US) }
    private val reminderDateTimeFmtEn = ThreadLocal.withInitial { SimpleDateFormat("MMM d, h:mm a", Locale.US) }

    private val nepaliGregorianMonths = arrayOf(
        "जनवरी", "फेब्रुअरी", "मार्च", "अप्रिल", "मे", "जुन",
        "जुलाई", "अगस्ट", "सेप्टेम्बर", "अक्टोबर", "नोभेम्बर", "डिसेम्बर",
    )

    /**
     * Allows digits and at most one decimal point with up to 2 fractional digits,
     * preventing invalid inputs such as "100.5.2".
     */
    fun sanitizeDecimalInput(raw: String, maxWholeDigits: Int = 10): String {
        val sb = StringBuilder(raw.length)
        var seenDot = false
        var wholeCount = 0
        var decimalCount = 0
        for (ch in raw) {
            when {
                ch.isDigit() -> {
                    if (!seenDot) {
                        if (wholeCount < maxWholeDigits) {
                            sb.append(ch)
                            wholeCount++
                        }
                    } else if (decimalCount < 2) {
                        sb.append(ch)
                        decimalCount++
                    }
                }
                ch == '.' && !seenDot -> {
                    seenDot = true
                    if (sb.isEmpty()) {
                        sb.append('0')
                        wholeCount = 1
                    }
                    sb.append('.')
                }
            }
        }
        return sb.toString()
    }

    fun toDevanagariDigits(input: String, enabled: Boolean = true): String {
        if (!enabled) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(nepaliDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatPercent(value: Int, isNepaliMode: Boolean): String {
        return toDevanagariDigits("$value%", isNepaliMode)
    }

    fun maskedAmount(isNepaliMode: Boolean, short: Boolean = false): String {
        val symbol = if (isNepaliMode) "रु" else "Rs."
        val dots = if (short) "••••" else "••••••"
        return "$symbol $dots"
    }

    /**
     * Formats currency in authentic Nepali / South Asian lakh-crore grouping
     * (e.g., 100000 -> "Rs. 1,00,000" in English, or "रु १,००,०००" in Nepali mode)
     * when [useNepaliGrouping] is true, or standard international 3-digit grouping when false.
     */
    fun formatRs(
        amount: Double,
        useNepaliGrouping: Boolean = true,
        showSign: Boolean = false,
        includeDecimalsIfWhole: Boolean = false,
        isNepaliMode: Boolean = false,
    ): String {
        val totalPaisa = (abs(amount) * 100.0).roundToLong()
        val isNegative = totalPaisa > 0L && amount < 0.0
        val wholePart = totalPaisa / 100L
        val fractional = totalPaisa % 100L

        val formattedWhole = if (useNepaliGrouping) {
            formatNepaliDigits(wholePart)
        } else {
            formatInternationalDigits(wholePart)
        }

        val decimalSuffix = when {
            fractional > 0L -> ".${fractional.toString().padStart(2, '0')}"
            includeDecimalsIfWhole -> ".00"
            else -> ""
        }

        val symbol = if (isNepaliMode) "रु" else "Rs."
        val prefix = when {
            isNegative -> "-$symbol "
            showSign && totalPaisa > 0L && amount > 0.0 -> "+$symbol "
            else -> "$symbol "
        }
        val raw = "$prefix$formattedWhole$decimalSuffix"
        return toDevanagariDigits(raw, isNepaliMode)
    }

    fun formatCompactNumber(
        amount: Double,
        useNepaliGrouping: Boolean = true,
        isNepaliMode: Boolean = false,
    ): String {
        val formatted = formatRs(
            amount = amount,
            useNepaliGrouping = useNepaliGrouping,
            isNepaliMode = isNepaliMode,
        )
        return formatted.removePrefix(if (isNepaliMode) "रु " else "Rs. ")
    }

    private fun formatNepaliDigits(number: Long): String {
        val digits = number.toString()
        if (digits.length <= 3) return digits

        val lastThree = digits.takeLast(3)
        val remaining = digits.dropLast(3)
        val sb = StringBuilder()
        var index = remaining.length
        while (index > 0) {
            val start = (index - 2).coerceAtLeast(0)
            if (sb.isNotEmpty()) sb.insert(0, ',')
            sb.insert(0, remaining.substring(start, index))
            index = start
        }
        return "$sb,$lastThree"
    }

    private fun formatInternationalDigits(number: Long): String {
        val digits = number.toString()
        if (digits.length <= 3) return digits
        val sb = StringBuilder()
        var count = 0
        for (i in digits.length - 1 downTo 0) {
            if (count > 0 && count % 3 == 0) sb.append(',')
            sb.append(digits[i])
            count++
        }
        return sb.reverse().toString()
    }

    /**
     * Formats a timestamp cleanly as Today / Yesterday (including Dec 31 -> Jan 1 year rollover!)
     * or a calendar date in AD or Bikram Sambat (BS), reusing cached ThreadLocal formatters.
     */
    fun formatRelativeDate(
        timestampMillis: Long,
        isNepaliMode: Boolean = false,
        useBsCalendar: Boolean = false,
    ): String {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val yesterday = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }

        val isToday = now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
        val isYesterday = yesterday.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            yesterday.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
        val sameYear = now.get(Calendar.YEAR) == target.get(Calendar.YEAR)

        val dateObj = Date(timestampMillis)

        if (!isNepaliMode) {
            val timeStr = timeFmtEn.get()?.format(dateObj).orEmpty()
            return when {
                isToday -> "Today, $timeStr"
                isYesterday -> "Yesterday, $timeStr"
                useBsCalendar -> {
                    val bsNow = BikramSambatCalendar.fromMillis(now.timeInMillis)
                    val bsTarget = BikramSambatCalendar.fromMillis(timestampMillis)
                    if (bsTarget != null) {
                        BikramSambatCalendar.formatBsShort(
                            bs = bsTarget,
                            isNepali = false,
                            includeYear = bsNow == null || bsNow.year != bsTarget.year,
                        )
                    } else if (sameYear) {
                        shortDateFmtEn.get()?.format(dateObj).orEmpty()
                    } else {
                        fullDateFmtEn.get()?.format(dateObj).orEmpty()
                    }
                }
                sameYear -> shortDateFmtEn.get()?.format(dateObj).orEmpty()
                else -> fullDateFmtEn.get()?.format(dateObj).orEmpty()
            }
        }

        val nepaliTime = timeFmtNe.get()?.format(dateObj).orEmpty()
        val hourOfDay = target.get(Calendar.HOUR_OF_DAY)
        val period = when {
            hourOfDay < 12 -> "बिहान"
            hourOfDay < 17 -> "दिउँसो"
            hourOfDay < 20 -> "साँझ"
            else -> "राति"
        }

        if (isToday) return "आज, $period ${toDevanagariDigits(nepaliTime, true)}"
        if (isYesterday) return "हिजो, $period ${toDevanagariDigits(nepaliTime, true)}"

        if (useBsCalendar) {
            val bsNow = BikramSambatCalendar.fromMillis(now.timeInMillis)
            val bsTarget = BikramSambatCalendar.fromMillis(timestampMillis)
            if (bsTarget != null) {
                return BikramSambatCalendar.formatBsShort(
                    bs = bsTarget,
                    isNepali = true,
                    includeYear = bsNow == null || bsNow.year != bsTarget.year,
                )
            }
        }

        val monthName = nepaliGregorianMonths[target.get(Calendar.MONTH)]
        val dayNum = toDevanagariDigits(target.get(Calendar.DAY_OF_MONTH).toString(), true)
        val yearNum = toDevanagariDigits(target.get(Calendar.YEAR).toString(), true)
        return if (sameYear) "$monthName $dayNum" else "$monthName $dayNum, $yearNum"
    }

    fun formatDateLabel(
        timestampMillis: Long,
        isNepaliMode: Boolean = false,
        useBsCalendar: Boolean = false,
    ): String {
        if (useBsCalendar) {
            val bs = BikramSambatCalendar.fromMillis(timestampMillis)
            if (bs != null) {
                return BikramSambatCalendar.formatBsShort(bs, isNepaliMode, includeYear = true)
            }
        }
        val dateObj = Date(timestampMillis)
        if (!isNepaliMode) {
            return fullDateFmtEn.get()?.format(dateObj).orEmpty()
        }
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val monthName = nepaliGregorianMonths[cal.get(Calendar.MONTH)]
        val dayNum = toDevanagariDigits(cal.get(Calendar.DAY_OF_MONTH).toString(), true)
        val yearNum = toDevanagariDigits(cal.get(Calendar.YEAR).toString(), true)
        return "$monthName $dayNum, $yearNum"
    }

    fun formatTimeLabel(
        timestampMillis: Long,
        isNepaliMode: Boolean = false,
    ): String {
        val dateObj = Date(timestampMillis)
        if (!isNepaliMode) {
            return timeFmtEn.get()?.format(dateObj).orEmpty()
        }
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val hourOfDay = cal.get(Calendar.HOUR_OF_DAY)
        val period = when {
            hourOfDay < 12 -> "बिहान"
            hourOfDay < 17 -> "दिउँसो"
            hourOfDay < 20 -> "साँझ"
            else -> "राति"
        }
        val timeDigits = toDevanagariDigits(timeFmtNe.get()?.format(dateObj).orEmpty(), true)
        return "$period $timeDigits"
    }

    fun formatReminderDateTime(
        timestampMillis: Long,
        isNepaliMode: Boolean = false,
        useBsCalendar: Boolean = false,
    ): String {
        val timePart = formatTimeLabel(timestampMillis, isNepaliMode)
        if (useBsCalendar) {
            val bs = BikramSambatCalendar.fromMillis(timestampMillis)
            if (bs != null) {
                val datePart = BikramSambatCalendar.formatBsShort(bs, isNepaliMode, includeYear = false)
                return "$datePart, $timePart"
            }
        }
        val dateObj = Date(timestampMillis)
        if (!isNepaliMode) {
            val datePart = shortDateFmtEn.get()?.format(dateObj).orEmpty()
            return "$datePart, $timePart"
        }
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val monthName = nepaliGregorianMonths[cal.get(Calendar.MONTH)]
        val dayNum = toDevanagariDigits(cal.get(Calendar.DAY_OF_MONTH).toString(), true)
        return "$monthName $dayNum, $timePart"
    }
}
