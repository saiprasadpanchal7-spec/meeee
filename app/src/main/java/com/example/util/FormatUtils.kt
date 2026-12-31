package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object IndianCurrencyFormatter {

    /**
     * Formats an amount stored in paise (1 INR = 100 paise) using strict Indian numbering rules:
     * e.g., 123456789 -> ₹12,34,567.89, 100000 -> ₹1,000
     */
    fun formatPaise(
        paise: Long,
        includeSign: Boolean = false,
        forceDecimals: Boolean = false
    ): String {
        val negative = paise < 0
        val absPaise = abs(paise)
        val rupees = absPaise / 100
        val remPaise = absPaise % 100

        val formattedRupees = formatIndianInteger(rupees)
        val decimalPart = when {
            forceDecimals -> ".%02d".format(Locale.US, remPaise)
            remPaise != 0L -> ".%02d".format(Locale.US, remPaise)
            else -> ""
        }

        val prefix = when {
            negative -> "-₹"
            includeSign && paise > 0 -> "+₹"
            else -> "₹"
        }
        return "$prefix$formattedRupees$decimalPart"
    }

    /**
     * Compact Indian formatting for chart axes and tight chips (e.g., ₹1.2K, ₹4.5L, ₹2.1Cr).
     */
    fun formatCompact(paise: Long): String {
        val absRupees = abs(paise) / 100.0
        val sign = if (paise < 0) "-" else ""
        return when {
            absRupees >= 1_00_00_000.0 -> "${sign}₹%.1fCr".format(Locale.US, absRupees / 1_00_00_000.0)
            absRupees >= 1_00_000.0 -> "${sign}₹%.1fL".format(Locale.US, absRupees / 1_00_000.0)
            absRupees >= 1_000.0 -> "${sign}₹%.1fK".format(Locale.US, absRupees / 1_000.0)
            else -> "${sign}₹${absRupees.roundToLong()}"
        }
    }

    fun formatIndianInteger(value: Long): String {
        val digits = value.toString()
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val remaining = digits.dropLast(3)
        val grouped = remaining.reversed()
            .chunked(2)
            .joinToString(",")
            .reversed()
        return "$grouped,$lastThree"
    }

    fun parseRupeesToPaise(input: String): Long? {
        val cleaned = input.trim().replace(",", "").replace("₹", "")
        if (cleaned.isEmpty()) return null
        val value = cleaned.toDoubleOrNull() ?: return null
        if (value < 0 || value.isNaN() || value.isInfinite()) return null
        return (value * 100.0).roundToLong()
    }

    fun sanitizeAmountInput(input: String): String {
        val filtered = input.filter { it.isDigit() || it == '.' }
        val firstDot = filtered.indexOf('.')
        if (firstDot == -1) return filtered.take(10)
        val beforeDot = filtered.substring(0, firstDot).take(10)
        val afterDot = filtered.substring(firstDot + 1).replace(".", "").take(2)
        return "$beforeDot.$afterDot"
    }

    fun paiseToPlainRupees(paise: Long): String {
        val absPaise = abs(paise)
        val rupees = absPaise / 100
        val remPaise = absPaise % 100
        val sign = if (paise < 0) "-" else ""
        return if (remPaise == 0L) {
            "$sign$rupees"
        } else {
            "$sign$rupees.%02d".format(Locale.US, remPaise)
        }
    }
}

object DateUtils {
    private val dayMonthYearFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)
    private val dayMonthFormat = SimpleDateFormat("dd MMM", Locale.US)
    private val monthYearFormat = SimpleDateFormat("MMMM yyyy", Locale.US)
    private val shortMonthFormat = SimpleDateFormat("MMM", Locale.US)
    private val weekdayDateFormat = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US)
    private val isoDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val fileTimestampFormat = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US)

    fun startOfDay(timeMillis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfDay(timeMillis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = timeMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun startOfMonth(year: Int, monthZeroBased: Int): Long {
        return Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfMonth(year: Int, monthZeroBased: Int): Long {
        return Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun daysInMonth(year: Int, monthZeroBased: Int): Int {
        return Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun dayOfMonth(timeMillis: Long): Int {
        return Calendar.getInstance().apply {
            this.timeInMillis = timeMillis
        }.get(Calendar.DAY_OF_MONTH)
    }

    fun yearMonthOf(timeMillis: Long): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply { this.timeInMillis = timeMillis }
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun addDays(timeMillis: Long, deltaDays: Int): Long {
        return Calendar.getInstance().apply {
            this.timeInMillis = startOfDay(timeMillis)
            add(Calendar.DAY_OF_YEAR, deltaDays)
        }.timeInMillis
    }

    fun shiftMonth(year: Int, monthZeroBased: Int, deltaMonths: Int): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun isSameDay(aMillis: Long, bMillis: Long): Boolean {
        return startOfDay(aMillis) == startOfDay(bMillis)
    }

    fun isToday(timeMillis: Long): Boolean = isSameDay(timeMillis, System.currentTimeMillis())

    fun isYesterday(timeMillis: Long): Boolean =
        isSameDay(timeMillis, addDays(System.currentTimeMillis(), -1))

    fun formatSmartDate(timeMillis: Long): String {
        return when {
            isToday(timeMillis) -> "Today"
            isYesterday(timeMillis) -> "Yesterday"
            else -> dayMonthYearFormat.format(Date(timeMillis))
        }
    }

    fun formatFullDate(timeMillis: Long): String = weekdayDateFormat.format(Date(timeMillis))

    fun formatDate(timeMillis: Long): String = dayMonthYearFormat.format(Date(timeMillis))

    fun formatShortDate(timeMillis: Long): String = dayMonthFormat.format(Date(timeMillis))

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return monthYearFormat.format(cal.time)
    }

    fun formatShortMonth(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return shortMonthFormat.format(cal.time)
    }

    fun formatIsoDate(timeMillis: Long): String = isoDateFormat.format(Date(timeMillis))

    fun formatFileTimestamp(timeMillis: Long = System.currentTimeMillis()): String =
        fileTimestampFormat.format(Date(timeMillis))

    fun normalizePickerUtcToLocalDay(utcMillis: Long): Long {
        val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        return Calendar.getInstance().apply {
            clear()
            set(
                utcCal.get(Calendar.YEAR),
                utcCal.get(Calendar.MONTH),
                utcCal.get(Calendar.DAY_OF_MONTH),
                12,
                0,
                0
            )
        }.timeInMillis
    }

    fun localDayToPickerUtc(localMillis: Long): Long {
        val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
        return Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
        }.timeInMillis
    }
}
