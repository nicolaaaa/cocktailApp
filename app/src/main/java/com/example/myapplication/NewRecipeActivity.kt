
package com.example.myapplication

import android.app.AlertDialog
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.Ingredient
import com.example.myapplication.data.Recipe
import com.example.myapplication.data.RecipeIngredient
import com.google.android.flexbox.FlexboxLayout
import com.google.android.material.button.MaterialButton
import com.skydoves.colorpickerview.ColorPickerView
import com.skydoves.colorpickerview.listeners.ColorEnvelopeListener
import kotlinx.coroutines.launch

class NewRecipeActivity : BaseActivity() {

    private lateinit var db: AppDatabase

    private lateinit var recipeNameInput: EditText
    private lateinit var instructionsStartInput: EditText
    private lateinit var instructionsEndInput: EditText
    private lateinit var ingredientsContainer: LinearLayout
    private lateinit var tagsContainer: FlexboxLayout
//    private lateinit var colorPreview: View
//    private lateinit var colorPickerView: View

    private var availableIngredients: List<Ingredient> = emptyList()

    private val ingredientSelections = mutableListOf<IngredientSelection>()
    private val selectedTags = linkedSetOf<String>()

    private var selectedGlass = "drink"
    private var selectedFruit = "mango"
    private var selectedColorHex: String? = null



    private val glassOptions = listOf(
        "drink",
        "cocktail",
        "spark"
    )

    private val fruitOptions = listOf(
        "mango",
        "orange",
        "marakuja",
        "pineapple",
        "mint",
        "lemon"
    )

    private val tagOptions = listOf(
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

    private data class IngredientSelection(
        var ingredientId: Int,
        var seconds: Int,
        val row: View
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.new_recipe)

        applyModeBackground(findViewById(R.id.main_linear_layout))

        db = AppDatabase.getDatabase(this)

        recipeNameInput = findViewById(R.id.recipe_name_input)
        instructionsStartInput = findViewById(R.id.instructions_start_input)
        instructionsEndInput = findViewById(R.id.instructions_end_input)
        ingredientsContainer = findViewById(R.id.ingredients_container)
        tagsContainer = findViewById(R.id.tags_container)
//        colorPreview = findViewById(R.id.color_preview)
//        colorPickerView = findViewById(R.id.colorPickerView)

        findViewById<View?>(R.id.btn_back)?.setOnClickListener {
            finish()
        }

        findViewById<TextView?>(R.id.appbar_title)?.text = "Neuer Cocktail"

        findViewById<MaterialButton>(R.id.btn_add_ingredient)
            .setOnClickListener {
                showIngredientDialog()
            }

        findViewById<MaterialButton>(R.id.save_recipe_button)
            .setOnClickListener {
                saveRecipe()
            }

        setupGlassOptions()
        setupFruitOptions()
        setupColorPicker()
        setupTags()

        loadIngredients()
    }

    // ---------------------------------------------------------
    // LOAD INGREDIENTS
    // ---------------------------------------------------------

