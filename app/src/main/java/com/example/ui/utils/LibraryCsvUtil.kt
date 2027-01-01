package com.example.ui.utils

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.ReadingStatus
import com.example.data.model.UserBook
import com.example.data.model.todayIsoDate
import java.io.File
import java.util.Locale

data class ImportedCsvBook(
    val title: String,
    val author: String,
    val isbn: String? = null,
    val status: ReadingStatus = ReadingStatus.WANT_TO_READ,
    val rating: Int = 0,
    val currentPage: Int = 0,
    val pageCount: Int? = null,
    val publishYear: Int? = null,
    val startedDate: String? = null,
    val finishedDate: String? = null,
    val rereadCount: Int = 0,
    val seriesName: String? = null,
    val seriesOrder: Int? = null,
    val favorite: Boolean = false,
    val notes: String? = null,
    val coverUrl: String? = null,
)

/**
 * Exports and imports personal library shelves using UTF-8 (with BOM for Excel) RFC-4180 CSV.
 * Supports both Nytheron Library exports and Goodreads CSV exports.
 * Uses FileProvider and Android OpenDocument (zero storage permissions).
 */
object LibraryCsvUtil {

    private val CSV_HEADERS = listOf(
        "Title",
        "Author",
        "ISBN",
        "Status",
        "Rating",
        "CurrentPage",
        "PageCount",
        "PublishYear",
        "StartedDate",
        "FinishedDate",
        "RereadCount",
        "SeriesName",
        "SeriesOrder",
        "Favorite",
        "Notes",
        "CoverUrl",
    )

    fun exportLibraryToCsv(books: List<UserBook>): String {
        val sb = StringBuilder()
        // UTF-8 BOM so Turkish characters open cleanly in Excel and Numbers
        sb.append('\uFEFF')
        sb.appendLine(CSV_HEADERS.joinToString(","))
        books.forEach { book ->
            val row = listOf(
                book.title,
                book.author,
                book.isbn.orEmpty(),
                book.readingStatus.key,
                book.rating.toString(),
                book.currentPage.toString(),
                book.pageCount?.toString().orEmpty(),
                book.publishYear?.toString().orEmpty(),
                book.startedDate.orEmpty(),
                book.finishedDate.orEmpty(),
                book.rereadCount.toString(),
                book.seriesName.orEmpty(),
                book.seriesOrder?.toString().orEmpty(),
                if (book.favorite) "true" else "false",
                book.notes.orEmpty(),
                book.coverUrl.orEmpty(),
            ).joinToString(",") { escapeCsvField(it) }
            sb.appendLine(row)
        }
        return sb.toString()
    }

