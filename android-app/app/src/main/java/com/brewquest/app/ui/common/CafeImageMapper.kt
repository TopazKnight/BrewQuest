package com.brewquest.app.ui.common

import androidx.annotation.DrawableRes
import com.brewquest.app.R

object CafeImageMapper {

    @DrawableRes
    fun drawableFor(cafeId: String): Int = when (cafeId) {
        "jkt-senopati-matcha", "bdg-ciumbuleuit-studio" -> R.drawable.cafe1
        "jkt-menteng-roastery", "jog-kotabaru-library" -> R.drawable.cafe2
        "jkt-kemang-courtyard", "jog-prawirotaman-tea" -> R.drawable.cafe3
        "jkt-pik-coastal", "dps-canggu-sun" -> R.drawable.cafe4
        "bdg-dago-pine", "dps-ubud-canopy" -> R.drawable.cafe5
        "bdg-braga-slowbar", "sby-tunjungan-roast" -> R.drawable.cafe6
        else -> R.drawable.cafe_default
    }
}
