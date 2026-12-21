
package com.example.myapplication

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PointF
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import kotlin.math.sin

class CloudSpreadView(
    context: Context,
    private val colors: LoadingColors
) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var animationProgress = 0f
    private var animator: ValueAnimator? = null

    fun startAnimation() {
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 2000
            repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()

            addUpdateListener {
                animationProgress = it.animatedValue as Float
                invalidate()
            }

            start()
        }
    }

    fun stopAnimation() {
        animator?.cancel()
    }

    private fun getTopLinePoints(
        centerX: Float,
        centerY: Float,
        width: Float,
        topHeight: Float,
        waveCount: Float,
        waveAmp: Float,
        falloff: Float,
        steps: Int = 300
    ): List<PointF> {

        val points = mutableListOf<PointF>()
        var dynamicHeight = 100f

        for (i in 0..steps) {
            val progress = i.toFloat() / steps

            val amplitudeFactor = when {
                progress < falloff -> progress / falloff
                progress > 1f - falloff ->
                    (1f - progress) / falloff
                else -> 1f
            }

            val waveOffset =
                sin((progress * waveCount * Math.PI).toDouble()).toFloat() *
                        waveAmp * amplitudeFactor * (topHeight / 2.5f)

            val heightDiff = (topHeight - 100f) / (steps / 2f)

            dynamicHeight += if (i < steps / 2) {
                heightDiff
            } else {
                -heightDiff
            }

            points.add(
                PointF(
                    centerX - width / 2f + progress * width,
                    centerY - dynamicHeight / 2f + waveOffset
                )
            )
        }

        return points
    }

    private fun createCloudPath(
        centerX: Float,
        centerY: Float,
        width: Float,
        topHeight: Float,
        bottomHeight: Float,
        waveCount: Float,
        waveAmp: Float,
        falloff: Float
    ): Path {

        val path = Path()

        val topPoints = getTopLinePoints(
            centerX, centerY, width, topHeight,
            waveCount, waveAmp, falloff
        )

        path.moveTo(topPoints.first().x, topPoints.first().y)

        for (i in 1 until topPoints.size) {
            path.lineTo(topPoints[i].x, topPoints[i].y)
        }

        val bottomPoints = getTopLinePoints(
            centerX, centerY, width, bottomHeight,
            waveCount, waveAmp, falloff
        )

        for (i in bottomPoints.indices.reversed()) {
            path.lineTo(bottomPoints[i].x, bottomPoints[i].y)
        }

        path.close()
        return path
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val centerX = width / 2f
        val centerY = height / 2f
        val screenWidth = width.toFloat()

        paint.alpha = (255 * (1f - animationProgress))
            .toInt().coerceIn(0, 255)

        paint.color = colors.mainCloud

        val mainCloudWidth = animationProgress * 0.66f * screenWidth

        canvas.drawPath(
            createCloudPath(
                centerX,
                centerY - 50f,
                mainCloudWidth,
                220f * animationProgress,
                animationProgress * 90f,
                5f, 0.6f, 0.8f
            ),
            paint
        )

        paint.color = colors.secondaryCloud

        val leftCloudWidth = 0.7f * screenWidth * animationProgress

        val leftCloudPath = createCloudPath(
            centerX - 100f,
            centerY + 120f,
            leftCloudWidth,
            animationProgress * 150f,
            animationProgress * 90f,
            5f, 0.6f, 0.77f
        )

        canvas.drawPath(leftCloudPath, paint)

        paint.color = colors.accent

        val rightCloudWidth = animationProgress * 0.5f * screenWidth

        canvas.drawPath(
            createCloudPath(
                centerX + 100f,
                centerY - 120f,
                rightCloudWidth,
                animationProgress * 90f,
                animationProgress * 150f,
                5f, 0.6f, 0.6f
            ),
            paint
        )

        paint.color = colors.accent

        val bottomLeftWidth = animationProgress * 0.8f * screenWidth

        canvas.drawPath(
            createCloudPath(
                centerX - 140f,
                centerY + 100f,
                bottomLeftWidth,
                animationProgress * 75f,
                animationProgress * 120f,
                5f, 0.6f, 0.7f
            ),
            paint
        )

        paint.color = colors.secondaryCloud

        canvas.drawPath(
            createCloudPath(
                centerX + 140f,
                centerY + 100f,
                animationProgress * 0.6f * screenWidth,
                animationProgress * 75f,
                animationProgress * 120f,
                5f, 0.6f, 0.6f
            ),
            paint
        )
    }
}
