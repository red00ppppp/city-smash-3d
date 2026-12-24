package com.example.game.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import com.example.game.GameCatalog
import kotlin.random.Random

class CityTextures {
    var roadTexId: Int = 0
        private set
    var sidewalkTexId: Int = 0
        private set
    var grassTexId: Int = 0
        private set
    var scorchTexId: Int = 0
        private set
    var barrelTexId: Int = 0
        private set
    var skyDayTexId: Int = 0
        private set
    var skyNightTexId: Int = 0
        private set
    val buildingDayTexIds = IntArray(GameCatalog.BUILDING_WALL_COLORS.size)
    val buildingNightTexIds = IntArray(GameCatalog.BUILDING_WALL_COLORS.size)

    fun loadAll() {
        roadTexId = uploadBitmap(createRoadBitmap(), repeat = true)
        sidewalkTexId = uploadBitmap(createSidewalkBitmap(), repeat = true)
        grassTexId = uploadBitmap(createGrassBitmap(), repeat = true)
        scorchTexId = uploadBitmap(createScorchBitmap(), repeat = false)
        barrelTexId = uploadBitmap(createBarrelBitmap(), repeat = true)
        skyDayTexId = uploadBitmap(createSkyBitmap(isNight = false), repeat = false)
        skyNightTexId = uploadBitmap(createSkyBitmap(isNight = true), repeat = false)
        for (i in GameCatalog.BUILDING_WALL_COLORS.indices) {
            val wall = GameCatalog.BUILDING_WALL_COLORS[i]
            buildingDayTexIds[i] = uploadBitmap(
                createFacadeBitmap(wall, GameCatalog.BUILDING_WIN_DAY[i], nightGlow = false, style = i),
                repeat = true
            )
            buildingNightTexIds[i] = uploadBitmap(
                createFacadeBitmap(wall, GameCatalog.BUILDING_WIN_NIGHT[i], nightGlow = true, style = i),
                repeat = true
            )
        }
    }

