package com.example.game

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Generates procedural PBR-inspired textures (albedo + roughness/moss/engraving detail)
 * directly on GPU upload — zero external assets required.
 */
object ProceduralTextures {

    private fun hash2(x: Int, y: Int, seed: Int): Float {
        var n = x * 374761393 + y * 668265263 + seed * 1442695041
        n = (n xor (n shr 13)) * 1274126177
        return ((n xor (n shr 16)) and 0x7FFFFFFF).toFloat() / 2147483647f
    }

    private fun valueNoise(x: Float, y: Float, seed: Int): Float {
        val ix = kotlin.math.floor(x).toInt()
        val iy = kotlin.math.floor(y).toInt()
        val fx = x - ix
        val fy = y - iy
        val u = fx * fx * (3f - 2f * fx)
        val v = fy * fy * (3f - 2f * fy)
        val a = hash2(ix, iy, seed)
        val b = hash2(ix + 1, iy, seed)
        val c = hash2(ix, iy + 1, seed)
        val d = hash2(ix + 1, iy + 1, seed)
        return (a + (b - a) * u) + ((c - a) + (a - b - c + d) * u) * v
    }

    private fun fbm(x: Float, y: Float, seed: Int, octaves: Int = 2): Float {
        var sum = 0f
        var amp = 0.6f
        var freq = 1f
        val safeOctaves = octaves.coerceAtMost(2)
        for (i in 0 until safeOctaves) {
            sum += amp * valueNoise(x * freq, y * freq, seed + i * 31)
            freq *= 2.05f
            amp *= 0.45f
        }
        return sum
    }

