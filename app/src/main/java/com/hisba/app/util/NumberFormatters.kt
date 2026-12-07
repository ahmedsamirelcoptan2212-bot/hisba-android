package com.hisba.app.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object NumberFormatters {
    private val symbols = DecimalFormatSymbols(Locale("ar")).apply {
        groupingSeparator = '،'
    }
    private val df = DecimalFormat("#,##0.##", symbols)

    fun money(amount: Double): String {
        return "${df.format(amount)} ج.م"
    }
}
