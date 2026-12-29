
package com.example.myapplication

import android.graphics.Color
import android.content.res.ColorStateList
import android.os.Bundle
import android.text.TextUtils
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.Ingredient
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch
import android.graphics.drawable.GradientDrawable

class TestActivity : BaseActivity() {

    private lateinit var arduinoUsbManager: ArduinoUsbManager
    private lateinit var usbStatus: TextView
    private lateinit var db: AppDatabase

    private val spinnerIds = listOf(
        R.id.spinner_ingredient_1,
        R.id.spinner_ingredient_2,
        R.id.spinner_ingredient_3,
        R.id.spinner_ingredient_4,
        R.id.spinner_ingredient_5,
        R.id.spinner_ingredient_6,
        R.id.spinner_ingredient_7,
        R.id.spinner_ingredient_8
    )

    private val numberPickerIds = listOf(
        R.id.number_picker_1,
        R.id.number_picker_2,
        R.id.number_picker_3,
        R.id.number_picker_4,
        R.id.number_picker_5,
        R.id.number_picker_6,
        R.id.number_picker_7,
        R.id.number_picker_8
    )

    private val pumpButtonIds = listOf(
        R.id.send_button_1,
        R.id.send_button_2,
        R.id.send_button_3,
        R.id.send_button_4,
        R.id.send_button_5,
        R.id.send_button_6,
        R.id.send_button_7,
        R.id.send_button_8
    )