    private fun createSkyBitmap(isNight: Boolean): Bitmap {
        val w = 512
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Smooth atmospheric gradient from zenith to warm horizon haze
        p.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            if (isNight) {
                intArrayOf(
                    Color.parseColor("#040714"),
                    Color.parseColor("#0A132C"),
                    Color.parseColor("#18254A"),
                    Color.parseColor("#2A2247"),
                    Color.parseColor("#15192B")
                )
            } else {
                intArrayOf(
                    Color.parseColor("#0D47A1"),
                    Color.parseColor("#1E88E5"),
                    Color.parseColor("#64B5F6"),
                    Color.parseColor("#FFE0B2"),
                    Color.parseColor("#FFCC80")
                )
            },
            floatArrayOf(0f, 0.25f, 0.44f, 0.56f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null

        val rnd = Random(if (isNight) 707 else 505)
        if (isNight) {
            // Crisp twinkling stars & Milky Way dust
            for (i in 0 until 260) {
                val sx = rnd.nextFloat() * w
                val sy = rnd.nextFloat() * h * 0.48f
                val alpha = 110 + rnd.nextInt(145)
                val r = if (rnd.nextFloat() > 0.9f) 2.1f else 1.1f
                p.color = Color.argb(alpha, 235, 242, 255)
                c.drawCircle(sx, sy, r, p)
            }
            // Glowing full moon
            val mx = w * 0.28f; val my = h * 0.24f
            p.shader = RadialGradient(
                mx, my, 36f,
                intArrayOf(Color.argb(120, 180, 215, 255), Color.argb(0, 180, 215, 255)),
                floatArrayOf(0f, 1f), Shader.TileMode.CLAMP
            )
            c.drawCircle(mx, my, 36f, p)
            p.shader = null
            p.color = Color.parseColor("#F1F5FF")
            c.drawCircle(mx, my, 12f, p)
        } else {
            // Radiant golden sun glow
            val sx = w * 0.24f; val sy = h * 0.36f
            p.shader = RadialGradient(
                sx, sy, 68f,
                intArrayOf(
                    Color.argb(255, 255, 253, 231),
                    Color.argb(165, 255, 224, 130),
                    Color.argb(0, 255, 183, 77)
                ),
                floatArrayOf(0f, 0.35f, 1f), Shader.TileMode.CLAMP
            )
            c.drawCircle(sx, sy, 68f, p)
            p.shader = null

            // Soft layered sunlit cumulus clouds
            for (i in 0 until 22) {
                val cx = rnd.nextFloat() * w
                val cy = h * (0.20f + rnd.nextFloat() * 0.26f)
                val rw = 22f + rnd.nextFloat() * 38f
                val rh = 6f + rnd.nextFloat() * 10f
                p.color = Color.argb(135, 255, 252, 245)
                c.drawOval(cx - rw, cy - rh, cx + rw, cy + rh, p)
                p.color = Color.argb(75, 255, 228, 196)
                c.drawOval(cx - rw * 0.7f, cy - rh * 0.2f, cx + rw * 0.7f, cy + rh, p)
            }
        }
        return bmp
    }

    private fun createRoadBitmap(): Bitmap {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#232832"))
        val p = Paint()
        val rnd = Random(42)

        // Aggregate asphalt grain
        for (i in 0 until 9000) {
            p.color = if (rnd.nextBoolean()) Color.argb(16, 220, 230, 245) else Color.argb(32, 0, 0, 0)
            val x = rnd.nextFloat() * size
            val y = rnd.nextFloat() * size
            val s = if (rnd.nextFloat() > 0.82f) 3f else 1.8f
            c.drawRect(x, y, x + s, y + s, p)
        }
        // Subtle worn tire track bands
        p.color = Color.argb(26, 8, 10, 14)
        c.drawRect(0f, 88f, size.toFloat(), 144f, p)
        c.drawRect(0f, 368f, size.toFloat(), 424f, p)
        // Expansion seams
        p.color = Color.argb(34, 0, 0, 0)
        p.strokeWidth = 2f
        c.drawLine(0f, 256f, size.toFloat(), 256f, p)
        c.drawLine(256f, 0f, 256f, size.toFloat(), p)
        return bmp
    }

    private fun createSidewalkBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#8C9AA3"))
        val p = Paint()
        val rnd = Random(17)
        val tiles = 4
        val step = size / tiles
        for (row in 0 until tiles) {
            for (col in 0 until tiles) {
                val shade = 132 + rnd.nextInt(26)
                p.color = Color.rgb(shade, shade + 8, shade + 14)
                val x = col * step.toFloat()
                val y = row * step.toFloat()
                c.drawRect(x + 2f, y + 2f, x + step - 2f, y + step - 2f, p)
                p.color = Color.argb(32, 255, 255, 255)
                c.drawRect(x + 2f, y + 2f, x + step - 2f, y + 5f, p)
                p.color = Color.argb(48, 0, 0, 0)
                c.drawRect(x + 2f, y + step - 5f, x + step - 2f, y + step - 2f, p)
            }
        }
        return bmp
    }

