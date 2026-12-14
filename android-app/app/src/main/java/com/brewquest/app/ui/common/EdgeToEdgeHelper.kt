package com.brewquest.app.ui.common

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

object EdgeToEdgeHelper {
    fun applySystemBarInsets(
        view: View,
        applyTop: Boolean = false,
        applyBottom: Boolean = false,
        applyHorizontal: Boolean = false,
        includeIme: Boolean = false
    ) {
        val initialLeft = view.paddingLeft
        val initialTop = view.paddingTop
        val initialRight = view.paddingRight
        val initialBottom = view.paddingBottom

        val mask = if (includeIme) {
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime()
        } else {
            WindowInsetsCompat.Type.systemBars()
        }

        ViewCompat.setOnApplyWindowInsetsListener(view) { target, windowInsets ->
            val insets = windowInsets.getInsets(mask)
            target.updatePadding(
                left = if (applyHorizontal) initialLeft + insets.left else initialLeft,
                top = if (applyTop) initialTop + insets.top else initialTop,
                right = if (applyHorizontal) initialRight + insets.right else initialRight,
                bottom = if (applyBottom) initialBottom + insets.bottom else initialBottom
            )
            windowInsets
        }
        ViewCompat.requestApplyInsets(view)
    }
}
