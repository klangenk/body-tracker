package com.bodytracker.ui.common

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

fun formatNumber(kg: Float): String = "%.1f".format(kg)

fun formatWeight(kg: Float): String = "${formatNumber(kg)} kg"

/** Signed change with one decimal, or null when it rounds to zero. */
fun formatChange(from: Float, to: Float): String? {
    val tenths = (to * 10).roundToInt() - (from * 10).roundToInt()
    if (tenths == 0) return null
    val sign = if (tenths > 0) "+" else "−"
    return "$sign${formatWeight(abs(tenths) / 10f)}"
}

fun formatDate(ts: Long): String =
    SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(ts))

fun formatDateTime(ts: Long): String =
    SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault()).format(Date(ts))
