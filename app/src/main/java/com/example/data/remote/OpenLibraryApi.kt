package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class OpenLibrarySearchResponse(
    @Json(name = "numFound") val numFound: Int = 0,
    @Json(name = "docs") val docs: List<OpenLibraryDoc> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class OpenLibraryEditionsContainer(
    @Json(name = "numFound") val numFound: Int = 0,
    @Json(name = "docs") val docs: List<OpenLibraryEditionDoc> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class OpenLibraryEditionDoc(
    @Json(name = "key") val key: String? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "language") val language: List<String>? = null,
    @Json(name = "cover_i") val coverId: Long? = null,
    @Json(name = "isbn") val isbn: List<String>? = null,
    @Json(name = "publish_year") val publishYear: List<Int>? = null,
    @Json(name = "number_of_pages") val numberOfPages: Int? = null,
    @Json(name = "publisher") val publisher: List<String>? = null,
)

@JsonClass(generateAdapter = true)
data class OpenLibraryDoc(
    @Json(name = "key") val key: String = "",
    @Json(name = "title") val title: String? = null,
    @Json(name = "author_name") val authorName: List<String>? = null,
    @Json(name = "first_publish_year") val firstPublishYear: Int? = null,
    @Json(name = "cover_i") val coverId: Long? = null,
    @Json(name = "subject") val subject: List<String>? = null,
    @Json(name = "ratings_average") val ratingsAverage: Double? = null,
    @Json(name = "ratings_count") val ratingsCount: Int? = null,
    @Json(name = "number_of_pages_median") val numberOfPagesMedian: Int? = null,
    @Json(name = "isbn") val isbn: List<String>? = null,
    @Json(name = "language") val language: List<String>? = null,
    @Json(name = "publisher") val publisher: List<String>? = null,
    @Json(name = "editions") val editions: OpenLibraryEditionsContainer? = null,
)

/**
 * Note: Open Library's /works/{id}.json returns `description` either as a plain JSON string
 * OR as an object `{ "type": "/type/text", "value": "..." }`. We read raw JSON via ResponseBody
 * in CatalogRepository to handle both shapes safely without ever failing deserialization.
 */
interface OpenLibraryApi {
    @GET("search.json")
    suspend fun searchBooks(
        @Query("q") query: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
        @Query("sort") sort: String? = null,
        @Query("fields") fields: String = SEARCH_FIELDS,
        @Query("lang") lang: String? = null,
    ): OpenLibrarySearchResponse

    @GET("works/{workId}.json")
    suspend fun getWorkDetailsRaw(
        @Path("workId") workId: String,
    ): okhttp3.ResponseBody

    @GET("works/{workId}/editions.json")
    suspend fun getWorkEditionsRaw(
        @Path("workId") workId: String,
        @Query("limit") limit: Int = 50,
    ): okhttp3.ResponseBody

    @GET("api/books")
    suspend fun getBookByIsbnRaw(
        @Query("bibkeys") bibkeys: String,
        @Query("format") format: String = "json",
        @Query("jscmd") jscmd: String = "data",
    ): okhttp3.ResponseBody

    companion object {
        const val BASE_URL = "https://openlibrary.org/"
        const val SEARCH_FIELDS =
            "key,title,author_name,first_publish_year,cover_i,subject,ratings_average,ratings_count," +
                "number_of_pages_median,isbn,language,publisher," +
                "editions,editions.key,editions.title,editions.language,editions.cover_i," +
                "editions.isbn,editions.publish_year,editions.number_of_pages,editions.publisher"

        fun coverMediumUrl(coverId: Long?): String? =
            coverId?.let { "https://covers.openlibrary.org/b/id/$it-M.jpg?default=false" }

        fun coverLargeUrl(coverId: Long?): String? =
            coverId?.let { "https://covers.openlibrary.org/b/id/$it-L.jpg?default=false" }

        fun create(): OpenLibraryApi {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("User-Agent", "NytheronLibraryAndroid/1.0 (OpenLibrary Turkish Client)")
                        .build()
                    chain.proceed(request)
                }
                .addInterceptor(logging)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(OpenLibraryApi::class.java)
        }
    }
}
