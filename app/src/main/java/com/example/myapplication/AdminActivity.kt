
package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import com.example.myapplication.databinding.AdminLayoutBinding
import com.google.android.material.button.MaterialButton

class AdminActivity : BaseActivity() {

    private lateinit var binding: AdminLayoutBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = AdminLayoutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyModeBackground(binding.root)

        binding.btnNewRecipe.setOnClickListener {
            startActivity(Intent(this, NewRecipeActivity::class.java))
        }

        binding.btnTesting.setOnClickListener {
            startActivity(Intent(this, TestActivity::class.java))
        }

        findViewById<TextView>(R.id.appbar_title).text = "Einstellungen"

        findViewById<MaterialButton>(R.id.btn_back).setOnClickListener {
            finish()
        }

//        binding.btnUserMode.setOnClickListener {
//            startActivity(Intent(this, MainActivity::class.java))
//        }

        binding.btnLayout.setOnClickListener {
            startActivity(Intent(this, LayoutActivity::class.java))
        }

        binding.btnSettings.setOnClickListener {
            startActivity(Intent(this, StatisticsActivity::class.java))
        }

        binding.btnZutaten.setOnClickListener {
            startActivity(Intent(this, IngredientActivity::class.java))
        }

    }

    override fun onResume() {
        super.onResume()

        applyModeBackground(binding.root)
    }
}
