
package com.example.myapplication

import android.os.Bundle
import android.util.DisplayMetrics
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.button.MaterialButton
import android.graphics.Color
import android.view.ViewGroup

class TestActivity : BaseActivity() {

    private lateinit var arduinoUsbManager: ArduinoUsbManager
    private lateinit var usbStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.test)

        val mainLinearLayout =
            findViewById<LinearLayout>(R.id.main_linear_layout)

        applyModeBackground(mainLinearLayout)

        findViewById<MaterialButton>(R.id.btn_back).setOnClickListener {
            finish()
        }

        findViewById<TextView>(R.id.appbar_title).text = "Pumpen Test"

        val displayMetrics: DisplayMetrics = resources.displayMetrics

        if (displayMetrics.widthPixels / displayMetrics.density < 600f) {
            mainLinearLayout.setPadding(4, 4, 4, 4)
        } else {
            mainLinearLayout.setPadding(24, 24, 24, 24)
        }

        val numberPickers = listOf(
            R.id.number_picker_1,
            R.id.number_picker_2,
            R.id.number_picker_3,
            R.id.number_picker_4,
            R.id.number_picker_5,
            R.id.number_picker_6
        )

        numberPickers.forEach { id ->
            setupNumberPicker(findViewById(id))
        }



        usbStatus = TextView(this).apply {
            text = "Arduino: Not connected"
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(16, 8, 16, 8)
            maxLines = 1
            isSingleLine = true
            ellipsize = android.text.TextUtils.TruncateAt.END
        }

        mainLinearLayout.addView(
            usbStatus,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )

//        arduinoUsbManager = ArduinoUsbManager(
//            context = this,
//            onStatus = { message ->
//                usbStatus.text = message
//            },
//            onMessage = { message ->
//                usbStatus.text = "${usbStatus.text} | $message"
//            }
//        )

//        arduinoUsbManager.connect()

        // Connect existing pump test buttons
        val pumpButtons = listOf(
            R.id.send_button_1,
            R.id.send_button_2,
            R.id.send_button_3,
            R.id.send_button_4,
            R.id.send_button_5,
            R.id.send_button_6
        )

        pumpButtons.forEachIndexed { index, buttonId ->

            findViewById<MaterialButton>(buttonId).setOnClickListener {

                val numberPicker = findViewById<LinearLayout>(
                    numberPickers[index]
                )

                val seconds = numberPicker
                    .findViewById<TextView>(R.id.tv_value)
                    .text.toString()
                    .toIntOrNull() ?: 0

                if (seconds <= 0) {
                    usbStatus.text = "Please select a duration!"
                    return@setOnClickListener
                }

                arduinoUsbManager.sendCommand("${index + 1},$seconds")
            }
        }

    }

    override fun onDestroy() {
//        if (::arduinoUsbManager.isInitialized) {
//            arduinoUsbManager.disconnect()
//        }

        super.onDestroy()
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
}
