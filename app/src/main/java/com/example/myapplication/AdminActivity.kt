
package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import com.example.myapplication.databinding.AdminLayoutBinding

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

        binding.btnUserMode.setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
        }

        binding.btnLayout.setOnClickListener {
            startActivity(Intent(this, LayoutActivity::class.java))
        }
    }
}
