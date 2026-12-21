
package com.example.myapplication

import android.os.Bundle
import android.util.DisplayMetrics
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.databinding.MenuBinding
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

class MenuActivity : BaseActivity() {

    private lateinit var binding: MenuBinding
    private lateinit var adapter: RecipeAdapter
    private lateinit var db: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = MenuBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyModeBackground(binding.recipeList)

        db = AppDatabase.getDatabase(this)

        findViewById<MaterialButton>(R.id.btn_back).setOnClickListener {
            finish()
        }

        findViewById<TextView>(R.id.appbar_title).text = "Menü"

        val displayMetrics: DisplayMetrics = resources.displayMetrics

        if (displayMetrics.widthPixels / displayMetrics.density < 600f) {
            binding.recipeList.setPadding(2, 2, 2, 2)
        } else {
            binding.recipeList.setPadding(16, 16, 16, 16)
        }

        adapter = RecipeAdapter {
            loadRecipes()
        }

        binding.recipeList.layoutManager = LinearLayoutManager(this)
        binding.recipeList.adapter = adapter

        loadRecipes()
    }

    private fun loadRecipes() {
        lifecycleScope.launch {
            val recipes = db.recipeDao().getAllRecipes()
            adapter.submitList(recipes)
        }
    }
}
