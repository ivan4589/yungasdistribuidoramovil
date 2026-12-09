package com.example.yungasdistribuidora.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

fun Double.roundToTwoDecimals(): Double {
    if (!this.isFinite()) return 0.0
    return BigDecimal.valueOf(this)
        .setScale(2, RoundingMode.HALF_UP)
        .toDouble()
}

fun Double.formatCurrencyBs(): String {
    val rounded = this.roundToTwoDecimals()
    return String.format(Locale.getDefault(), "Bs %.2f", rounded)
}
