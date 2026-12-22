package com.stickmanme.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.stickmanme.data.StickmanSnapshot
import com.stickmanme.data.StickmanState
import kotlin.random.Random

/**
 * Pure vector-style Android Canvas renderer — zero raster assets required!
 * Outputs a crisp Bitmap for Jetpack Glance's ImageProvider AND for the LinkedIn PNG share button.
 */
object StickmanCanvasRenderer {

    private const val PAPER_LIGHT = "#F5F3EB"
    private const val PAPER_DARK = "#1E1E24"
    private const val INK_LIGHT = "#18181B"
    private const val INK_DARK = "#F5F3EB"
    private const val ACCENT_RED = "#D6453A"
    private const val ACCENT_WARM = "#E59A38"
    private const val ACCENT_BLUE = "#4A89DC"
    private const val ACCENT_GREEN = "#2D6A4F"

    fun render(
        context: Context,
        snapshot: StickmanSnapshot,
        isLarge: Boolean = true
    ): Bitmap {
        val w = if (isLarge) 920 else 480
        val h = if (isLarge) 448 else 480
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val dark = snapshot.darkPaper
        val paperColor = Color.parseColor(if (dark) PAPER_DARK else PAPER_LIGHT)
        val inkColor = Color.parseColor(if (dark) INK_DARK else INK_LIGHT)
        val mutedColor = Color.parseColor(if (dark) "#A8A6A0" else "#62615D")

        // Rounded sticky-note card
        val cardRect = RectF(10f, 10f, w - 10f, h - 10f)
        val radius = 56f
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paperColor }
        canvas.drawRoundRect(cardRect, radius, radius, bgPaint)

