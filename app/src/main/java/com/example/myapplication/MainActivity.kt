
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
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.Recipe
import com.example.myapplication.databinding.ActivityMainBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class MainActivity : BaseActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var db: AppDatabase
    private lateinit var arduino: ArduinoUsbManager

    private var textView: TextView? = null
    private var isFirstLaunch = true
    private var isDispensing = false
    private lateinit var preferencesManager: PreferencesManager
    private val greeting = "Hello..."

    private val fullText =
        "Wähle eine Cocktail Nummer \n" +
                " oder Spinne Glücksrad für zufälligen Cocktail\n"
//                " -> Cocktail Vorschlag basierend auf Tag (To Do)"

    private val next =
        "Was möchtest du als nächstes tun?\n\n" +
                " -> Wähle eine Cocktail Nummer\n" +
                " -> Spin das Glückrad für zufälligen Drink\n"
//                " -> Cocktail Vorschlag (To Do)"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        applyModeBackground(binding.root)

        db = AppDatabase.getDatabase(this)
        textView = binding.ivPlaceholderText
        textView?.setTextColor(Color.BLACK)

        // Arduino connection
        arduino = ArduinoUsbManager(
            context = this,
            onStatus = { status ->
                updateArduinoStatus(status)
            },
            onMessage = { message ->
                // Arduino response, e.g. "All pumps stopped!"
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

//        binding.btnRandom.setOnClickListener {
//            startActivity(
//                Intent(this, SpinWheelActivity::class.java)
//            )
//        }
        binding.btnRandom.setOnClickListener {
            spinWheelLauncher.launch(
                Intent(this, SpinWheelActivity::class.java),
            )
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

        // Preferences and placeholder image
        preferencesManager = PreferencesManager(this)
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
                    "Invalid ID",
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

//            if (!arduino.isReady) {
//                Toast.makeText(
//                    this,
//                    "Arduino is not ready yet.",
//                    Toast.LENGTH_SHORT
//                ).show()
//                return@setOnClickListener
//            }

            lifecycleScope.launch {
                val recipe = db.recipeDao().getRecipeById(recipeId)

                if (recipe == null) {
                    Toast.makeText(
                        this@MainActivity,
                        "Recipe not found",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@launch
                }

                dispenseRecipe(recipe, preferencesManager)
            }
        }

        // Automatically check recipe ID whenever input changes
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

                    if (inputText.isNotEmpty()) {
                        val recipeId = inputText.toIntOrNull()

                        if (recipeId != null) {
                            lifecycleScope.launch {
                                val recipe = db.recipeDao()
                                    .getRecipeById(recipeId)

                                if (recipe != null) {
                                    binding.txtInputDisplay.setTextColor(
                                        Color.GREEN
                                    )
                                    displayRecipe(recipe)
                                } else {
                                    binding.txtInputDisplay.setTextColor(
                                        Color.RED
                                    )
                                    clearRecipeDisplay()
                                }
                            }
                            return
                        }

                        binding.txtInputDisplay.setTextColor(
                            Color.RED
                        )
                        clearRecipeDisplay()
                        return
                    }

                    binding.txtInputDisplay.setTextColor(
                        Color.BLACK
                    )
                    clearRecipeDisplay()
                }
            }
        )

        // Load all recipes (original startup database check)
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

    private fun updateArduinoStatus(status: String) {
        binding.tvArduinoStatus.text = "Arduino: $status"

        val lowerStatus = status.lowercase(Locale.ROOT)

        binding.tvArduinoStatus.setBackgroundResource(
            if (arduino.isReady) R.drawable.bg_arduino_status_green
            else R.drawable.bg_arduino_status
        )
    }

    private suspend fun dispenseRecipe(
        recipe: Recipe,
        preferencesManager: PreferencesManager
    ) {
        if (isDispensing) return

//        if (!arduino.isReady) {
//            Toast.makeText(
//                this,
//                "Arduino is not ready.",
//                Toast.LENGTH_SHORT
//            ).show()
//            return
//        }

        val pumpDurations = listOf(
            recipe.pump1,
            recipe.pump2,
            recipe.pump3,
            recipe.pump4,
            recipe.pump5,
            recipe.pump6
        )

        val totalSeconds = pumpDurations.sumOf {
            it.coerceAtLeast(0).toLong()
        }

        if (totalSeconds == 0L) {
            Toast.makeText(
                this,
                "This recipe has no pump quantities configured.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        isDispensing = true

        val activePumpCount = pumpDurations.count { it > 0 }

        val breakCount = (activePumpCount - 1).coerceAtLeast(0)

        val loadingDuration =
            (totalSeconds * 1000L) + (breakCount * 1000L)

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
            "${recipe.name}",
            Toast.LENGTH_SHORT
        ).show()

        try {
            var hasActivatedPump = false

            for ((index, seconds) in pumpDurations.withIndex()) {

                if (seconds <= 0) continue

//                if (!arduino.isReady) {
//                    Toast.makeText(
//                        this,
//                        "Arduino connection lost!",
//                        Toast.LENGTH_LONG
//                    ).show()
//                    break
//                }

                // Wait 1 second between two active pumps.
                if (hasActivatedPump) {
                    delay(1000L)
                }

                val pumpNumber = index + 1
                val command = "$pumpNumber,$seconds"

                if(arduino.isReady) {

                    val sent = arduino.sendCommand(command)

                    if (!sent) {
                        Toast.makeText(
                            this,
                            "Could not activate pump $pumpNumber",
                            Toast.LENGTH_LONG
                        ).show()
                        break
                    }
                }

                hasActivatedPump = true

                // Wait until this pump has finished.
                delay(seconds * 1000L)
            }

        } finally {
            // Safety stop after the recipe is finished or interrupted.
            if (arduino.isReady) {
                arduino.sendCommand("0")
            }

            isDispensing = false
        }
    }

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
        arduino.disconnect()
        super.onDestroy()
    }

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

    private val spinWheelLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->

            if (result.resultCode == RESULT_OK) {
                val recipeId = result.data?.getIntExtra("recipe_id", -1) ?: -1

                if (recipeId != -1) {
                    lifecycleScope.launch {
                        val recipe = db.recipeDao()
                            .getAllRecipes()
                            .firstOrNull { it.id == recipeId }


                        if (recipe != null) {
                            displayRecipe(recipe)
                            dispenseRecipe(recipe, preferencesManager)
                        }
                    }
                }
            }
        }
}
