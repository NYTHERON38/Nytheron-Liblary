package com.example.ui.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.BackgroundColorSpan
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.BookQuote
import com.example.data.model.QuoteAlignment
import com.example.data.model.QuoteExportAspect
import com.example.data.model.QuoteFontStyle
import com.example.data.model.QuoteHighlightColor
import com.example.data.model.QuoteThemeKey
import com.example.data.model.UserBook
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
        bgTop = Color.parseColor("#0D2F2A"),
        bgBottom = Color.parseColor("#1D594E"),
        textColor = Color.parseColor("#F5F9F7"),
        accentColor = Color.parseColor("#E5B869"),
        mutedColor = Color.parseColor("#C4DDD6"),
    )
    QuoteThemeKey.NIGHT -> QuotePalette(
        bgTop = Color.parseColor("#0B1C30"),
        bgBottom = Color.parseColor("#1B3168"),
        textColor = Color.parseColor("#F6F1E7"),
        accentColor = Color.parseColor("#E5B869"),
        mutedColor = Color.parseColor("#C5D2E8"),
    )
    QuoteThemeKey.PARCHMENT -> QuotePalette(
        bgTop = Color.parseColor("#FAF4E8"),
        bgBottom = Color.parseColor("#EDE2CB"),
        textColor = Color.parseColor("#1D1B18"),
        accentColor = Color.parseColor("#9C6B1E"),
        mutedColor = Color.parseColor("#5C5347"),
    )
    QuoteThemeKey.TERRACOTTA -> QuotePalette(
        bgTop = Color.parseColor("#6E2B3E"),
        bgBottom = Color.parseColor("#C76348"),
        textColor = Color.parseColor("#FFF8F4"),
        accentColor = Color.parseColor("#FFE0B2"),
        mutedColor = Color.parseColor("#F6D6CE"),
    )
    QuoteThemeKey.GOLD -> QuotePalette(
        bgTop = Color.parseColor("#14192B"),
        bgBottom = Color.parseColor("#3B2C16"),
        textColor = Color.parseColor("#FBF5E8"),
        accentColor = Color.parseColor("#F0C26B"),
        mutedColor = Color.parseColor("#D9C9A8"),
    )
    QuoteThemeKey.AMOLED -> QuotePalette(
        bgTop = Color.parseColor("#000000"),
        bgBottom = Color.parseColor("#0D111A"),
        textColor = Color.parseColor("#F8FAFC"),
        accentColor = Color.parseColor("#E5B869"),
        mutedColor = Color.parseColor("#94A3B8"),
    )
    QuoteThemeKey.MINIMAL_IVORY -> QuotePalette(
        bgTop = Color.parseColor("#FFFFFF"),
        bgBottom = Color.parseColor("#F4F5F7"),
        textColor = Color.parseColor("#111827"),
        accentColor = Color.parseColor("#1B3168"),
        mutedColor = Color.parseColor("#6B7280"),
    )
    QuoteThemeKey.BLUR_COVER -> QuotePalette(
        bgTop = Color.parseColor("#172540"),
        bgBottom = Color.parseColor("#331E36"),
        textColor = Color.parseColor("#FAF6EE"),
        accentColor = Color.parseColor("#F2C478"),
        mutedColor = Color.parseColor("#D8D2E1"),
    )
}

object QuoteShareUtil {

    fun shareQuoteAsImage(
        context: Context,
        quote: BookQuote,
        aspect: QuoteExportAspect = QuoteExportAspect.STORY_9_16,
        readerSignature: String? = null,
    ) {
        val bitmap = renderQuoteBitmap(context, quote, aspect, readerSignature)
        shareBitmap(
            context = context,
            bitmap = bitmap,
            filePrefix = "nytheron_quote_${aspect.key}",
            shareTitle = "Alıntı Kartını Paylaş",
            caption = "“${quote.text}”\n— ${quote.bookTitle}, ${quote.bookAuthor} (Nytheron Library)",
        )
    }

    fun shareMonthlyReadsStory(
        context: Context,
        monthTitle: String,
        booksFinished: List<UserBook>,
        monthlyPages: Int,
        currentStreak: Int,
        readerName: String,
    ) {
        val bitmap = renderMonthlyReadsStoryBitmap(
            context = context,
            monthTitle = monthTitle,
            booksFinished = booksFinished,
            monthlyPages = monthlyPages,
            currentStreak = currentStreak,
            readerName = readerName,
        )
        shareBitmap(
            context = context,
            bitmap = bitmap,
            filePrefix = "nytheron_monthly_story",
            shareTitle = "Bu Ay Okuduklarım Kartını Paylaş",
            caption = "$monthTitle okuma özetim: ${booksFinished.size} kitap, $monthlyPages sayfa! (Nytheron Library)",
        )
    }

