package com.example

import com.example.data.model.SearchFilters
import com.example.data.model.SearchLanguageFilter
import com.example.data.remote.AppleBookItem
import com.example.data.remote.AppleBooksApi
import com.example.data.remote.AppleBooksResponse
import com.example.data.remote.BookLinkMetadataFetcher
import com.example.data.remote.CatalogRepository
import com.example.data.remote.WikipediaBookApi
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
            lang: String?,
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

        override suspend fun getWorkEditionsRaw(workId: String, limit: Int): ResponseBody =
            "{}".toResponseBody("application/json".toMediaType())

        override suspend fun getBookByIsbnRaw(
            bibkeys: String,
            format: String,
            jscmd: String,
        ): ResponseBody = "{}".toResponseBody("application/json".toMediaType())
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

    private val emptyWikipediaApi = object : WikipediaBookApi {
        override suspend fun searchTurkishBooks(query: String, limit: Int): List<com.example.data.model.CatalogBook> =
            emptyList()
    }

    @Test
    fun searchBooks_returnsOnlyTurkishEditionsAndTurkishSubjects() = runTest {
        val repo = CatalogRepository(
            api = fakeOlApi,
            appleBooksApi = fakeAppleApi,
            googleBooksApi = emptyGoogleApi,
            wikipediaBookApi = emptyWikipediaApi,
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
                lang: String?,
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

            override suspend fun getWorkEditionsRaw(workId: String, limit: Int): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getBookByIsbnRaw(
                bibkeys: String,
                format: String,
                jscmd: String,
            ): ResponseBody = "{}".toResponseBody("application/json".toMediaType())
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
            wikipediaBookApi = emptyWikipediaApi,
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
                lang: String?,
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

            override suspend fun getWorkEditionsRaw(workId: String, limit: Int): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getBookByIsbnRaw(
                bibkeys: String,
                format: String,
                jscmd: String,
            ): ResponseBody = "{}".toResponseBody("application/json".toMediaType())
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
            wikipediaBookApi = emptyWikipediaApi,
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
                lang: String?,
            ): OpenLibrarySearchResponse = OpenLibrarySearchResponse()

            override suspend fun getWorkDetailsRaw(workId: String): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getWorkEditionsRaw(workId: String, limit: Int): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getBookByIsbnRaw(
                bibkeys: String,
                format: String,
                jscmd: String,
            ): ResponseBody = "{}".toResponseBody("application/json".toMediaType())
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
            wikipediaBookApi = emptyWikipediaApi,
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

    @Test
    fun searchBooks_keepsTurkishWorkEvenWhenSampleEditionsAreNonMatching() = runTest {
        val truncatedEditionsOlApi = object : OpenLibraryApi {
            override suspend fun searchBooks(
                query: String,
                page: Int,
                limit: Int,
                sort: String?,
                fields: String,
                lang: String?,
            ): OpenLibrarySearchResponse {
                return when {
                    query.contains("language:tur") -> OpenLibrarySearchResponse(
                        numFound = 1,
                        docs = listOf(
                            OpenLibraryDoc(
                                key = "/works/OL55501W",
                                title = "Serenad",
                                authorName = listOf("Zülfü Livaneli"),
                                language = listOf("tur"),
                                // Sample edition lacks language/ISBN/publisher; work itself is language=tur
                                editions = OpenLibraryEditionsContainer(
                                    numFound = 1,
                                    docs = listOf(
                                        OpenLibraryEditionDoc(
                                            title = "Serenad",
                                            language = listOf("ger"),
                                        ),
                                    ),
                                ),
                            ),
                        ),
                    )
                    query.contains("-language:[* TO *]") -> OpenLibrarySearchResponse()
                    else -> OpenLibrarySearchResponse(
                        // Broad fallback catches a Turkish book wrongly tagged language=eng
                        numFound = 1,
                        docs = listOf(
                            OpenLibraryDoc(
                                key = "/works/OL55502W",
                                title = "Savaşçı",
                                authorName = listOf("Doğan Cüceloğlu"),
                                isbn = listOf("9786051234567"),
                                publisher = listOf("Doğan Kitap"),
                                language = listOf("eng"),
                            ),
                        ),
                    )
                }
            }

            override suspend fun getWorkDetailsRaw(workId: String): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getWorkEditionsRaw(workId: String, limit: Int): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getBookByIsbnRaw(
                bibkeys: String,
                format: String,
                jscmd: String,
            ): ResponseBody = "{}".toResponseBody("application/json".toMediaType())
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
            api = truncatedEditionsOlApi,
            appleBooksApi = emptyAppleApi,
            googleBooksApi = emptyGoogleApi,
            wikipediaBookApi = emptyWikipediaApi,
        )
        val result = repo.searchBooks(query = "Serenad").getOrThrow()

        assertEquals(listOf("Serenad", "Savaşçı"), result.books.map { it.title })
    }

    @Test
    fun searchBooks_retriesAsciiFoldedQueryForTurkishDiacritics() = runTest {
        val requestedQueries = mutableListOf<String>()
        val asciiIndexedOlApi = object : OpenLibraryApi {
            override suspend fun searchBooks(
                query: String,
                page: Int,
                limit: Int,
                sort: String?,
                fields: String,
                lang: String?,
            ): OpenLibrarySearchResponse {
                requestedQueries.add(query)
                return if (query.contains("Murat Eksi") && query.contains("-language:[* TO *]")) {
                    OpenLibrarySearchResponse(
                        numFound = 1,
                        docs = listOf(
                            OpenLibraryDoc(
                                key = "/works/OL241001W",
                                title = "Hacker",
                                authorName = listOf("Murat Eksi"),
                                isbn = listOf("9786051737140"),
                                publisher = listOf("Epsilon Yayinevi"),
                                language = null,
                            ),
                        ),
                    )
                } else {
                    OpenLibrarySearchResponse()
                }
            }

            override suspend fun getWorkDetailsRaw(workId: String): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getWorkEditionsRaw(workId: String, limit: Int): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getBookByIsbnRaw(
                bibkeys: String,
                format: String,
                jscmd: String,
            ): ResponseBody = "{}".toResponseBody("application/json".toMediaType())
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
            api = asciiIndexedOlApi,
            appleBooksApi = emptyAppleApi,
            googleBooksApi = emptyGoogleApi,
            wikipediaBookApi = emptyWikipediaApi,
        )
        val result = repo.searchBooks(query = "Murat Ekşi").getOrThrow()

        assertTrue(requestedQueries.any { it.contains("Murat Eksi") })
        assertEquals(listOf("Hacker"), result.books.map { it.title })
    }

    @Test
    fun searchBooks_appleBooksKeepsAsciiTitleByTurkishAuthorAndDropsEnglish() = runTest {
        val emptyOlApi = object : OpenLibraryApi {
            override suspend fun searchBooks(
                query: String,
                page: Int,
                limit: Int,
                sort: String?,
                fields: String,
                lang: String?,
            ): OpenLibrarySearchResponse = OpenLibrarySearchResponse()

            override suspend fun getWorkDetailsRaw(workId: String): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getWorkEditionsRaw(workId: String, limit: Int): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getBookByIsbnRaw(
                bibkeys: String,
                format: String,
                jscmd: String,
            ): ResponseBody = "{}".toResponseBody("application/json".toMediaType())
        }

        val appleApi = object : AppleBooksApi {
            override suspend fun searchBooks(
                term: String,
                entity: String,
                country: String,
                lang: String,
                limit: Int,
            ): AppleBooksResponse = AppleBooksResponse(
                resultCount = 3,
                results = listOf(
                    AppleBookItem(
                        trackId = 10L,
                        trackName = "Karantina",
                        artistName = "Beyza Alkoç",
                        description = null,
                    ),
                    AppleBookItem(
                        trackId = 11L,
                        trackName = "The Flea Palace",
                        artistName = "Elif Şafak",
                        description = null,
                    ),
                    AppleBookItem(
                        trackId = 12L,
                        trackName = "Roman Britain in 1914",
                        artistName = "Francis Haverfield",
                        description = "This is a historical study about the Roman Empire and with Britain.",
                    ),
                ),
            )
        }

        val repo = CatalogRepository(
            api = emptyOlApi,
            appleBooksApi = appleApi,
            googleBooksApi = emptyGoogleApi,
            wikipediaBookApi = emptyWikipediaApi,
        )
        val result = repo.searchBooks(query = "Karantina").getOrThrow()

        assertEquals(listOf("Karantina"), result.books.map { it.title })
    }

    @Test
    fun searchBooks_googleBooksFallsBackToBroadQueryWhenLangRestrictEmpty() = runTest {
        val emptyOlApi = object : OpenLibraryApi {
            override suspend fun searchBooks(
                query: String,
                page: Int,
                limit: Int,
                sort: String?,
                fields: String,
                lang: String?,
            ): OpenLibrarySearchResponse = OpenLibrarySearchResponse()

            override suspend fun getWorkDetailsRaw(workId: String): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getWorkEditionsRaw(workId: String, limit: Int): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getBookByIsbnRaw(
                bibkeys: String,
                format: String,
                jscmd: String,
            ): ResponseBody = "{}".toResponseBody("application/json".toMediaType())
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
        val fallbackGoogleApi = object : GoogleBooksApi {
            override suspend fun searchVolumes(
                query: String,
                langRestrict: String?,
                printType: String,
                maxResults: Int,
                startIndex: Int,
            ): GoogleBooksResponse {
                if (langRestrict == "tr") {
                    return GoogleBooksResponse(totalItems = 0, items = emptyList())
                }
                return GoogleBooksResponse(
                    totalItems = 2,
                    items = listOf(
                        GoogleBookItem(
                            id = "tr999",
                            volumeInfo = GoogleBookVolumeInfo(
                                title = "Karantina",
                                authors = listOf("Beyza Alkoç"),
                                publisher = "İndigo Kitap",
                                language = null,
                                industryIdentifiers = listOf(
                                    GoogleBookIdentifier(type = "ISBN_13", identifier = "9786059144889")
                                ),
                            ),
                        ),
                        GoogleBookItem(
                            id = "en999",
                            volumeInfo = GoogleBookVolumeInfo(
                                title = "Quarantine Guide",
                                authors = listOf("Jane Doe"),
                                language = "en",
                            ),
                        ),
                    ),
                )
            }
        }

        val repo = CatalogRepository(
            api = emptyOlApi,
            appleBooksApi = emptyAppleApi,
            googleBooksApi = fallbackGoogleApi,
            wikipediaBookApi = emptyWikipediaApi,
        )
        val result = repo.searchBooks(query = "Karantina").getOrThrow()

        assertEquals(listOf("Karantina"), result.books.map { it.title })
    }

    @Test
    fun searchBooks_routesDirectIsbnInputToExactIsbnLookup() = runTest {
        val isbnOlApi = object : OpenLibraryApi {
            override suspend fun searchBooks(
                query: String,
                page: Int,
                limit: Int,
                sort: String?,
                fields: String,
                lang: String?,
            ): OpenLibrarySearchResponse {
                return if (query == "isbn:9786051737140") {
                    OpenLibrarySearchResponse(
                        numFound = 1,
                        docs = listOf(
                            OpenLibraryDoc(
                                key = "/works/OL241001W",
                                title = "Hacker",
                                authorName = listOf("Murat Ekşi"),
                                isbn = listOf("9786051737140"),
                                language = null,
                            ),
                        ),
                    )
                } else {
                    OpenLibrarySearchResponse()
                }
            }

            override suspend fun getWorkDetailsRaw(workId: String): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getWorkEditionsRaw(workId: String, limit: Int): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getBookByIsbnRaw(
                bibkeys: String,
                format: String,
                jscmd: String,
            ): ResponseBody = "{}".toResponseBody("application/json".toMediaType())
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
            api = isbnOlApi,
            appleBooksApi = emptyAppleApi,
            googleBooksApi = emptyGoogleApi,
        )
        val result = repo.searchBooks(query = "978-605-173-714-0").getOrThrow()

        assertEquals(listOf("Hacker"), result.books.map { it.title })
        assertEquals("9786051737140", result.books.first().isbn)
    }

    @Test
    fun searchBooks_triggersAutomaticGlobalFallbackWhenNoTurkishEditionExists() = runTest {
        val globalOnlyOlApi = object : OpenLibraryApi {
            override suspend fun searchBooks(
                query: String,
                page: Int,
                limit: Int,
                sort: String?,
                fields: String,
                lang: String?,
            ): OpenLibrarySearchResponse {
                return if (query.contains("language:tur") || query.contains("-language:[* TO *]")) {
                    OpenLibrarySearchResponse()
                } else {
                    OpenLibrarySearchResponse(
                        numFound = 1,
                        docs = listOf(
                            OpenLibraryDoc(
                                key = "/works/OL77777W",
                                title = "Clean Architecture",
                                authorName = listOf("Robert C. Martin"),
                                firstPublishYear = 2017,
                                language = listOf("eng"),
                            ),
                        ),
                    )
                }
            }

            override suspend fun getWorkDetailsRaw(workId: String): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getWorkEditionsRaw(workId: String, limit: Int): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getBookByIsbnRaw(
                bibkeys: String,
                format: String,
                jscmd: String,
            ): ResponseBody = "{}".toResponseBody("application/json".toMediaType())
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
            api = globalOnlyOlApi,
            appleBooksApi = emptyAppleApi,
            googleBooksApi = emptyGoogleApi,
            wikipediaBookApi = emptyWikipediaApi,
        )
        val result = repo.searchBooks(query = "Clean Architecture").getOrThrow()

        assertTrue(result.usedGlobalFallback)
        assertEquals(listOf("Clean Architecture"), result.books.map { it.title })
        assertEquals("Global Katalog", result.books.first().sourceLabel)
    }

    @Test
    fun searchBooks_globalModeReturnsTurkishFirstAndGlobalBooksWithoutDropping() = runTest {
        val mixedOlApi = object : OpenLibraryApi {
            override suspend fun searchBooks(
                query: String,
                page: Int,
                limit: Int,
                sort: String?,
                fields: String,
                lang: String?,
            ): OpenLibrarySearchResponse {
                assertEquals("tr", lang)
                return OpenLibrarySearchResponse(
                    numFound = 2,
                    docs = listOf(
                        OpenLibraryDoc(
                            key = "/works/OL11111W",
                            title = "Fourth Wing",
                            authorName = listOf("Rebecca Yarros"),
                            language = listOf("eng"),
                        ),
                        OpenLibraryDoc(
                            key = "/works/OL22222W",
                            title = "Dördüncü Kanat",
                            authorName = listOf("Rebecca Yarros"),
                            language = listOf("tur"),
                        ),
                    ),
                )
            }

            override suspend fun getWorkDetailsRaw(workId: String): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getWorkEditionsRaw(workId: String, limit: Int): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getBookByIsbnRaw(
                bibkeys: String,
                format: String,
                jscmd: String,
            ): ResponseBody = "{}".toResponseBody("application/json".toMediaType())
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
            api = mixedOlApi,
            appleBooksApi = emptyAppleApi,
            googleBooksApi = emptyGoogleApi,
        )
        val result = repo.searchBooks(
            query = "Rebecca Yarros",
            filters = SearchFilters(language = SearchLanguageFilter.ALL),
        ).getOrThrow()

        assertEquals(listOf("Dördüncü Kanat", "Fourth Wing"), result.books.map { it.title })
    }

    @Test
    fun enrichBooksWithLatestCovers_upgradesOldAndMissingCoversToNewestEdition() = runTest {
        val fakeOlApi = object : OpenLibraryApi {
            override suspend fun searchBooks(
                query: String,
                page: Int,
                limit: Int,
                sort: String?,
                fields: String,
                lang: String?,
            ): OpenLibrarySearchResponse = OpenLibrarySearchResponse()

            override suspend fun getWorkDetailsRaw(workId: String): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getWorkEditionsRaw(workId: String, limit: Int): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getBookByIsbnRaw(
                bibkeys: String,
                format: String,
                jscmd: String,
            ): ResponseBody = "{}".toResponseBody("application/json".toMediaType())
        }
        val fakeAppleApi = object : AppleBooksApi {
            override suspend fun searchBooks(
                term: String,
                entity: String,
                country: String,
                lang: String,
                limit: Int,
            ): AppleBooksResponse {
                return if (term.contains("Harry Potter", ignoreCase = true)) {
                    AppleBooksResponse(
                        resultCount = 2,
                        results = listOf(
                            AppleBookItem(
                                trackId = 1001L,
                                trackName = "Harry Potter ve Felsefe Taşı",
                                artistName = "J.K. Rowling",
                                artworkUrl100 = "https://is1-ssl.mzstatic.com/image/thumb/old-2001/100x100bb.jpg",
                                releaseDate = "2001-05-01T00:00:00Z",
                            ),
                            AppleBookItem(
                                trackId = 1002L,
                                trackName = "Harry Potter ve Felsefe Taşı",
                                artistName = "J.K. Rowling",
                                artworkUrl100 = "https://is1-ssl.mzstatic.com/image/thumb/new-2024/100x100bb.jpg",
                                releaseDate = "2024-03-15T00:00:00Z",
                            ),
                        ),
                    )
                } else {
                    AppleBooksResponse(
                        resultCount = 1,
                        results = listOf(
                            AppleBookItem(
                                trackId = 2001L,
                                trackName = "Hacker - Kralların Oyunu",
                                artistName = "Murat Ekşi",
                                artworkUrl100 = "https://is1-ssl.mzstatic.com/image/thumb/hacker-2022/100x100bb.jpg",
                                releaseDate = "2022-09-10T00:00:00Z",
                            ),
                        ),
                    )
                }
            }
        }
        val emptyGoogleApi = object : GoogleBooksApi {
            override suspend fun searchVolumes(
                query: String,
                langRestrict: String?,
                printType: String,
                maxResults: Int,
                startIndex: Int,
            ): GoogleBooksResponse = GoogleBooksResponse()
        }

        val repo = CatalogRepository(
            api = fakeOlApi,
            appleBooksApi = fakeAppleApi,
            googleBooksApi = emptyGoogleApi,
        )

        val oldHarryPotter = com.example.data.model.CatalogBook(
            bookId = "OL82563W",
            workKey = "/works/OL82563W",
            title = "Harry Potter ve Felsefe Taşı",
            author = "J. K. Rowling",
            coverUrl = "https://covers.openlibrary.org/b/id/12345-L.jpg",
            thumbnailUrl = "https://covers.openlibrary.org/b/id/12345-M.jpg",
            publishYear = 1997,
        )
        val deepSearchBookWithoutCover = com.example.data.model.CatalogBook(
            bookId = "ai_hacker_murateksi",
            workKey = "ai:ai_hacker_murateksi",
            title = "Hacker - Kralların Oyunu",
            author = "Murat Ekşi",
            coverUrl = null,
            thumbnailUrl = null,
            sourceLabel = "Geniş Katalog",
        )

        val enriched = repo.enrichBooksWithLatestCovers(
            books = listOf(oldHarryPotter, deepSearchBookWithoutCover),
            forceModernizeOldCovers = true,
        )

        assertEquals(2, enriched.size)
        assertEquals(
            "https://is1-ssl.mzstatic.com/image/thumb/new-2024/600x600bb.jpg",
            enriched[0].coverUrl,
        )
        assertEquals(
            "https://is1-ssl.mzstatic.com/image/thumb/hacker-2022/600x600bb.jpg",
            enriched[1].coverUrl,
        )
    }

    @Test
    fun bookLinkMetadataFetcher_parsesJsonLdAndOpenGraph_andBlocksUnsafeUrls() {
        val sampleBookstoreHtml = """
            <html>
              <head>
                <title>Mahar - Murat Ekşi | Kitapyurdu</title>
                <meta property="og:image" content="https://img.kitapyurdu.com/mahar-cover.jpg" />
                <script type="application/ld+json">
                  {
                    "@context": "https://schema.org",
                    "@type": "Book",
                    "name": "Mahar",
                    "author": { "@type": "Person", "name": "Murat Ekşi" },
                    "isbn": "9786254140266",
                    "numberOfPages": "392",
                    "datePublished": "2021-11-01",
                    "image": "https://img.kitapyurdu.com/mahar-latest.jpg",
                    "description": "Dünyanın en hızlı büyüyen çocuklarının hikayesi."
                  }
                </script>
              </head>
            </html>
        """.trimIndent()

        val parsed = BookLinkMetadataFetcher.parseBookHtml(sampleBookstoreHtml, "kitapyurdu.com")
        assertTrue(parsed != null)
        assertEquals("Mahar", parsed!!.title)
        assertEquals("Murat Ekşi", parsed.author)
        assertEquals(392, parsed.pageCount)
        assertEquals(2021, parsed.publishYear)
        assertEquals("9786254140266", parsed.isbn)
        assertEquals("https://img.kitapyurdu.com/mahar-latest.jpg", parsed.coverUrl)

        // OpenGraph-only fallback with Turkish bookstore suffix stripping
        val ogOnlyHtml = """
            <html><head>
              <meta property="og:title" content="Mahar - Murat Ekşi | D&amp;R" />
              <meta property="og:image" content="https://i.dr.com.tr/mahar.jpg" />
            </head></html>
        """.trimIndent()
        val ogParsed = BookLinkMetadataFetcher.parseBookHtml(ogOnlyHtml, "dr.com.tr")
        assertTrue(ogParsed != null)
        assertEquals("Mahar", ogParsed!!.title)
        assertEquals("Murat Ekşi", ogParsed.author)
        assertEquals("https://i.dr.com.tr/mahar.jpg", ogParsed.coverUrl)

        // SSRF guard blocks localhost, loopback, link-local, RFC1918 and non-HTTPS URLs
        assertFalse(BookLinkMetadataFetcher.isSafePublicHttpsUrl("http://www.dr.com.tr/kitap/mahar"))
        assertFalse(BookLinkMetadataFetcher.isSafePublicHttpsUrl("https://127.0.0.1/admin"))
        assertFalse(BookLinkMetadataFetcher.isSafePublicHttpsUrl("https://localhost/secret"))
        assertFalse(BookLinkMetadataFetcher.isSafePublicHttpsUrl("https://169.254.169.254/latest/meta-data"))
        assertFalse(BookLinkMetadataFetcher.isSafePublicHttpsUrl("https://192.168.1.1/router"))
        assertTrue(BookLinkMetadataFetcher.isDisallowedIpLiteral("10.0.0.5"))
        assertFalse(BookLinkMetadataFetcher.isDisallowedIpLiteral("kitapyurdu.com"))
    }

    @Test
    fun sanitizeTurkishSearchQuery_stripsFillerWordsAndPossessiveSuffixes() = runTest {
        val emptyOl = object : OpenLibraryApi {
            override suspend fun searchBooks(
                query: String,
                page: Int,
                limit: Int,
                sort: String?,
                fields: String,
                lang: String?,
            ): OpenLibrarySearchResponse = OpenLibrarySearchResponse()

            override suspend fun getWorkDetailsRaw(workId: String): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getWorkEditionsRaw(workId: String, limit: Int): ResponseBody =
                "{}".toResponseBody("application/json".toMediaType())

            override suspend fun getBookByIsbnRaw(
                bibkeys: String,
                format: String,
                jscmd: String,
            ): ResponseBody = "{}".toResponseBody("application/json".toMediaType())
        }
        val emptyApple = object : AppleBooksApi {
            override suspend fun searchBooks(
                term: String,
                entity: String,
                country: String,
                lang: String,
                limit: Int,
            ): AppleBooksResponse = AppleBooksResponse()
        }
        val fakeWiki = object : WikipediaBookApi {
            override suspend fun searchTurkishBooks(query: String, limit: Int) = listOf(
                com.example.data.model.CatalogBook(
                    bookId = "wp_9911",
                    workKey = "wp:wp_9911",
                    title = "Mahar",
                    author = "Murat Ekşi",
                    publishYear = 2021,
                    sourceLabel = "Vikipedi TR",
                )
            )
        }
        val repo = CatalogRepository(
            api = emptyOl,
            appleBooksApi = emptyApple,
            googleBooksApi = emptyGoogleApi,
            wikipediaBookApi = fakeWiki,
        )

        assertEquals("murat ekşi mahar", repo.sanitizeTurkishSearchQuery("murat ekşi'nin mahar kitabı"))
        assertEquals("george orwell 1984", repo.sanitizeTurkishSearchQuery("george orwell 1984 romanı"))

        val searchResult = repo.searchBooks("murat ekşi'nin mahar kitabı").getOrThrow()
        assertEquals(1, searchResult.books.size)
        assertEquals("Mahar", searchResult.books[0].title)
        assertTrue(searchResult.sourcesUsed.contains("Vikipedi TR"))
    }
}
