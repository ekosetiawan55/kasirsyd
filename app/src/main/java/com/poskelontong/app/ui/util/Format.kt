package com.poskelontong.app.ui.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val rpFormat = NumberFormat.getNumberInstance(Locale("in", "ID"))

fun formatRp(value: Long): String = "Rp " + rpFormat.format(value)

fun formatQty(qty: Double): String =
    if (qty % 1.0 == 0.0) qty.toInt().toString() else String.format(Locale.US, "%.2f", qty)

fun formatDate(millis: Long, pattern: String = "dd/MM/yyyy HH:mm"): String =
    SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))
