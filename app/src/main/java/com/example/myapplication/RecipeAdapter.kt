
package com.example.myapplication

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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

    override fun onBindViewHolder(holder: RecipeViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class RecipeViewHolder(
        private val binding: ItemRecipeBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(recipe: Recipe) {
            binding.tvRecipeName.text = recipe.name
            binding.tvRecipeId.text = recipe.id.toString()

            val glassImageName = recipe.glassImage ?: "drink"

            val glassInsideId = getDrawableId("${glassImageName}_inside")
            val glassOutlineId = getDrawableId("${glassImageName}_outline")

            val glassDrawable = ResourcesCompat.getDrawable(
                itemView.context.resources,
                glassInsideId,
                null
            )?.mutate()

            if (glassDrawable != null) {
                DrawableCompat.setTint(
                    glassDrawable,
                    Color.parseColor(recipe.color ?: "#FFFFFF")
                )
                binding.ivGlass.setImageDrawable(glassDrawable)
            } else {
                binding.ivGlass.setImageResource(glassInsideId)
            }

            binding.ivGlassOutline.setImageResource(glassOutlineId)

            val fruitImage = recipe.fruitImage ?: "mango"
            binding.ivFruit.setImageResource(getDrawableId(fruitImage))

            binding.tvPump1.text = recipe.pump1.toString()
            binding.tvPump2.text = recipe.pump2.toString()
            binding.tvPump3.text = recipe.pump3.toString()
            binding.tvPump4.text = recipe.pump4.toString()
            binding.tvPump5.text = recipe.pump5.toString()
            binding.tvPump6.text = recipe.pump6.toString()

            binding.btnDeleteRecipe.setOnClickListener {
                deleteRecipe(recipe)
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
    }
}