    private fun shareBitmap(
        context: Context,
        bitmap: Bitmap,
        filePrefix: String,
        shareTitle: String,
        caption: String,
    ) {
        val dir = File(context.cacheDir, "quotes").apply { mkdirs() }
        val file = File(dir, "${filePrefix}_${System.currentTimeMillis()}.png")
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
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, shareTitle))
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

    fun renderQuoteBitmap(
        context: Context,
        quote: BookQuote,
        aspect: QuoteExportAspect = QuoteExportAspect.STORY_9_16,
        readerSignature: String? = null,
    ): Bitmap {
        val width = aspect.widthPx
        val height = aspect.heightPx
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val palette = quotePaletteFor(quote.theme)

        val bgBitmap = quote.customBgPath?.takeIf { it.isNotBlank() }?.let { path ->
            runCatching {
                val f = File(path)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
            }.getOrNull()
        }

        val effectiveTextColor: Int
        val effectiveMutedColor: Int
        val effectiveAccentColor: Int

        if (bgBitmap != null) {
            drawCenterCropBitmap(canvas, bgBitmap, width, height)
            bgBitmap.recycle()
            val scrim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, height.toFloat(),
                    Color.argb(145, 8, 16, 30),
                    Color.argb(215, 8, 16, 30),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrim)
            effectiveTextColor = Color.parseColor("#FAF6EE")
            effectiveMutedColor = Color.parseColor("#D5DCE8")
            effectiveAccentColor = Color.parseColor("#E5B869")
        } else {
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    palette.bgTop, palette.bgBottom, Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
            effectiveTextColor = palette.textColor
            effectiveMutedColor = palette.mutedColor
            effectiveAccentColor = palette.accentColor
        }

        // Inner editorial double border frame
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = effectiveAccentColor
            alpha = 115
        }
        canvas.drawRoundRect(RectF(64f, 64f, width - 64f, height - 64f), 40f, 40f, borderPaint)

        val serifTypeface = runCatching { ResourcesCompat.getFont(context, R.font.lora) }.getOrNull() ?: Typeface.SERIF
        val sansTypeface = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) }.getOrNull() ?: Typeface.SANS_SERIF

        val fontStyle = QuoteFontStyle.fromKey(quote.fontStyleKey)
        val quoteTypeface = when (fontStyle) {
            QuoteFontStyle.SERIF_LORA -> serifTypeface
            QuoteFontStyle.SANS_MODERN -> sansTypeface
            QuoteFontStyle.TYPEWRITER_MONO -> Typeface.MONOSPACE
            QuoteFontStyle.ITALIC_CLASSIC -> Typeface.create(serifTypeface, Typeface.ITALIC)
        }
        val alignment = when (QuoteAlignment.fromKey(quote.alignmentKey)) {
            QuoteAlignment.CENTER -> Layout.Alignment.ALIGN_CENTER
            QuoteAlignment.START -> Layout.Alignment.ALIGN_NORMAL
        }

        val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = effectiveAccentColor
            typeface = serifTypeface
            textSize = 180f
            alpha = 195
            textAlign = if (alignment == Layout.Alignment.ALIGN_CENTER) Paint.Align.CENTER else Paint.Align.LEFT
        }
        val markX = if (alignment == Layout.Alignment.ALIGN_CENTER) width / 2f else 118f
        canvas.drawText("“", markX, if (aspect == QuoteExportAspect.SQUARE_1_1) 230f else 320f, markPaint)

        // Quote text with optional Fosforlu Kalem highlighter span
        val baseFontSize = when {
            quote.text.length < 120 -> 58f
            quote.text.length < 240 -> 48f
            quote.text.length < 440 -> 40f
            else -> 34f
        }
        val fontSize = if (fontStyle == QuoteFontStyle.TYPEWRITER_MONO) baseFontSize * 0.86f else baseFontSize

        val spannable = SpannableString(quote.text)
        val highlightColor = QuoteHighlightColor.fromKey(quote.highlightColorKey)
        val highlightPhrase = quote.highlightText?.trim().orEmpty()
        if (highlightColor != QuoteHighlightColor.NONE && highlightPhrase.length >= 2) {
            val startIdx = quote.text.indexOf(highlightPhrase, ignoreCase = true)
            if (startIdx >= 0) {
                spannable.setSpan(
                    BackgroundColorSpan(highlightColor.hex.toInt()),
                    startIdx,
                    (startIdx + highlightPhrase.length).coerceAtMost(quote.text.length),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            }
        }

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = effectiveTextColor
            typeface = quoteTypeface
            textSize = fontSize
        }
        val textWidth = width - 240
        val layout = StaticLayout.Builder
            .obtain(spannable, 0, spannable.length, textPaint, textWidth)
            .setAlignment(alignment)
            .setLineSpacing(14f, 1.2f)
            .setMaxLines(16)
            .build()

        val minTop = if (aspect == QuoteExportAspect.SQUARE_1_1) 230f else 330f
        val textTop = ((height - layout.height) / 2f - 60f).coerceAtLeast(minTop)
        canvas.save()
        canvas.translate(120f, textTop)
        layout.draw(canvas)
        canvas.restore()

        // Divider accent line
        val lineY = (textTop + layout.height + 64f).coerceAtMost(height - 320f)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = effectiveAccentColor
            strokeWidth = 4f
            strokeCap = Paint.Cap.ROUND
        }
        if (alignment == Layout.Alignment.ALIGN_CENTER) {
            canvas.drawLine(width / 2f - 70f, lineY, width / 2f + 70f, lineY, linePaint)
        } else {
            canvas.drawLine(120f, lineY, 260f, lineY, linePaint)
        }

        val titleAlign = if (alignment == Layout.Alignment.ALIGN_CENTER) Paint.Align.CENTER else Paint.Align.LEFT
        val metaX = if (alignment == Layout.Alignment.ALIGN_CENTER) width / 2f else 120f

        val bookTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = effectiveTextColor
            typeface = Typeface.create(serifTypeface, Typeface.BOLD)
            textSize = 38f
            textAlign = titleAlign
        }
        val safeTitle = if (quote.bookTitle.length > 42) quote.bookTitle.take(40) + "…" else quote.bookTitle
        canvas.drawText(safeTitle, metaX, lineY + 62f, bookTitlePaint)

        val metaText = buildString {
            append(if (quote.bookAuthor.length > 42) quote.bookAuthor.take(40) + "…" else quote.bookAuthor)
            if (quote.pageNumber != null && quote.pageNumber > 0L) {
                append("  •  s. ${quote.pageNumber}")
            }
        }
        val authorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = effectiveMutedColor
            typeface = sansTypeface
            textSize = 30f
            textAlign = titleAlign
        }
        canvas.drawText(metaText, metaX, lineY + 110f, authorPaint)

        // Optional personal note line
        val note = quote.personalNote?.trim().orEmpty()
        if (note.isNotBlank()) {
            val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = effectiveMutedColor
                typeface = Typeface.create(sansTypeface, Typeface.ITALIC)
                textSize = 26f
                textAlign = titleAlign
                alpha = 220
            }
            val safeNote = if (note.length > 56) "“${note.take(54)}…”" else "“$note”"
            canvas.drawText(safeNote, metaX, lineY + 158f, notePaint)
        }

        // Footer watermark & optional reader signature
        val footerText = buildString {
            append("NYTHERON LIBRARY")
            if (quote.showSignature && !readerSignature.isNullOrBlank()) {
                append("  •  ")
                append(readerSignature.trim().take(24).uppercase())
            }
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = effectiveAccentColor
            typeface = Typeface.create(sansTypeface, Typeface.BOLD)
            textSize = 23f
            letterSpacing = 0.12f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(footerText, width / 2f, height - 108f, footerPaint)

        return bitmap
    }

    fun renderMonthlyReadsStoryBitmap(
        context: Context,
        monthTitle: String,
        booksFinished: List<UserBook>,
        monthlyPages: Int,
        currentStreak: Int,
        readerName: String,
    ): Bitmap {
        val width = 1080
        val height = 1920
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                Color.parseColor("#0B1C30"),
                Color.parseColor("#1D3365"),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val gold = Color.parseColor("#E5B869")
        val cream = Color.parseColor("#FAF4E8")
        val muted = Color.parseColor("#C5D2E8")

        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = gold
            alpha = 130
        }
        canvas.drawRoundRect(RectF(60f, 60f, width - 60f, height - 60f), 42f, 42f, framePaint)

        val serif = runCatching { ResourcesCompat.getFont(context, R.font.lora) }.getOrNull() ?: Typeface.SERIF
        val sans = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) }.getOrNull() ?: Typeface.SANS_SERIF

        val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gold
            typeface = Typeface.create(sans, Typeface.BOLD)
            textSize = 28f
            letterSpacing = 0.16f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("BU AY OKUDUKLARIM", width / 2f, 185f, eyebrowPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cream
            typeface = Typeface.create(serif, Typeface.BOLD)
            textSize = 72f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(monthTitle, width / 2f, 275f, titlePaint)

        // 3 stat pills
        val statCardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(42, 250, 244, 232)
        }
        val stats = listOf(
            "${booksFinished.size}" to "KİTAP",
            "$monthlyPages" to "SAYFA",
            "$currentStreak gün" to "SERİ",
        )
        val cardW = 290f
        val startX = (width - (cardW * 3 + 36f)) / 2f
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gold
            typeface = Typeface.create(serif, Typeface.BOLD)
            textSize = 48f
            textAlign = Paint.Align.CENTER
        }
        val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            typeface = Typeface.create(sans, Typeface.BOLD)
            textSize = 22f
            letterSpacing = 0.1f
            textAlign = Paint.Align.CENTER
        }
        stats.forEachIndexed { idx, (value, label) ->
            val left = startX + idx * (cardW + 18f)
            val rect = RectF(left, 345f, left + cardW, 490f)
            canvas.drawRoundRect(rect, 28f, 28f, statCardPaint)
            canvas.drawText(value, rect.centerX(), 418f, valPaint)
            canvas.drawText(label, rect.centerX(), 460f, lblPaint)
        }

        // Book list rows (up to 7 finished books)
        val itemTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cream
            typeface = Typeface.create(serif, Typeface.BOLD)
            textSize = 36f
        }
        val itemAuthorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = muted
            typeface = sans
            textSize = 27f
        }
        val itemRatingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gold
            typeface = Typeface.create(sans, Typeface.BOLD)
            textSize = 30f
            textAlign = Paint.Align.RIGHT
        }
        val rowBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(34, 255, 255, 255)
        }

        var cursorY = 565f
        val shownBooks = booksFinished.take(7)
        if (shownBooks.isEmpty()) {
            val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = muted
                typeface = Typeface.create(serif, Typeface.ITALIC)
                textSize = 40f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Bu ayın yeni okuma yolculuğu başlıyor...", width / 2f, 920f, emptyPaint)
        } else {
            shownBooks.forEachIndexed { i, book ->
                val rect = RectF(108f, cursorY, width - 108f, cursorY + 132f)
                canvas.drawRoundRect(rect, 24f, 24f, rowBgPaint)
                val safeTitle = if (book.title.length > 30) book.title.take(28) + "…" else book.title
                val safeAuthor = if (book.author.length > 34) book.author.take(32) + "…" else book.author
                canvas.drawText("${i + 1}. $safeTitle", 142f, cursorY + 56f, itemTitlePaint)
                canvas.drawText(safeAuthor, 142f, cursorY + 102f, itemAuthorPaint)
                val stars = if (book.rating > 0L) "★ ${book.rating}/5" else "Okundu"
                canvas.drawText(stars, width - 140f, cursorY + 78f, itemRatingPaint)
                cursorY += 154f
            }
        }

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = gold
            typeface = Typeface.create(sans, Typeface.BOLD)
            textSize = 25f
            letterSpacing = 0.14f
            textAlign = Paint.Align.CENTER
        }
        val sign = if (readerName.isNotBlank()) "NYTHERON LIBRARY  •  ${readerName.take(22).uppercase()}" else "NYTHERON LIBRARY"
        canvas.drawText(sign, width / 2f, height - 115f, footerPaint)
        return bitmap
    }

    private fun drawCenterCropBitmap(canvas: Canvas, src: Bitmap, dstW: Int, dstH: Int) {
        val srcAspect = src.width.toFloat() / src.height.toFloat()
        val dstAspect = dstW.toFloat() / dstH.toFloat()
        val srcRect = if (srcAspect > dstAspect) {
            val newW = (src.height * dstAspect).toInt()
            val left = (src.width - newW) / 2
            Rect(left, 0, left + newW, src.height)
        } else {
            val newH = (src.width / dstAspect).toInt()
            val top = (src.height - newH) / 2
            Rect(0, top, src.width, top + newH)
        }
        canvas.drawBitmap(src, srcRect, Rect(0, 0, dstW, dstH), Paint(Paint.FILTER_BITMAP_FLAG))
    }
}
