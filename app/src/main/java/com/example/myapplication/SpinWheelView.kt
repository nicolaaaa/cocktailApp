
package com.example.myapplication

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.min
import kotlin.random.Random

data class WheelSegment(
    val label: String,
    val recipeId: Int? = null
)

class SpinWheelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val segments = mutableListOf<WheelSegment>()

    private val segmentColors = listOf(
        Color.rgb(244, 67, 54),
        Color.rgb(33, 150, 243),
        Color.rgb(76, 175, 80),
        Color.rgb(255, 152, 0),
        Color.rgb(156, 39, 176),
        Color.rgb(0, 150, 136),
        Color.rgb(233, 30, 99),
        Color.rgb(121, 85, 72)
    )

    private var rotationDegrees = 0f
    private var spinning = false

    private val wheelPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        textSize = 45f
    }

    private val pointerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    fun setSegments(items: List<WheelSegment>) {
        segments.clear()
        segments.addAll(items)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        if (segments.isEmpty()) return

        val size = min(width, height).toFloat()
        val radius = size / 2f - 25f

        val centerX = width / 2f
        val centerY = height / 2f

        val rect = RectF(
            centerX - radius,
            centerY - radius,
            centerX + radius,
            centerY + radius
        )

        val sweepAngle = 360f / segments.size

        canvas.save()
        canvas.rotate(rotationDegrees, centerX, centerY)

        segments.forEachIndexed { index, segment ->

            val startAngle = -90f + index * sweepAngle

            wheelPaint.color =
//                if (segment.recipeId == null) {
//                Color.rgb(183, 28, 28) // Dark red for LOSE
//            } else {
                segmentColors[index % segmentColors.size]
//            }

            canvas.drawArc(
                rect,
                startAngle,
                sweepAngle,
                true,
                wheelPaint
            )

            // Segment label
            val middleAngle = -90f + (index + 0.5f) * sweepAngle

            val maxLength = 12

            val label = if (segment.label.length > maxLength) {
                segment.label.take(maxLength - 3) + "..."
            } else {
                segment.label
            }

//            textPaint.color = if (segment.recipeId == null) {
//                Color.WHITE
//            } else {
//                Color.WHITE
//            }

            drawTangentialText(
                canvas = canvas,
                text = label,
                centerX = centerX,
                centerY = centerY,
                radius = radius * 0.58f,
                angle = middleAngle
            )
        }

        canvas.restore()

        // Fixed pointer at the top
        val pointer = Path().apply {
            moveTo(centerX - 22f, centerY - radius - 15f)
            lineTo(centerX + 22f, centerY - radius - 15f)
            lineTo(centerX, centerY - radius + 25f)
            close()
        }

        canvas.drawPath(pointer, pointerPaint)
    }

    fun spin(onFinished: (WheelSegment) -> Unit) {
        if (spinning || segments.isEmpty()) return

        spinning = true

        val extraRotation = Random.nextFloat() * 360f
        val targetRotation = rotationDegrees + 360f * 6 + extraRotation

        ValueAnimator.ofFloat(
            rotationDegrees,
            targetRotation
        ).apply {

            duration = 5000L
            interpolator = DecelerateInterpolator(2.5f)

            addUpdateListener {
                rotationDegrees = it.animatedValue as Float
                invalidate()
            }

            addListener(
                object : android.animation.AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: android.animation.Animator) {

                        rotationDegrees =
                            ((rotationDegrees % 360f) + 360f) % 360f

                        spinning = false
                        invalidate()

                        val sweepAngle = 360f / segments.size

                        val pointerAngle =
                            ((-rotationDegrees % 360f) + 360f) % 360f

                        val selectedIndex =
                            (pointerAngle / sweepAngle).toInt()
                                .coerceIn(0, segments.lastIndex)

                        onFinished(segments[selectedIndex])
                    }
                }
            )

            start()
        }
    }

    private fun drawTangentialText(
        canvas: Canvas,
        text: String,
        centerX: Float,
        centerY: Float,
        radius: Float,
        angle: Float
    ) {
        val radians = Math.toRadians(angle.toDouble())

        // Position on the wheel
        val x = centerX + radius * kotlin.math.cos(radians).toFloat()
        val y = centerY + radius * kotlin.math.sin(radians).toFloat()

        // Tangential rotation
        val rotation = angle

        canvas.save()

        canvas.rotate(rotation, x, y)

        canvas.drawText(
            text,
            x,
            y,
            textPaint
        )

        canvas.restore()
    }
}
