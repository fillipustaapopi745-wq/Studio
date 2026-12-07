package com.example.core.rendering

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import com.example.core.effects.CameraEffect

object ImageProcessor {
    /**
     * Applies the effect color matrix to the source bitmap and returns a newly rendered bitmap.
     */
    fun applyEffect(
        source: Bitmap,
        effect: CameraEffect,
        intensity: Float = 1.0f,
        rotationDegrees: Int = 0,
        isFrontCamera: Boolean = false
    ): Bitmap {
        val width = source.width
        val height = source.height

        val matrix = Matrix()
        if (isFrontCamera) {
            matrix.postScale(-1f, 1f, width / 2f, height / 2f)
        }
        if (rotationDegrees != 0) {
            matrix.postRotate(rotationDegrees.toFloat(), width / 2f, height / 2f)
        }

        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        if (effect.id != "none") {
            val colorMatrix = ColorMatrix(effect.colorMatrixValues)
            if (intensity < 1.0f) {
                val identity = ColorMatrix()
                // Blend with identity
                val blended = FloatArray(20) { i ->
                    identity.array[i] + (colorMatrix.array[i] - identity.array[i]) * intensity
                }
                paint.colorFilter = ColorMatrixColorFilter(ColorMatrix(blended))
            } else {
                paint.colorFilter = ColorMatrixColorFilter(colorMatrix)
            }
        }

        canvas.drawBitmap(source, matrix, paint)
        return output
    }
}
