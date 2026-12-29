package com.bodytracker.ui.common

import android.os.Build
import android.text.format.DateFormat
import androidx.appcompat.app.AppCompatDelegate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** The language chosen in the app; Android only makes it the default locale from version 13. */
private val locale: Locale
    get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Locale.getDefault()
    } else {
        AppCompatDelegate.getApplicationLocales()[0] ?: Locale.getDefault()
    }

fun formatNumber(value: Float): String = "%.1f".format(locale, value)

fun formatValue(value: Float, unit: String): String = "${formatNumber(value)} $unit"

/** Signed change with one decimal, or null when it rounds to zero. */
fun formatChange(from: Float, to: Float, unit: String): String? {
    val tenths = (to * 10).roundToInt() - (from * 10).roundToInt()
    if (tenths == 0) return null
    val sign = if (tenths > 0) "+" else "−"
    return "$sign${formatValue(abs(tenths) / 10f, unit)}"
}

fun formatDate(ts: Long): String = format(ts, "ddMMMyyyy")

fun formatDateTime(ts: Long): String =
    "${formatDate(ts)} · ${SimpleDateFormat("HH:mm", locale).format(Date(ts))}"

fun formatDayMonth(ts: Long): String = format(ts, "ddMM")

/** Orders and separates the fields of [skeleton] the way the language does. */
private fun format(ts: Long, skeleton: String): String =
    SimpleDateFormat(DateFormat.getBestDateTimePattern(locale, skeleton), locale).format(Date(ts))
