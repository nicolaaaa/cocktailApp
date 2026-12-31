
package com.example.myapplication

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.Recipe
import com.example.myapplication.databinding.ItemRecipeBinding
import kotlinx.coroutines.launch
import java.util.Locale
import android.view.View

class RecipeAdapter(
    private val onDeleteSuccess: () -> Unit = {}
) : RecyclerView.Adapter<RecipeAdapter.RecipeViewHolder>() {

    private var items: List<Recipe> = emptyList()

    fun submitList(list: List<Recipe>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): RecipeViewHolder {
        val binding = ItemRecipeBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return RecipeViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: RecipeViewHolder,
        position: Int
    ) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class RecipeViewHolder(
        private val binding: ItemRecipeBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(recipe: Recipe) {
            binding.tvRecipeName.text = recipe.name
            binding.tvRecipeId.text = recipe.id.toString()

            // Instructions
            val startInstructions = recipe.instructionsStart
                ?.trim()
                .orEmpty()

            val endInstructions = recipe.instructionsEnd
                ?.trim()
                .orEmpty()

            binding.instructionsStartContainer.visibility =
                if (startInstructions.isNotEmpty()) View.VISIBLE else View.GONE

            binding.instructionsEndContainer.visibility =
                if (endInstructions.isNotEmpty()) View.VISIBLE else View.GONE

            binding.tvInstructionsStart.text = startInstructions
            binding.tvInstructionsEnd.text = endInstructions

            binding.instructionsContainer.visibility =
                if (startInstructions.isNotEmpty() || endInstructions.isNotEmpty()) {
                    View.VISIBLE
                } else {
                    View.GONE
                }

            // Glass image
            val glassImageName = recipe.glassImage ?: "drink"

            val glassInsideId = getDrawableId("${glassImageName}_inside")
            val glassOutlineId = getDrawableId("${glassImageName}_outline")

            val glassDrawable = ResourcesCompat.getDrawable(
                itemView.context.resources,
                glassInsideId,
                null
            )?.mutate()

            if (glassDrawable != null) {
                try {
                    DrawableCompat.setTint(
                        glassDrawable,
                        Color.parseColor(recipe.color ?: "#FFFFFF")
                    )
                } catch (_: IllegalArgumentException) {
                    DrawableCompat.setTint(
                        glassDrawable,
                        Color.WHITE
                    )
                }

                binding.ivGlass.setImageDrawable(glassDrawable)
            } else {
                binding.ivGlass.setImageResource(glassInsideId)
            }

            if (glassOutlineId != 0) {
                binding.ivGlassOutline.setImageResource(glassOutlineId)
            }

            // Fruit image
            val fruitImage = recipe.fruitImage ?: "mango"
            val fruitId = getDrawableId(fruitImage)

            if (fruitId != 0) {
                binding.ivFruit.setImageResource(fruitId)
            }

            // Load ingredients dynamically
            loadRecipeIngredients(recipe)

            // Delete button
            binding.btnDeleteRecipe.setOnClickListener {
                deleteRecipe(recipe)
            }
        }


        private fun loadRecipeIngredients(recipe: Recipe) {
            val container = binding.recipeIngredientsContainer

            // Clear previous entries because RecyclerView reuses views.
            container.removeAllViews()

            // Identify which recipe this container currently represents.
            container.tag = recipe.id

            val context = itemView.context
            if (context !is LifecycleOwner) return

            val db = AppDatabase.getDatabase(context)

            context.lifecycleScope.launch {
                try {
                    // Get all ingredient relationships for this recipe.
                    val recipeIngredients = db.recipeIngredientDao()
                        .getIngredientsForRecipe(recipe.id)

                    val displayIngredients = recipeIngredients.mapNotNull { entry ->
                        val ingredient = db.ingredientDao()
                            .getIngredientById(entry.ingredientId)

                        ingredient?.let {
                            Pair(it, entry.seconds)
                        }
                    }

                    // The holder may have been recycled while loading.
                    if (container.tag != recipe.id) return@launch

                    container.removeAllViews()

                    if (displayIngredients.isEmpty()) {
                        val emptyText = TextView(context).apply {
                            text = "Keine Zutaten"
                            textSize = 12f
                            setTextColor(Color.DKGRAY)
                        }
                        container.addView(emptyText)
                        return@launch
                    }

                    // Always show exactly 6 cells (3 columns x 2 rows).
                    for (index in 0 until 6) {

                        val ingredientText = TextView(context).apply {
                            textSize = 16f
                            setTextColor(Color.parseColor("#222222"))
                            maxLines = 1
                            ellipsize = android.text.TextUtils.TruncateAt.END
                            setPadding(dp(4), dp(2), dp(4), dp(2))
                            includeFontPadding = true
                            gravity = android.view.Gravity.CENTER_VERTICAL

                            if (index < displayIngredients.size) {
                                val (ingredient, seconds) = displayIngredients[index]
                                val shortName = ingredient.name.take(8)

                                text = "$shortName ${seconds} Sek."
                            } else {
                                // Empty cell to preserve the two-row layout.
                                text = ""
                            }

                            layoutParams = android.widget.GridLayout.LayoutParams().apply {
                                width = 0
                                height = android.view.ViewGroup.LayoutParams.WRAP_CONTENT

                                val row = index / 3
                                val column = index % 3

                                rowSpec = android.widget.GridLayout.spec(row)
                                columnSpec = android.widget.GridLayout.spec(column, 1f)

                                setMargins(dp(2), dp(2), dp(2), dp(2))
                            }
                        }

                        container.addView(ingredientText)
                    }

                } catch (e: Exception) {
                    if (container.tag == recipe.id) {
                        container.removeAllViews()

                        val errorText = TextView(context).apply {
                            text = "Zutaten konnten nicht geladen werden"
                            textSize = 11f
                            setTextColor(Color.RED)
                        }

                        container.addView(errorText)
                    }
                }
            }
        }

        private fun deleteRecipe(recipe: Recipe) {
            val context = itemView.context

            if (context is LifecycleOwner) {
                context.lifecycleScope.launch {
                    AppDatabase.getDatabase(context)
                        .recipeDao()
                        .delete(recipe)

                    onDeleteSuccess()
                }
            }
        }

        private fun getDrawableId(name: String): Int {
            return itemView.context.resources.getIdentifier(
                name.lowercase(Locale.ROOT),
                "drawable",
                itemView.context.packageName
            )
        }

        private fun dp(value: Int): Int {
            return (value * itemView.context.resources.displayMetrics.density).toInt()
        }
    }
}
