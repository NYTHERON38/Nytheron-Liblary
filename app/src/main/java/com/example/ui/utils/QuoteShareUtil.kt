package com.example.ui.utils

import android.content.ClipData
import android.content.ClipboardManager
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
import com.example.data.model.BookQuote
import com.example.data.model.QuoteThemeKey
import java.io.File
import java.io.FileOutputStream

data class QuotePalette(
    val bgTop: Int,
    val bgBottom: Int,
    val textColor: Int,
    val accentColor: Int,
    val mutedColor: Int,
)

fun quotePaletteFor(theme: QuoteThemeKey): QuotePalette = when (theme) {
    QuoteThemeKey.FOREST -> QuotePalette(
        bgTop = Color.parseColor("#2451B4"),
        bgBottom = Color.parseColor("#C24E6C"),
        textColor = Color.parseColor("#F8FAFF"),
        accentColor = Color.parseColor("#8EDAF6"),
        mutedColor = Color.parseColor("#E3EAF7"),
    )
    QuoteThemeKey.NIGHT -> QuotePalette(
        bgTop = Color.parseColor("#0B1020"),
        bgBottom = Color.parseColor("#1E3266"),
        textColor = Color.parseColor("#F0F4FC"),
        accentColor = Color.parseColor("#6BC7EE"),
        mutedColor = Color.parseColor("#A4B4D1"),
    )
    QuoteThemeKey.PARCHMENT -> QuotePalette(
        bgTop = Color.parseColor("#F4F7FC"),
        bgBottom = Color.parseColor("#E2EAF6"),
        textColor = Color.parseColor("#121A2B"),
        accentColor = Color.parseColor("#2B5FC7"),
        mutedColor = Color.parseColor("#54627A"),
    )
    QuoteThemeKey.TERRACOTTA -> QuotePalette(
        bgTop = Color.parseColor("#B24972"),
        bgBottom = Color.parseColor("#EE8572"),
        textColor = Color.parseColor("#FFF8F9"),
        accentColor = Color.parseColor("#FFE1C8"),
        mutedColor = Color.parseColor("#F9DCE1"),
    )
    QuoteThemeKey.GOLD -> QuotePalette(
        bgTop = Color.parseColor("#233A8E"),
        bgBottom = Color.parseColor("#359DDA"),
        textColor = Color.parseColor("#F6FBFF"),
        accentColor = Color.parseColor("#F7B398"),
        mutedColor = Color.parseColor("#D5ECFA"),
    )
}

object QuoteShareUtil {

    fun shareQuoteAsImage(context: Context, quote: BookQuote) {
        val bitmap = renderQuoteBitmap(context, quote)
        val dir = File(context.cacheDir, "quotes").apply { mkdirs() }
        val file = File(dir, "nytheron_quote_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "“${quote.text}”\n— ${quote.bookTitle}, ${quote.bookAuthor} (Nytheron Library)"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Alıntı Kartını Paylaş"))
    }

    fun shareText(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun copyText(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    private fun renderQuoteBitmap(context: Context, quote: BookQuote): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val palette = quotePaletteFor(quote.theme)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                palette.bgTop, palette.bgBottom, Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Inner editorial border frame
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = palette.accentColor
            alpha = 110
        }
        canvas.drawRoundRect(RectF(64f, 64f, width - 64f, height - 64f), 40f, 40f, borderPaint)

        val serifTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.lora)
        }.getOrNull() ?: Typeface.SERIF

        val sansTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
        }.getOrNull() ?: Typeface.SANS_SERIF

        // Decorative opening quote mark
        val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentColor
            typeface = serifTypeface
            textSize = 180f
            alpha = 200
        }
        canvas.drawText("“", 118f, 250f, markPaint)

        // Quote text scaled cleanly by length
        val fontSize = when {
            quote.text.length < 140 -> 58f
            quote.text.length < 280 -> 48f
            quote.text.length < 480 -> 40f
            else -> 34f
        }
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor
            typeface = serifTypeface
            textSize = fontSize
        }
        val textWidth = width - 240
        val layout = StaticLayout.Builder
            .obtain(quote.text, 0, quote.text.length, textPaint, textWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(12f, 1.18f)
            .setMaxLines(14)
            .build()

        val textTop = ((height - layout.height) / 2f - 40f).coerceAtLeast(250f)
        canvas.save()
        canvas.translate(120f, textTop)
        layout.draw(canvas)
        canvas.restore()

        // Divider accent line
        val lineY = (textTop + layout.height + 64f).coerceAtMost(height - 290f)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentColor
            strokeWidth = 4f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(120f, lineY, 260f, lineY, linePaint)

        // Book title & author
        val bookTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.textColor
            typeface = Typeface.create(serifTypeface, Typeface.BOLD)
            textSize = 38f
        }
        val safeTitle = if (quote.bookTitle.length > 42) quote.bookTitle.take(40) + "…" else quote.bookTitle
        canvas.drawText(safeTitle, 120f, lineY + 62f, bookTitlePaint)

        val metaText = buildString {
            append(if (quote.bookAuthor.length > 42) quote.bookAuthor.take(40) + "…" else quote.bookAuthor)
            if (quote.pageNumber != null && quote.pageNumber > 0L) {
                append("  •  s. ${quote.pageNumber}")
            }
        }
        val authorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.mutedColor
            typeface = sansTypeface
            textSize = 30f
        }
        canvas.drawText(metaText, 120f, lineY + 110f, authorPaint)

        // Footer watermark
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = palette.accentColor
            typeface = Typeface.create(sansTypeface, Typeface.BOLD)
            textSize = 24f
            letterSpacing = 0.14f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("NYTHERON LIBRARY", width / 2f, height - 110f, footerPaint)

        return bitmap
    }
}
