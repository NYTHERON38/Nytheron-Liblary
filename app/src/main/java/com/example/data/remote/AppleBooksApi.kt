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
data class AppleBooksResponse(
    @Json(name = "resultCount") val resultCount: Int = 0,
    @Json(name = "results") val results: List<AppleBookItem> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class AppleBookItem(
    @Json(name = "trackId") val trackId: Long? = null,
    @Json(name = "trackName") val trackName: String? = null,
    @Json(name = "artistName") val artistName: String? = null,
    @Json(name = "artworkUrl100") val artworkUrl100: String? = null,
    @Json(name = "artworkUrl60") val artworkUrl60: String? = null,
    @Json(name = "releaseDate") val releaseDate: String? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "genres") val genres: List<String>? = null,
    @Json(name = "averageUserRating") val averageUserRating: Double? = null,
    @Json(name = "userRatingCount") val userRatingCount: Int? = null,
)

/**
 * Free, no-key public Apple Books (iTunes Search) API scoped to the Turkey storefront
 * and Turkish locale to complement Open Library without adding English-only titles.
 */
interface AppleBooksApi {
    @GET("search")
    suspend fun searchBooks(
        @Query("term") term: String,
        @Query("entity") entity: String = "ebook",
        @Query("country") country: String = "tr",
        @Query("lang") lang: String = "tr_tr",
        @Query("limit") limit: Int = 20,
    ): AppleBooksResponse

    companion object {
        const val BASE_URL = "https://itunes.apple.com/"

        fun highResCoverUrl(url: String?): String? {
            if (url.isNullOrBlank()) return null
            return url
                .replace("100x100bb", "600x600bb")
                .replace("60x60bb", "600x600bb")
        }

        fun create(): AppleBooksApi {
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
                .create(AppleBooksApi::class.java)
        }
    }
}
