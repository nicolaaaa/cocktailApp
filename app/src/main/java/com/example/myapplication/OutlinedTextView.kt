package com.example.myapplication

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatTextView

class OutlinedTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatTextView(context, attrs, defStyleAttr) {

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeWidth = 8.5f
        color = android.graphics.Color.BLACK
        typeface = typeface
    }

    override fun onDraw(canvas: Canvas) {
        val originalColor = currentTextColor

        strokePaint.textSize = textSize
        strokePaint.typeface = typeface
        strokePaint.textScaleX = paint.textScaleX
        strokePaint.textSkewX = paint.textSkewX
        strokePaint.letterSpacing = paint.letterSpacing

        val save = canvas.save()
        canvas.translate(totalPaddingLeft.toFloat(), totalPaddingTop.toFloat())
        canvas.translate(-scrollX.toFloat(), -scrollY.toFloat())

        val layout = layout
        if (layout != null) {
            for (i in 0 until layout.lineCount) {
                val baseline = layout.getLineBaseline(i).toFloat()
                val start = layout.getLineStart(i)
                val end = layout.getLineEnd(i)
                val line = text.subSequence(start, end).toString()

                val left = layout.getLineLeft(i)
                canvas.drawText(line, left, baseline, strokePaint)
            }
        }

        canvas.restoreToCount(save)
        setTextColor(originalColor)
        super.onDraw(canvas)
    }
}