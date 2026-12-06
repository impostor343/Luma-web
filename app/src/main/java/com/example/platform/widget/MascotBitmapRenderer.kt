package com.example.platform.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.example.domain.engine.MascotEngine
import com.example.domain.engine.MascotExpression
import com.example.domain.engine.MascotForm
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders the user's selected LUMA sculpted non-living companion & live mood into a crisp
 * transparent Bitmap for the Android 2x2 Companion Home-Screen Widget (zero heavy image decode).
 */
object MascotBitmapRenderer {

    fun renderMascotBitmap(
        @Suppress("UNUSED_PARAMETER") context: Context,
        mascotId: String,
        expression: MascotExpression,
        sizePx: Int = 256,
        deadlineCount: Int = 0,
        showDeadlineBadge: Boolean = false
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val companion = MascotEngine.companionById(mascotId)

        val primary = Color.parseColor(companion.primaryColorHex)
        val secondary = Color.parseColor(companion.secondaryColorHex)
        val accent = Color.parseColor(companion.accentColorHex)

        val cx = sizePx / 2f
        val cy = sizePx * 0.49f
        val r = sizePx * 0.35f

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        // Soft aura backdrop
        fillPaint.shader = RadialGradient(
            cx, cy, r * 1.38f,
            intArrayOf(adjustAlpha(primary, 65), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, r * 1.38f, fillPaint)
        fillPaint.shader = null

        var isDarkVisor = false
        var faceY = cy

        when (companion.form) {
            MascotForm.MOON_ORB -> {
                fillPaint.shader = RadialGradient(
                    cx - r * 0.28f, cy - r * 0.3f, r * 1.4f,
                    intArrayOf(Color.WHITE, secondary, primary, accent),
                    floatArrayOf(0f, 0.35f, 0.82f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx, cy, r, fillPaint)
                fillPaint.shader = null

                canvas.save()
                canvas.rotate(-18f, cx, cy)
                strokePaint.color = Color.WHITE
                strokePaint.strokeWidth = sizePx * 0.032f
                canvas.drawArc(RectF(cx - r * 1.3f, cy - r * 0.32f, cx + r * 1.3f, cy + r * 0.32f), 5f, 170f, false, strokePaint)
                canvas.restore()
            }

            MascotForm.POCKET_BOT -> {
                isDarkVisor = true
                faceY = cy + r * 0.04f
                strokePaint.color = accent
                strokePaint.strokeWidth = sizePx * 0.03f
                canvas.drawLine(cx, cy - r * 0.84f, cx, cy - r * 1.15f, strokePaint)
                fillPaint.color = primary
                canvas.drawCircle(cx, cy - r * 1.18f, sizePx * 0.05f, fillPaint)

                fillPaint.color = secondary
                canvas.drawRoundRect(RectF(cx - r * 0.95f, cy - r * 0.84f, cx + r * 0.95f, cy + r * 0.84f), r * 0.55f, r * 0.55f, fillPaint)
                fillPaint.color = Color.parseColor("#0D1017")
                canvas.drawRoundRect(RectF(cx - r * 0.72f, cy - r * 0.52f, cx + r * 0.72f, cy + r * 0.56f), r * 0.36f, r * 0.36f, fillPaint)
            }

            MascotForm.ORIGAMI_LANTERN -> {
                faceY = cy + r * 0.1f
                fillPaint.color = accent
                val leftEar = Path().apply {
                    moveTo(cx - r * 0.76f, cy - r * 0.24f)
                    lineTo(cx - r * 0.62f, cy - r * 1.10f)
                    lineTo(cx - r * 0.10f, cy - r * 0.64f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(cx + r * 0.76f, cy - r * 0.24f)
                    lineTo(cx + r * 0.62f, cy - r * 1.10f)
                    lineTo(cx + r * 0.10f, cy - r * 0.64f)
                    close()
                }
                canvas.drawPath(leftEar, fillPaint)
                canvas.drawPath(rightEar, fillPaint)

                fillPaint.shader = RadialGradient(cx, cy, r * 1.1f, intArrayOf(secondary, primary, accent), null, Shader.TileMode.CLAMP)
                val body = Path().apply {
                    moveTo(cx, cy - r * 0.72f)
                    lineTo(cx + r * 0.94f, cy - r * 0.20f)
                    lineTo(cx + r * 0.74f, cy + r * 0.72f)
                    lineTo(cx, cy + r * 0.96f)
                    lineTo(cx - r * 0.74f, cy + r * 0.72f)
                    lineTo(cx - r * 0.94f, cy - r * 0.20f)
                    close()
                }
                canvas.drawPath(body, fillPaint)
                fillPaint.shader = null
            }

            MascotForm.CRYSTAL_PRISM -> {
                fillPaint.shader = RadialGradient(cx - r * 0.2f, cy - r * 0.3f, r * 1.4f, intArrayOf(secondary, primary, accent), null, Shader.TileMode.CLAMP)
                val gem = Path().apply {
                    moveTo(cx, cy - r * 1.10f)
                    lineTo(cx + r * 0.92f, cy - r * 0.08f)
                    lineTo(cx + r * 0.56f, cy + r * 0.88f)
                    lineTo(cx, cy + r * 1.04f)
                    lineTo(cx - r * 0.56f, cy + r * 0.88f)
                    lineTo(cx - r * 0.92f, cy - r * 0.08f)
                    close()
                }
                canvas.drawPath(gem, fillPaint)
                fillPaint.shader = null
            }

            MascotForm.CLOUD_CHARM -> {
                faceY = cy + r * 0.08f
                fillPaint.shader = RadialGradient(cx - r * 0.2f, cy - r * 0.25f, r * 1.4f, intArrayOf(Color.WHITE, secondary, primary), null, Shader.TileMode.CLAMP)
                canvas.drawCircle(cx - r * 0.46f, cy + r * 0.14f, r * 0.64f, fillPaint)
                canvas.drawCircle(cx + r * 0.46f, cy + r * 0.14f, r * 0.64f, fillPaint)
                canvas.drawCircle(cx, cy - r * 0.14f, r * 0.78f, fillPaint)
                canvas.drawRoundRect(RectF(cx - r * 0.76f, cy + r * 0.02f, cx + r * 0.76f, cy + r * 0.78f), r * 0.38f, r * 0.38f, fillPaint)
                fillPaint.shader = null
            }

            MascotForm.SOLAR_DIAL -> {
                strokePaint.color = primary
                strokePaint.strokeWidth = sizePx * 0.03f
                for (i in 0 until 8) {
                    val a = i * 45.0 * PI / 180.0
                    canvas.drawLine(
                        cx + cos(a).toFloat() * r * 1.06f, cy + sin(a).toFloat() * r * 1.06f,
                        cx + cos(a).toFloat() * r * 1.28f, cy + sin(a).toFloat() * r * 1.28f,
                        strokePaint
                    )
                }
                fillPaint.shader = RadialGradient(cx - r * 0.24f, cy - r * 0.28f, r * 1.35f, intArrayOf(Color.WHITE, secondary, primary, accent), null, Shader.TileMode.CLAMP)
                canvas.drawCircle(cx, cy, r * 0.94f, fillPaint)
                fillPaint.shader = null
            }
        }

        // Expressive realistic face mirrored for Home Screen Widget
        val ink = if (isDarkVisor) primary else Color.parseColor("#14171F")
        val fr = r * 0.82f
        val eyeDx = fr * 0.34f
        val eyeY = faceY - fr * 0.05f
        val strokeW = fr * 0.10f
        fillPaint.color = ink
        strokePaint.color = ink
        strokePaint.strokeWidth = strokeW

        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }

        fun drawWidgetGlossyEye(ex: Float, ey: Float, rx: Float, ry: Float, watery: Boolean = false) {
            fillPaint.color = ink
            canvas.drawOval(RectF(ex - rx, ey - ry, ex + rx, ey + ry), fillPaint)
            canvas.drawCircle(ex + rx * 0.30f, ey - ry * 0.30f, rx * 0.35f, whitePaint)
            if (watery) {
                val tearPool = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        ex, ey + ry * 0.6f, ex, ey + ry * 1.4f,
                        intArrayOf(Color.parseColor("#E0F2FE"), Color.parseColor("#38BDF8")),
                        null, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawOval(RectF(ex - rx * 1.05f, ey + ry * 0.72f, ex + rx * 1.05f, ey + ry * 1.32f), tearPool)
            }
        }

        when (expression) {
            MascotExpression.SLEEPY, MascotExpression.RESTING -> {
                canvas.drawArc(RectF(cx - eyeDx - fr * 0.15f, eyeY - fr * 0.06f, cx - eyeDx + fr * 0.15f, eyeY + fr * 0.14f), 18f, 144f, false, strokePaint)
                canvas.drawArc(RectF(cx + eyeDx - fr * 0.15f, eyeY - fr * 0.06f, cx + eyeDx + fr * 0.15f, eyeY + fr * 0.14f), 18f, 144f, false, strokePaint)
            }
            MascotExpression.VERY_HAPPY, MascotExpression.CELEBRATE -> {
                canvas.drawArc(RectF(cx - eyeDx - fr * 0.15f, eyeY - fr * 0.10f, cx - eyeDx + fr * 0.15f, eyeY + fr * 0.16f), 200f, 140f, false, strokePaint)
                canvas.drawArc(RectF(cx + eyeDx - fr * 0.15f, eyeY - fr * 0.10f, cx + eyeDx + fr * 0.15f, eyeY + fr * 0.16f), 200f, 140f, false, strokePaint)
            }
            MascotExpression.ENCOURAGING -> {
                drawWidgetGlossyEye(cx - eyeDx, eyeY, fr * 0.115f, fr * 0.14f)
                canvas.drawArc(RectF(cx + eyeDx - fr * 0.15f, eyeY - fr * 0.08f, cx + eyeDx + fr * 0.15f, eyeY + fr * 0.16f), 200f, 140f, false, strokePaint)
            }
            MascotExpression.CRYING -> {
                drawWidgetGlossyEye(cx - eyeDx, eyeY + fr * 0.02f, fr * 0.12f, fr * 0.13f, watery = true)
                drawWidgetGlossyEye(cx + eyeDx, eyeY + fr * 0.02f, fr * 0.12f, fr * 0.13f, watery = true)
                // Streaming gradient tear trails
                val tearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        cx, eyeY + fr * 0.14f, cx, eyeY + fr * 0.50f,
                        intArrayOf(Color.parseColor("#CBE0F2FE"), Color.parseColor("#E638BDF8"), Color.parseColor("#CC0284C7")),
                        floatArrayOf(0f, 0.65f, 1f), Shader.TileMode.CLAMP
                    )
                }
                for (sign in listOf(-1f, 1f)) {
                    val ox = cx + sign * (eyeDx + fr * 0.04f)
                    val ex = ox + sign * fr * 0.06f
                    val eyStart = eyeY + fr * 0.14f
                    val eyEnd = eyStart + fr * 0.34f
                    val tw = fr * 0.095f
                    val tearPath = Path().apply {
                        moveTo(ox - tw * 0.22f, eyStart)
                        cubicTo(ox + sign * fr * 0.02f - tw * 0.25f, eyStart + fr * 0.15f, ex - tw * 0.58f, eyEnd - tw * 0.4f, ex, eyEnd)
                        cubicTo(ex + tw * 0.58f, eyEnd - tw * 0.4f, ox + sign * fr * 0.02f + tw * 0.25f, eyStart + fr * 0.15f, ox + tw * 0.22f, eyStart)
                        close()
                    }
                    canvas.drawPath(tearPath, tearPaint)
                    canvas.drawCircle(ex - tw * 0.15f, eyEnd - tw * 0.45f, tw * 0.18f, whitePaint)
                }
                // Sad upturned brows
                strokePaint.strokeWidth = strokeW * 0.7f
                canvas.drawLine(cx - eyeDx - fr * 0.16f, eyeY - fr * 0.13f, cx - eyeDx + fr * 0.12f, eyeY - fr * 0.24f, strokePaint)
                canvas.drawLine(cx + eyeDx + fr * 0.16f, eyeY - fr * 0.13f, cx + eyeDx - fr * 0.12f, eyeY - fr * 0.24f, strokePaint)
                strokePaint.strokeWidth = strokeW
            }
            MascotExpression.SAD -> {
                drawWidgetGlossyEye(cx - eyeDx, eyeY + fr * 0.03f, fr * 0.115f, fr * 0.13f, watery = true)
                drawWidgetGlossyEye(cx + eyeDx, eyeY + fr * 0.03f, fr * 0.115f, fr * 0.13f, watery = true)
                strokePaint.strokeWidth = strokeW * 0.7f
                canvas.drawLine(cx - eyeDx - fr * 0.15f, eyeY - fr * 0.12f, cx - eyeDx + fr * 0.11f, eyeY - fr * 0.22f, strokePaint)
                canvas.drawLine(cx + eyeDx + fr * 0.15f, eyeY - fr * 0.12f, cx + eyeDx - fr * 0.11f, eyeY - fr * 0.22f, strokePaint)
                strokePaint.strokeWidth = strokeW
            }
            MascotExpression.ANGRY -> {
                drawWidgetGlossyEye(cx - eyeDx, eyeY + fr * 0.04f, fr * 0.115f, fr * 0.105f)
                drawWidgetGlossyEye(cx + eyeDx, eyeY + fr * 0.04f, fr * 0.115f, fr * 0.105f)
                strokePaint.color = Color.parseColor("#EF4444")
                canvas.drawLine(cx - eyeDx - fr * 0.17f, eyeY - fr * 0.17f, cx - eyeDx + fr * 0.15f, eyeY - fr * 0.03f, strokePaint)
                canvas.drawLine(cx + eyeDx + fr * 0.17f, eyeY - fr * 0.17f, cx + eyeDx - fr * 0.15f, eyeY - fr * 0.03f, strokePaint)
                strokePaint.color = ink
            }
            MascotExpression.PANIC -> {
                canvas.drawCircle(cx - eyeDx, eyeY, fr * 0.16f, whitePaint)
                canvas.drawCircle(cx + eyeDx, eyeY, fr * 0.16f, whitePaint)
                canvas.drawCircle(cx - eyeDx, eyeY, fr * 0.16f, strokePaint)
                canvas.drawCircle(cx + eyeDx, eyeY, fr * 0.16f, strokePaint)
                fillPaint.color = if (isDarkVisor) Color.parseColor("#0F172A") else ink
                canvas.drawCircle(cx - eyeDx, eyeY, fr * 0.055f, fillPaint)
                canvas.drawCircle(cx + eyeDx, eyeY, fr * 0.055f, fillPaint)
            }
            else -> {
                drawWidgetGlossyEye(cx - eyeDx, eyeY, fr * 0.11f, fr * 0.14f)
                drawWidgetGlossyEye(cx + eyeDx, eyeY, fr * 0.11f, fr * 0.14f)
            }
        }

        val mouthY = faceY + fr * 0.26f
        when (expression) {
            MascotExpression.HAPPY, MascotExpression.VERY_HAPPY, MascotExpression.CELEBRATE, MascotExpression.ENCOURAGING -> {
                canvas.drawArc(RectF(cx - fr * 0.20f, mouthY - fr * 0.12f, cx + fr * 0.20f, mouthY + fr * 0.14f), 15f, 150f, false, strokePaint)
            }
            MascotExpression.SAD, MascotExpression.CRYING, MascotExpression.ANGRY, MascotExpression.DISAPPOINTED -> {
                canvas.drawArc(RectF(cx - fr * 0.17f, mouthY, cx + fr * 0.17f, mouthY + fr * 0.20f), 200f, 140f, false, strokePaint)
            }
            MascotExpression.PANIC -> {
                fillPaint.color = ink
                canvas.drawOval(RectF(cx - fr * 0.10f, mouthY - fr * 0.03f, cx + fr * 0.10f, mouthY + fr * 0.18f), fillPaint)
            }
            else -> {
                canvas.drawArc(RectF(cx - fr * 0.14f, mouthY - fr * 0.06f, cx + fr * 0.14f, mouthY + fr * 0.10f), 25f, 130f, false, strokePaint)
            }
        }

        if (showDeadlineBadge && deadlineCount > 0) {
            val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EF4444") }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = sizePx * 0.13f
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            }
            val bx = sizePx * 0.80f
            val by = sizePx * 0.20f
            canvas.drawCircle(bx, by, sizePx * 0.13f, badgePaint)
            val label = if (deadlineCount > 99) "99+" else "$deadlineCount"
            canvas.drawText(label, bx, by + sizePx * 0.045f, textPaint)
        }

        return bitmap
    }

    private fun adjustAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
}
