
package com.example.myapplication

import android.os.Bundle
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.Ingredient
import com.example.myapplication.databinding.ActivityIngredientBinding
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch

class IngredientActivity : BaseActivity() {

    private lateinit var binding: ActivityIngredientBinding
    private lateinit var db: AppDatabase
    private lateinit var ingredientAdapter: IngredientAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityIngredientBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Apply the currently selected design/background.
        applyModeBackground(binding.root)

        db = AppDatabase.getDatabase(this)

        setupRecyclerView()

        findViewById<TextView>(R.id.appbar_title).text = "Zutaten"

        binding.btnAddIngredient.setOnClickListener {
            showAddIngredientDialog()
        }

        findViewById<MaterialButton>(R.id.btn_back).setOnClickListener {
            finish()
        }

        loadIngredients()
    }

    private fun setupRecyclerView() {
        ingredientAdapter = IngredientAdapter { ingredient ->
            showPumpSelectionDialog(ingredient)
        }

        binding.rvIngredients.layoutManager =
            LinearLayoutManager(this)

        binding.rvIngredients.adapter = ingredientAdapter
    }

    private fun loadIngredients() {
        lifecycleScope.launch {
            try {
                val ingredients = db.ingredientDao().getAllIngredients()
                ingredientAdapter.updateIngredients(ingredients)
            } catch (e: Exception) {
                Toast.makeText(
                    this@IngredientActivity,
                    "Could not load ingredients: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun showPumpSelectionDialog(ingredient: Ingredient) {

        val options = arrayOf(
            "Not assigned",
            "Pump 1",
            "Pump 2",
            "Pump 3",
            "Pump 4",
            "Pump 5",
            "Pump 6",
            "Pump 7",
            "Pump 8"
        )

        val currentSelection = ingredient.pumpNumber ?: 0

        AlertDialog.Builder(this)
            .setTitle("Assign pump to ${ingredient.name}")
            .setSingleChoiceItems(options, currentSelection) { dialog, which ->

                val selectedPump = if (which == 0) null else which

                lifecycleScope.launch {
                    try {
                        if (selectedPump != null) {
                            val existing = db.ingredientDao()
                                .getIngredientForPump(selectedPump)

                            if (existing != null && existing.id != ingredient.id) {
                                Toast.makeText(
                                    this@IngredientActivity,
                                    "Pump $selectedPump is already assigned to ${existing.name}",
                                    Toast.LENGTH_LONG
                                ).show()

                                return@launch
                            }
                        }

                        db.ingredientDao().update(
                            ingredient.copy(pumpNumber = selectedPump)
                        )

                        loadIngredients()
                        dialog.dismiss()

                        Toast.makeText(
                            this@IngredientActivity,
                            if (selectedPump == null) {
                                "${ingredient.name} is no longer assigned"
                            } else {
                                "${ingredient.name} assigned to pump $selectedPump"
                            },
                            Toast.LENGTH_SHORT
                        ).show()

                    } catch (e: Exception) {
                        Toast.makeText(
                            this@IngredientActivity,
                            "Could not assign pump: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showAddIngredientDialog() {

        val input = EditText(this).apply {
            hint = "Ingredient name"
            textSize = 18f
            setSingleLine(true)
            setPadding(40, 30, 40, 30)
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 10, 40, 0)
            addView(input)
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("Add ingredient")
            .setView(container)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Add", null)
            .create()

        dialog.setOnShowListener {

            dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener {

                    val name = input.text.toString().trim()

                    if (name.isEmpty()) {
                        input.error = "Enter an ingredient name"
                        return@setOnClickListener
                    }

                    lifecycleScope.launch {
                        try {
                            val result = db.ingredientDao().insert(
                                Ingredient(name = name)
                            )

                            if (result == -1L) {
                                Toast.makeText(
                                    this@IngredientActivity,
                                    "This ingredient already exists.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                Toast.makeText(
                                    this@IngredientActivity,
                                    "$name added",
                                    Toast.LENGTH_SHORT
                                ).show()

                                loadIngredients()
                                dialog.dismiss()
                            }

                        } catch (e: Exception) {
                            Toast.makeText(
                                this@IngredientActivity,
                                "Could not add ingredient: ${e.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
        }

        dialog.show()
    }
}
