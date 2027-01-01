package com.example

import com.example.data.remote.AppleBookItem
import com.example.data.remote.AppleBooksApi
import com.example.data.remote.AppleBooksResponse
import com.example.data.remote.CatalogRepository
import com.example.data.remote.GoogleBookIdentifier
import com.example.data.remote.GoogleBookImageLinks
import com.example.data.remote.GoogleBookItem
import com.example.data.remote.GoogleBookVolumeInfo
import com.example.data.remote.GoogleBooksApi
import com.example.data.remote.GoogleBooksResponse
import com.example.data.remote.OpenLibraryApi
import com.example.data.remote.OpenLibraryDoc
import com.example.data.remote.OpenLibraryEditionDoc
import com.example.data.remote.OpenLibraryEditionsContainer
import com.example.data.remote.OpenLibrarySearchResponse
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CatalogRepositoryTurkishTest {

    private val fakeOlApi = object : OpenLibraryApi {
        override suspend fun searchBooks(
            query: String,
            page: Int,
            limit: Int,
            sort: String?,
            fields: String,
        ): OpenLibrarySearchResponse {
            return OpenLibrarySearchResponse(
                numFound = 3,
                docs = listOf(
                    // Work with English master title + Turkish edition -> must return Turkish title/cover/ISBN/subject
                    OpenLibraryDoc(
                        key = "/works/OL17930368W",
                        title = "Atomic Habits",
                        authorName = listOf("James Clear"),
                        firstPublishYear = 2018,
                        coverId = 111L,
                        subject = listOf("Self-help", "Psychology", "Unrelated English Topic"),
                        language = listOf("eng", "tur"),
                        editions = OpenLibraryEditionsContainer(
                            numFound = 1,
                            docs = listOf(
                                OpenLibraryEditionDoc(
                                    key = "/books/OL58324635M",
                                    title = "Atomik Alışkanlıklar",
                                    language = listOf("tur"),
                                    coverId = 14856366L,
                                    isbn = listOf("9786052998380"),
                                    publishYear = listOf(2020),
                                    numberOfPages = 352,
                                ),
                            ),
                        ),
                    ),
                    // English-only work -> must be dropped
                    OpenLibraryDoc(
                        key = "/works/OL99999W",
                        title = "Only English Book",
                        authorName = listOf("John Doe"),
                        language = listOf("eng"),
                        editions = OpenLibraryEditionsContainer(
                            numFound = 1,
                            docs = listOf(
                                OpenLibraryEditionDoc(
                                    title = "Only English Book",
                                    language = listOf("eng"),
                                ),
                            ),
                        ),
                    ),
                    // Bilingual edition noise -> must be dropped
                    OpenLibraryDoc(
                        key = "/works/OL88888W",
                        title = "Animal Farm",
                        authorName = listOf("George Orwell"),
                        language = listOf("eng", "tur"),
                        editions = OpenLibraryEditionsContainer(
                            numFound = 1,
                            docs = listOf(
                                OpenLibraryEditionDoc(
                                    title = "Animal Farm — édition bilingue turc – anglais",
                                    language = listOf("tur"),
                                ),
                            ),
                        ),
                    ),
                ),
            )
        }

        override suspend fun getWorkDetailsRaw(workId: String): ResponseBody =
            """{"description":"This is an English description about the book and with many words.","subjects":["Fiction","Science fiction"]}"""
                .toResponseBody("application/json".toMediaType())
    }

    private val fakeAppleApi = object : AppleBooksApi {
        override suspend fun searchBooks(
            term: String,
            entity: String,
            country: String,
            lang: String,
            limit: Int,
        ): AppleBooksResponse {
            return AppleBooksResponse(
                resultCount = 2,
                results = listOf(
                    // English noise from Apple TR store -> must be dropped
                    AppleBookItem(
                        trackId = 1L,
                        trackName = "Roman Britain in 1914",
                        artistName = "Francis Haverfield",
                        description = "This is a historical study about the Roman Empire and with Britain.",
                        genres = listOf("History"),
                    ),
                    // Valid Turkish ebook -> must be kept
                    AppleBookItem(
                        trackId = 2L,
                        trackName = "Kürk Mantolu Madonna",
                        artistName = "Sabahattin Ali",
                        artworkUrl100 = "https://example.com/100x100bb.jpg",
                        description = "Türk edebiyatının en sevilen klasik romanlarından biridir.",
                        genres = listOf("Fiction", "Books"),
                    ),
                ),
            )
        }
    }

    private val emptyGoogleApi = object : GoogleBooksApi {
        override suspend fun searchVolumes(
            query: String,
            langRestrict: String?,
            printType: String,
            maxResults: Int,
            startIndex: Int,
        ): GoogleBooksResponse = GoogleBooksResponse()
    }

    @Test
    fun searchBooks_returnsOnlyTurkishEditionsAndTurkishSubjects() = runTest {
        val repo = CatalogRepository(
            api = fakeOlApi,
            appleBooksApi = fakeAppleApi,
            googleBooksApi = emptyGoogleApi,
        )
        val result = repo.searchBooks(query = "alışkanlıklar").getOrThrow()

        assertEquals(2, result.books.size)

        val atomik = result.books.first()
        assertEquals("Atomik Alışkanlıklar", atomik.title)
        assertEquals("9786052998380", atomik.isbn)
        assertEquals(352, atomik.pageCount)
        assertEquals(2020, atomik.publishYear)
        assertTrue(atomik.coverUrl?.contains("14856366") == true)
        assertEquals(listOf("Kişisel Gelişim", "Psikoloji"), atomik.subjects)

        val madonna = result.books[1]
        assertEquals("Kürk Mantolu Madonna", madonna.title)
        assertEquals(listOf("Roman"), madonna.subjects)
        assertTrue(madonna.coverUrl?.contains("600x600bb") == true)

        assertFalse(result.books.any { it.title.contains("Only English") })
        assertFalse(result.books.any { it.title.contains("bilingue") })
        assertFalse(result.books.any { it.title.contains("Roman Britain") })
    }

    @Test
    fun fetchWorkMetadata_dropsEnglishDescriptionAndTranslatesSubjects() = runTest {
        val repo = CatalogRepository(
            api = fakeOlApi,
            appleBooksApi = fakeAppleApi,
            googleBooksApi = emptyGoogleApi,
        )
        val meta = repo.fetchWorkMetadata("OL17930368W").getOrThrow()

        assertEquals(null, meta.description)
        assertEquals(listOf("Roman", "Bilim Kurgu"), meta.subjects)
    }

    @Test
    fun searchBooks_retriesSpacedInitialsForWorldAuthorsAndFiltersBilingual() = runTest {
        val requestedQueries = mutableListOf<String>()
        val worldOlApi = object : OpenLibraryApi {
            override suspend fun searchBooks(
                query: String,
                page: Int,
                limit: Int,
                sort: String?,
                fields: String,
            ): OpenLibrarySearchResponse {
                requestedQueries.add(query)
                return if (query.contains("J.K. Rowling")) {
                    OpenLibrarySearchResponse(numFound = 0, docs = emptyList())
                } else {
                    OpenLibrarySearchResponse(
                        numFound = 2,
                        docs = listOf(
                            OpenLibraryDoc(
                                key = "/works/OL82563W",
                                title = "Harry Potter and the Philosopher's Stone",
                                authorName = listOf("J. K. Rowling"),
                                language = listOf("eng", "tur"),
                                editions = OpenLibraryEditionsContainer(
                                    numFound = 1,
                                    docs = listOf(
                                        OpenLibraryEditionDoc(
                                            title = "Harry Potter ve Felsefe Taşı",
                                            language = listOf("tur"),
                                            coverId = 15158675L,
                                        ),
                                    ),
                                ),
                            ),
                            OpenLibraryDoc(
                                key = "/works/OL74473W",
                                title = "The Call of the Wild",
                                authorName = listOf("Jack London"),
                                language = listOf("eng", "tur"),
                                editions = OpenLibraryEditionsContainer(
                                    numFound = 2,
                                    docs = listOf(
                                        OpenLibraryEditionDoc(
                                            title = "The Call of the Wild - bilingual edition Turkish – English (to learn Turkish)",
                                            language = listOf("tur"),
                                        ),
                                        OpenLibraryEditionDoc(
                                            title = "Vahşetin Çağrısı",
                                            language = listOf("tur"),
                                            coverId = 99999L,
                                        ),
                                    ),
                                ),
                            ),
                        ),
                    )
                }
            }

            override suspend fun getWorkDetailsRaw(workId: String): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())
        }

        val emptyAppleApi = object : AppleBooksApi {
            override suspend fun searchBooks(
                term: String,
                entity: String,
                country: String,
                lang: String,
                limit: Int,
            ): AppleBooksResponse = AppleBooksResponse()
        }

        val repo = CatalogRepository(
            api = worldOlApi,
            appleBooksApi = emptyAppleApi,
            googleBooksApi = emptyGoogleApi,
        )
        val result = repo.searchBooks(query = "J.K. Rowling").getOrThrow()

        assertTrue(requestedQueries.any { it.contains("J. K. Rowling") })
        assertEquals(listOf("Harry Potter ve Felsefe Taşı", "Vahşetin Çağrısı"), result.books.map { it.title })
    }

    @Test
    fun searchBooks_findsUntaggedTurkishAuthorsLikeMuratEksiAndDropsForeignUntagged() = runTest {
        val untaggedOlApi = object : OpenLibraryApi {
            override suspend fun searchBooks(
                query: String,
                page: Int,
                limit: Int,
                sort: String?,
                fields: String,
            ): OpenLibrarySearchResponse {
                if (query.contains("language:tur")) {
                    // Simulates Open Library having 0 language:tur tagged entries for Murat Ekşi
                    return OpenLibrarySearchResponse(numFound = 0, docs = emptyList())
                }
                return OpenLibrarySearchResponse(
                    numFound = 4,
                    docs = listOf(
                        OpenLibraryDoc(
                            key = "/works/OL241001W",
                            title = "Hacker",
                            authorName = listOf("Murat Eksi"),
                            isbn = listOf("6051737146", "9786051737140"),
                            publisher = listOf("Epsilon Yayinevi"),
                            language = null,
                            editions = OpenLibraryEditionsContainer(
                                numFound = 1,
                                docs = listOf(
                                    OpenLibraryEditionDoc(
                                        title = "Hacker",
                                        language = null,
                                        isbn = listOf("9786051737140"),
                                        publisher = listOf("Epsilon Yayinevi"),
                                    ),
                                ),
                            ),
                        ),
                        OpenLibraryDoc(
                            key = "/works/OL241002W",
                            title = "Hacker - Kralların Oyunu",
                            authorName = listOf("Murat Eksi"),
                            isbn = listOf("9786051738543"),
                            publisher = listOf("Epsilon Yayinevi"),
                            language = null,
                            editions = OpenLibraryEditionsContainer(
                                numFound = 1,
                                docs = listOf(
                                    OpenLibraryEditionDoc(
                                        title = "Hacker - Kralların Oyunu",
                                        language = null,
                                        isbn = listOf("9786051738543"),
                                        publisher = listOf("Epsilon Yayinevi"),
                                    ),
                                ),
                            ),
                        ),
                        // Untagged foreign books must still be rejected
                        OpenLibraryDoc(
                            key = "/works/OL99901W",
                            title = "The Flea Palace",
                            authorName = listOf("Elif Şafak"),
                            isbn = listOf("0141048956"),
                            publisher = listOf("Penguin Books"),
                            language = null,
                        ),
                        OpenLibraryDoc(
                            key = "/works/OL99902W",
                            title = "Colmillo Blanco",
                            authorName = listOf("Jack London"),
                            isbn = listOf("9788490740187"),
                            publisher = listOf("Editorial Verbum"),
                            language = null,
                        ),
                    ),
                )
            }

            override suspend fun getWorkDetailsRaw(workId: String): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())
        }

        val failingGoogleApi = object : GoogleBooksApi {
            override suspend fun searchVolumes(
                query: String,
                langRestrict: String?,
                printType: String,
                maxResults: Int,
                startIndex: Int,
            ): GoogleBooksResponse {
                throw RuntimeException("HTTP 429 Too Many Requests")
            }
        }

        val emptyAppleApi = object : AppleBooksApi {
            override suspend fun searchBooks(
                term: String,
                entity: String,
                country: String,
                lang: String,
                limit: Int,
            ): AppleBooksResponse = AppleBooksResponse()
        }

        val repo = CatalogRepository(
            api = untaggedOlApi,
            appleBooksApi = emptyAppleApi,
            googleBooksApi = failingGoogleApi,
        )
        val result = repo.searchBooks(query = "Murat Eksi").getOrThrow()

        assertEquals(listOf("Hacker", "Hacker - Kralların Oyunu"), result.books.map { it.title })
        assertFalse(result.books.any { it.title == "The Flea Palace" })
        assertFalse(result.books.any { it.title == "Colmillo Blanco" })
    }

    @Test
    fun searchBooks_mergesTurkishGoogleBooksAndDropsEnglishGoogleBooks() = runTest {
        val emptyOlApi = object : OpenLibraryApi {
            override suspend fun searchBooks(
                query: String,
                page: Int,
                limit: Int,
                sort: String?,
                fields: String,
            ): OpenLibrarySearchResponse = OpenLibrarySearchResponse()

            override suspend fun getWorkDetailsRaw(workId: String): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())
        }
        val emptyAppleApi = object : AppleBooksApi {
            override suspend fun searchBooks(
                term: String,
                entity: String,
                country: String,
                lang: String,
                limit: Int,
            ): AppleBooksResponse = AppleBooksResponse()
        }
        val googleApi = object : GoogleBooksApi {
            override suspend fun searchVolumes(
                query: String,
                langRestrict: String?,
                printType: String,
                maxResults: Int,
                startIndex: Int,
            ): GoogleBooksResponse = GoogleBooksResponse(
                totalItems = 2,
                items = listOf(
                    GoogleBookItem(
                        id = "tr123",
                        volumeInfo = GoogleBookVolumeInfo(
                            title = "Hacker 3 - Yeni Başlangıç",
                            authors = listOf("Murat Ekşi"),
                            publisher = "Epsilon Yayınevi",
                            publishedDate = "2023-05-10",
                            description = "Siber dünyada geçen sürükleyici bir Türk romanı.",
                            pageCount = 280,
                            categories = listOf("Fiction"),
                            language = "tr",
                            imageLinks = GoogleBookImageLinks(
                                thumbnail = "http://books.google.com/cover.jpg&edge=curl"
                            ),
                            industryIdentifiers = listOf(
                                GoogleBookIdentifier(type = "ISBN_13", identifier = "9786254140000")
                            ),
                        ),
                    ),
                    GoogleBookItem(
                        id = "en456",
                        volumeInfo = GoogleBookVolumeInfo(
                            title = "The English Hacker Guide",
                            authors = listOf("Someone Else"),
                            language = "en",
                        ),
                    ),
                ),
            )
        }

        val repo = CatalogRepository(
            api = emptyOlApi,
            appleBooksApi = emptyAppleApi,
            googleBooksApi = googleApi,
        )
        val result = repo.searchBooks(query = "Murat Ekşi").getOrThrow()

        assertEquals(1, result.books.size)
        val book = result.books.first()
        assertEquals("Hacker 3 - Yeni Başlangıç", book.title)
        assertEquals("https://books.google.com/cover.jpg", book.coverUrl)
        assertEquals(2023, book.publishYear)
        assertEquals("9786254140000", book.isbn)
        assertEquals(listOf("Roman"), book.subjects)
    }
}
