package com.example.util

import java.util.Calendar

data class BsDate(
    val year: Int,
    val month: Int, // 1..12 (1 = Baisakh, 12 = Chaitra)
    val day: Int,   // 1..32
)

data class BsMonthYear(
    val year: Int,
    val month: Int, // 1..12
)

/**
 * Authentic Bikram Sambat (BS) <-> Gregorian (AD) converter covering BS 2070..2095 (AD 2013..2039).
 * Uses civil day-number arithmetic (immune to DST transitions) anchored at:
 *   BS 2070-01-01 (Baisakh 1, 2070) == AD 2013-04-14.
 */
object BikramSambatCalendar {

    private const val MIN_BS_YEAR = 2070
    private const val MAX_BS_YEAR = 2095

    private val epochAdDayNumber: Long = toCivilDayNumber(2013, 4, 14)

    private val bsMonthDays: Map<Int, IntArray> = mapOf(
        2070 to intArrayOf(31, 31, 31, 32, 31, 31, 29, 30, 30, 29, 30, 30),
        2071 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2072 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 29, 30, 29, 30, 30),
        2073 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 31),
        2074 to intArrayOf(31, 31, 31, 32, 31, 31, 30, 29, 30, 29, 30, 30),
        2075 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2076 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
        2077 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        2078 to intArrayOf(31, 31, 31, 32, 31, 31, 30, 29, 30, 29, 30, 30),
        2079 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2080 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
        2081 to intArrayOf(31, 31, 32, 32, 31, 30, 30, 30, 29, 30, 30, 30),
        2082 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2083 to intArrayOf(31, 31, 32, 31, 31, 30, 30, 30, 29, 30, 30, 30),
        2084 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
        2085 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        2086 to intArrayOf(31, 31, 31, 32, 31, 31, 30, 29, 30, 29, 30, 30),
        2087 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2088 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
        2089 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        2090 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2091 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2092 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 29, 30, 30),
        2093 to intArrayOf(31, 32, 31, 32, 31, 30, 30, 30, 29, 30, 29, 31),
        2094 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
        2095 to intArrayOf(31, 31, 32, 31, 31, 31, 30, 29, 30, 29, 30, 30),
    )

    private val enMonths = arrayOf(
        "Baisakh", "Jestha", "Ashar", "Shrawan", "Bhadra", "Ashwin",
        "Kartik", "Mangsir", "Poush", "Magh", "Falgun", "Chaitra",
    )

    private val neMonths = arrayOf(
        "बैशाख", "जेठ", "असार", "साउन", "भदौ", "असोज",
        "कात्तिक", "मंसिर", "पुस", "माघ", "फागुन", "चैत",
    )

    fun monthName(month: Int, isNepali: Boolean): String {
        val idx = (month - 1).coerceIn(0, 11)
        return if (isNepali) neMonths[idx] else enMonths[idx]
    }

    fun fromMillis(epochMillis: Long): BsDate? {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
        return adToBs(
            adYear = cal.get(Calendar.YEAR),
            adMonth = cal.get(Calendar.MONTH) + 1,
            adDay = cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun adToBs(adYear: Int, adMonth: Int, adDay: Int): BsDate? {
        var remainingDays = toCivilDayNumber(adYear, adMonth, adDay) - epochAdDayNumber
        if (remainingDays < 0L) return null

        for (bsYear in MIN_BS_YEAR..MAX_BS_YEAR) {
            val months = bsMonthDays[bsYear] ?: break
            val yearTotal = months.sum().toLong()
            if (remainingDays < yearTotal) {
                for (mIdx in 0..11) {
                    val mDays = months[mIdx].toLong()
                    if (remainingDays < mDays) {
                        return BsDate(
                            year = bsYear,
                            month = mIdx + 1,
                            day = remainingDays.toInt() + 1,
                        )
                    }
                    remainingDays -= mDays
                }
            }
            remainingDays -= yearTotal
        }
        return null
    }

    /**
     * Converts a BS date to local midnight epoch millis (00:00:00.000).
     */
    fun bsToAdMidnightMillis(bsYear: Int, bsMonth: Int, bsDay: Int): Long? {
        if (bsYear !in MIN_BS_YEAR..MAX_BS_YEAR || bsMonth !in 1..12) return null
        val targetMonths = bsMonthDays[bsYear] ?: return null
        val maxDay = targetMonths[bsMonth - 1]
        if (bsDay !in 1..maxDay) return null

        var totalOffset = 0L
        for (y in MIN_BS_YEAR until bsYear) {
            totalOffset += bsMonthDays[y]?.sum()?.toLong() ?: return null
        }
        for (m in 0 until (bsMonth - 1)) {
            totalOffset += targetMonths[m].toLong()
        }
        totalOffset += (bsDay - 1).toLong()

        val (adY, adM, adD) = fromCivilDayNumber(epochAdDayNumber + totalOffset)
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, adY)
            set(Calendar.MONTH, adM - 1)
            set(Calendar.DAY_OF_MONTH, adD)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    /**
     * Returns [startInclusive, endExclusive) epoch millis for the given BS month.
     */
    fun bsMonthBoundsMillis(bsYear: Int, bsMonth: Int): Pair<Long, Long>? {
        val start = bsToAdMidnightMillis(bsYear, bsMonth, 1) ?: return null
        val next = shiftBsMonth(BsMonthYear(bsYear, bsMonth), 1)
        val end = bsToAdMidnightMillis(next.year, next.month, 1) ?: run {
            val days = bsMonthDays[bsYear]?.getOrNull(bsMonth - 1) ?: 30
            start + days * 86_400_000L
        }
        return start to end
    }

    fun shiftBsMonth(current: BsMonthYear, deltaMonths: Int): BsMonthYear {
        val total = (current.year * 12 + (current.month - 1)) + deltaMonths
        val newYear = (total / 12).coerceIn(MIN_BS_YEAR, MAX_BS_YEAR)
        val newMonth = (total % 12 + 12) % 12 + 1
        return BsMonthYear(newYear, newMonth)
    }

    fun formatBsShort(bs: BsDate, isNepali: Boolean, includeYear: Boolean = false): String {
        val mName = monthName(bs.month, isNepali)
        val dayStr = NepaliCurrencyFormatter.toDevanagariDigits(bs.day.toString(), isNepali)
        return if (includeYear) {
            val yrStr = NepaliCurrencyFormatter.toDevanagariDigits(bs.year.toString(), isNepali)
            "$mName $dayStr, $yrStr"
        } else {
            "$mName $dayStr"
        }
    }

    fun formatBsMonthHeader(bsMonth: BsMonthYear, isNepali: Boolean): String {
        val mName = monthName(bsMonth.month, isNepali)
        val yrStr = NepaliCurrencyFormatter.toDevanagariDigits(bsMonth.year.toString(), isNepali)
        return if (isNepali) "$mName $yrStr" else "$mName $yrStr BS"
    }

    /**
     * Howard Hinnant's civil-from-days / days-from-civil algorithm:
     * exact Gregorian calendar day index with zero DST or timezone drift.
     */
    private fun toCivilDayNumber(year: Int, month: Int, day: Int): Long {
        val y = year - if (month <= 2) 1 else 0
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val doy = (153 * (month + if (month > 2) -3 else 9) + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era.toLong() * 146097L + doe.toLong() - 719468L
    }

    private fun fromCivilDayNumber(zInput: Long): Triple<Int, Int, Int> {
        val z = zInput + 719468L
        val era = (if (z >= 0L) z else z - 146096L) / 146097L
        val doe = (z - era * 146097L).toInt()
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        var y = yoe + era.toInt() * 400
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = doy - (153 * mp + 2) / 5 + 1
        val m = mp + if (mp < 10) 3 else -9
        if (m <= 2) y += 1
        return Triple(y, m, d)
    }
}
