
package com.example.myapplication

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.CocktailHistory
import com.example.myapplication.data.Recipe
import com.example.myapplication.databinding.ActivityMainBinding
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : BaseActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var db: AppDatabase
    private lateinit var arduino: ArduinoUsbManager
    private lateinit var preferencesManager: PreferencesManager

    private var textView: TextView? = null
    private var isFirstLaunch = true
    private var isDispensing = false
    private var validationJob: Job? = null

    private data class DispenseStep(
        val pumpNumber: Int,
        val seconds: Int
    )

    private val greeting = "Hello..."

    private val fullText =
        "Wähle eine Cocktail Nummer \n" +
                " oder Spinne Glücksrad für zufälligen Cocktail\n"

    private val next =
        "Was möchtest du als nächstes tun?\n\n" +
                " -> Wähle eine Cocktail Nummer\n" +
                " -> Spin das Glückrad für zufälligen Drink\n"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyModeBackground(binding.root)

        db = AppDatabase.getDatabase(this)

        textView = binding.ivPlaceholderText
        textView?.setTextColor(Color.BLACK)

        // Preferences
        preferencesManager = PreferencesManager(this)

        // Arduino connection
        arduino = ArduinoUsbManager(
            context = this,
            onStatus = { status ->
                updateArduinoStatus(status)
            },
            onMessage = { message ->
                println("Arduino: $message")
            }
        )

        updateArduinoStatus("Connecting...")
        arduino.connect()

        // Navigation
        binding.btnBrowseRecipes.setOnClickListener {
            startActivity(Intent(this, MenuActivity::class.java))
        }

        binding.btnAdminSettings.setOnClickListener {
            startActivity(Intent(this, AdminActivity::class.java))
        }

        binding.btnRandom.setOnClickListener {
            if (!isDispensing) {
                spinWheelLauncher.launch(
                    Intent(this, SpinWheelActivity::class.java)
                )
            }
        }

        // Number buttons
        val numberButtons = listOf(
            binding.btnNum0,
            binding.btnNum1,
            binding.btnNum2,
            binding.btnNum3,
            binding.btnNum4,
            binding.btnNum5,
            binding.btnNum6,
            binding.btnNum7,
            binding.btnNum8,
            binding.btnNum9
        )

        numberButtons.forEach { button ->
            button.setOnClickListener {
                if (!isDispensing) {
                    binding.txtInputDisplay.append(button.text)
                }
            }
        }

        // Delete button
        binding.btnNumDelete.setOnClickListener {
            if (!isDispensing) {
                val currentText =
                    binding.txtInputDisplay.text.toString()

                if (currentText.isNotEmpty()) {
                    binding.txtInputDisplay.setText(
                        currentText.dropLast(1)
                    )
                }
            }
        }

        // Placeholder image
        if (preferencesManager.isHulaMode()) {
            binding.ivPlaceholder.setImageResource(R.drawable.hawaii)
        } else {
            binding.ivPlaceholder.setImageResource(R.drawable.wizard)
        }

        // Send button
        binding.btnSend.setOnClickListener {

            if (isDispensing) {
                return@setOnClickListener
            }

            val inputText =
                binding.txtInputDisplay.text.toString()

            if (inputText.isEmpty()) {
                return@setOnClickListener
            }

            val recipeId = inputText.toIntOrNull()

            if (recipeId == null) {
                Toast.makeText(
                    this,
                    "Ungültige Nummer",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {

                val recipe = db.recipeDao()
                    .getRecipeById(recipeId)

                if (recipe == null) {
                    Toast.makeText(
                        this@MainActivity,
                        "Rezept nicht gefunden",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@launch
                }

                // Check all ingredient assignments before dispensing.
                val plan = loadDispensePlan(recipe.id)

                if (plan == null) {
                    Toast.makeText(
                        this@MainActivity,
                        "Cocktail nicht bereit! Bitte alle Zutaten-Pumpen zuweisen.",
                        Toast.LENGTH_LONG
                    ).show()
                    return@launch
                }

                dispenseRecipe(recipe, preferencesManager)
            }
        }

        // Validate recipe number whenever input changes.
        binding.txtInputDisplay.addTextChangedListener(
            object : android.text.TextWatcher {

                override fun beforeTextChanged(
                    s: CharSequence?,
                    start: Int,
                    count: Int,
                    after: Int
                ) {}

                override fun onTextChanged(
                    s: CharSequence?,
                    start: Int,
                    before: Int,
                    count: Int
                ) {}

                override fun afterTextChanged(
                    s: android.text.Editable?
                ) {

                    val inputText = s.toString()

                    validationJob?.cancel()

                    if (inputText.isBlank()) {
                        binding.txtInputDisplay.setTextColor(Color.BLACK)
                        clearRecipeDisplay()
                        return
                    }

                    val recipeId = inputText.toIntOrNull()

                    if (recipeId == null) {
                        binding.txtInputDisplay.setTextColor(Color.RED)
                        clearRecipeDisplay()
                        return
                    }

                    validationJob = lifecycleScope.launch {

                        val recipe = db.recipeDao()
                            .getRecipeById(recipeId)

                        val plan = if (recipe != null) {
                            loadDispensePlan(recipeId)
                        } else {
                            null
                        }

                        // Ignore outdated validation results.
                        if (binding.txtInputDisplay.text.toString() != inputText) {
                            return@launch
                        }

                        if (recipe != null && plan != null) {
                            binding.txtInputDisplay.setTextColor(Color.GREEN)
                            displayRecipe(recipe)
                        } else {
                            binding.txtInputDisplay.setTextColor(Color.RED)
                            clearRecipeDisplay()
                        }
                    }
                }
            }
        )

        // Load all recipes (startup database check).
        lifecycleScope.launch {
            val recipes = db.recipeDao().getAllRecipes()

            recipes.forEach { recipe ->
                println(
                    "Recipe ID: ${recipe.id}, " +
                            "Name: ${recipe.name}, " +
                            "Glass: ${recipe.glassImage}, " +
                            "Color: ${recipe.color}, " +
                            "Fruit: ${recipe.fruitImage}"
                )
            }
        }
    }

    // ----------------------------------------------------
    // DYNAMIC INGREDIENT / PUMP LOOKUP
    // ----------------------------------------------------

    private suspend fun loadDispensePlan(
        recipeId: Int
    ): List<DispenseStep>? {

        val recipeIngredients =
            db.recipeIngredientDao()
                .getIngredientsForRecipe(recipeId)

        if (recipeIngredients.isEmpty()) {
            return null
        }

        val steps = mutableListOf<DispenseStep>()

        for (recipeIngredient in recipeIngredients) {

            if (recipeIngredient.seconds <= 0) {
                return null
            }

            val ingredient = db.ingredientDao()
                .getIngredientById(recipeIngredient.ingredientId)
                ?: return null

            val pumpNumber = ingredient.pumpNumber
                ?: return null

            if (pumpNumber !in 1..8) {
                return null
            }

            steps.add(
                DispenseStep(
                    pumpNumber = pumpNumber,
                    seconds = recipeIngredient.seconds
                )
            )
        }

        return steps.sortedBy { it.pumpNumber }
    }

    // ----------------------------------------------------
    // DISPENSING
    // ----------------------------------------------------

    private suspend fun dispenseRecipe(
        recipe: Recipe,
        preferencesManager: PreferencesManager
    ) {

        if (isDispensing) return

        // Always load the latest pump assignments.
        val pumpSteps = loadDispensePlan(recipe.id)

        if (pumpSteps == null) {
            Toast.makeText(
                this,
                "Cocktail nicht bereit! Bitte alle Zutaten-Pumpen zuweisen.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

//        if (!arduino.isReady) {
//            Toast.makeText(
//                this,
//                "Arduino ist nicht verbunden!",
//                Toast.LENGTH_LONG
//            ).show()
//            return
//        }

        isDispensing = true

        val totalSeconds = pumpSteps.sumOf {
            it.seconds.toLong()
        }

        val breakCount = (pumpSteps.size - 1).coerceAtLeast(0)

        val loadingDuration =
            (totalSeconds * 1000L) + (breakCount * 1000L)

        // Loading dialog
        if (preferencesManager.isZauberMode()) {

            LoadingDialog(
                this,
                LoadingColors(
                    Color.parseColor("#121212"),
                    Color.parseColor("#EBD6FF"),
                    Color.parseColor("#47136E"),
                    Color.parseColor("#B980FF")
                ),
                R.drawable.wizard1,
                R.drawable.wizard2
            ).showForDuration(loadingDuration) {
                binding.txtInputDisplay.setText("")
            }

        } else {

            LoadingDialog(
                this,
                LoadingColors(
                    Color.parseColor("#121212"),
                    Color.parseColor("#D6FCFF"),
                    Color.parseColor("#2E7AB8"),
                    Color.parseColor("#80FFF0")
                ),
                R.drawable.dance2,
                R.drawable.dance3
            ).showForDuration(loadingDuration) {
                binding.txtInputDisplay.setText("")
            }
        }

        Toast.makeText(
            this,
            recipe.name,
            Toast.LENGTH_SHORT
        ).show()

        var historyRecorded = false

        try {

            if (!arduino.isReady) {

                // Simulation mode: no Arduino commands.
                android.util.Log.d(
                    "CocktailDispensing",
                    "Simulation mode: ${recipe.name}"
                )

                delay(loadingDuration)

            } else {

                var historyRecorded = false

                for ((index, step) in pumpSteps.withIndex()) {

                    if (!arduino.isReady) {
                        Toast.makeText(
                            this,
                            "Arduino-Verbindung verloren! Simulation abgebrochen.",
                            Toast.LENGTH_LONG
                        ).show()
                        break
                    }

                    if (index > 0) {
                        delay(1000L)
                    }

                    val command = "${step.pumpNumber},${step.seconds}"

                    val sent = arduino.sendCommand(command)

                    if (!sent) {
                        Toast.makeText(
                            this,
                            "Pumpe ${step.pumpNumber} konnte nicht aktiviert werden!",
                            Toast.LENGTH_LONG
                        ).show()
                        break
                    }

                    if (!historyRecorded) {
                        try {
                            db.cocktailHistoryDao().insert(
                                CocktailHistory(
                                    recipeId = recipe.id,
                                    recipeName = recipe.name
                                )
                            )
                            historyRecorded = true
                        } catch (e: Exception) {
                            android.util.Log.e(
                                "CocktailStatistics",
                                "Could not save cocktail history",
                                e
                            )
                        }
                    }

                    delay(step.seconds * 1000L)
                }
            }

            // Record simulated cocktails too.
            if (!arduino.isReady) {
                try {
                    db.cocktailHistoryDao().insert(
                        CocktailHistory(
                            recipeId = recipe.id,
                            recipeName = recipe.name
                        )
                    )
                } catch (e: Exception) {
                    android.util.Log.e(
                        "CocktailStatistics",
                        "Could not save simulated cocktail history",
                        e
                    )
                }
            }

        } finally {

            // Only send stop command when Arduino is connected.
            if (arduino.isReady) {
                arduino.sendCommand("0")
            }

            isDispensing = false
        }
    }

    // ----------------------------------------------------
    // ARDUINO STATUS
    // ----------------------------------------------------

    private fun updateArduinoStatus(status: String) {

        binding.tvArduinoStatus.text = "Arduino: $status"

        binding.tvArduinoStatus.setBackgroundResource(
            if (arduino.isReady) {
                R.drawable.bg_arduino_status_green
            } else {
                R.drawable.bg_arduino_status
            }
        )
    }

    // ----------------------------------------------------
    // RECIPE DISPLAY
    // ----------------------------------------------------

    private fun displayRecipe(recipe: Recipe) {

        binding.recipeDisplayContainer.visibility = View.VISIBLE
        binding.ivPlaceholderContainer.visibility = View.GONE

        binding.tvRecipeDisplayName.text = recipe.name

        val glassImageName = recipe.glassImage ?: "drink"

        val glassInsideId =
            getDrawableId("${glassImageName}_inside")

        val glassOutlineId =
            getDrawableId("${glassImageName}_outline")

        val drawable = ResourcesCompat.getDrawable(
            resources,
            glassInsideId,
            null
        )

        binding.ivGlassOutline.setImageResource(glassOutlineId)

        val glassInsideDrawable: Drawable? = drawable?.mutate()

        if (glassInsideDrawable != null) {

            val color = recipe.color ?: "#FFFFFF"

            DrawableCompat.setTint(
                glassInsideDrawable,
                Color.parseColor(color)
            )

            binding.ivGlassDisplay.setImageDrawable(
                glassInsideDrawable
            )

        } else {
            binding.ivGlassDisplay.setImageResource(glassInsideId)
        }

        val fruitImage = recipe.fruitImage ?: "mango"
        val fruitDrawableId = getDrawableId(fruitImage)

        binding.ivFruitDisplay.setImageResource(fruitDrawableId)

        binding.ivGlassDisplay.post {

            val glassWidth = binding.ivGlassDisplay.width
            val fruitSize = binding.ivGlassDisplay.height / 2

            val params = binding.ivFruitDisplay.layoutParams
                    as FrameLayout.LayoutParams

            params.width = fruitSize
            params.height = fruitSize
            params.leftMargin = glassWidth / 2
            params.bottomMargin = 0
            params.gravity = Gravity.BOTTOM or Gravity.END

            binding.ivFruitDisplay.layoutParams = params
        }
    }

    private fun clearRecipeDisplay() {

        binding.recipeDisplayContainer.visibility = View.GONE
        binding.ivPlaceholderContainer.visibility = View.VISIBLE

        textView?.text = next
    }

    private fun getDrawableId(name: String): Int {

        return resources.getIdentifier(
            name.lowercase(Locale.ROOT),
            "drawable",
            packageName
        )
    }

    // ----------------------------------------------------
    // TYPEWRITER ANIMATION
    // ----------------------------------------------------

    private fun typewriterAnimation(
        textView: TextView,
        text: String,
        durationMs: Long = 2000,
        onComplete: (() -> Unit)? = null
    ) {

        if (text.isEmpty()) {
            onComplete?.invoke()
            return
        }

        val characterDelay = durationMs / text.length

        fun appendNextCharacter(index: Int) {

            if (index < text.length) {

                textView.append(text[index].toString())

                textView.postDelayed({
                    appendNextCharacter(index + 1)
                }, characterDelay)

            } else {
                onComplete?.invoke()
            }
        }

        appendNextCharacter(0)
    }

    // ----------------------------------------------------
    // ACTIVITY RESULT: SPIN WHEEL
    // ----------------------------------------------------

    private val spinWheelLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == RESULT_OK) {

                val recipeId =
                    result.data?.getIntExtra("recipe_id", -1) ?: -1

                if (recipeId != -1) {

                    lifecycleScope.launch {

                        val recipe = db.recipeDao()
                            .getRecipeById(recipeId)

                        if (recipe != null) {

                            val plan = loadDispensePlan(recipe.id)

                            if (plan == null) {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Dieser Cocktail ist nicht bereit!",
                                    Toast.LENGTH_LONG
                                ).show()
                                return@launch
                            }

                            displayRecipe(recipe)
                            dispenseRecipe(recipe, preferencesManager)
                        }
                    }
                }
            }
        }

    // ----------------------------------------------------
    // LIFECYCLE
    // ----------------------------------------------------

    override fun onResume() {
        super.onResume()

        val text = textView ?: return

        if (text.text.toString().isBlank()) {

            if (isFirstLaunch) {

                isFirstLaunch = false

                typewriterAnimation(text, greeting, 1000) {

                    text.postDelayed({

                        text.text = ""

                        typewriterAnimation(text, fullText, 1000)

                    }, 2000)
                }

            } else {
                text.text = next
            }
        }
    }

    override fun onDestroy() {

        validationJob?.cancel()

        if (::arduino.isInitialized) {
            arduino.disconnect()
        }

        super.onDestroy()
    }
}
