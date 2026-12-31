
package com.example.myapplication

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.Recipe
import com.example.myapplication.databinding.ActivitySpinWheelBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class SpinWheelActivity : BaseActivity() {

    private lateinit var binding: ActivitySpinWheelBinding
    private lateinit var database: AppDatabase

    private var recipes = emptyList<Recipe>()
    private var selectedRecipe: Recipe? = null
    private var isSpinning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivitySpinWheelBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyModeBackground(binding.root)

        database = AppDatabase.getDatabase(this)

        findViewById<View>(R.id.btn_back).setOnClickListener {
            finish()
        }

        findViewById<TextView>(R.id.appbar_title).text = "Cocktail Slot Machine"

        // Initially hide the result buttons.
        binding.slotResultButtons.visibility = View.GONE

        // Load all recipes.
        loadRecipes()

        // Spin button.
        binding.spinWheel.setOnClickListener {
            if (recipes.isEmpty() || isSpinning) return@setOnClickListener

            isSpinning = true

            // Hide any previous result.
            selectedRecipe = null
            binding.slotResultButtons.visibility = View.GONE
            binding.recipeDisplayContainer.visibility = View.GONE

            // Pull the lever down immediately.
            binding.spinWheel.setLeverDown()
            binding.spinWheel.hideStartText()

            // Choose a random cocktail.
            val selectedIndex = recipes.indices.random()
            val recipe = recipes[selectedIndex]

            // Start the slot animation.
            binding.spinWheel.spin(selectedIndex) {

                isSpinning = false
                selectedRecipe = recipe

                // Show the selected cocktail.
                displayRecipe(recipe)

                // Show both buttons after the animation.
                binding.slotResultButtons.visibility = View.VISIBLE
                binding.slotResultButtons.bringToFront()
            }
        }

        // MIX: return the selected recipe to MainActivity.
        binding.btnMix.setOnClickListener {
            val recipe = selectedRecipe ?: return@setOnClickListener

            val resultIntent = Intent().apply {
                putExtra("recipe_id", recipe.id)
            }

            setResult(RESULT_OK, resultIntent)
            finish()
        }

        // NOCH EIN VERSUCH: hide the result and reset the machine.
        binding.btnTryAgain.setOnClickListener {
            selectedRecipe = null

            binding.slotResultButtons.visibility = View.GONE
            binding.recipeDisplayContainer.visibility = View.GONE

            binding.spinWheel.visibility = View.VISIBLE

            // Move the lever back up.
            binding.spinWheel.setLeverUp()
        }
    }

    private fun loadRecipes() {
        lifecycleScope.launch {
            recipes = withContext(Dispatchers.IO) {
                val allRecipes = database.recipeDao().getAllRecipes()

                allRecipes.filter { recipe ->
                    val recipeIngredients =
                        database.recipeIngredientDao()
                            .getIngredientsForRecipe(recipe.id)

                    // Recipes without ingredients are not ready.
                    if (recipeIngredients.isEmpty()) {
                        return@filter false
                    }

                    // Every ingredient must have an assigned pump.
                    recipeIngredients.all { recipeIngredient ->
                        val ingredient =
                            database.ingredientDao()
                                .getIngredientById(recipeIngredient.ingredientId)

                        ingredient?.pumpNumber != null
                    }
                }
            }

            binding.spinWheel.setItems(recipes.map { it.name })
        }
    }

    private fun displayRecipe(recipe: Recipe) {
        binding.recipeDisplayContainer.visibility = View.VISIBLE
        binding.spinWheel.visibility = View.GONE

        binding.tvRecipeDisplayName.text = recipe.name

        val glassImageName = recipe.glassImage ?: "drink"

        val glassInsideId = getDrawableId("${glassImageName}_inside")
        val glassOutlineId = getDrawableId("${glassImageName}_outline")

        val drawable: Drawable? =
            ResourcesCompat.getDrawable(resources, glassInsideId, null)

        binding.ivGlassOutline.setImageResource(glassOutlineId)

        val glassInsideDrawable = drawable?.mutate()

        if (glassInsideDrawable != null) {
            val color = recipe.color ?: "#FFFFFF"

            DrawableCompat.setTint(
                glassInsideDrawable,
                Color.parseColor(color)
            )

            binding.ivGlassDisplay.setImageDrawable(glassInsideDrawable)
        } else {
            binding.ivGlassDisplay.setImageResource(glassInsideId)
        }

        val fruitImage = recipe.fruitImage ?: "mango"
        val fruitDrawableId = getDrawableId(fruitImage)

        binding.ivFruitDisplay.setImageResource(fruitDrawableId)

        // Position the fruit on the glass.
        binding.ivGlassDisplay.post {
            val glassWidth = binding.ivGlassDisplay.width
            val fruitSize = binding.ivGlassDisplay.height / 2

            val params =
                binding.ivFruitDisplay.layoutParams as FrameLayout.LayoutParams

            params.width = fruitSize
            params.height = fruitSize
            params.leftMargin = glassWidth
            params.bottomMargin = 0
            params.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL

            binding.ivFruitDisplay.layoutParams = params
        }
    }

    private fun getDrawableId(name: String): Int {
        return resources.getIdentifier(
            name.lowercase(Locale.ROOT),
            "drawable",
            packageName
        )
    }
}