    private var ingredients: List<Ingredient> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.test)

        db = AppDatabase.getDatabase(this)

        val mainLinearLayout =
            findViewById<LinearLayout>(R.id.main_linear_layout)

        applyModeBackground(mainLinearLayout)

        // Give the complete screen some breathing room.
        val padding = (14 * resources.displayMetrics.density).toInt()
        mainLinearLayout.setPadding(padding, padding, padding, padding)

        findViewById<MaterialButton>(R.id.btn_back).setOnClickListener {
            finish()
        }

        findViewById<TextView>(R.id.appbar_title).text = "Pumpen Zuteilung / Test"

        // Let the pump container use the available space,
        // leaving room for the Arduino status at the bottom.
        val container =
            findViewById<LinearLayout>(R.id.container_linear_layout)

        container.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f
        )

        // Setup all 8 number pickers.
        numberPickerIds.forEach { id ->
            setupNumberPicker(findViewById(id))
        }

        // Arduino status.
        usbStatus = TextView(this).apply {
            text = "Arduino: Not connected"
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(12, 4, 12, 4)
            maxLines = 1
            isSingleLine = true
            ellipsize = TextUtils.TruncateAt.END
        }

        mainLinearLayout.addView(
            usbStatus,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

        /*
         * Arduino connection intentionally remains disabled.
         *
         * arduinoUsbManager = ArduinoUsbManager(
         *     context = this,
         *     onStatus = { message ->
         *         runOnUiThread {
         *             usbStatus.text = message
         *         }
         *     },
         *     onMessage = { message ->
         *         runOnUiThread {
         *             usbStatus.text = "${usbStatus.text} | $message"
         *         }
         *     }
         * )
         *
         * arduinoUsbManager.connect()
         */

        setupPumpButtons()
        loadIngredientsAndAssignments()
    }

    private fun updateSpinnerColor(
        spinner: Spinner,
        assigned: Boolean
    ) {
        val backgroundColor = if (assigned) {
            Color.parseColor("#BBD1B9") // muted green
        } else {
            Color.parseColor("#D9B9B5") // muted red
        }

        val borderColor = if (assigned) {
            Color.parseColor("#718D70")
        } else {
            Color.parseColor("#A87973")
        }

        val drawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 8f * resources.displayMetrics.density
            setColor(backgroundColor)
            setStroke(
                (1 * resources.displayMetrics.density).toInt(),
                borderColor
            )
        }

        spinner.background = drawable

        // Black text in the selected item.
        (spinner.selectedView as? TextView)?.setTextColor(Color.BLACK)
    }
    private fun loadIngredientsAndAssignments() {
        lifecycleScope.launch {
            try {
                ingredients = db.ingredientDao().getAllIngredients()

                spinnerIds.forEachIndexed { index, spinnerId ->

                    val pumpNumber = index + 1
                    val spinner = findViewById<Spinner>(spinnerId)

                    spinner.post {
                        (spinner.selectedView as? TextView)?.setTextColor(Color.BLACK)
                    }

                    val options = mutableListOf("No ingredient")
                    options.addAll(ingredients.map { it.name })

                    val adapter = object : ArrayAdapter<String>(
                        this@TestActivity,
                        android.R.layout.simple_spinner_item,
                        options
                    ) {
                        override fun getView(
                            position: Int,
                            convertView: View?,
                            parent: ViewGroup
                        ): View {
                            return super.getView(position, convertView, parent).apply {
                                (this as TextView).setTextColor(Color.BLACK)
                            }
                        }

                        override fun getDropDownView(
                            position: Int,
                            convertView: View?,
                            parent: ViewGroup
                        ): View {
                            return super.getDropDownView(position, convertView, parent).apply {
                                (this as TextView).setTextColor(Color.BLACK)
                            }
                        }
                    }


                    adapter.setDropDownViewResource(
                        android.R.layout.simple_spinner_dropdown_item
                    )


                    spinner.adapter = adapter

                    adapter.setDropDownViewResource(
                        android.R.layout.simple_spinner_dropdown_item
                    )

                    val assignedIngredientIndex =
                        ingredients.indexOfFirst {
                            it.pumpNumber == pumpNumber
                        }

                    val selectedPosition =
                        if (assignedIngredientIndex >= 0) {
                            assignedIngredientIndex + 1
                        } else {
                            0
                        }

                    spinner.setSelection(selectedPosition)

                    // Set initial color based on assignment.
                    updateSpinnerColor(
                        spinner,
                        assignedIngredientIndex >= 0
                    )

                    // Attach listener after initial selection.
                    var previousSelection = selectedPosition

                    spinner.onItemSelectedListener =
                        object : AdapterView.OnItemSelectedListener {

                            override fun onNothingSelected(
                                parent: AdapterView<*>?
                            ) {
                            }

                            override fun onItemSelected(
                                parent: AdapterView<*>?,
                                view: View?,
                                position: Int,
                                id: Long
                            ) {
                                if (position == previousSelection) return

                                previousSelection = position

                                val selectedIngredient =
                                    if (position == 0) {
                                        null
                                    } else {
                                        ingredients.getOrNull(position - 1)
                                    }

                                // Update color immediately.
                                updateSpinnerColor(
                                    spinner,
                                    selectedIngredient != null
                                )

                                savePumpAssignment(
                                    pumpNumber,
                                    selectedIngredient
                                )
                            }
                        }
                }

            } catch (e: Exception) {
                Toast.makeText(
                    this@TestActivity,
                    "Could not load ingredients: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun savePumpAssignment(
        pumpNumber: Int,
        selectedIngredient: Ingredient?
    ) {
        lifecycleScope.launch {
            try {
                val dao = db.ingredientDao()

                val currentIngredient =
                    dao.getIngredientForPump(pumpNumber)

                if (currentIngredient?.id == selectedIngredient?.id) {
                    return@launch
                }

                // Free the current pump assignment.
                if (currentIngredient != null) {
                    dao.update(
                        currentIngredient.copy(pumpNumber = null)
                    )
                }

                if (selectedIngredient != null) {

                    val latestIngredient =
                        dao.getIngredientById(selectedIngredient.id)

                    if (latestIngredient != null) {

                        // Free the ingredient's previous pump.
                        if (latestIngredient.pumpNumber != null) {
                            dao.update(
                                latestIngredient.copy(pumpNumber = null)
                            )
                        }

                        // Assign it to this pump.
                        dao.update(
                            latestIngredient.copy(
                                pumpNumber = pumpNumber
                            )
                        )
                    }
                }

                Toast.makeText(
                    this@TestActivity,
                    selectedIngredient?.let {
                        "${it.name} assigned to pump $pumpNumber"
                    } ?: "Pump $pumpNumber unassigned",
                    Toast.LENGTH_SHORT
                ).show()

                loadIngredientsAndAssignments()

            } catch (e: Exception) {
                Toast.makeText(
                    this@TestActivity,
                    "Could not save pump assignment: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()

                loadIngredientsAndAssignments()
            }
        }
    }

    private fun setupPumpButtons() {
        pumpButtonIds.forEachIndexed { index, buttonId ->

            findViewById<MaterialButton>(buttonId).setOnClickListener {

                val pumpNumber = index + 1

                val numberPicker = findViewById<LinearLayout>(
                    numberPickerIds[index]
                )

                val seconds = numberPicker
                    .findViewById<TextView>(R.id.tv_value)
                    .text.toString()
                    .toIntOrNull() ?: 0

                if (seconds <= 0) {
                    usbStatus.text = "Please select a duration!"
                    return@setOnClickListener
                }

                if (!::arduinoUsbManager.isInitialized) {
                    usbStatus.text = "Arduino connection is disabled"
                    return@setOnClickListener
                }

                arduinoUsbManager.sendCommand("$pumpNumber,$seconds")

                usbStatus.text =
                    "Testing pump $pumpNumber for $seconds seconds"
            }
        }
    }

    private fun setupNumberPicker(root: LinearLayout) {

        val tvValue = root.findViewById<TextView>(R.id.tv_value)

        root.findViewById<Button>(R.id.btn_increase)
            .setOnClickListener {
                val current =
                    tvValue.text.toString().toIntOrNull() ?: 0

                tvValue.text = (current + 1).toString()
            }

        root.findViewById<Button>(R.id.btn_decrease)
            .setOnClickListener {
                val current =
                    tvValue.text.toString().toIntOrNull() ?: 0

                if (current > 0) {
                    tvValue.text = (current - 1).toString()
                }
            }
    }

    override fun onDestroy() {
        if (::arduinoUsbManager.isInitialized) {
            arduinoUsbManager.disconnect()
        }

        super.onDestroy()
    }
}
