package com.example

import com.example.data.remote.AppleBookItem
import com.example.data.remote.AppleBooksApi
import com.example.data.remote.AppleBooksResponse
import com.example.data.remote.CatalogRepository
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

    @Test
    fun searchBooks_returnsOnlyTurkishEditionsAndTurkishSubjects() = runTest {
        val repo = CatalogRepository(api = fakeOlApi, appleBooksApi = fakeAppleApi)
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
        val repo = CatalogRepository(api = fakeOlApi, appleBooksApi = fakeAppleApi)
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

        val repo = CatalogRepository(api = worldOlApi, appleBooksApi = emptyAppleApi)
        val result = repo.searchBooks(query = "J.K. Rowling").getOrThrow()

        assertTrue(requestedQueries.any { it.contains("J. K. Rowling") })
        assertEquals(listOf("Harry Potter ve Felsefe Taşı", "Vahşetin Çağrısı"), result.books.map { it.title })
    }
}