    private fun loadIngredients() {
        lifecycleScope.launch {
            try {
                availableIngredients = db.ingredientDao().getAllIngredients()

                if (availableIngredients.isEmpty()) {
                    Toast.makeText(
                        this@NewRecipeActivity,
                        "Bitte zuerst Zutaten anlegen.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@NewRecipeActivity,
                    "Zutaten konnten nicht geladen werden: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // ---------------------------------------------------------
    // INGREDIENT DIALOG
    // ---------------------------------------------------------

    private fun showIngredientDialog(
        existing: IngredientSelection? = null
    ) {
        if (availableIngredients.isEmpty()) {
            Toast.makeText(
                this,
                "Keine Zutaten vorhanden.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val dialogView = layoutInflater.inflate(
            R.layout.dialog_recipe_ingredient,
            null
        )

        val spinner = dialogView.findViewById<Spinner>(
            R.id.spinner_ingredient
        )

        // The number picker is an included layout.
        val numberPicker = dialogView.findViewById<View>(
            R.id.ingredient_number_picker
        )

        val numberValue = numberPicker.findViewById<TextView>(
            R.id.tv_value
        )

        val increase = numberPicker.findViewById<View>(
            R.id.btn_increase
        )

        val decrease = numberPicker.findViewById<View>(
            R.id.btn_decrease
        )

        // Prevent selecting an ingredient that is already in the recipe.
        val usedIds = ingredientSelections
            .filter { it !== existing }
            .map { it.ingredientId }
            .toSet()

        val selectableIngredients = availableIngredients.filter {
            it.id !in usedIds
        }

        if (selectableIngredients.isEmpty()) {
            Toast.makeText(
                this,
                "Alle Zutaten wurden bereits hinzugefügt.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val adapter = object : ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_item,
            selectableIngredients.map { it.name }
        ) {
            override fun getView(
                position: Int,
                convertView: View?,
                parent: ViewGroup
            ): View {
                return super.getView(position, convertView, parent).apply {
                    (this as? TextView)?.setTextColor(Color.BLACK)
                }
            }

            override fun getDropDownView(
                position: Int,
                convertView: View?,
                parent: ViewGroup
            ): View {
                return super.getDropDownView(
                    position,
                    convertView,
                    parent
                ).apply {
                    (this as? TextView)?.setTextColor(Color.BLACK)
                    setPadding(12, 12, 12, 12)
                }
            }
        }

        adapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        spinner.adapter = adapter

        // Restore the ingredient when editing an existing row.
        val previousIndex = existing?.let { selection ->
            selectableIngredients.indexOfFirst {
                it.id == selection.ingredientId
            }
        } ?: -1

        spinner.setSelection(previousIndex.coerceAtLeast(0))

        // Restore the previous time or start with one second.
        numberValue.text = (existing?.seconds ?: 1).toString()

        increase.setOnClickListener {
            val current = numberValue.text.toString().toIntOrNull() ?: 1
            numberValue.text = (current + 1).toString()
        }

        decrease.setOnClickListener {
            val current = numberValue.text.toString().toIntOrNull() ?: 1

            if (current > 1) {
                numberValue.text = (current - 1).toString()
            }
        }

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setNegativeButton("Abbrechen", null)
            .setPositiveButton("Speichern", null)
            .create()

        dialog.show()

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            .setOnClickListener {
                val ingredient = selectableIngredients.getOrNull(
                    spinner.selectedItemPosition
                ) ?: return@setOnClickListener

                val seconds = numberValue.text.toString()
                    .toIntOrNull() ?: 0

                if (seconds <= 0) {
                    Toast.makeText(
                        this,
                        "Bitte eine gültige Zeit eingeben.",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }

                if (existing == null) {
                    addIngredientDisplay(ingredient, seconds)
                } else {
                    existing.ingredientId = ingredient.id
                    existing.seconds = seconds
                    updateIngredientDisplay(existing, ingredient)
                }

                dialog.dismiss()
            }
    }

    // ---------------------------------------------------------
    // ADD INGREDIENT ROW
    // ---------------------------------------------------------

    private fun addIngredientDisplay(
        ingredient: Ingredient,
        seconds: Int
    ) {
        val row = layoutInflater.inflate(
            R.layout.item_recipe_ingredient,
            ingredientsContainer,
            false
        )

        val selection = IngredientSelection(
            ingredientId = ingredient.id,
            seconds = seconds,
            row = row
        )

        updateIngredientDisplay(selection, ingredient)

        row.findViewById<View>(
            R.id.tv_ingredient_summary
        ).setOnClickListener {
            showIngredientDialog(selection)
        }

        row.findViewById<View>(
            R.id.btn_remove_ingredient
        ).setOnClickListener {
            ingredientSelections.remove(selection)
            ingredientsContainer.removeView(row)
        }

        ingredientSelections.add(selection)
        ingredientsContainer.addView(row)
    }

    private fun updateIngredientDisplay(
        selection: IngredientSelection,
        ingredient: Ingredient
    ) {
        selection.row.findViewById<TextView>(
            R.id.tv_ingredient_summary
        ).text = "${ingredient.name} · ${selection.seconds} Sek."
    }

    // ---------------------------------------------------------
    // GLASS SELECTION
    // ---------------------------------------------------------

    private fun setupGlassOptions() {
        val ids = listOf(
            R.id.image_option_1,
            R.id.image_option_2,
            R.id.image_option_3
        )

        ids.forEachIndexed { index, id ->
            val image = findViewById<ImageView>(id)
            val option = glassOptions[index]

            val drawableId = resources.getIdentifier(
                "${option}_outline",
                "drawable",
                packageName
            )

            if (drawableId != 0) {
                image.setImageResource(drawableId)
            }

            image.setOnClickListener {
                selectedGlass = option
                updateGlassSelection()
            }
        }

        updateGlassSelection()
    }

    private fun updateGlassSelection() {
        val ids = listOf(
            R.id.image_option_1,
            R.id.image_option_2,
            R.id.image_option_3
        )

        glassOptions.forEachIndexed { index, option ->
            val image = findViewById<ImageView>(ids[index])
            val selected = option == selectedGlass

            image.alpha = if (selected) 1f else 0.45f
            image.scaleX = if (selected) 1.08f else 0.9f
            image.scaleY = if (selected) 1.08f else 0.9f
        }
    }

    // ---------------------------------------------------------
    // FRUIT SELECTION
    // ---------------------------------------------------------

    private fun setupFruitOptions() {
        val ids = listOf(
            R.id.fruit_option_1,
            R.id.fruit_option_2,
            R.id.fruit_option_3,
            R.id.fruit_option_4,
            R.id.fruit_option_5,
            R.id.fruit_option_6
        )

        ids.forEachIndexed { index, id ->
            val image = findViewById<ImageView>(id)
            val option = fruitOptions[index]

            val drawableId = resources.getIdentifier(
                option,
                "drawable",
                packageName
            )

            if (drawableId != 0) {
                image.setImageResource(drawableId)
            }

            image.setOnClickListener {
                selectedFruit = option
                updateFruitSelection()
            }
        }

        updateFruitSelection()
    }

    private fun updateFruitSelection() {
        val ids = listOf(
            R.id.fruit_option_1,
            R.id.fruit_option_2,
            R.id.fruit_option_3,
            R.id.fruit_option_4,
            R.id.fruit_option_5,
            R.id.fruit_option_6
        )

        fruitOptions.forEachIndexed { index, option ->
            val image = findViewById<ImageView>(ids[index])
            val selected = option == selectedFruit

            image.alpha = if (selected) 1f else 0.4f
            image.scaleX = if (selected) 1.08f else 0.9f
            image.scaleY = if (selected) 1.08f else 0.9f
        }
    }

    // ---------------------------------------------------------
    // COLOR PICKER
    // ---------------------------------------------------------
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

    // ---------------------------------------------------------
    // TAGS
    // ---------------------------------------------------------

    private fun setupTags() {
        tagsContainer.removeAllViews()
        selectedTags.clear()

        tagOptions.forEach { tag ->
            val tagView = TextView(this).apply {
                text = tag
                textSize = 12f
                setTextColor(Color.WHITE)
                setPadding(9.dp, 6.dp, 9.dp, 6.dp)

                layoutParams = FlexboxLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(3.dp, 3.dp, 3.dp, 3.dp)
                }

                background = createTagBackground(false)

                setOnClickListener {
                    if (selectedTags.contains(tag)) {
                        selectedTags.remove(tag)
                        background = createTagBackground(false)
                    } else {
                        selectedTags.add(tag)
                        background = createTagBackground(true)
                    }
                }
            }

            tagsContainer.addView(tagView)
        }
    }

    private fun createTagBackground(selected: Boolean): GradientDrawable {
        return GradientDrawable().apply {
            cornerRadius = 16.dp.toFloat()

            setColor(
                if (selected) {
                    Color.rgb(80, 120, 75)
                } else {
                    Color.rgb(90, 65, 48)
                }
            )

            setStroke(
                1.dp,
                if (selected) {
                    Color.rgb(190, 225, 175)
                } else {
                    Color.rgb(190, 155, 115)
                }
            )
        }
    }

    // ---------------------------------------------------------
    // SAVE RECIPE
    // ---------------------------------------------------------

    private fun saveRecipe() {
        val name = recipeNameInput.text.toString().trim()

        if (name.isEmpty()) {
            recipeNameInput.error = "Bitte einen Namen eingeben"
            return
        }

        if (ingredientSelections.isEmpty()) {
            Toast.makeText(
                this,
                "Bitte mindestens eine Zutat hinzufügen.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val usedIngredientIds = mutableSetOf<Int>()

        for (selection in ingredientSelections) {
            if (!usedIngredientIds.add(selection.ingredientId)) {
                Toast.makeText(
                    this,
                    "Eine Zutat kann nur einmal pro Cocktail ausgewählt werden.",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            if (selection.seconds <= 0) {
                Toast.makeText(
                    this,
                    "Die Zeit muss größer als 0 Sekunden sein.",
                    Toast.LENGTH_SHORT
                ).show()
                return
            }
        }

        val recipe = Recipe(
            name = name,
            glassImage = selectedGlass,
            color = selectedColorHex,
            fruitImage = selectedFruit,
            tags = selectedTags.toList(),
            instructionsStart = instructionsStartInput.text
                .toString()
                .trim()
                .ifEmpty { null },
            instructionsEnd = instructionsEndInput.text
                .toString()
                .trim()
                .ifEmpty { null }
        )

        val saveButton = findViewById<MaterialButton>(
            R.id.save_recipe_button
        )

        saveButton.isEnabled = false

        lifecycleScope.launch {
            try {
                val recipeId = db.recipeDao()
                    .insert(recipe)
                    .toInt()

                val ingredientsForRecipe = ingredientSelections.map {
                    RecipeIngredient(
                        recipeId = recipeId,
                        ingredientId = it.ingredientId,
                        seconds = it.seconds
                    )
                }

                db.recipeIngredientDao().replaceIngredients(
                    recipeId,
                    ingredientsForRecipe
                )

                Toast.makeText(
                    this@NewRecipeActivity,
                    "Rezept gespeichert!",
                    Toast.LENGTH_SHORT
                ).show()

                finish()

            } catch (e: Exception) {
                saveButton.isEnabled = true

                Toast.makeText(
                    this@NewRecipeActivity,
                    "Fehler beim Speichern: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // ---------------------------------------------------------
    // DP HELPER
    // ---------------------------------------------------------

    private val Int.dp: Int
        get() = (this * resources.displayMetrics.density).toInt()
}
