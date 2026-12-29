
package com.example.myapplication

import android.app.DatePickerDialog
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.CocktailHistory
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class StatisticsActivity : AppCompatActivity() {

    private lateinit var db: AppDatabase

    private lateinit var todayCountText: TextView
    private lateinit var selectedDateText: TextView
    private lateinit var selectedDateCountText: TextView
    private lateinit var popularContainer: LinearLayout
    private lateinit var historyContainer: LinearLayout
    private lateinit var dateButton: Button

    private var selectedDate: LocalDate = LocalDate.now()

    private val dateFormatter =
        DateTimeFormatter.ofPattern("dd.MM.yyyy")

    private val timeFormatter =
        DateTimeFormatter.ofPattern("HH:mm")

    private val textColor = Color.WHITE
    private val secondaryColor = Color.LTGRAY
    private val accentColor = Color.rgb(128, 255, 240)
    private val backgroundColor = Color.rgb(18, 18, 18)
    private val cardColor = Color.rgb(38, 38, 38)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        db = AppDatabase.getDatabase(this)

        createLayout()
        loadStatistics()
    }

    private fun createLayout() {

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(backgroundColor)
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }

        val scrollView = ScrollView(this).apply {
            addView(root)
            isFillViewport = true
        }

        val title = TextView(this).apply {
            text = "Cocktail Statistics"
            textSize = 28f
            setTextColor(textColor)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }

        root.addView(title, marginParams(bottom = 20))

        // Today's total

        root.addView(createSectionTitle("Today"))

        todayCountText = createCardText("Loading...")
        root.addView(
            createCard(todayCountText),
            marginParams(bottom = 20)
        )

        // Date selection

        root.addView(createSectionTitle("Statistics for a date"))

        dateButton = Button(this).apply {
            setTextColor(textColor)
            textSize = 16f
            setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                    Color.rgb(46, 122, 184)
                )
            )
            setOnClickListener {
                showDatePicker()
            }
        }

        root.addView(dateButton, marginParams(bottom = 10))

        selectedDateText = createCardText("")
        selectedDateCountText = createCardText("")

        val dateCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setBackgroundColor(cardColor)
            addView(selectedDateText)
            addView(selectedDateCountText)
        }

        root.addView(dateCard, marginParams(bottom = 20))

        // Popular cocktails

        root.addView(createSectionTitle("Most popular cocktails"))

        popularContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        root.addView(popularContainer, marginParams(bottom = 20))

        // History

        root.addView(createSectionTitle("Recent history"))

        historyContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        root.addView(historyContainer)

        setContentView(scrollView)

        updateDateButton()
    }

    private fun loadStatistics() {

        lifecycleScope.launch {
            try {
                val history = db.cocktailHistoryDao()
                    .getAllHistory()

                val today = LocalDate.now()

                val todayCount = history.count {
                    getDate(it.timestamp) == today
                }

                val selectedEntries = history.filter {
                    getDate(it.timestamp) == selectedDate
                }

                todayCountText.text =
                    "$todayCount cocktails dispensed"

                selectedDateText.text =
                    selectedDate.format(dateFormatter)

                selectedDateCountText.text =
                    "${selectedEntries.size} cocktails dispensed"

                loadPopularCocktails(history)
                loadRecentHistory(history)

            } catch (e: Exception) {
                todayCountText.text =
                    "Could not load statistics: ${e.message}"
            }
        }
    }

    private fun loadPopularCocktails(
        history: List<CocktailHistory>
    ) {

        popularContainer.removeAllViews()

        if (history.isEmpty()) {
            popularContainer.addView(
                createCardText("No cocktails dispensed yet.")
            )
            return
        }

        val popular = history
            .groupBy { it.recipeId }
            .map { (_, entries) ->
                entries.first().recipeName to entries.size
            }
            .sortedByDescending { it.second }
            .take(10)

        popular.forEachIndexed { index, entry ->

            val row = TextView(this).apply {
                text = "${index + 1}. ${entry.first}  —  ${entry.second}"
                textSize = 17f
                setTextColor(textColor)
                setPadding(dp(16), dp(14), dp(16), dp(14))
                setBackgroundColor(cardColor)
            }

            popularContainer.addView(
                row,
                marginParams(bottom = 6)
            )
        }
    }

    private fun loadRecentHistory(
        history: List<CocktailHistory>
    ) {

        historyContainer.removeAllViews()

        if (history.isEmpty()) {
            historyContainer.addView(
                createCardText("No history available yet.")
            )
            return
        }

        history.take(20).forEach { entry ->

            val dateTime = Instant.ofEpochMilli(entry.timestamp)
                .atZone(ZoneId.systemDefault())

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(12), dp(16), dp(12))
                setBackgroundColor(cardColor)
            }

            val name = TextView(this).apply {
                text = entry.recipeName
                textSize = 18f
                setTextColor(textColor)
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }

            val time = TextView(this).apply {
                text = dateTime.format(
                    DateTimeFormatter.ofPattern(
                        "dd.MM.yyyy  HH:mm"
                    )
                )
                textSize = 14f
                setTextColor(secondaryColor)
            }

            row.addView(name)
            row.addView(time)

            historyContainer.addView(
                row,
                marginParams(bottom = 6)
            )
        }
    }

    private fun showDatePicker() {

        DatePickerDialog(
            this,
            { _, year, month, day ->

                selectedDate = LocalDate.of(
                    year,
                    month + 1,
                    day
                )

                updateDateButton()
                loadStatistics()
            },
            selectedDate.year,
            selectedDate.monthValue - 1,
            selectedDate.dayOfMonth
        ).show()
    }

    private fun updateDateButton() {
        dateButton.text =
            "Choose date: ${selectedDate.format(dateFormatter)}"
    }

    private fun getDate(timestamp: Long): LocalDate {
        return Instant.ofEpochMilli(timestamp)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
    }

    private fun createSectionTitle(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 20f
            setTextColor(accentColor)
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(0, dp(8), 0, dp(10))
        }
    }

    private fun createCardText(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 20f
            setTextColor(textColor)
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }
    }

    private fun createCard(view: View): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(cardColor)
            addView(view)
        }
    }

    private fun marginParams(
        bottom: Int = 0
    ): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(bottom)
        }
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }
}
