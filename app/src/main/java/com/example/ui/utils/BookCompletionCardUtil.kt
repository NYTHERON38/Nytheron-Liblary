package com.example.ui.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.CatalogBook
import com.example.data.model.UserBook
import com.example.data.model.formatIsoDateTr
import java.io.File
import java.io.FileOutputStream

/**
 * Generates and shares a polished 1080x1350 Nytheron Library Book Completion Card PNG.
 */
object BookCompletionCardUtil {

    fun shareCompletionCard(
        context: Context,
        book: CatalogBook,
        userBook: UserBook?,
        reviewSnippet: String? = null,
    ) {
        val bitmap = renderCompletionBitmap(context, book, userBook, reviewSnippet)
        val dir = File(context.cacheDir, "cards").apply { mkdirs() }
        val file = File(dir, "nytheron_bitirme_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val ratingText = userBook?.rating?.takeIf { it > 0 }?.let { " • $it/5 ★" }.orEmpty()
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "Az önce “${book.title}” (${book.author}) kitabını tamamladım$ratingText — Nytheron Library",
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Kitap Bitirme Kartını Paylaş"))
    }

    private fun renderCompletionBitmap(
        context: Context,
        book: CatalogBook,
        userBook: UserBook?,
        reviewSnippet: String?,
    ): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Nytheron cobalt -> sapphire -> coral gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.parseColor("#0B1633"),
                    Color.parseColor("#1D44A2"),
                    Color.parseColor("#B54B6B"),
                ),
                floatArrayOf(0f, 0.58f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Soft glowing decorative circles
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6BC7EE")
            alpha = 32
        }
        canvas.drawCircle(width - 140f, 180f, 220f, glowPaint)
        glowPaint.color = Color.parseColor("#F59A84")
        glowPaint.alpha = 36
        canvas.drawCircle(160f, height - 200f, 240f, glowPaint)

