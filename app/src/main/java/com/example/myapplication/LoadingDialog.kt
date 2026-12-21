
package com.example.myapplication

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import androidx.appcompat.widget.AppCompatImageView

class LoadingDialog(
    context: Context,
    private val colors: LoadingColors,
    val centerDrawableRes: Int,
    val centerDrawableResAlt: Int
) {
    private val dialog = Dialog(context)
    val handler = Handler(Looper.getMainLooper())

    private lateinit var animationView: CloudSpreadView
    private lateinit var centerImage: AppCompatImageView

    private var translationAnimator: ObjectAnimator? = null
    private var rotationAnimator: ObjectAnimator? = null

    private var showingPrimary = true
    private var onDismissCallback: (() -> Unit)? = null

    private val dismissRunnable = Runnable {
        dismiss()
    }

    private val drawableSwapRunnable = object : Runnable {
        override fun run() {
            centerImage.setImageResource(
                if (showingPrimary) centerDrawableResAlt
                else centerDrawableRes
            )

            showingPrimary = !showingPrimary
            handler.postDelayed(this, 500)
        }
    }

    private val mirrorRunnable = object : Runnable {
        override fun run() {
            centerImage.scaleX =
                if (centerImage.scaleX == 1f) -1f else 1f

            handler.postDelayed(this, 1500)
        }
    }

    init {
        val rootLayout = FrameLayout(context).apply {
            setBackgroundColor(Color.TRANSPARENT)
        }

        // Cloud animation
        animationView = CloudSpreadView(context, colors).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        rootLayout.addView(animationView)

        // Center image
        centerImage = AppCompatImageView(context).apply {
            setImageResource(centerDrawableRes)
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
        }

        rootLayout.addView(
            centerImage,
            FrameLayout.LayoutParams(
                620,
                620,
                Gravity.CENTER
            )
        )

        // Loading text
        val loadingText = TextView(context).apply {
            text = "Mixe Cocktail ..."
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextColor(colors.textColor)
        }

        val textParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        ).apply {
            bottomMargin = 100
        }

        rootLayout.addView(loadingText, textParams)

        dialog.setContentView(rootLayout)
        dialog.setCancelable(false)
        dialog.setCanceledOnTouchOutside(false)

        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            addFlags(512)
        }
    }

    fun show() {
        dialog.show()

        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
//            setDimAmount(0f)
            setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
            )
        }

        animationView.startAnimation()
        startDancingAnimation()
        startDrawableSwap()
        startMirroring()
    }

    fun showForDuration(
        durationMillis: Long = 5000L,
        onComplete: (() -> Unit)? = null
    ) {
        onDismissCallback = onComplete
        show()

        handler.removeCallbacks(dismissRunnable)
        handler.postDelayed(dismissRunnable, durationMillis)
    }

    fun dismiss() {
        handler.removeCallbacks(dismissRunnable)
        handler.removeCallbacks(drawableSwapRunnable)
        handler.removeCallbacks(mirrorRunnable)

        animationView.stopAnimation()

        translationAnimator?.cancel()
        rotationAnimator?.cancel()

        if (dialog.isShowing) {
            dialog.dismiss()
            onDismissCallback?.invoke()
            onDismissCallback = null
        }
    }

    private fun startDrawableSwap() {
        if (centerDrawableResAlt != 0) {
            showingPrimary = true
            handler.postDelayed(drawableSwapRunnable, 500)
        }
    }

    private fun startMirroring() {
        handler.postDelayed(mirrorRunnable, 1500)
    }

    private fun startDancingAnimation() {
        translationAnimator = ObjectAnimator.ofFloat(
            centerImage,
            View.TRANSLATION_Y,
            -15f,
            15f
        ).apply {
            duration = 1200
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            start()
        }

        rotationAnimator = ObjectAnimator.ofFloat(
            centerImage,
            View.ROTATION,
            -5f,
            5f
        ).apply {
            duration = 1600
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            start()
        }
    }
}
