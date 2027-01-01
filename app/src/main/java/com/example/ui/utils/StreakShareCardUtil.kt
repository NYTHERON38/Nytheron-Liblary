package com.example.ui.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.data.model.StreakMilestone
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Generates a vertical 9:16 (1080x1920) TikTok / Instagram Story / WhatsApp Status ready PNG
 * celebrating a reader's daily reading streak or milestone (10, 50, 100..1000 days).
 * Zero storage permissions required (uses cacheDir + FileProvider).
 */
object StreakShareCardUtil {

    fun renderStreakStoryBitmap(
        streakDays: Int,
        milestone: StreakMilestone?,
        readerName: String,
        totalPagesRead: Int,
        booksReadCount: Int,
        dailyPageGoal: Int,
    ): Bitmap {
        val w = 1080
        val h = 1920
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val effectiveTier = milestone ?: StreakMilestone.highestUnlocked(streakDays) ?: StreakMilestone.DAYS_10
        val isLegendary = effectiveTier.isFinalLegendary
        val bgTop = (0xFF000000L or (effectiveTier.bgTopHex and 0xFFFFFFL)).toInt()
        val bgBottom = (0xFF000000L or (effectiveTier.bgBottomHex and 0xFFFFFFL)).toInt()
        val primaryColor = (0xFF000000L or (effectiveTier.primaryHex and 0xFFFFFFL)).toInt()
        val secondaryColor = (0xFF000000L or (effectiveTier.secondaryHex and 0xFFFFFFL)).toInt()
        val accentColor = (0xFF000000L or (effectiveTier.accentHex and 0xFFFFFFL)).toInt()

        // 1. Rich vertical background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = if (isLegendary) {
                LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(0xFF1F0947.toInt(), 0xFF080517.toInt(), 0xFF1A093A.toInt(), 0xFF05040D.toInt()),
                    floatArrayOf(0f, 0.38f, 0.72f, 1f),
                    Shader.TileMode.CLAMP,
                )
            } else {
                LinearGradient(
                    0f, 0f, w.toFloat(), h.toFloat(),
                    intArrayOf(bgTop, bgBottom, bgTop),
                    floatArrayOf(0f, 0.62f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // 2. Ambient radial glow behind the milestone crest
        val cx = w / 2f
        val cy = 760f
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, if (isLegendary) 660f else 560f,
                if (isLegendary) {
                    intArrayOf(0x99FFD700.toInt(), 0x5522D3EE.toInt(), 0x33A855F7.toInt(), 0x00000000)
                } else {
                    intArrayOf((primaryColor and 0x00FFFFFF) or 0x66000000, (secondaryColor and 0x00FFFFFF) or 0x22000000, 0x00000000)
                },
                if (isLegendary) floatArrayOf(0f, 0.38f, 0.68f, 1f) else floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(cx, cy, if (isLegendary) 660f else 560f, glowPaint)

        // 3. Unique geometric burst pattern per milestone tier
        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = (accentColor and 0x00FFFFFF) or 0x33000000
            strokeWidth = if (isLegendary) 4f else 3f
            style = Paint.Style.STROKE
        }
        val rayCount = when (effectiveTier) {
            StreakMilestone.DAYS_10 -> 12
            StreakMilestone.DAYS_50 -> 16
            StreakMilestone.DAYS_100 -> 20
            StreakMilestone.DAYS_500 -> 24
            StreakMilestone.DAYS_1000 -> 36
            StreakMilestone.LEGENDARY -> 48
            else -> 18
        }
        val prismaticPalette = intArrayOf(
            0x66FFD700,
            0x5522D3EE,
            0x55A855F7,
            0x55F43F5E,
        )
        for (i in 0 until rayCount) {
            val angle = (2.0 * PI * i) / rayCount
            val innerR = 250f
            val outerR = if (isLegendary) {
                if (i % 2 == 0) 560f else 440f
            } else {
                if (i % 2 == 0) 470f else 390f
            }
            if (isLegendary) {
                rayPaint.color = prismaticPalette[i % prismaticPalette.size]
            }
            canvas.drawLine(
                cx + (cos(angle) * innerR).toFloat(),
                cy + (sin(angle) * innerR).toFloat(),
                cx + (cos(angle) * outerR).toFloat(),
                cy + (sin(angle) * outerR).toFloat(),
                rayPaint,
            )
        }

        if (isLegendary) {
            // Draw golden-cyan symmetrical ascension wing arcs for LEGENDARY card
            val wingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
            }
            for (wing in 1..6) {
                val spread = 240f + wing * 46f
                wingPaint.strokeWidth = (10f - wing).coerceAtLeast(3f)
                wingPaint.color = if (wing % 2 == 0) 0xAA22D3EE.toInt() else 0xCCFFD700.toInt()
                val leftPath = android.graphics.Path().apply {
                    moveTo(cx - 160f, cy + 20f)
                    quadTo(cx - spread * 0.72f, cy - 220f - wing * 26f, cx - spread, cy - 30f + wing * 14f)
                }
                val rightPath = android.graphics.Path().apply {
                    moveTo(cx + 160f, cy + 20f)
                    quadTo(cx + spread * 0.72f, cy - 220f - wing * 26f, cx + spread, cy - 30f + wing * 14f)
                }
                canvas.drawPath(leftPath, wingPaint)
                canvas.drawPath(rightPath, wingPaint)
            }
        }

        // 4. Concentric crest rings
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = if (isLegendary) 7f else 5f
            color = primaryColor
        }
        canvas.drawCircle(cx, cy, if (isLegendary) 256f else 240f, ringPaint)
        ringPaint.strokeWidth = 3f
        ringPaint.color = (secondaryColor and 0x00FFFFFF) or 0xAA000000.toInt()
        canvas.drawCircle(cx, cy, if (isLegendary) 298f else 278f, ringPaint)
        if (isLegendary) {
            ringPaint.strokeWidth = 2f
            ringPaint.color = 0x77F43F5E
            canvas.drawCircle(cx, cy, 336f, ringPaint)
        }

        // Crest inner disc
        val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - 230f, cy - 230f, cx + 230f, cy + 230f,
                intArrayOf((primaryColor and 0x00FFFFFF) or 0x48000000, (bgBottom and 0x00FFFFFF) or 0xEE000000.toInt()),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(cx, cy, if (isLegendary) 240f else 224f, discPaint)

        // 5. Top brand header pill
        val pillRect = RectF(cx - 245f, 150f, cx + 245f, 228f)
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLegendary) 0x33FFD700 else 0x22FFFFFF
        }
        canvas.drawRoundRect(pillRect, 40f, 40f, pillPaint)
        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF8FAFC.toInt()
            textSize = 30f
            letterSpacing = 0.14f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("NYTHERON LIBRARY", cx, 200f, pillTextPaint)

        // Eyebrow label
        val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLegendary) 0xFFFFD700.toInt() else accentColor
            textSize = if (isLegendary) 32f else 34f
            letterSpacing = 0.12f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(
            if (isLegendary) "EFSANEVİ SON ZİRVE • BUNDAN SONRASI YOK" else "OKUMA SERİSİ BAŞARISI",
            cx,
            350f,
            eyebrowPaint,
        )

        // 6. Giant streak day count / LEGENDARY display inside crest
        if (isLegendary) {
            val legPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFFBEB.toInt()
                textSize = 72f
                letterSpacing = 0.08f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            canvas.drawText("LEGENDARY", cx, cy + 12f, legPaint)

            val subCrestPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF22D3EE.toInt()
                textSize = 42f
                letterSpacing = 0.14f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText("${streakDays.coerceAtLeast(1000)}+ GÜN", cx, cy + 84f, subCrestPaint)

            val crownTagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFD700.toInt()
                textSize = 28f
                letterSpacing = 0.18f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText("SON ZİRVE", cx, cy + 132f, crownTagPaint)
        } else {
            val numberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFFFFF.toInt()
                textSize = if (streakDays >= 1000) 142f else if (streakDays >= 100) 168f else 190f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            canvas.drawText(streakDays.toString(), cx, cy + 36f, numberPaint)

            val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                textSize = 38f
                letterSpacing = 0.18f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText("GÜN SERİ", cx, cy + 106f, unitPaint)
        }

        // 7. Milestone title & subtitle
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = if (isLegendary) 56f else 62f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val headline = milestone?.titleTr ?: "${streakDays} Günlük Okuma Serisi"
        canvas.drawText(headline, cx, 1140f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD1D5DB.toInt()
            textSize = 34f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val subtitleText = milestone?.subtitleTr ?: "Her gün düzenli okuyarak serimi büyütüyorum!"
        drawWrappedCenteredText(canvas, subtitleText, cx, 1218f, 860f, 48f, subPaint)

        // 8. Stats glass card
        val cardRect = RectF(96f, 1360f, w - 96f, 1610f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLegendary) 0x26FFD700 else 0x1FFFFFFF
        }
        val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = if (isLegendary) 3.5f else 2.5f
            color = (primaryColor and 0x00FFFFFF) or 0x88000000.toInt()
        }
        canvas.drawRoundRect(cardRect, 36f, 36f, cardPaint)
        canvas.drawRoundRect(cardRect, 36f, 36f, cardBorderPaint)

        val statValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 54f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val statLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFCBD5E1.toInt()
            textSize = 28f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        val colW = (cardRect.width()) / 3f
        val statPairs = listOf(
            "$totalPagesRead" to "Toplam Sayfa",
            "$booksReadCount" to "Bitirilen Kitap",
            "$dailyPageGoal syf" to "Günlük Hedef",
        )
        statPairs.forEachIndexed { idx, (valStr, label) ->
            val x = cardRect.left + colW * idx + colW / 2f
            canvas.drawText(valStr, x, 1480f, statValuePaint)
            canvas.drawText(label, x, 1540f, statLabelPaint)
        }

        // 9. Footer reader signature
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE2E8F0.toInt()
            textSize = 36f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val displayReader = readerName.trim().ifBlank { "Okur" }
        canvas.drawText(displayReader, cx, 1735f, footerPaint)

        val footSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLegendary) 0xFFFFD700.toInt() else accentColor
            textSize = 28f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(
            if (isLegendary) "Nytheron Library • #NytheronLegendary" else "Nytheron Library • #OkumaSerisi",
            cx,
            1790f,
            footSubPaint,
        )

        return bitmap
    }

    fun shareStreakStoryImage(
        context: Context,
        streakDays: Int,
        milestone: StreakMilestone?,
        readerName: String,
        totalPagesRead: Int,
        booksReadCount: Int,
        dailyPageGoal: Int,
    ) {
        val bitmap = renderStreakStoryBitmap(
            streakDays = streakDays,
            milestone = milestone,
            readerName = readerName,
            totalPagesRead = totalPagesRead,
            booksReadCount = booksReadCount,
            dailyPageGoal = dailyPageGoal,
        )
        val cardsDir = File(context.cacheDir, "cards").apply { mkdirs() }
        val fileName = if (milestone?.isFinalLegendary == true) {
            "nytheron_streak_legendary.png"
        } else {
            "nytheron_streak_${streakDays}gun.png"
        }
        val file = File(cardsDir, fileName)
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val shareText = when {
            milestone?.isFinalLegendary == true ->
                "Nytheron Library'de 1000 günü aşıp LEGENDARY son zirvesine ulaştım!"
            milestone != null ->
                "Nytheron Library'de ${milestone.days} günlük okuma serisine ulaştım! (${milestone.titleTr})"
            else ->
                "Nytheron Library'de $streakDays gündür aralıksız okuyorum!"
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, shareText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Seri Kartını Paylaş (TikTok, Instagram, WhatsApp)"))
    }

    private fun drawWrappedCenteredText(
        canvas: Canvas,
        text: String,
        cx: Float,
        startY: Float,
        maxWidth: Float,
        lineHeight: Float,
        paint: Paint,
    ) {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = ""
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines.add(current)
                current = word
            }
        }
        if (current.isNotEmpty()) lines.add(current)
        lines.take(3).forEachIndexed { index, line ->
            canvas.drawText(line, cx, startY + index * lineHeight, paint)
        }
    }
}
