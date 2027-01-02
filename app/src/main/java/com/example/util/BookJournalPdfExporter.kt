package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.BookMoodTag
import com.example.data.model.BookQuote
import com.example.data.model.CatalogBook
import com.example.data.model.PageReadingNote
import com.example.data.model.UserBook
import com.example.data.model.BookCharacterEntry
import com.example.data.model.formatIsoDateTr
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates crisp, multi-page A4 editorial PDF journals (book journal or quote anthology)
 * using Android's native PdfDocument API and shares them via FileProvider with zero storage permissions.
 */
object BookJournalPdfExporter {

    private const val PAGE_WIDTH = 595   // A4 at 72 dpi
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_H = 44f
    private const val MARGIN_TOP = 48f
    private const val MARGIN_BOTTOM = 52f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_H * 2f)

    private val paperBgColor = Color.parseColor("#FBF9F5")
    private val inkPrimaryColor = Color.parseColor("#1B1D21")
    private val inkSecondaryColor = Color.parseColor("#555B66")
    private val accentTerracotta = Color.parseColor("#9C4A2D")
    private val dividerColor = Color.parseColor("#DDD6CA")
    private val cardFillColor = Color.parseColor("#F3EFE7")

    fun exportSingleBookJournalPdf(
        context: Context,
        book: CatalogBook,
        userBook: UserBook?,
        quotes: List<BookQuote>,
        pageNotes: List<PageReadingNote>,
    ): Result<File> = runCatching {
        val pdf = PdfDocument()
        try {
            val writer = EditorialPdfWriter(
                pdf = pdf,
                footerTitle = book.title.take(48),
            )
            writer.startNewPage()

            // Header brand eyebrow
            writer.drawEyebrow("NYTHERON KİTAPLIK • KİTAP GÜNLÜĞÜ")
            writer.drawTitle(book.title)
            writer.drawSubtitle(book.author)

            // Metadata summary strip
            val metaItems = buildList {
                userBook?.let { ub ->
                    add("Durum: ${ub.readingStatus.labelTr}")
                    if (ub.effectiveHalfSteps > 0) add("Puan: ${ub.formattedRating} / 5")
                    val total = ub.pageCount ?: book.pageCount?.toLong()
                    if (total != null && total > 0L) {
                        add("Sayfa: ${ub.currentPage} / $total")
                    }
                    if (!ub.startedDate.isNullOrBlank()) add("Başlangıç: ${formatIsoDateTr(ub.startedDate)}")
                    if (!ub.finishedDate.isNullOrBlank()) add("Bitiş: ${formatIsoDateTr(ub.finishedDate)}")
                    if (ub.rereadCount > 0L) add("Tekrar Okuma: ${ub.rereadCount} kez")
                    if (!ub.seriesName.isNullOrBlank()) {
                        val ord = ub.seriesOrder?.takeIf { it > 0L }?.let { " #$it" }.orEmpty()
                        add("Seri: ${ub.seriesName}$ord")
                    }
                } ?: run {
                    book.publishYear?.let { add("Yıl: $it") }
                    book.pageCount?.let { add("Sayfa: $it") }
                }
                if (!book.isbn.isNullOrBlank()) add("ISBN: ${book.isbn}")
            }
            if (metaItems.isNotEmpty()) {
                writer.drawInfoCard(metaItems.joinToString("  •  "))
            }

            // Mood & sub-ratings
            if (userBook != null) {
                val moods = userBook.moodTags.mapNotNull { BookMoodTag.fromKey(it)?.labelTr }
                val subParts = buildList {
                    if (userBook.pacingRating > 0L) add("Akıcılık ${userBook.pacingRating}/5")
                    if (userBook.plotRating > 0L) add("Kurgu ${userBook.plotRating}/5")
                    if (userBook.styleRating > 0L) add("Üslup ${userBook.styleRating}/5")
                }
                if (moods.isNotEmpty() || subParts.isNotEmpty()) {
                    writer.drawSectionHeader("Ruh Hali ve Değerlendirme")
                    if (moods.isNotEmpty()) {
                        writer.drawBodyParagraph("Ruh Hali Etiketleri: ${moods.joinToString(", ")}")
                    }
                    if (subParts.isNotEmpty()) {
                        writer.drawBodyParagraph("Alt Puanlar: ${subParts.joinToString("  •  ")}")
                    }
                }

                // Personal notes / review
                val personalNotes = userBook.notes?.trim().orEmpty()
                if (personalNotes.isNotBlank()) {
                    writer.drawSectionHeader("Kişisel İnceleme ve Notlar")
                    writer.drawBodyParagraph(personalNotes)
                }

                // Character notebook
                val characters = userBook.characterNotes
                    .map { BookCharacterEntry.decode(it) }
                    .filter { it.name.isNotBlank() }
                if (characters.isNotEmpty()) {
                    writer.drawSectionHeader("Karakter Defteri (${characters.size})")
                    characters.forEach { entry ->
                        val line = buildString {
                            append("• ${entry.name}")
                            if (entry.role.isNotBlank()) append(" (${entry.role})")
                            if (entry.note.isNotBlank()) append(" — ${entry.note}")
                        }
                        writer.drawBodyParagraph(line)
                    }
                }
            }

            // Saved quotes
            if (quotes.isNotEmpty()) {
                writer.drawSectionHeader("Kaydedilen Alıntılar (${quotes.size})")
                quotes.forEach { quote ->
                    val pageLabel = quote.pageNumber?.takeIf { it > 0L }?.let { "s. $it" }.orEmpty()
                    val noteSuffix = quote.personalNote?.trim()?.takeIf { it.isNotBlank() }?.let { "\nNot: $it" }.orEmpty()
                    writer.drawQuoteBlock(
                        quoteText = "“${quote.text.trim()}”",
                        meta = listOfNotNull(
                            pageLabel.takeIf { it.isNotBlank() },
                            quote.tags.takeIf { it.isNotEmpty() }?.joinToString(" ") { "#$it" },
                        ).joinToString("  •  ") + noteSuffix,
                    )
                }
            }

            // Page reading notes
            if (pageNotes.isNotEmpty()) {
                writer.drawSectionHeader("Sayfa Bazlı Okuma Notları (${pageNotes.size})")
                pageNotes.sortedBy { it.pageNumber ?: Long.MAX_VALUE }.forEach { note ->
                    val prefix = note.pageNumber?.takeIf { it > 0L }?.let { "[Sayfa $it] " }.orEmpty()
                    writer.drawBodyParagraph("$prefix${note.text.trim()} (${formatIsoDateTr(note.noteDate)})")
                }
            }

            if (quotes.isEmpty() && pageNotes.isEmpty() && userBook?.notes.isNullOrBlank()) {
                writer.drawSectionHeader("Günlük Özeti")
                writer.drawBodyParagraph("Bu kitap için henüz alıntı veya sayfa notu eklenmemiş. Okuma ilerledikçe eklediğin notlar ve alıntılar bu PDF günlüğünde otomatik olarak yer alır.")
            }

            writer.finish()
            writePdfToCache(context, pdf, "gunluk_${sanitizeFileName(book.title)}")
        } finally {
            pdf.close()
        }
    }

    fun exportQuotesAnthologyPdf(
        context: Context,
        quotes: List<BookQuote>,
        anthologyTitle: String = "Alıntı Defterim",
    ): Result<File> = runCatching {
        require(quotes.isNotEmpty()) { "Dışa aktarılacak alıntı bulunamadı." }
        val pdf = PdfDocument()
        try {
            val writer = EditorialPdfWriter(
                pdf = pdf,
                footerTitle = anthologyTitle,
            )
            writer.startNewPage()
            val today = SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("tr-TR")).format(Date())
            writer.drawEyebrow("NYTHERON KİTAPLIK • ALINTI ANTOLOJİSİ")
            writer.drawTitle(anthologyTitle)
            writer.drawSubtitle("${quotes.size} seçkin alıntı • $today")

            quotes.forEachIndexed { idx, quote ->
                val metaParts = buildList {
                    add(quote.bookTitle)
                    if (quote.bookAuthor.isNotBlank()) add(quote.bookAuthor)
                    quote.pageNumber?.takeIf { it > 0L }?.let { add("s. $it") }
                }
                val noteLine = quote.personalNote?.trim()?.takeIf { it.isNotBlank() }?.let { "\nNotum: $it" }.orEmpty()
                writer.drawQuoteBlock(
                    quoteText = "${idx + 1}. “${quote.text.trim()}”",
                    meta = metaParts.joinToString(" — ") + noteLine,
                )
            }

            writer.finish()
            writePdfToCache(context, pdf, "alintilarim")
        } finally {
            pdf.close()
        }
    }

    fun sharePdfFile(context: Context, file: File, subject: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "PDF Günlüğü Paylaş").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun writePdfToCache(context: Context, pdf: PdfDocument, prefix: String): File {
        val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val outFile = File(dir, "${prefix}_$stamp.pdf")
        FileOutputStream(outFile).use { fos ->
            pdf.writeTo(fos)
        }
        return outFile
    }

    private fun sanitizeFileName(raw: String): String =
        raw.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(36)
            .ifBlank { "kitap" }

    private class EditorialPdfWriter(
        private val pdf: PdfDocument,
        private val footerTitle: String,
    ) {
        private var currentPage: PdfDocument.Page? = null
        private var canvas: Canvas? = null
        private var pageNumber = 0
        private var cursorY = MARGIN_TOP

        private val bgPaint = Paint().apply { color = paperBgColor }
        private val cardPaint = Paint().apply { color = cardFillColor }
        private val accentPaint = Paint().apply {
            color = accentTerracotta
            strokeWidth = 2.5f
        }
        private val dividerPaint = Paint().apply {
            color = dividerColor
            strokeWidth = 1f
        }
        private val eyebrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentTerracotta
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimaryColor
            textSize = 22f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        private val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondaryColor
            textSize = 12.5f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        private val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimaryColor
            textSize = 13f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimaryColor
            textSize = 10.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        private val quotePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimaryColor
            textSize = 11f
            typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
        }
        private val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondaryColor
            textSize = 9.2f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        fun startNewPage() {
            currentPage?.let { finishPage(it) }
            pageNumber += 1
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val page = pdf.startPage(info)
            currentPage = page
            val c = page.canvas
            canvas = c
            c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)
            cursorY = MARGIN_TOP
        }

        fun finish() {
            currentPage?.let { finishPage(it) }
            currentPage = null
            canvas = null
        }

        private fun finishPage(page: PdfDocument.Page) {
            val c = page.canvas
            val footerY = PAGE_HEIGHT - 26f
            c.drawLine(MARGIN_H, footerY - 12f, PAGE_WIDTH - MARGIN_H, footerY - 12f, dividerPaint)
            c.drawText(footerTitle, MARGIN_H, footerY, metaPaint)
            val pageText = "Sayfa $pageNumber"
            val w = metaPaint.measureText(pageText)
            c.drawText(pageText, PAGE_WIDTH - MARGIN_H - w, footerY, metaPaint)
            pdf.finishPage(page)
        }

        private fun ensureSpace(neededHeight: Float) {
            if (cursorY + neededHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                startNewPage()
            }
        }

        fun drawEyebrow(text: String) {
            ensureSpace(18f)
            canvas?.drawText(text, MARGIN_H, cursorY, eyebrowPaint)
            cursorY += 20f
        }

        fun drawTitle(text: String) {
            val lines = wrapText(text, titlePaint, CONTENT_WIDTH)
            ensureSpace(lines.size * 27f + 8f)
            lines.forEach { line ->
                canvas?.drawText(line, MARGIN_H, cursorY, titlePaint)
                cursorY += 26f
            }
            cursorY += 2f
        }

        fun drawSubtitle(text: String) {
            val lines = wrapText(text, subtitlePaint, CONTENT_WIDTH)
            ensureSpace(lines.size * 18f + 14f)
            lines.forEach { line ->
                canvas?.drawText(line, MARGIN_H, cursorY, subtitlePaint)
                cursorY += 17f
            }
            cursorY += 6f
            canvas?.drawLine(MARGIN_H, cursorY, MARGIN_H + 72f, cursorY, accentPaint)
            cursorY += 16f
        }

        fun drawInfoCard(text: String) {
            val lines = wrapText(text, metaPaint, CONTENT_WIDTH - 24f)
            val boxHeight = lines.size * 14f + 20f
            ensureSpace(boxHeight + 12f)
            val top = cursorY
            canvas?.drawRoundRect(
                MARGIN_H,
                top,
                PAGE_WIDTH - MARGIN_H,
                top + boxHeight,
                8f,
                8f,
                cardPaint,
            )
            var y = top + 18f
            lines.forEach { line ->
                canvas?.drawText(line, MARGIN_H + 12f, y, metaPaint)
                y += 14f
            }
            cursorY = top + boxHeight + 14f
        }

        fun drawSectionHeader(title: String) {
            ensureSpace(34f)
            cursorY += 6f
            canvas?.drawText(title, MARGIN_H, cursorY, sectionPaint)
            cursorY += 6f
            canvas?.drawLine(MARGIN_H, cursorY, PAGE_WIDTH - MARGIN_H, cursorY, dividerPaint)
            cursorY += 16f
        }

        fun drawBodyParagraph(text: String) {
            val paragraphs = text.split('\n')
            paragraphs.forEach { raw ->
                val lines = wrapText(raw, bodyPaint, CONTENT_WIDTH)
                lines.forEach { line ->
                    ensureSpace(16f)
                    canvas?.drawText(line, MARGIN_H, cursorY, bodyPaint)
                    cursorY += 15f
                }
                cursorY += 5f
            }
        }

        fun drawQuoteBlock(quoteText: String, meta: String) {
            val quoteLines = wrapText(quoteText, quotePaint, CONTENT_WIDTH - 24f)
            val metaLines = if (meta.isNotBlank()) wrapText(meta, metaPaint, CONTENT_WIDTH - 24f) else emptyList()
            val totalHeight = (quoteLines.size * 16f) + (metaLines.size * 13f) + 22f
            ensureSpace(totalHeight + 10f)
            val top = cursorY
            canvas?.drawRoundRect(
                MARGIN_H,
                top,
                PAGE_WIDTH - MARGIN_H,
                top + totalHeight,
                6f,
                6f,
                cardPaint,
            )
            canvas?.drawLine(MARGIN_H + 3f, top + 6f, MARGIN_H + 3f, top + totalHeight - 6f, accentPaint)
            var y = top + 18f
            quoteLines.forEach { line ->
                canvas?.drawText(line, MARGIN_H + 14f, y, quotePaint)
                y += 16f
            }
            if (metaLines.isNotEmpty()) {
                y += 2f
                metaLines.forEach { line ->
                    canvas?.drawText(line, MARGIN_H + 14f, y, metaPaint)
                    y += 13f
                }
            }
            cursorY = top + totalHeight + 10f
        }

        private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
            val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) return listOf("")
            val lines = mutableListOf<String>()
            var current = StringBuilder()
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    current = StringBuilder(candidate)
                } else {
                    if (current.isNotEmpty()) {
                        lines.add(current.toString())
                        current = StringBuilder()
                    }
                    if (paint.measureText(word) <= maxWidth) {
                        current.append(word)
                    } else {
                        // Break extra-long word safely
                        var chunk = StringBuilder()
                        for (ch in word) {
                            if (paint.measureText("$chunk$ch") > maxWidth && chunk.isNotEmpty()) {
                                lines.add(chunk.toString())
                                chunk = StringBuilder()
                            }
                            chunk.append(ch)
                        }
                        current = chunk
                    }
                }
            }
            if (current.isNotEmpty()) lines.add(current.toString())
            return lines
        }
    }
}