    private fun createGrassBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#2E7D32"))
        val p = Paint()
        val rnd = Random(88)
        for (i in 0 until 2600) {
            p.color = if (rnd.nextBoolean()) Color.argb(45, 118, 255, 3) else Color.argb(42, 15, 65, 20)
            val x = rnd.nextFloat() * size
            val y = rnd.nextFloat() * size
            c.drawRect(x, y, x + 3f, y + 5f, p)
        }
        return bmp
    }

    private fun createBarrelBitmap(): Bitmap {
        val w = 128; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#D32F2F"))
        val p = Paint()
        // Metallic sheen & ribs
        p.color = Color.parseColor("#8E0000")
        c.drawRect(0f, 18f, w.toFloat(), 26f, p)
        c.drawRect(0f, 102f, w.toFloat(), 110f, p)
        // High-contrast yellow/black hazard band
        p.color = Color.parseColor("#FFD600")
        c.drawRect(0f, 50f, w.toFloat(), 78f, p)
        p.color = Color.parseColor("#111111")
        p.strokeWidth = 10f
        var sx = -24f
        while (sx < w + 32f) {
            c.drawLine(sx, 78f, sx + 24f, 50f, p)
            sx += 28f
        }
        return bmp
    }

    private fun createScorchBitmap(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            size * 0.5f, size * 0.5f, size * 0.48f,
            intArrayOf(
                Color.argb(245, 5, 4, 4),
                Color.argb(205, 18, 12, 9),
                Color.argb(115, 38, 28, 22),
                Color.argb(0, 0, 0, 0)
            ),
            floatArrayOf(0f, 0.38f, 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawCircle(size * 0.5f, size * 0.5f, size * 0.48f, p)
        return bmp
    }

    private fun createFacadeBitmap(wallHex: String, winHex: String, nightGlow: Boolean, style: Int): Bitmap {
        val w = 256
        val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val wallColor = Color.parseColor(wallHex)
        val winColor = Color.parseColor(winHex)
        val darkWin = Color.parseColor("#0A101D")
        val ledgeColor = if (nightGlow) darken(wallColor, 0.48f) else darken(wallColor, 0.72f)
        val trimLight = if (nightGlow) Color.argb(65, 255, 255, 255) else Color.argb(55, 255, 255, 255)

        c.drawColor(if (nightGlow) darken(wallColor, 0.62f) else wallColor)

        val p = Paint()
        val isGlassTower = style % 2 == 0
        val cols = if (isGlassTower) 6 else 4
        val rows = 12
        val padX = if (isGlassTower) 6f else 14f
        val padY = if (isGlassTower) 8f else 11f
        val cellW = (w - padX * (cols + 1)) / cols
        val cellH = (h - padY * (rows + 1)) / rows
        val rnd = Random(style * 37 + 11)

        val altNightColors = intArrayOf(
            Color.parseColor("#FFE082"),
            Color.parseColor("#80D8FF"),
            Color.parseColor("#FFAB91"),
            Color.parseColor("#FFF59D")
        )

        for (r in 0 until rows) {
            val top = padY + r * (cellH + padY)
            // Architectural horizontal floor spandrel & shadow ledge
            p.color = ledgeColor
            c.drawRect(0f, top - 4f, w.toFloat(), top - 0.5f, p)
            p.color = trimLight
            c.drawRect(0f, top - 5f, w.toFloat(), top - 4f, p)

            for (col in 0 until cols) {
                val left = padX + col * (cellW + padX)
                val lit = rnd.nextFloat() > 0.30f
                val isLobby = r >= rows - 1

                if (nightGlow) {
                    if (lit || isLobby) {
                        val roomCol = if (rnd.nextFloat() > 0.6f) altNightColors[rnd.nextInt(altNightColors.size)] else winColor
                        p.shader = LinearGradient(
                            left, top, left, top + cellH,
                            roomCol, darken(roomCol, 0.55f), Shader.TileMode.CLAMP
                        )
                        c.drawRect(left, top, left + cellW, top + cellH, p)
                        p.shader = null
                    } else {
                        p.color = darkWin
                        c.drawRect(left, top, left + cellW, top + cellH, p)
                    }
                } else {
                    // Reflective sky-tinted curtain glass
                    val topTint = if (isGlassTower) Color.parseColor("#E3F2FD") else Color.parseColor("#CFD8DC")
                    p.shader = LinearGradient(
                        left, top, left, top + cellH,
                        topTint, winColor, Shader.TileMode.CLAMP
                    )
                    c.drawRect(left, top, left + cellW, top + cellH, p)
                    p.shader = null
                    // Diagonal specular sky band
                    p.color = Color.argb(95, 255, 255, 255)
                    c.drawRect(left, top, left + cellW * 0.45f, top + cellH * 0.25f, p)
                    // Subtle interior blind shadow
                    if (rnd.nextFloat() > 0.6f) {
                        p.color = Color.argb(38, 0, 15, 35)
                        c.drawRect(left, top, left + cellW, top + cellH * 0.42f, p)
                    }
                }

                // Crisp vertical & horizontal mullions
                p.color = ledgeColor
                c.drawRect(left + cellW * 0.48f, top, left + cellW * 0.53f, top + cellH, p)
                c.drawRect(left, top + cellH * 0.64f, left + cellW, top + cellH * 0.69f, p)
            }
        }
        return bmp
    }

    private fun darken(color: Int, factor: Float): Int = Color.rgb(
        (Color.red(color) * factor).toInt().coerceIn(0, 255),
        (Color.green(color) * factor).toInt().coerceIn(0, 255),
        (Color.blue(color) * factor).toInt().coerceIn(0, 255)
    )

    private fun uploadBitmap(bmp: Bitmap, repeat: Boolean): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val texId = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bmp.recycle()
        return texId
    }
}
