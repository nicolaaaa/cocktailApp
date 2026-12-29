package com.example.myapplication

import android.os.Bundle
import android.util.DisplayMetrics
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.databinding.MenuBinding
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

class MenuActivity : BaseActivity() {

    private lateinit var binding: MenuBinding
    private lateinit var adapter: RecipeAdapter
    private lateinit var db: AppDatabase

    private var allRecipes = emptyList<com.example.myapplication.data.Recipe>()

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

        // Default: only recipes with all ingredients assigned.
        binding.switchShowAllRecipes.isChecked = false

        binding.switchShowAllRecipes.setOnCheckedChangeListener { _, _ ->
            displayRecipes()
        }

        loadRecipes()
    }

    private fun loadRecipes() {
        lifecycleScope.launch {
            allRecipes = db.recipeDao().getAllRecipes()
            displayRecipes()
        }
    }

    private fun displayRecipes() {
        lifecycleScope.launch {

            val showAll = binding.switchShowAllRecipes.isChecked

            if (showAll) {
                adapter.submitList(allRecipes)
                return@launch
            }

            val filteredRecipes = allRecipes.filter { recipe ->

                val recipeIngredients = db.recipeIngredientDao()
                    .getIngredientsForRecipe(recipe.id)

                // Recipes without ingredients are not considered ready.
                if (recipeIngredients.isEmpty()) {
                    return@filter false
                }

                // Every ingredient must have an assigned pump.
                recipeIngredients.all { recipeIngredient ->

                    val ingredient = db.ingredientDao()
                        .getIngredientById(recipeIngredient.ingredientId)

                    ingredient?.pumpNumber != null
                }
            }

            adapter.submitList(filteredRecipes)
        }
    }
}