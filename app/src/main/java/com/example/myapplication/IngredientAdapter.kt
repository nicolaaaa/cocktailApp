
package com.example.myapplication

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.myapplication.data.Ingredient
import com.example.myapplication.databinding.ItemIngredientBinding

class IngredientAdapter(
    private val onAssignPump: (Ingredient) -> Unit
) : RecyclerView.Adapter<IngredientAdapter.IngredientViewHolder>() {

    private val ingredients = mutableListOf<Ingredient>()

    fun updateIngredients(newIngredients: List<Ingredient>) {
        ingredients.clear()
        ingredients.addAll(newIngredients)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): IngredientViewHolder {
        val binding = ItemIngredientBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return IngredientViewHolder(binding)
    }

    override fun onBindViewHolder(
        holder: IngredientViewHolder,
        position: Int
    ) {
        holder.bind(ingredients[position])
    }

    override fun getItemCount() = ingredients.size

    inner class IngredientViewHolder(
        private val binding: ItemIngredientBinding
    ) : RecyclerView.ViewHolder(binding.root) {


        fun bind(ingredient: Ingredient) {
            binding.tvIngredientName.text = ingredient.name

            val pumpNumber = ingredient.pumpNumber
            val assigned = pumpNumber != null

            if (assigned) {
                // Green card
                binding.cardIngredient.setCardBackgroundColor(
                    Color.parseColor("#55304F32")
                )
                binding.cardIngredient.strokeColor =
                    Color.parseColor("#79C982")

                // Slightly green text
                binding.tvIngredientName.setTextColor(
                    Color.parseColor("#C8F0CB")
                )

                // Green button
                binding.btnAssignPump.text = "Pump $pumpNumber"
                binding.btnAssignPump.backgroundTintList =
                    android.content.res.ColorStateList.valueOf(
                        Color.parseColor("#356B42")
                    )
                binding.btnAssignPump.setTextColor(
                    Color.parseColor("#FFFFFF")
                )

            } else {
                // Wooden card
                binding.cardIngredient.setCardBackgroundColor(
                    Color.parseColor("#553A2518")
                )
                binding.cardIngredient.strokeColor =
                    Color.parseColor("#D6B58A")

                // Warm beige text
                binding.tvIngredientName.setTextColor(
                    Color.parseColor("#FFFFFF")
                )

                // Brown button
                binding.btnAssignPump.text = "Not assigned"
                binding.btnAssignPump.backgroundTintList =
                    android.content.res.ColorStateList.valueOf(
                        Color.parseColor("#765039")
                    )
                binding.btnAssignPump.setTextColor(
                    Color.parseColor("#FFFFFF")
                )
            }

            binding.btnAssignPump.setOnClickListener {
                onAssignPump(ingredient)
            }
        }

    }
}
