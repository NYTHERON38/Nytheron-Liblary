package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GoogleBooksResponse(
    @Json(name = "totalItems") val totalItems: Int = 0,
    @Json(name = "items") val items: List<GoogleBookItem>? = null,
)

@JsonClass(generateAdapter = true)
data class GoogleBookItem(
    @Json(name = "id") val id: String = "",
    @Json(name = "volumeInfo") val volumeInfo: GoogleBookVolumeInfo? = null,
)

@JsonClass(generateAdapter = true)
data class GoogleBookVolumeInfo(
    @Json(name = "title") val title: String? = null,
    @Json(name = "authors") val authors: List<String>? = null,
    @Json(name = "publisher") val publisher: String? = null,
    @Json(name = "publishedDate") val publishedDate: String? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "pageCount") val pageCount: Int? = null,
    @Json(name = "categories") val categories: List<String>? = null,
    @Json(name = "averageRating") val averageRating: Double? = null,
    @Json(name = "ratingsCount") val ratingsCount: Int? = null,
    @Json(name = "language") val language: String? = null,
    @Json(name = "imageLinks") val imageLinks: GoogleBookImageLinks? = null,
    @Json(name = "industryIdentifiers") val industryIdentifiers: List<GoogleBookIdentifier>? = null,
)

@JsonClass(generateAdapter = true)
data class GoogleBookImageLinks(
    @Json(name = "smallThumbnail") val smallThumbnail: String? = null,
    @Json(name = "thumbnail") val thumbnail: String? = null,
    @Json(name = "small") val small: String? = null,
    @Json(name = "medium") val medium: String? = null,
    @Json(name = "large") val large: String? = null,
    @Json(name = "extraLarge") val extraLarge: String? = null,
)

@JsonClass(generateAdapter = true)
data class GoogleBookIdentifier(
    @Json(name = "type") val type: String? = null,
    @Json(name = "identifier") val identifier: String? = null,
)

/**
 * Public no-key Google Books Volumes endpoint restricted to Turkish (`langRestrict=tr`)
 * to broaden Turkish & world-author coverage alongside Open Library and Apple Books.
 * Calls are treated as best-effort and degrade gracefully if rate-limited.
 */
interface GoogleBooksApi {
    @GET("volumes")
    suspend fun searchVolumes(
        @Query("q") query: String,
        @Query("langRestrict") langRestrict: String? = "tr",
        @Query("printType") printType: String = "books",
        @Query("maxResults") maxResults: Int = 20,
        @Query("startIndex") startIndex: Int = 0,
    ): GoogleBooksResponse

    companion object {
        const val BASE_URL = "https://www.googleapis.com/books/v1/"

        fun bestCoverUrl(links: GoogleBookImageLinks?): String? {
            if (links == null) return null
            val raw = links.large
                ?: links.medium
                ?: links.small
                ?: links.thumbnail
                ?: links.smallThumbnail
            return normalizeCoverUrl(raw)
        }

        fun normalizeCoverUrl(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            return raw
                .replace("http://", "https://")
                .replace("&edge=curl", "")
                .replace("zoom=5", "zoom=1")
        }

        fun create(): GoogleBooksApi {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("User-Agent", "NytheronLibraryAndroid/1.0")
                        .build()
                    chain.proceed(request)
                }
                .addInterceptor(logging)
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(GoogleBooksApi::class.java)
        }
    }
}
