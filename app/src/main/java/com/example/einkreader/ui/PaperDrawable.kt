package com.example.einkreader.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Shader
import android.graphics.drawable.Drawable
import kotlin.random.Random

/**
 * Matte paper surface: a 256px seamless tile of fine grain, tiny dark specks and short fibres,
 * tinted by the current paper colour (Paper or Warm). Flat, no gradients.
 */
class PaperDrawable(ctx: Context) : Drawable() {
    private val paint = Paint()

    init {
        val base = EInk.paper(ctx)
        val br = Color.red(base)
        val bg = Color.green(base)
        val bb = Color.blue(base)
        val n = 256
        val rnd = Random(7)
        val px = IntArray(n * n)
        fun put(i: Int, d: Int) {
            px[i] = Color.rgb((br + d).coerceIn(0, 255), (bg + d).coerceIn(0, 255), (bb + d).coerceIn(0, 255))
        }
        for (i in px.indices) put(i, rnd.nextInt(9) - 6)           // fine grain
        repeat(120) { put(rnd.nextInt(n * n), -20) }                // dark specks
        repeat(60) {                                                // short paper fibres
            val x = rnd.nextInt(n)
            val y = rnd.nextInt(n)
            val len = 6 + rnd.nextInt(10)
            val slope = rnd.nextInt(5) - 2
            for (k in 0 until len) {
                val xx = (x + k) % n
                val yy = ((y + k * slope / 6) % n + n) % n
                put(yy * n + xx, -9)
            }
        }
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        bmp.setPixels(px, 0, n, 0, 0, n, n)
        paint.shader = BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
    }

    override fun draw(canvas: Canvas) {
        canvas.drawRect(bounds, paint)
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: ColorFilter?) {}
    @Suppress("OVERRIDE_DEPRECATION")
    override fun getOpacity(): Int = PixelFormat.OPAQUE
}