    fun shareLibraryCsv(context: Context, books: List<UserBook>) {
        val csvText = exportLibraryToCsv(books)
        val dir = File(context.cacheDir, "cards").apply { mkdirs() }
        val fileName = "nytheron_kitaplik_${todayIsoDate()}.csv"
        val file = File(dir, fileName)
        file.writeText(csvText, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Nytheron Library Kitaplık Yedeği")
            putExtra(Intent.EXTRA_TEXT, "Nytheron Library kitaplık yedeği (${books.size} kitap).")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Kitaplığı CSV Olarak Dışa Aktar"))
    }

    fun parseCsvToImportedBooks(csvContent: String): List<ImportedCsvBook> {
        val cleanText = csvContent.removePrefix("\uFEFF")
        val rows = parseCsvRows(cleanText)
        if (rows.size < 2) return emptyList()

        val headerIndex = rows.first()
            .mapIndexed { idx, col -> normalizeHeader(col) to idx }
            .toMap()

        fun cell(row: List<String>, vararg keys: String): String {
            for (k in keys) {
                val idx = headerIndex[k] ?: continue
                if (idx in row.indices) {
                    val v = row[idx].trim()
                    if (v.isNotEmpty()) return v
                }
            }
            return ""
        }

        val result = mutableListOf<ImportedCsvBook>()
        for (i in 1 until rows.size) {
            val row = rows[i]
            if (row.all { it.isBlank() }) continue

            val title = cell(row, "title", "kitapadi", "kitap", "book", "booktitle").take(250)
            if (title.isBlank()) continue
            val author = cell(row, "author", "yazar", "authorlf", "authors").ifBlank { "Bilinmeyen Yazar" }.take(200)

            val rawIsbn = cell(row, "isbn13", "isbn").let { cleanIsbnValue(it) }
            val rawStatus = cell(row, "status", "exclusiveshelf", "bookshelves", "durum", "raf")
            val status = parseStatus(rawStatus)

            val rating = cell(row, "rating", "myrating", "puan")
                .toDoubleOrNull()?.toInt()?.coerceIn(0, 5) ?: 0
            val pageCount = cell(row, "pagecount", "numberofpages", "pages", "sayfa", "sayfasayisi")
                .toIntOrNull()?.takeIf { it in 1..20000 }
            val currentPageRaw = cell(row, "currentpage", "mevcutsayfa")
                .toIntOrNull()?.coerceIn(0, 20000)
            val currentPage = currentPageRaw ?: if (status == ReadingStatus.READ) (pageCount ?: 0) else 0

            val publishYear = cell(row, "publishyear", "originalpublicationyear", "yearpublished", "yil", "yayinyili")
                .take(4).toIntOrNull()?.takeIf { it in 1000..2100 }
            val startedDate = normalizeIsoDate(cell(row, "starteddate", "dateadded", "baslangic"))
            val finishedDate = normalizeIsoDate(cell(row, "finisheddate", "dateread", "bitis"))
            val rereadCount = cell(row, "rereadcount", "readcount", "tekrar")
                .toIntOrNull()?.let { count ->
                    // Goodreads "Read Count" counts total reads (1 = read once, 2 = 1 reread)
                    if (headerIndex.containsKey("readcount") && !headerIndex.containsKey("rereadcount")) {
                        (count - 1).coerceIn(0, 99)
                    } else {
                        count.coerceIn(0, 99)
                    }
                } ?: 0

            val seriesName = cell(row, "seriesname", "series", "seri").take(120).takeIf { it.isNotBlank() }
            val seriesOrder = cell(row, "seriesorder", "serisirasi").toIntOrNull()?.takeIf { it in 1..200 }
            val favoriteRaw = cell(row, "favorite", "favori").lowercase(Locale.ROOT)
            val favorite = favoriteRaw == "true" || favoriteRaw == "1" || favoriteRaw == "evet" || favoriteRaw == "yes"
            val notes = cell(row, "notes", "myreview", "privatenotes", "notlar", "yorum")
                .take(2000).takeIf { it.isNotBlank() }
            val coverUrl = cell(row, "coverurl", "kapak")
                .take(500).takeIf { it.startsWith("http://") || it.startsWith("https://") }

            result.add(
                ImportedCsvBook(
                    title = title,
                    author = author,
                    isbn = rawIsbn,
                    status = status,
                    rating = rating,
                    currentPage = currentPage,
                    pageCount = pageCount,
                    publishYear = publishYear,
                    startedDate = startedDate,
                    finishedDate = finishedDate,
                    rereadCount = rereadCount,
                    seriesName = seriesName,
                    seriesOrder = seriesOrder,
                    favorite = favorite,
                    notes = notes,
                    coverUrl = coverUrl,
                )
            )
        }
        return result
    }

    private fun escapeCsvField(raw: String): String {
        val needsQuotes = raw.contains(',') || raw.contains('"') || raw.contains('\n') || raw.contains('\r')
        if (!needsQuotes) return raw
        return "\"${raw.replace("\"", "\"\"")}\""
    }

    private fun normalizeHeader(header: String): String {
        return header
            .lowercase(Locale.forLanguageTag("tr-TR"))
            .replace('ı', 'i')
            .replace('ğ', 'g')
            .replace('ü', 'u')
            .replace('ş', 's')
            .replace('ö', 'o')
            .replace('ç', 'c')
            .replace(Regex("[^a-z0-9]"), "")
    }

    private fun cleanIsbnValue(raw: String): String? {
        // Handles Goodreads format `="9786051737140"` as well as plain ISBNs
        val digits = raw.filter { it.isDigit() || it == 'X' || it == 'x' }.uppercase(Locale.ROOT)
        return digits.takeIf { it.length == 10 || it.length == 13 }
    }

    private fun parseStatus(raw: String): ReadingStatus {
        val lower = raw.trim().lowercase(Locale.forLanguageTag("tr-TR"))
        return when {
            lower == "read" || lower == "okudum" || lower == "okundu" || lower == "tamamlandi" -> ReadingStatus.READ
            lower == "reading" || lower == "currently-reading" || lower == "okuyorum" -> ReadingStatus.READING
            else -> ReadingStatus.WANT_TO_READ
        }
    }

    private fun normalizeIsoDate(raw: String): String? {
        val clean = raw.trim().replace('/', '-').take(10)
        return clean.takeIf { Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(it) }
    }

    private fun parseCsvRows(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        val len = text.length

        while (i < len) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < len && text[i + 1] == '"') {
                        field.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    field.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                    }
                    '\r' -> {
                        if (i + 1 < len && text[i + 1] == '\n') i++
                        currentRow.add(field.toString())
                        field.setLength(0)
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                    }
                    '\n' -> {
                        currentRow.add(field.toString())
                        field.setLength(0)
                        rows.add(currentRow)
                        currentRow = mutableListOf()
                    }
                    else -> field.append(ch)
                }
            }
            i++
        }
        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(field.toString())
            rows.add(currentRow)
        }
        return rows
    }
}
