
package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import com.example.myapplication.databinding.DesignBinding

class LayoutActivity : BaseActivity() {

    private lateinit var binding: DesignBinding
    private lateinit var preferencesManager: PreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = DesignBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyModeBackground(findViewById(R.id.main_linear_layout))

        preferencesManager = PreferencesManager(this)

        findViewById<com.google.android.material.button.MaterialButton>(
            R.id.btn_back
        ).setOnClickListener {
            finish()
        }

        findViewById<com.google.android.material.button.MaterialButton>(
            R.id.btn_hula
        ).setOnClickListener {
            preferencesManager.setSelectedMode(PreferencesManager.MODE_HULA)
            startActivity(Intent(this, AdminActivity::class.java))
        }

        findViewById<com.google.android.material.button.MaterialButton>(
            R.id.btn_zauber
        ).setOnClickListener {
            preferencesManager.setSelectedMode(PreferencesManager.MODE_ZAUBER)
            startActivity(Intent(this, AdminActivity::class.java))
        }
    }
}
