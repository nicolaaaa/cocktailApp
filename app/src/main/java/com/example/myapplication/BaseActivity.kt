
package com.example.myapplication

import android.os.Bundle
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity

open class BaseActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = 0
    }

    protected fun applyModeBackground(rootLayout: ViewGroup) {
        val backgroundDrawable = if (
            PreferencesManager(this).isZauberMode()
        ) {
            R.drawable.star_bg
        } else {
            R.drawable.wood_bg
        }

        rootLayout.setBackgroundResource(backgroundDrawable)
    }
}
