
package com.example.myapplication

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.content.ContextCompat
import kotlin.math.floor
import kotlin.math.min
import java.util.Locale

class SlotMachineView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var machineDrawable =
        ContextCompat.getDrawable(context, R.drawable.slot)

    private var cocktailNames = emptyList<String>()

    private var showStartText = true

    private var currentOffset = 0f
    private var isSpinning = false
    private var animator: ValueAnimator? = null

    private val viewportWidth = 1250.45f
    private val viewportHeight = 1220.47f

    // Inner window of slot.xml
    private val windowRect = RectF(
        247f,
        581f,
        704f,
        820f
    )

    private val cocktailColors = intArrayOf(
        Color.rgb(255, 75, 100),   // Pink-red
        Color.rgb(255, 190, 50),   // Gold
        Color.rgb(80, 220, 180),   // Turquoise
        Color.rgb(180, 110, 255),  // Purple
        Color.rgb(80, 190, 255),   // Blue
        Color.rgb(255, 130, 50),   // Orange
        Color.rgb(255, 100, 190)   // Pink
    )

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
    }

    private val windowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 220, 160)
        textAlign = Paint.Align.CENTER
        textSize = 34f
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        setShadowLayer(4f, 2f, 2f, Color.BLACK)
    }

    fun setItems(names: List<String>) {
        cocktailNames = names
        currentOffset = 0f
        invalidate()
    }

    fun spin(
        selectedIndex: Int,
        onFinished: () -> Unit
    ) {
        if (isSpinning || cocktailNames.isEmpty()) return

        isSpinning = true

        // MUST match drawReel().
        val rowHeight = windowRect.height() * 1.25f

        val loops = 8
        val currentStep = floor(currentOffset / rowHeight).toInt()

        // Calculate a future position that ends exactly
        // on the selected cocktail.
        val targetStep =
            ((currentStep / cocktailNames.size) + loops + 1) *
                    cocktailNames.size + selectedIndex

        val targetOffset = targetStep * rowHeight

        animator?.cancel()

        animator = ValueAnimator.ofFloat(
            currentOffset,
            targetOffset
        ).apply {

            duration = 5200L
            interpolator = DecelerateInterpolator(2.2f)

            addUpdateListener {
                currentOffset = it.animatedValue as Float
                invalidate()
            }

            addListener(object : android.animation.AnimatorListenerAdapter() {

                override fun onAnimationEnd(animation: android.animation.Animator) {
                    currentOffset = targetOffset
                    isSpinning = false
                    invalidate()

                    onFinished()
                }
            })

            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val drawable = machineDrawable ?: return

        val scale = min(
            width / viewportWidth,
            height / viewportHeight
        )

        val offsetX = (width - viewportWidth * scale) / 2f
        val offsetY = (height - viewportHeight * scale) / 2f

        val save = canvas.save()

        canvas.translate(offsetX, offsetY)
        canvas.scale(scale, scale)

        drawable.setBounds(
            0,
            0,
            viewportWidth.toInt(),
            viewportHeight.toInt()
        )

// Draw the white reel and cocktail names first.
        drawReel(canvas)

// Draw the slot machine frame on top.
        drawable.draw(canvas)


        canvas.restoreToCount(save)
    }


    private fun drawReel(canvas: Canvas) {
        if (showStartText) {
            val save = canvas.save()

            canvas.drawRect(windowRect, windowPaint)

            textPaint.apply {
                color = (Color.parseColor("#1CC601"))
                textSize = windowRect.height() * 0.53f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create("casual", Typeface.BOLD)
                style = Paint.Style.FILL
            }

            textPaint.setShadowLayer(15f, 16f, 6f, Color.BLACK)

            val y = windowRect.centerY() -
                    (textPaint.fontMetrics.ascent + textPaint.fontMetrics.descent) / 2f

            val maxTextWidth = windowRect.width() * 0.92f
            val measuredWidth = textPaint.measureText("CLICK ZUM STARTEN")

            if (measuredWidth > maxTextWidth) {
                val textScale = maxTextWidth / measuredWidth
                canvas.scale(textScale, 1f, windowRect.centerX(), y)
            }

            canvas.drawText("CLICK ZUM STARTEN", windowRect.centerX(), y, textPaint)

            canvas.restoreToCount(save)
            return
        }

        if (cocktailNames.isEmpty()) return
        val save = canvas.save()

        canvas.drawRect(windowRect, windowPaint)
        canvas.clipRect(windowRect)

        // IMPORTANT: Same row height as in spin().
        val rowHeight = windowRect.height() * 1.25f

        val baseIndex = floor(currentOffset / rowHeight).toInt()
        val fraction = currentOffset % rowHeight

        val centerX = windowRect.centerX()
        val centerY = windowRect.centerY()

        textPaint.textSize = windowRect.height() * 0.42f
        textPaint.textAlign = Paint.Align.CENTER
        textPaint.isFakeBoldText = true
        textPaint.typeface = Typeface.create("casual", Typeface.BOLD)
        textPaint.style = Paint.Style.FILL

        textPaint.setShadowLayer(5f, 6f, 6f, Color.BLACK)

        val fontMetrics = textPaint.fontMetrics
        val textOffset = (fontMetrics.descent + fontMetrics.ascent) / 2f

        // Draw the selected cocktail in the center.
        for (i in -1..1) {

            val index =
                ((baseIndex + i) % cocktailNames.size + cocktailNames.size) %
                        cocktailNames.size

            val name = cocktailNames[index].uppercase(Locale.ROOT)

            textPaint.color = cocktailColors[index % cocktailColors.size]

            // Move names upwards as the reel spins.
            val y = centerY +
                    (i * rowHeight) -
                    fraction -
                    textOffset

            val maxTextWidth = windowRect.width() * 0.92f
            val measuredWidth = textPaint.measureText(name)

            val textSave = canvas.save()

            if (measuredWidth > maxTextWidth) {
                val textScale = maxTextWidth / measuredWidth
                canvas.scale(textScale, 1f, centerX, y)
            }

            canvas.drawText(name, centerX, y, textPaint)

            canvas.restoreToCount(textSave)
        }

        canvas.restoreToCount(save)
    }


    override fun onDetachedFromWindow() {
        animator?.cancel()
        super.onDetachedFromWindow()
    }

    fun setLeverDown() {
        machineDrawable =
            ContextCompat.getDrawable(context, R.drawable.slot_lever_down)

        invalidate()
    }

    fun setLeverUp() {
        machineDrawable = ContextCompat.getDrawable(context, R.drawable.slot)
        invalidate()
    }

    fun hideStartText() {
        showStartText = false
        invalidate()
    }
}