    fun uploadBitmap(bitmap: Bitmap, repeat: Boolean = true, mipmap: Boolean = true): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val texId = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D,
            GLES20.GL_TEXTURE_MIN_FILTER,
            if (mipmap) GLES20.GL_LINEAR_MIPMAP_LINEAR else GLES20.GL_LINEAR,
        )
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        if (mipmap) GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bitmap.recycle()
        return texId
    }

    /** Weathered mossy ancient courtyard floor with concentric carved compass rings & inlaid antique brass. */
    fun createCourtyardTexture(size: Int = 512): Int {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        val half = size * 0.5f
        for (py in 0 until size) {
            for (px in 0 until size) {
                val u = (px - half) / half
                val v = (py - half) / half
                val r = sqrt(u * u + v * v)
                val ang = atan2(v, u)

                val n1 = fbm(px * 0.025f, py * 0.025f, 11, 4)
                val n2 = fbm(px * 0.09f, py * 0.09f, 47, 3)

                // Concentric flagstones
                val ringIdx = (r * 7.5f).toInt()
                val ringFrac = (r * 7.5f) - ringIdx
                val segCount = (6 + ringIdx * 4).coerceAtLeast(6)
                val segPos = ((ang + PI.toFloat()) / (2f * PI.toFloat())) * segCount + (ringIdx % 2) * 0.5f
                val segFrac = segPos - kotlin.math.floor(segPos)

                val isGroove = ringFrac < 0.045f || ringFrac > 0.965f || segFrac < 0.025f || segFrac > 0.975f
                val isBrassRing = abs(r - 0.19f) < 0.011f || abs(r - 0.54f) < 0.013f || abs(r - 0.87f) < 0.018f
                val isRadialGold = r > 0.19f && r < 0.54f && abs(sin(ang * 4f)) < 0.028f

                val tileTint = (hash2(ringIdx, segPos.toInt(), 99) - 0.5f) * 20f
                var red = 62f + n1 * 34f + n2 * 14f + tileTint
                var green = 60f + n1 * 30f + n2 * 12f + tileTint
                var blue = 52f + n1 * 24f + n2 * 10f + tileTint * 0.8f

                // Moss accumulating in crevices & outer edges
                val mossMask = Math3D.clamp(
                    (n1 - 0.42f) * 2.1f * (0.4f + r * 0.95f) + (if (isGroove) 0.6f else 0f),
                    0f, 1f,
                )
                red = Math3D.lerp(red, 44f + n2 * 18f, mossMask * 0.72f)
                green = Math3D.lerp(green, 66f + n2 * 24f, mossMask * 0.78f)
                blue = Math3D.lerp(blue, 34f + n2 * 12f, mossMask * 0.72f)

                if (isGroove) {
                    red *= 0.42f
                    green *= 0.45f
                    blue *= 0.40f
                }

                // Fallen dry autumn leaf flecks around mid/outer stone
                if (r > 0.35f && n2 > 0.76f && n1 > 0.5f) {
                    red = Math3D.lerp(red, 140f, 0.45f)
                    green = Math3D.lerp(green, 84f, 0.45f)
                    blue = Math3D.lerp(blue, 32f, 0.45f)
                }

                if (isBrassRing || isRadialGold) {
                    val tarnish = 0.65f + n2 * 0.35f
                    red = 178f * tarnish
                    green = 138f * tarnish
                    blue = 62f * tarnish
                }

                pixels[py * size + px] = Color.argb(
                    255,
                    red.toInt().coerceIn(0, 255),
                    green.toInt().coerceIn(0, 255),
                    blue.toInt().coerceIn(0, 255),
                )
            }
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        return uploadBitmap(bmp, repeat = false, mipmap = true)
    }

    /** Weathered mossy temple stone for pillars, stairs, statues, walls. */
    fun createStoneTexture(size: Int = 256): Int {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        for (py in 0 until size) {
            for (px in 0 until size) {
                val n1 = fbm(px * 0.04f, py * 0.04f, 71, 4)
                val n2 = fbm(px * 0.14f, py * 0.14f, 13, 3)
                val band = abs(sin((py / size.toFloat()) * PI.toFloat() * 6f))
                val groove = if (band < 0.06f) 0.5f else 1f
                var r = (74f + n1 * 48f + n2 * 18f) * groove
                var g = (70f + n1 * 44f + n2 * 16f) * groove
                var b = (60f + n1 * 36f + n2 * 14f) * groove
                val moss = Math3D.clamp((n1 - 0.54f) * 2.4f + (py.toFloat() / size) * 0.25f, 0f, 1f)
                r = Math3D.lerp(r, 42f, moss * 0.6f)
                g = Math3D.lerp(g, 66f, moss * 0.65f)
                b = Math3D.lerp(b, 35f, moss * 0.6f)
                pixels[py * size + px] = Color.argb(
                    255,
                    r.toInt().coerceIn(0, 255),
                    g.toInt().coerceIn(0, 255),
                    b.toInt().coerceIn(0, 255),
                )
            }
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        return uploadBitmap(bmp, repeat = true, mipmap = true)
    }

    /** Forged blackened iron with hammered micro-pitting and subtle warm metallic sheen. */
    fun createForgedIronTexture(size: Int = 128): Int {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        for (py in 0 until size) {
            for (px in 0 until size) {
                val n1 = fbm(px * 0.08f, py * 0.08f, 203, 3)
                val n2 = valueNoise(px * 0.35f, py * 0.35f, 55)
                val scratch = if (valueNoise(px * 0.03f, py * 0.9f, 88) > 0.86f) 24f else 0f
                val base = 36f + n1 * 34f + n2 * 14f + scratch
                pixels[py * size + px] = Color.argb(
                    255,
                    (base * 1.06f).toInt().coerceIn(0, 255),
                    (base * 0.98f).toInt().coerceIn(0, 255),
                    (base * 0.94f).toInt().coerceIn(0, 255),
                )
            }
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        return uploadBitmap(bmp, repeat = true, mipmap = true)
    }

    /** Ancient engraved gold trim. */
    fun createGoldTexture(size: Int = 128): Int {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        for (py in 0 until size) {
            for (px in 0 until size) {
                val n = fbm(px * 0.1f, py * 0.1f, 307, 3)
                val pattern = sin((px / size.toFloat()) * PI.toFloat() * 12f) *
                    cos((py / size.toFloat()) * PI.toFloat() * 6f)
                val ridge = if (pattern > 0.4f) 1.15f else 0.88f
                val r = (195f + n * 42f) * ridge
                val g = (146f + n * 38f) * ridge
                val b = (56f + n * 24f) * ridge
                pixels[py * size + px] = Color.argb(
                    255,
                    r.toInt().coerceIn(0, 255),
                    g.toInt().coerceIn(0, 255),
                    b.toInt().coerceIn(0, 255),
                )
            }
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        return uploadBitmap(bmp, repeat = true, mipmap = true)
    }

    /** Ancient gnarled dark mountain bark. */
    fun createBarkTexture(size: Int = 128): Int {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        for (py in 0 until size) {
            for (px in 0 until size) {
                val n = fbm(px * 0.18f, py * 0.05f, 419, 4)
                val ridge = 0.65f + 0.35f * sin(px * 0.55f + n * 4f)
                val r = (62f + n * 36f) * ridge
                val g = (44f + n * 26f) * ridge
                val b = (32f + n * 18f) * ridge
                pixels[py * size + px] = Color.argb(
                    255,
                    r.toInt().coerceIn(0, 255),
                    g.toInt().coerceIn(0, 255),
                    b.toInt().coerceIn(0, 255),
                )
            }
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        return uploadBitmap(bmp, repeat = true, mipmap = true)
    }

    /** Autumn golden-amber leaf cluster card with alpha cutout. */
    fun createLeafClusterTexture(size: Int = 256): Int {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.TRANSPARENT)
        val rng = Random(777)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 46) {
            val angle = rng.nextFloat() * 360f
            val dist = rng.nextFloat() * size * 0.34f
            val rad = Math.toRadians(rng.nextDouble() * 360.0)
            val cx = size * 0.5f + cos(rad).toFloat() * dist
            val cy = size * 0.5f + sin(rad).toFloat() * dist
            val w = size * (0.07f + rng.nextFloat() * 0.09f)
            val h = w * (0.5f + rng.nextFloat() * 0.3f)

            val tone = rng.nextFloat()
            val color = when {
                tone < 0.35f -> Color.argb(245, 208, 122, 34) // rich amber
                tone < 0.70f -> Color.argb(245, 232, 166, 52) // sunlit gold
                tone < 0.90f -> Color.argb(245, 168, 66, 30)  // crimson maple
                else -> Color.argb(245, 124, 92, 40)          // aged ochre
            }
            paint.color = color
            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(angle)
            canvas.drawOval(-w, -h, w, h, paint)
            canvas.restore()
        }
        return uploadBitmap(bmp, repeat = false, mipmap = true)
    }

    /** Golden carved rune circle texture for Immobilize spell & shrine ground halo. */
    fun createRuneCircleTexture(size: Int = 256): Int {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.TRANSPARENT)
        val cx = size * 0.5f
        val cy = size * 0.5f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(240, 255, 212, 102)
            strokeWidth = 5f
        }
        canvas.drawCircle(cx, cy, size * 0.44f, paint)
        paint.strokeWidth = 2.5f
        canvas.drawCircle(cx, cy, size * 0.36f, paint)
        canvas.drawCircle(cx, cy, size * 0.24f, paint)

        // Geometric star & mystic ticks
        for (i in 0 until 12) {
            val a = i * (2.0 * PI / 12.0)
            val x1 = cx + cos(a).toFloat() * size * 0.36f
            val y1 = cy + sin(a).toFloat() * size * 0.36f
            val x2 = cx + cos(a).toFloat() * size * 0.44f
            val y2 = cy + sin(a).toFloat() * size * 0.44f
            canvas.drawLine(x1, y1, x2, y2, paint)

            val b = (i + 5) * (2.0 * PI / 12.0)
            if (i % 2 == 0) {
                paint.alpha = 180
                canvas.drawLine(
                    cx + cos(a).toFloat() * size * 0.36f,
                    cy + sin(a).toFloat() * size * 0.36f,
                    cx + cos(b).toFloat() * size * 0.36f,
                    cy + sin(b).toFloat() * size * 0.36f,
                    paint,
                )
            }
        }
        paint.style = Paint.Style.FILL
        paint.alpha = 230
        for (i in 0 until 8) {
            val a = i * (2.0 * PI / 8.0)
            canvas.drawCircle(
                cx + cos(a).toFloat() * size * 0.40f,
                cy + sin(a).toFloat() * size * 0.40f,
                6f,
                paint,
            )
        }
        return uploadBitmap(bmp, repeat = false, mipmap = false)
    }

    /** Soft radial glow sprite used for embers, brazier flames, weapon glint, contact AO shadows. */
    fun createSoftGlowTexture(size: Int = 128): Int {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val c = size * 0.5f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                c, c, c,
                intArrayOf(
                    Color.argb(255, 255, 255, 255),
                    Color.argb(180, 255, 240, 200),
                    Color.argb(60, 255, 200, 140),
                    Color.argb(0, 0, 0, 0),
                ),
                floatArrayOf(0f, 0.25f, 0.62f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(c, c, c, paint)
        return uploadBitmap(bmp, repeat = false, mipmap = false)
    }

    /** Soft vertical gradient shaft texture for volumetric god-rays. */
    fun createGodRayTexture(size: Int = 128): Int {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        for (py in 0 until size) {
            val v = py.toFloat() / (size - 1)
            val vertFade = sin(v * PI.toFloat()).let { it * it } * (1f - v * 0.35f)
            for (px in 0 until size) {
                val u = px.toFloat() / (size - 1)
                val horizFade = sin(u * PI.toFloat()).let { it * it * it }
                val alpha = (vertFade * horizFade * 210f).toInt().coerceIn(0, 255)
                pixels[py * size + px] = Color.argb(alpha, 255, 224, 152)
            }
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        return uploadBitmap(bmp, repeat = false, mipmap = false)
    }

    /** Crisp white 1x1 fallback texture for untextured tinted geometry. */
    fun createWhiteTexture(): Int {
        val bmp = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.WHITE)
        return uploadBitmap(bmp, repeat = true, mipmap = false)
    }

    /** Sky dome gradient (misty golden mountain twilight / overcast temple dusk). */
    fun createSkyTexture(width: Int = 128, height: Int = 256): Int {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                intArrayOf(
                    Color.rgb(20, 25, 34),   // zenith deep slate-blue
                    Color.rgb(42, 46, 52),   // upper mist
                    Color.rgb(92, 82, 68),   // hazy mountain ridge light
                    Color.rgb(168, 128, 76), // warm golden sun haze band
                    Color.rgb(74, 60, 48),   // lower forest fog
                    Color.rgb(24, 22, 18),   // abyss ground shadow
                ),
                floatArrayOf(0f, 0.25f, 0.48f, 0.62f, 0.78f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        return uploadBitmap(bmp, repeat = false, mipmap = false)
    }
}
