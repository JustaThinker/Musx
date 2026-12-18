package com.musx.player.data.model

import androidx.annotation.DrawableRes
import com.musx.player.R

/**
 * Selectable launcher app icons ported from SonicSpace's icon system.
 */
enum class AppIconType(
    val value: Int,
    val title: String,
    val description: String,
    @DrawableRes val iconRes: Int,
    val aliasClassName: String,
    val zoomOutPreview: Boolean = false,
) {
    DEFAULT(
        value = 0,
        title = "New Icon",
        description = "The standard vibrant icon",
        iconRes = R.mipmap.ic_launcher,
        aliasClassName = "com.musx.player.MainActivityAlias",
    ),
    SLATE_BLUE(
        value = 1,
        title = "Slate Blue",
        description = "A sleek slate blue gradient icon",
        iconRes = R.mipmap.slate_blue_icon,
        aliasClassName = "com.musx.player.MainActivitySlateBlue",
    ),
    OLIVE_GREEN(
        value = 2,
        title = "Olive Green",
        description = "An earthy olive green gradient icon",
        iconRes = R.mipmap.olive_green_icon,
        aliasClassName = "com.musx.player.MainActivityOliveGreen",
    ),
    PLUM_PURPLE(
        value = 3,
        title = "Plum Purple",
        description = "An elegant plum purple gradient icon",
        iconRes = R.mipmap.plum_purple_icon,
        aliasClassName = "com.musx.player.MainActivityPlumPurple",
    ),
    METALLIC(
        value = 4,
        title = "Metallic",
        description = "A sleek 3D metallic icon",
        iconRes = R.mipmap.metallic_icon,
        aliasClassName = "com.musx.player.MainActivityMetallic",
    ),
    MUSIC_KITTY(
        value = 5,
        title = "Music Kitty",
        description = "A cute fluffy kitten holding the note",
        iconRes = R.mipmap.music_kitty_icon,
        aliasClassName = "com.musx.player.MainActivityMusicKitty",
        zoomOutPreview = true,
    ),
    WIERD_CAT(
        value = 6,
        title = "Wierd Cat",
        description = "A quirky cat by ! Udransh...",
        iconRes = R.mipmap.wierd_cat_icon,
        aliasClassName = "com.musx.player.MainActivityWierdCat",
        zoomOutPreview = true,
    );
}
