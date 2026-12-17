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
data class GeocodingSearchResponse(
    val results: List<GeocodingPlaceDto>? = null
)

@JsonClass(generateAdapter = true)
data class GeocodingPlaceDto(
    val id: Long,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    @Json(name = "country_code") val countryCode: String? = null,
    val country: String? = null,
    val admin1: String? = null,
    val timezone: String? = null
)

interface GeocodingApiService {

    @GET("v1/search")
    suspend fun searchCities(
        @Query("name") name: String,
        @Query("count") count: Int = 12,
        @Query("language") language: String = "id",
        @Query("format") format: String = "json"
    ): GeocodingSearchResponse

    companion object {
        private const val BASE_URL = "https://geocoding-api.open-meteo.com/"

        fun create(): GeocodingApiService {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .addInterceptor(logging)
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(GeocodingApiService::class.java)
        }
    }
}