        // Inner card frame
        val cardRect = RectF(64f, 64f, width - 64f, height - 64f)
        val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0E1833")
            alpha = 150
        }
        canvas.drawRoundRect(cardRect, 44f, 44f, cardFillPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.parseColor("#8EDAF6")
            alpha = 120
        }
        canvas.drawRoundRect(cardRect, 44f, 44f, borderPaint)

        val serif = runCatching { ResourcesCompat.getFont(context, R.font.lora) }.getOrNull() ?: Typeface.SERIF
        val sans = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) }.getOrNull() ?: Typeface.SANS_SERIF

        // Top badge pill
        val badgeText = when {
            (userBook?.rereadCount ?: 0L) > 0L -> "TAMAMLANDI • ${(userBook?.rereadCount ?: 0L) + 1}. OKUMA"
            else -> "KİTAP TAMAMLANDI"
        }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2B5FC7")
            alpha = 220
        }
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E3F4FC")
            typeface = Typeface.create(sans, Typeface.BOLD)
            textSize = 24f
            letterSpacing = 0.12f
        }
        val badgeWidth = badgeTextPaint.measureText(badgeText) + 64f
        val badgeRect = RectF(118f, 128f, 118f + badgeWidth, 190f)
        canvas.drawRoundRect(badgeRect, 31f, 31f, badgePaint)
        canvas.drawText(badgeText, 150f, 168f, badgeTextPaint)

        // Book title
        val titleSize = if (book.title.length > 42) 52f else 64f
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFF")
            typeface = Typeface.create(serif, Typeface.BOLD)
            textSize = titleSize
        }
        val titleLayout = StaticLayout.Builder
            .obtain(book.title, 0, book.title.length, titlePaint, width - 236)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(10f, 1.08f)
            .setMaxLines(4)
            .build()
        var cursorY = 242f
        canvas.save()
        canvas.translate(118f, cursorY)
        titleLayout.draw(canvas)
        canvas.restore()
        cursorY += titleLayout.height + 24f

        // Author
        val authorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9DDDF8")
            typeface = Typeface.create(sans, Typeface.BOLD)
            textSize = 36f
        }
        val safeAuthor = if (book.author.length > 42) book.author.take(40) + "…" else book.author
        canvas.drawText(safeAuthor, 118f, cursorY + 34f, authorPaint)
        cursorY += 76f

        // Series info if present
        val series = userBook?.seriesName?.takeIf { it.isNotBlank() }
        if (series != null) {
            val seriesLabel = if ((userBook.seriesOrder ?: 0L) > 0L) {
                "$series • #${userBook.seriesOrder}"
            } else series
            val seriesPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F7B398")
                typeface = sans
                textSize = 28f
            }
            canvas.drawText(seriesLabel.take(48), 118f, cursorY + 12f, seriesPaint)
            cursorY += 52f
        }

        // Accent divider
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6BC7EE")
            strokeWidth = 4f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(118f, cursorY + 12f, 290f, cursorY + 12f, linePaint)
        cursorY += 64f

        // Overall Star Rating
        val rating = (userBook?.rating ?: 0L).toInt().coerceIn(0, 5)
        if (rating > 0) {
            val stars = "★".repeat(rating) + "☆".repeat(5 - rating)
            val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FFD166")
                typeface = sans
                textSize = 58f
                letterSpacing = 0.08f
            }
            canvas.drawText("$stars   $rating/5", 118f, cursorY + 46f, starPaint)
            cursorY += 86f
        }

        // Sub-ratings row if any set
        val subItems = buildList {
            if ((userBook?.pacingRating ?: 0L) > 0L) add("Akıcılık ${userBook?.pacingRating}/5")
            if ((userBook?.plotRating ?: 0L) > 0L) add("Kurgu ${userBook?.plotRating}/5")
            if ((userBook?.styleRating ?: 0L) > 0L) add("Anlatım ${userBook?.styleRating}/5")
        }
        if (subItems.isNotEmpty()) {
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D8E6FA")
                typeface = sans
                textSize = 28f
            }
            canvas.drawText(subItems.joinToString("   •   "), 118f, cursorY + 26f, subPaint)
            cursorY += 64f
        }

        // Metadata pills (Pages, Finish Date)
        val metaParts = buildList {
            val pages = userBook?.pageCount?.toInt() ?: book.pageCount
            if (pages != null && pages > 0) add("$pages sayfa")
            val fin = userBook?.finishedDate?.takeIf { it.isNotBlank() }
            if (fin != null) add("Bitiş: ${formatIsoDateTr(fin)}")
            val start = userBook?.startedDate?.takeIf { it.isNotBlank() }
            if (start != null && fin == null) add("Başlangıç: ${formatIsoDateTr(start)}")
        }
        if (metaParts.isNotEmpty()) {
            val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B4C7E5")
                typeface = sans
                textSize = 28f
            }
            canvas.drawText(metaParts.joinToString("   •   "), 118f, cursorY + 26f, metaPaint)
            cursorY += 72f
        }

        // Review / note snippet
        val snippet = reviewSnippet?.trim()?.takeIf { it.isNotBlank() }
            ?: userBook?.notes?.trim()?.takeIf { it.isNotBlank() }
        if (snippet != null && cursorY < height - 260f) {
            val quoteText = "“${snippet.take(240)}”"
            val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#EEF4FF")
                typeface = serif
                textSize = 34f
            }
            val noteLayout = StaticLayout.Builder
                .obtain(quoteText, 0, quoteText.length, notePaint, width - 236)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(10f, 1.15f)
                .setMaxLines(5)
                .build()
            canvas.save()
            canvas.translate(118f, cursorY + 14f)
            noteLayout.draw(canvas)
            canvas.restore()
        }

        // Footer branding
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8EDAF6")
            typeface = Typeface.create(sans, Typeface.BOLD)
            textSize = 26f
            letterSpacing = 0.16f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("NYTHERON LIBRARY", width / 2f, height - 114f, footerPaint)

        return bitmap
    }
}
