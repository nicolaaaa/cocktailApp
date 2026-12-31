//
//package com.example.myapplication
//
//import android.content.Intent
//import android.graphics.Color
//import android.graphics.drawable.Drawable
//import android.os.Bundle
//import android.view.Gravity
//import android.view.View
//import android.widget.FrameLayout
//import android.widget.TextView
//import android.widget.Toast
//import androidx.appcompat.app.AppCompatActivity
//import androidx.core.content.res.ResourcesCompat
//import androidx.core.graphics.drawable.DrawableCompat
//import androidx.lifecycle.lifecycleScope
//import com.example.myapplication.data.AppDatabase
//import kotlinx.coroutines.Dispatchers
//import kotlinx.coroutines.launch
//import kotlinx.coroutines.withContext
//import com.example.myapplication.data.Recipe
//import com.example.myapplication.databinding.ActivitySpinWheelBinding
//import com.example.myapplication.databinding.MenuBinding
//import com.google.android.material.button.MaterialButton
//import java.util.Locale
//
//
//class SpinWheelActivityOld : BaseActivity() {
//
//    private lateinit var binding: ActivitySpinWheelBinding
//
//    private lateinit var database: AppDatabase
//
//    private var recipes = emptyList<Recipe>()
//
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//
//
//        binding = ActivitySpinWheelBinding.inflate(layoutInflater)
//        setContentView(binding.root)
//
//        applyModeBackground(binding.root)
//
//
//        findViewById<MaterialButton>(R.id.btn_back).setOnClickListener {
//            finish()
//        }
//
//        findViewById<TextView>(R.id.appbar_title).text = "Glücksrad"
//
//        database = AppDatabase.getDatabase(this)
//
//        loadRecipes()
//
//        binding.spinWheel.setOnClickListener {
//
////            binding.btnSpin.isEnabled = false
//
//            binding.spinWheel.spin { selected ->
//
//                if (selected.recipeId != null) {
//
//                    val recipe = recipes.firstOrNull {
//                        it.id == selected.recipeId
//                    }
//
//                    if (recipe != null) {
//                        displayRecipe(recipe)
//
//
//                        binding.recipeDisplayContainer.setOnClickListener {
//                            val resultIntent = Intent().apply {
//                                putExtra("recipe_id", recipe.id)
//                            }
//
//                            setResult(RESULT_OK, resultIntent)
//                            finish()
//                        }
////                        binding.tvWheelResult.text =
////                            "🍹 ${recipe.name}!"
//                    }
//
//
//
//                } else {
////                    binding.tvWheelResult.text =
////                        "😈 LOSE! Better luck next time!"
//                }
//
////                binding.btnSpin.isEnabled = true
//            }
//        }
//    }
//
//    private fun loadRecipes() {
//
//        lifecycleScope.launch {
//
//            recipes = withContext(Dispatchers.IO) {
//                database.recipeDao().getAllRecipes()
//            }
//
//            if (recipes.isEmpty()) {
////                binding.tvWheelResult.text =
////                    "No cocktails found!"
//
////                binding.btnSpin.isEnabled = false
//                return@launch
//            }
//
//            val segments = mutableListOf<WheelSegment>()
//
//            // Add every cocktail
//            recipes.forEach { recipe ->
//                segments.add(
//                    WheelSegment(
//                        label = recipe.name,
//                        recipeId = recipe.id
//                    )
//                )
//            }
//
//            // Add losing segments
////            repeat(3) {
////                segments.add(
////                    WheelSegment("LOSE")
////                )
////            }
//
//            segments.shuffle()
//
//            binding.spinWheel.setSegments(segments)
//        }
//    }
//
//    private fun displayRecipe(recipe: Recipe) {
//        binding.recipeDisplayContainer.visibility = View.VISIBLE
//        binding.spinWheel.visibility = View.GONE
//
//        binding.tvRecipeDisplayName.text = recipe.name
//
//        val glassImageName = recipe.glassImage ?: "drink"
//
//        val glassInsideId =
//            getDrawableId("${glassImageName}_inside")
//
//        val glassOutlineId =
//            getDrawableId("${glassImageName}_outline")
//
//        val drawable = ResourcesCompat.getDrawable(
//            resources,
//            glassInsideId,
//            null
//        )
//
//        binding.ivGlassOutline.setImageResource(glassOutlineId)
//
//        val glassInsideDrawable: Drawable? = drawable?.mutate()
//
//
//        if (glassInsideDrawable != null) {
//            val color = recipe.color ?: "#FFFFFF"
//
//            DrawableCompat.setTint(
//                glassInsideDrawable,
//                Color.parseColor(color)
//            )
//
//            binding.ivGlassDisplay.setImageDrawable(
//                glassInsideDrawable
//            )
//
//        } else {
//            binding.ivGlassDisplay.setImageResource(glassInsideId)
//
//        }
//
//        val fruitImage = recipe.fruitImage ?: "mango"
//        val fruitDrawableId = getDrawableId(fruitImage)
//
//        binding.ivFruitDisplay.setImageResource(fruitDrawableId)
//
//        binding.ivGlassDisplay.post {
//            val glassWidth = binding.ivGlassDisplay.width
//            val fruitSize = binding.ivGlassDisplay.height / 2
//
//            val params = binding.ivFruitDisplay.layoutParams
//                    as FrameLayout.LayoutParams
//
//            params.width = fruitSize
//            params.height = fruitSize
//            params.leftMargin = glassWidth / 2
//            params.bottomMargin = 0
//            params.gravity = Gravity.BOTTOM or Gravity.END
//
//            binding.ivFruitDisplay.layoutParams = params
//        }
//    }
//
//    private fun clearRecipeDisplay() {
//        binding.recipeDisplayContainer.visibility = View.GONE
//        binding.spinWheel.visibility = View.VISIBLE
//
//    }
//
//    private fun getDrawableId(name: String): Int {
//        return resources.getIdentifier(
//            name.lowercase(Locale.ROOT),
//            "drawable",
//            packageName
//        )
//    }
//
//
//}
