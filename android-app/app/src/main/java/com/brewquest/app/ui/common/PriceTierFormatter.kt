package com.brewquest.app.ui.common

object PriceTierFormatter {
    fun format(priceTier: Int): String = when (priceTier) {
        1 -> "Rp 25k–35k"
        2 -> "Rp 35k–60k"
        3 -> "Rp 60k+"
        else -> "Rp 35k–60k"
    }
}
