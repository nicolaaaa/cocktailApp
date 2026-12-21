
package com.example.myapplication

import android.graphics.Color
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.Recipe
import com.example.myapplication.databinding.NewRecipeBinding
import com.google.android.flexbox.FlexboxLayout
import com.google.android.material.button.MaterialButton
import com.skydoves.colorpickerview.ColorPickerView
import com.skydoves.colorpickerview.listeners.ColorEnvelopeListener
import kotlinx.coroutines.launch

class NewRecipeActivity : BaseActivity() {

    private lateinit var binding: NewRecipeBinding
    private lateinit var db: AppDatabase

    private val pumpValues = IntArray(6)

    private var selectedGlass: String? = null
    private var selectedColorHex: String? = null
    private var selectedFruit: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = NewRecipeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyModeBackground(findViewById(R.id.main_linear_layout))

        db = AppDatabase.getDatabase(this)

        findViewById<MaterialButton>(R.id.btn_back).setOnClickListener {
            finish()
        }

        findViewById<TextView>(R.id.appbar_title).text = "Neues Rezept"

        // Ingredient number pickers
        val numberPickers = listOf(
            binding.numberPicker1.getRoot(),
            binding.numberPicker2.getRoot(),
            binding.numberPicker3.getRoot(),
            binding.numberPicker4.getRoot(),
            binding.numberPicker5.getRoot(),
            binding.numberPicker6.getRoot()
        )

        numberPickers.forEachIndexed { index, picker ->
            setupNumberPicker(picker)

            pumpValues[index] =
                picker.findViewById<TextView>(R.id.tv_value)
                    .text.toString().toIntOrNull() ?: 0
        }

        // Color picker
        setupColorPicker()

        // Glass selection
        binding.imageOption1.setOnClickListener {
            selectedGlass = "drink"
            updateGlassSelection(
                binding.imageOption1,
                binding.imageOption2,
                binding.imageOption3
            )
        }

        binding.imageOption2.setOnClickListener {
            selectedGlass = "cocktail"
            updateGlassSelection(
                binding.imageOption2,
                binding.imageOption1,
                binding.imageOption3
            )
        }

        binding.imageOption3.setOnClickListener {
            selectedGlass = "spark"
            updateGlassSelection(
                binding.imageOption3,
                binding.imageOption1,
                binding.imageOption2
            )
        }

        // Fruit selection
        val fruitOptions = listOf(
            binding.fruitOption1 to "mango",
            binding.fruitOption2 to "orange",
            binding.fruitOption3 to "marakuja",
            binding.fruitOption4 to "pineapple",
            binding.fruitOption5 to "mint",
            binding.fruitOption6 to "lemon"
        )

        fruitOptions.forEachIndexed { index, (image, fruit) ->
            image.setOnClickListener {
                selectedFruit = fruit

                updateFruitSelection(
                    image,
                    *fruitOptions.filterIndexed { i, _ -> i != index }
                        .map { it.first }
                        .toTypedArray()
                )
            }
        }

        // Tags
        setupTags()

