package com.example.ofcapp.utils

fun formatOneDecimal(value: Double): String {
    val rounded = ((value * 10).toInt()) / 10.0
    return rounded.toString()
}
