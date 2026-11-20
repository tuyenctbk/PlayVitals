package com.example.data.model

import androidx.annotation.StringRes
import com.example.R

enum class ThemeMode(
    @param:StringRes val displayNameRes: Int,
    @param:StringRes val descriptionRes: Int,
    @param:StringRes val shortNameRes: Int,
    @param:StringRes val subNameRes: Int
) {
    SYSTEM(
        displayNameRes = R.string.theme_system_name,
        descriptionRes = R.string.theme_system_desc,
        shortNameRes = R.string.theme_system_short,
        subNameRes = R.string.theme_system_sub
    ),
    DARK(
        displayNameRes = R.string.theme_dark_name,
        descriptionRes = R.string.theme_dark_desc,
        shortNameRes = R.string.theme_dark_short,
        subNameRes = R.string.theme_dark_sub
    ),
    LIGHT(
        displayNameRes = R.string.theme_light_name,
        descriptionRes = R.string.theme_light_desc,
        shortNameRes = R.string.theme_light_short,
        subNameRes = R.string.theme_light_sub
    )
}
