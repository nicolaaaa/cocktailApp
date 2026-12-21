
package com.example.myapplication

import android.content.Context
import android.content.SharedPreferences

class PreferencesManager(context: Context) {

    private val sharedPreferences: SharedPreferences =
        context.getSharedPreferences("app_preferences", Context.MODE_PRIVATE)

    fun setSelectedMode(mode: String) {
        sharedPreferences.edit()
            .putString(KEY_SELECTED_MODE, mode)
            .apply()
    }

    fun getSelectedMode(): String {
        return sharedPreferences.getString(
            KEY_SELECTED_MODE,
            MODE_HULA
        ) ?: MODE_HULA
    }

    fun isHulaMode(): Boolean {
        return getSelectedMode() == MODE_HULA
    }

    fun isZauberMode(): Boolean {
        return getSelectedMode() == MODE_ZAUBER
    }

    companion object {
        private const val KEY_SELECTED_MODE = "selected_mode"

        const val MODE_HULA = "hula"
        const val MODE_ZAUBER = "zauber"
    }
}
