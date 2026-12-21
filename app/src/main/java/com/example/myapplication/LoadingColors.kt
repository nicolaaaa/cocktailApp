
package com.example.myapplication

import android.graphics.Color

data class LoadingColors(
    val background: Int = Color.BLACK,
    val mainCloud: Int = Color.parseColor("#E8F5FF"),
    val secondaryCloud: Int = Color.parseColor("#B3E5FF"),
    val accent: Int = Color.parseColor("#81D4FA"),
    val textColor: Int = Color.WHITE
)