        // Subtle deterministic paper grain
        val grainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (dark) Color.argb(11, 245, 243, 235) else Color.argb(10, 24, 24, 27)
        }
        val rng = Random(42)
        repeat(if (isLarge) 520 else 300) {
            val gx = 24f + rng.nextFloat() * (w - 48f)
            val gy = 24f + rng.nextFloat() * (h - 48f)
            canvas.drawCircle(gx, gy, 1.4f, grainPaint)
        }

        // Hairline card border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (dark) Color.argb(40, 245, 243, 235) else Color.argb(38, 24, 24, 27)
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(cardRect, radius, radius, borderPaint)

        // Draw stickman inside normalized 120x116 viewport
        canvas.save()
        if (isLarge) {
            canvas.translate(42f, 52f)
            val s = 2.38f
            canvas.scale(s, s)
        } else {
            canvas.translate(120f, 36f)
            val s = 2.0f
            canvas.scale(s, s)
        }
        drawPose(canvas, snapshot.state, inkColor, paperColor, snapshot.isWaving)
        canvas.restore()

        // Optional handwritten speech bubble
        if (snapshot.showSpeechBubbles) {
            val handFont = runCatching {
                Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
            }.getOrDefault(Typeface.DEFAULT)

            val bubbleRect = if (isLarge) {
                RectF(336f, 52f, w - 42f, 198f)
            } else {
                RectF(34f, 274f, w - 34f, 396f)
            }
            val bubbleFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (dark) Color.parseColor("#282832") else Color.WHITE
            }
            val bubbleStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                style = Paint.Style.STROKE
                strokeWidth = 4.5f
            }
            canvas.drawRoundRect(bubbleRect, 34f, 34f, bubbleFill)
            canvas.drawRoundRect(bubbleRect, 34f, 34f, bubbleStroke)

            val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                textSize = if (isLarge) 38f else 30f
                typeface = handFont
            }
            val innerWidth = (bubbleRect.width() - 48f).toInt().coerceAtLeast(100)
            val layout = StaticLayout.Builder
                .obtain(snapshot.speechText, 0, snapshot.speechText.length, textPaint, innerWidth)
                .setAlignment(if (isLarge) Layout.Alignment.ALIGN_NORMAL else Layout.Alignment.ALIGN_CENTER)
                .setMaxLines(2)
                .build()
            canvas.save()
            val textY = bubbleRect.centerY() - layout.height / 2f
            canvas.translate(bubbleRect.left + 24f, textY)
            layout.draw(canvas)
            canvas.restore()
        }

        // 7-day GitHub contribution strip on the 4x2 widget
        if (isLarge) {
            val stripStartX = 342f
            val stripTopY = 266f
            val cellSize = 42f
            val gap = 14f

            val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedColor
                textSize = 23f
                typeface = Typeface.MONOSPACE
            }
            canvas.drawText("@${snapshot.github.username}", stripStartX, stripTopY - 18f, metaPaint)
            if (snapshot.github.todayCommits > 0) {
                val greenText = Paint(metaPaint).apply {
                    color = Color.parseColor(if (dark) "#7CC59B" else ACCENT_GREEN)
                }
                canvas.drawText("${snapshot.github.todayCommits} today", stripStartX + 286f, stripTopY - 18f, greenText)
            }

            snapshot.github.last7Days.take(7).forEachIndexed { idx, day ->
                val cx = stripStartX + idx * (cellSize + gap)
                val rect = RectF(cx, stripTopY, cx + cellSize, stripTopY + cellSize)
                val fillHex = when {
                    dark && day.count == 0 -> "#2C2C36"
                    dark && day.count <= 2 -> "#26513C"
                    dark && day.count <= 5 -> "#337A56"
                    dark -> "#4EB07B"
                    day.count == 0 -> "#E5E1D5"
                    day.count <= 2 -> "#A8D5BA"
                    day.count <= 5 -> "#5CA87E"
                    else -> ACCENT_GREEN
                }
                canvas.drawRoundRect(rect, 9f, 9f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor(fillHex)
                })
                canvas.drawText(
                    day.dayLetter,
                    cx + 14f,
                    stripTopY + cellSize + 24f,
                    Paint(metaPaint).apply { textSize = 19f }
                )
            }

            // Footer divider + minimal row (greeting · streak flame · battery)
            val dividerY = h - 78f
            canvas.drawLine(
                42f,
                dividerY,
                w - 42f,
                dividerY,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (dark) Color.argb(30, 245, 243, 235) else Color.argb(30, 24, 24, 27)
                    strokeWidth = 2f
                }
            )
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedColor
                textSize = 25f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            }
            canvas.drawText(snapshot.greeting, 46f, h - 32f, footerPaint)

            val rightInfo = "🔥 ${snapshot.github.streakDays}d   ${if (snapshot.battery.isCharging) "⚡" else "🔋"} ${snapshot.battery.levelPct}%"
            val rightPaint = Paint(footerPaint).apply {
                typeface = Typeface.MONOSPACE
                textAlign = Paint.Align.RIGHT
                color = when {
                    snapshot.battery.isCharging -> Color.parseColor(if (dark) "#7CC59B" else ACCENT_GREEN)
                    snapshot.battery.levelPct < 20 -> Color.parseColor(ACCENT_RED)
                    else -> mutedColor
                }
            }
            canvas.drawText(rightInfo, w - 46f, h - 32f, rightPaint)
        }

        return bitmap
    }

    private fun drawPose(
        canvas: Canvas,
        state: StickmanState,
        ink: Int,
        paper: Int,
        isWaving: Boolean
    ) {
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val fillPaper = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = paper }

        fun drawHead(cx: Float, cy: Float, r: Float = 15.5f, mood: String = "normal") {
            canvas.drawCircle(cx, cy, r, fillPaper)
            canvas.drawCircle(cx, cy, r, stroke)
            val eyeStroke = Paint(stroke).apply { strokeWidth = 2.3f }
            val pupil = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(INK_LIGHT) }
            val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

            when (mood) {
                "sleep" -> {
                    canvas.drawLine(cx - 7f, cy, cx - 2f, cy + 2f, eyeStroke)
                    canvas.drawLine(cx + 2f, cy + 2f, cx + 7f, cy, eyeStroke)
                }
                "happy" -> {
                    val p = Path().apply {
                        moveTo(cx - 7f, cy + 1f); quadTo(cx - 4f, cy - 4f, cx - 1f, cy + 1f)
                        moveTo(cx + 1f, cy + 1f); quadTo(cx + 4f, cy - 4f, cx + 7f, cy + 1f)
                    }
                    canvas.drawPath(p, eyeStroke)
                }
                else -> {
                    canvas.drawCircle(cx - 4.8f, cy, 4.8f, white)
                    canvas.drawCircle(cx - 4.8f, cy, 4.8f, eyeStroke)
                    canvas.drawCircle(cx + 4.8f, cy, 4.8f, white)
                    canvas.drawCircle(cx + 4.8f, cy, 4.8f, eyeStroke)
                    canvas.drawCircle(cx - 3.8f, cy + 0.5f, 2f, pupil)
                    canvas.drawCircle(cx + 5.8f, cy + 0.5f, 2f, pupil)
                }
            }
        }

        // Baseline floor stroke
        val floor = Paint(stroke).apply { alpha = 55; strokeWidth = 2.4f }
        canvas.drawLine(20f, 105f, 100f, 105f, floor)

        when (state) {
            StickmanState.SLEEPING -> {
                drawHead(34f, 76f, 14.5f, "sleep")
                val blanket = Path().apply {
                    moveTo(46f, 80f)
                    quadTo(66f, 65f, 94f, 78f)
                    lineTo(98f, 96f)
                    lineTo(42f, 96f)
                    close()
                }
                canvas.drawPath(blanket, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E6E1D3") })
                canvas.drawPath(blanket, stroke)
                val zPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = ink; textSize = 18f; typeface = Typeface.DEFAULT_BOLD
                }
                canvas.drawText("Z", 62f, 44f, zPaint)
                canvas.drawText("z", 50f, 56f, Paint(zPaint).apply { textSize = 13f })
            }
            StickmanState.CHAI_TIME -> {
                canvas.drawLine(53f, 77f, 47f, 104f, stroke)
                canvas.drawLine(59f, 77f, 64f, 104f, stroke)
                canvas.drawLine(56f, 48f, 56f, 77f, stroke)
                canvas.drawLine(54f, 56f, if (isWaving) 28f else 36f, if (isWaving) 30f else 78f, stroke)
                canvas.drawLine(58f, 55f, 77f, 58f, stroke)
                val cup = RectF(76f, 51f, 92f, 67f)
                canvas.drawRoundRect(cup, 3f, 3f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#80E59A38") })
                canvas.drawRoundRect(cup, 3f, 3f, stroke)
                drawHead(56f, 32f, 16f, "happy")
            }
            StickmanState.DEBUGGING -> {
                canvas.drawRect(68f, 64f, 99f, 96f, fillPaper)
                canvas.drawRect(68f, 64f, 99f, 96f, stroke)
                canvas.drawCircle(83.5f, 80f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(ACCENT_RED) })
                canvas.drawLine(33f, 78f, 28f, 103f, stroke)
                canvas.drawLine(39f, 78f, 46f, 103f, stroke)
                canvas.drawLine(36f, 78f, 45f, 48f, stroke)
                canvas.drawLine(43f, 58f, 62f, 66f, stroke)
                canvas.drawCircle(68f, 71f, 9f, stroke)
                drawHead(46f, 34f, 15.5f, "normal")
            }
            StickmanState.COMMIT_CELEBRATION -> {
                val confettiColors = listOf(ACCENT_GREEN, ACCENT_RED, ACCENT_WARM, ACCENT_BLUE)
                listOf(24f to 20f, 94f to 18f, 32f to 42f, 96f to 48f).forEachIndexed { i, (cx, cy) ->
                    canvas.drawCircle(cx, cy, 3.8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor(confettiColors[i])
                    })
                }
                canvas.drawLine(57f, 74f, 42f, 98f, stroke)
                canvas.drawLine(63f, 74f, 78f, 98f, stroke)
                canvas.drawLine(60f, 46f, 60f, 75f, stroke)
                canvas.drawLine(60f, 54f, 36f, 28f, stroke)
                canvas.drawLine(60f, 54f, 84f, 28f, stroke)
                drawHead(60f, 31f, 16f, "happy")
            }
            StickmanState.LOW_BATTERY -> {
                canvas.drawLine(56f, 80f, 36f, 102f, stroke)
                canvas.drawLine(60f, 80f, 74f, 102f, stroke)
                canvas.drawLine(58f, 80f, 56f, 49f, stroke)
                canvas.drawLine(55f, 59f, 36f, 74f, stroke)
                canvas.drawLine(56f, 59f, 76f, 74f, stroke)
                // Sweat drop
                canvas.drawCircle(36f, 35f, 4f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(ACCENT_BLUE) })
                drawHead(56f, 35f, 16f, "normal")
            }
            StickmanState.CHARGING -> {
                val cablePaint = Paint(stroke).apply { color = Color.parseColor(ACCENT_GREEN) }
                canvas.drawLine(10f, 92f, 48f, 72f, cablePaint)
                canvas.drawLine(58f, 78f, 49f, 104f, stroke)
                canvas.drawLine(62f, 78f, 71f, 104f, stroke)
                canvas.drawLine(60f, 48f, 60f, 78f, stroke)
                canvas.drawLine(60f, 56f, 40f, 42f, stroke)
                canvas.drawLine(60f, 56f, 82f, 40f, stroke)
                drawHead(60f, 32f, 16f, "happy")
            }
            StickmanState.RAINY_DAY -> {
                val rainPaint = Paint(stroke).apply { color = Color.parseColor(ACCENT_BLUE); strokeWidth = 2f }
                canvas.drawLine(24f, 20f, 18f, 32f, rainPaint)
                canvas.drawLine(98f, 24f, 92f, 36f, rainPaint)
                val umbrella = Path().apply { moveTo(24f, 44f); quadTo(60f, 8f, 96f, 44f); close() }
                canvas.drawPath(umbrella, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#55D6453A") })
                canvas.drawPath(umbrella, stroke)
                canvas.drawLine(60f, 20f, 60f, 74f, stroke)
                canvas.drawLine(52f, 81f, 47f, 104f, stroke)
                canvas.drawLine(56f, 81f, 62f, 104f, stroke)
                canvas.drawLine(54f, 58f, 54f, 81f, stroke)
                drawHead(50f, 49f, 12.5f, "normal")
            }
            else -> {
                // Clean expressive standing pose shared across remaining states (extend per prop)
                canvas.drawLine(54f, 77f, 47f, 104f, stroke)
                canvas.drawLine(60f, 77f, 66f, 104f, stroke)
                canvas.drawLine(57f, 48f, 57f, 77f, stroke)
                canvas.drawLine(57f, 56f, if (isWaving) 30f else 38f, if (isWaving) 28f else 74f, stroke)
                canvas.drawLine(57f, 56f, if (isWaving) 84f else 76f, if (isWaving) 28f else 72f, stroke)
                drawHead(57f, 32f, 16f, if (state == StickmanState.DEEP_WORK) "normal" else "happy")
            }
        }
    }
}