        // Save recipe
        binding.saveRecipeButton.setOnClickListener {
            saveRecipe()
        }
    }

    private fun setupColorPicker() {
        val colorPickerView =
            findViewById<ColorPickerView>(R.id.colorPickerView)

        val colorPreview = findViewById<View>(R.id.color_preview)

        val outerDrawable = ResourcesCompat.getDrawable(
            resources,
            R.drawable.color_circle,
            theme
        )

        val innerDrawable = ResourcesCompat.getDrawable(
            resources,
            R.drawable.color_circle,
            theme
        )?.mutate()

        val layerDrawable = LayerDrawable(
            arrayOf(outerDrawable, innerDrawable)
        )

        layerDrawable.getDrawable(0).setTint(Color.BLACK)
        layerDrawable.getDrawable(1).setTint(Color.BLUE)

        colorPreview.background = layerDrawable

        colorPickerView.setColorListener(
            ColorEnvelopeListener { envelope, _ ->
                val color = envelope.color

                val innerLayer = layerDrawable.getDrawable(1).mutate()

                if (color == Color.BLACK) {
                    innerLayer.setTint(Color.parseColor("#BBE28F"))
                } else {
                    innerLayer.setTint(color)
                }

                selectedColorHex = String.format("#%08X", color)
            }
        )

        colorPickerView.setDebounceDuration(100)
        colorPickerView.setInitialColor(Color.BLUE)

        colorPickerView.setColorListener(
            ColorEnvelopeListener { envelope, _ ->
                val color = envelope.color

                val innerLayer = layerDrawable.getDrawable(1).mutate()

                if (color == Color.BLACK) {
                    innerLayer.setTint(Color.parseColor("#BBE28F"))
                } else {
                    innerLayer.setTint(color)
                }

                selectedColorHex = String.format("#%08X", color)
            }
        )

        colorPickerView.setOnTouchListener { view, event ->
            colorPickerView.onTouchEvent(event)
            true
        }
    }

    private fun updateGlassSelection(
        selected: View,
        vararg others: View
    ) {
        selected.alpha = 1f
        selected.scaleX = 1.1f
        selected.scaleY = 1.1f

        others.forEach {
            it.alpha = 0.5f
            it.scaleX = 1f
            it.scaleY = 1f
        }
    }

    private fun updateFruitSelection(
        selected: View,
        vararg others: View
    ) {
        selected.alpha = 1f
        selected.scaleX = 1.1f
        selected.scaleY = 1.1f

        others.forEach {
            it.alpha = 0.5f
            it.scaleX = 1f
            it.scaleY = 1f
        }
    }

    private fun setupNumberPicker(root: LinearLayout) {
        val tvValue = root.findViewById<TextView>(R.id.tv_value)

        root.findViewById<Button>(R.id.btn_increase)
            .setOnClickListener {
                val current = tvValue.text.toString().toInt()
                tvValue.text = (current + 1).toString()
            }

        root.findViewById<Button>(R.id.btn_decrease)
            .setOnClickListener {
                val current = tvValue.text.toString().toInt()

                if (current > 0) {
                    tvValue.text = (current - 1).toString()
                }
            }
    }

    private fun setupTags() {
        val tags = listOf(
            "Fruity",
            "Sour",
            "Sweet",
            "Bitter",
            "Spicy",
            "Creamy",
            "Tropical",
            "Citrus",
            "Herbal",
            "Smooth",
            "Strong",
            "Refreshing",
            "Classic",
            "Modern",
            "Exotic"
        )

        val selectedTags = LinkedHashSet<String>()
        val tagsContainer =
            findViewById<FlexboxLayout>(R.id.tags_container)

        tags.forEach { tag ->
            val textView = TextView(this).apply {
                text = tag
                textSize = 12f
                setTextColor(Color.BLACK)
                setBackgroundResource(R.drawable.tag_chip_background)
                setPadding(12, 8, 12, 8)
                isClickable = true
                isFocusable = true

                setOnClickListener {
                    if (selectedTags.contains(tag)) {
                        selectedTags.remove(tag)
                        setBackgroundResource(R.drawable.tag_chip_background)
                        setTextColor(Color.BLACK)
                    } else {
                        selectedTags.add(tag)
                        setBackgroundResource(R.drawable.tag_chip_selected)
                        setTextColor(Color.WHITE)
                    }
                }
            }

            val params = FlexboxLayout.LayoutParams(
                FlexboxLayout.LayoutParams.WRAP_CONTENT,
                FlexboxLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(4, 4, 4, 4)
            }

            tagsContainer.addView(textView, params)
        }

        println("Selected tags: $selectedTags")
    }

    private fun saveRecipe() {
        val recipeName = binding.recipeNameInput.text.toString()

        if (recipeName.isEmpty()) {
            Toast.makeText(
                this,
                "Bitte Rezeptnamen eingeben",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (selectedGlass == null) {
            Toast.makeText(
                this,
                "Bitte ein Glas auswählen",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (selectedColorHex == null) {
            Toast.makeText(
                this,
                "Bitte eine Farbe auswählen",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        if (selectedFruit == null) {
            Toast.makeText(
                this,
                "Bitte eine Frucht auswählen",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val numberPickers = listOf(
            binding.numberPicker1.getRoot(),
            binding.numberPicker2.getRoot(),
            binding.numberPicker3.getRoot(),
            binding.numberPicker4.getRoot(),
            binding.numberPicker5.getRoot(),
            binding.numberPicker6.getRoot()
        )

        numberPickers.forEachIndexed { index, picker ->
            pumpValues[index] =
                picker.findViewById<TextView>(R.id.tv_value)
                    .text.toString().toIntOrNull() ?: 0
        }

        val recipe = Recipe(
            0,
            recipeName,
            selectedGlass!!,
            selectedColorHex!!,
            selectedFruit!!,
            pumpValues[0],
            pumpValues[1],
            pumpValues[2],
            pumpValues[3],
            pumpValues[4],
            pumpValues[5]
        )

        lifecycleScope.launch {
            db.recipeDao().insert(recipe)

            android.util.Log.d(
                "RecipeDebug",
                "Saved recipe: $recipe"
            )

            Toast.makeText(
                this@NewRecipeActivity,
                "Rezept gespeichert!",
                Toast.LENGTH_SHORT
            ).show()

            finish()
        }
    }
}
