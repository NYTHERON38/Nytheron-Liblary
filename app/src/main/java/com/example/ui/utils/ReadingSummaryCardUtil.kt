package com.example.ui.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.AnnualReadingSummary
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

enum class SummaryCardTheme(
    val key: String,
    val labelTr: String,
    val bgHex: String,
    val surfaceHex: String,
    val inkHex: String,
    val mutedHex: String,
    val accentHex: String,
    val borderHex: String,
) {
    PAPER(
        key = "paper",
        labelTr = "Kâğıt",
        bgHex = "#F7F5F0",
        surfaceHex = "#FFFFFF",
        inkHex = "#1C1B18",
        mutedHex = "#6B675E",
        accentHex = "#B55033",
        borderHex = "#E4DFD5",
    ),
    OBSIDIAN(
        key = "obsidian",
        labelTr = "Obsidyen",
        bgHex = "#111110",
        surfaceHex = "#1B1A18",
        inkHex = "#EFECE6",
        mutedHex = "#9B968D",
        accentHex = "#D97556",
        borderHex = "#2E2C28",
    ),
    TERRACOTTA(
        key = "terracotta",
        labelTr = "Toprak",
        bgHex = "#2A1F1B",
        surfaceHex = "#372924",
        inkHex = "#FAF4EC",
        mutedHex = "#C9B7AA",
        accentHex = "#E08B6D",
        borderHex = "#4E3A33",
    ),
}

/**
 * Renders and shares a crisp 1080x1350 editorial PNG card summarizing the reader's
 * annual (or all-time) reading journey. Uses FileProvider with zero storage permissions.
 */
object ReadingSummaryCardUtil {

    fun shareSummaryCard(
        context: Context,
        summary: AnnualReadingSummary,
        readerName: String,
        theme: SummaryCardTheme,
    ) {
        val bitmap = renderSummaryBitmap(context, summary, readerName, theme)
        val dir = File(context.cacheDir, "cards").apply { mkdirs() }
        val suffix = summary.selectedYear?.toString() ?: "tum_zamanlar"
        val file = File(dir, "nytheron_ozet_${suffix}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 96, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val periodLabel = summary.selectedYear?.let { "$it Yılı" } ?: "Tüm Zamanlar"
        val shareText = buildString {
            append("$periodLabel Okuma Özetim — ")
            append("${summary.booksReadCount} kitap")
            if (summary.totalPagesRead > 0) append(", ${summary.totalPagesRead} sayfa")
            if (summary.topAuthor != null) append(" • En çok okunan: ${summary.topAuthor}")
            append(" — Nytheron Library")
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, shareText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Okuma Özeti Kartını Paylaş"))
    }

    internal fun renderSummaryBitmap(
        context: Context,
        summary: AnnualReadingSummary,
        readerName: String,
        theme: SummaryCardTheme,
    ): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgColor = Color.parseColor(theme.bgHex)
        val surfaceColor = Color.parseColor(theme.surfaceHex)
        val inkColor = Color.parseColor(theme.inkHex)
        val mutedColor = Color.parseColor(theme.mutedHex)
        val accentColor = Color.parseColor(theme.accentHex)
        val borderColor = Color.parseColor(theme.borderHex)

        // Solid editorial paper/obsidian canvas
        canvas.drawColor(bgColor)

        val serif = runCatching { ResourcesCompat.getFont(context, R.font.newsreader) }.getOrNull() ?: Typeface.SERIF
        val sans = runCatching { ResourcesCompat.getFont(context, R.font.inter) }.getOrNull() ?: Typeface.SANS_SERIF

        // Outer architectural frame
        val frameRect = RectF(56f, 56f, width - 56f, height - 56f)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = borderColor
        }
        canvas.drawRoundRect(frameRect, 36f, 36f, borderPaint)

        val leftX = 112f
        val rightX = width - 112f
        val contentWidth = (rightX - leftX).toInt()

        // Top eyebrow + reader name
        val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            typeface = Typeface.create(sans, Typeface.BOLD)
            textSize = 24f
            letterSpacing = 0.16f
        }
        val periodEyebrow = summary.selectedYear?.let { "$it OKUMA ÖZETİ" } ?: "TÜM ZAMANLAR OKUMA ÖZETİ"
        canvas.drawText(periodEyebrow, leftX, 146f, eyebrowPaint)

        val readerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            typeface = Typeface.create(sans, Typeface.NORMAL)
            textSize = 28f
            textAlign = Paint.Align.RIGHT
        }
        val safeReader = readerName.trim().ifBlank { "Okur" }.take(28)
        canvas.drawText(safeReader, rightX, 146f, readerPaint)

        // Hairline divider
        val rulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            strokeWidth = 2f
        }
        canvas.drawLine(leftX, 178f, rightX, 178f, rulePaint)

        // Hero headline number
        val heroNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            typeface = Typeface.create(serif, Typeface.BOLD)
            textSize = 184f
        }
        canvas.drawText("${summary.booksReadCount}", leftX, 370f, heroNumPaint)

        val heroLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            typeface = Typeface.create(serif, Typeface.NORMAL)
            textSize = 46f
        }
        canvas.drawText(
            if (summary.booksReadCount == 1) "kitap tamamlandı" else "kitap tamamlandı",
            leftX,
            436f,
            heroLabelPaint,
        )

        // 3 Metric Cards row
        val metricTop = 492f
        val metricHeight = 196f
        val gap = 22f
        val cardW = (contentWidth - gap * 2) / 3f

        val surfacePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = surfaceColor
        }
        val metricValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            typeface = Typeface.create(serif, Typeface.BOLD)
            textSize = 54f
        }
        val metricLblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            typeface = Typeface.create(sans, Typeface.NORMAL)
            textSize = 24f
        }

        val hoursText = if (summary.totalMinutesRead >= 60) {
            val h = summary.totalMinutesRead / 60
            val m = summary.totalMinutesRead % 60
            if (m > 0) "${h}s ${m}d" else "${h} saat"
        } else {
            "${summary.totalMinutesRead} dk"
        }

        val thirdMetricValue = if (summary.averageRating > 0.0) {
            String.format(Locale.US, "%.1f ★", summary.averageRating)
        } else if (summary.longestStreakDays > 0) {
            "${summary.longestStreakDays} gün"
        } else {
            "—"
        }
        val thirdMetricLabel = if (summary.averageRating > 0.0) "Ortalama Puan" else "En Uzun Seri"

        val metrics = listOf(
            formatNumberTr(summary.totalPagesRead) to "Okunan Sayfa",
            hoursText to "Okuma Süresi",
            thirdMetricValue to thirdMetricLabel,
        )
        metrics.forEachIndexed { idx, (value, label) ->
            val x0 = leftX + idx * (cardW + gap)
            val rect = RectF(x0, metricTop, x0 + cardW, metricTop + metricHeight)
            canvas.drawRoundRect(rect, 24f, 24f, surfacePaint)
            canvas.drawRoundRect(rect, 24f, 24f, borderPaint)
            canvas.drawText(value, x0 + 28f, metricTop + 96f, metricValPaint)
            canvas.drawText(label, x0 + 28f, metricTop + 148f, metricLblPaint)
        }

        // Highlights block (Top Author & Top Genre)
        var cursorY = metricTop + metricHeight + 44f
        val highlightHeight = 176f
        val halfW = (contentWidth - gap) / 2f

        val smallEyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            typeface = Typeface.create(sans, Typeface.BOLD)
            textSize = 20f
            letterSpacing = 0.12f
        }
        val highlightTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            typeface = Typeface.create(serif, Typeface.BOLD)
            textSize = 36f
        }

        val authorRect = RectF(leftX, cursorY, leftX + halfW, cursorY + highlightHeight)
        canvas.drawRoundRect(authorRect, 24f, 24f, surfacePaint)
        canvas.drawRoundRect(authorRect, 24f, 24f, borderPaint)
        canvas.drawText("EN ÇOK OKUNAN YAZAR", leftX + 28f, cursorY + 52f, smallEyebrowPaint)
        val topAuthorText = summary.topAuthor?.take(28) ?: "Henüz belirlenmedi"
        drawSingleOrTwoLine(canvas, topAuthorText, highlightTitlePaint, leftX + 28f, cursorY + 72f, (halfW - 56f).toInt(), 2)

        val genreRect = RectF(leftX + halfW + gap, cursorY, rightX, cursorY + highlightHeight)
        canvas.drawRoundRect(genreRect, 24f, 24f, surfacePaint)
        canvas.drawRoundRect(genreRect, 24f, 24f, borderPaint)
        canvas.drawText("FAVORİ TÜR", leftX + halfW + gap + 28f, cursorY + 52f, smallEyebrowPaint)
        val topGenreText = summary.topGenre?.take(26) ?: "Keşif Aşamasında"
        drawSingleOrTwoLine(canvas, topGenreText, highlightTitlePaint, leftX + halfW + gap + 28f, cursorY + 72f, (halfW - 56f).toInt(), 2)

        cursorY += highlightHeight + 44f

        // Spotlight Book card
        val topBook = summary.topBook
        val spotlightHeight = 236f
        val spotlightRect = RectF(leftX, cursorY, rightX, cursorY + spotlightHeight)
        canvas.drawRoundRect(spotlightRect, 24f, 24f, surfacePaint)
        canvas.drawRoundRect(spotlightRect, 24f, 24f, borderPaint)

        // Left accent stripe
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        canvas.drawRoundRect(RectF(leftX + 28f, cursorY + 34f, leftX + 36f, cursorY + spotlightHeight - 34f), 4f, 4f, stripePaint)

        canvas.drawText("ÖNE ÇIKAN KİTAP", leftX + 62f, cursorY + 62f, smallEyebrowPaint)
        if (topBook != null) {
            val bookTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor
                typeface = Typeface.create(serif, Typeface.BOLD)
                textSize = 44f
            }
            drawSingleOrTwoLine(
                canvas = canvas,
                text = topBook.title,
                paint = bookTitlePaint,
                x = leftX + 62f,
                y = cursorY + 80f,
                width = contentWidth - 96,
                maxLines = 2,
            )
            val subInfo = buildString {
                append(topBook.author.take(36))
                if (topBook.rating > 0L) append("  •  ${topBook.rating}/5 ★")
                if ((topBook.pageCount ?: 0L) > 0L) append("  •  ${topBook.pageCount} sayfa")
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedColor
                typeface = Typeface.create(sans, Typeface.NORMAL)
                textSize = 26f
            }
            canvas.drawText(subInfo, leftX + 62f, cursorY + spotlightHeight - 34f, subPaint)
        } else {
            val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = mutedColor
                typeface = Typeface.create(serif, Typeface.ITALIC)
                textSize = 36f
            }
            canvas.drawText("İlk kitabını tamamladığında burada görünecek.", leftX + 62f, cursorY + 138f, emptyPaint)
        }

        // Bottom colophon
        canvas.drawLine(leftX, height - 156f, rightX, height - 156f, rulePaint)
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            typeface = Typeface.create(serif, Typeface.BOLD)
            textSize = 30f
            letterSpacing = 0.08f
        }
        canvas.drawText("NYTHERON LIBRARY", leftX, height - 102f, brandPaint)

        val streakFooterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            typeface = Typeface.create(sans, Typeface.NORMAL)
            textSize = 24f
            textAlign = Paint.Align.RIGHT
        }
        val footerRight = if (summary.longestStreakDays > 0) {
            "En uzun seri: ${summary.longestStreakDays} gün"
        } else {
            "Kişisel Okuma Arşivi"
        }
        canvas.drawText(footerRight, rightX, height - 104f, streakFooterPaint)

        return bitmap
    }

    private fun drawSingleOrTwoLine(
        canvas: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        width: Int,
        maxLines: Int,
    ) {
        val layout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, width.coerceAtLeast(100))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.05f)
            .setMaxLines(maxLines)
            .build()
        canvas.save()
        canvas.translate(x, y)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun formatNumberTr(value: Int): String {
        return String.format(Locale.forLanguageTag("tr-TR"), "%,d", value)
    }
}
