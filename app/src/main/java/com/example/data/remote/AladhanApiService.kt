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
data class AladhanCalendarResponse(
    val code: Int,
    val status: String,
    val data: List<AladhanDayData>
)

@JsonClass(generateAdapter = true)
data class AladhanSingleDayResponse(
    val code: Int,
    val status: String,
    val data: AladhanDayData
)

@JsonClass(generateAdapter = true)
data class AladhanDayData(
    val timings: AladhanTimings,
    val date: AladhanDateContainer,
    val meta: AladhanMeta? = null
)

@JsonClass(generateAdapter = true)
data class AladhanMeta(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val timezone: String? = null
)

@JsonClass(generateAdapter = true)
data class AladhanTimings(
    @Json(name = "Fajr") val fajr: String,
    @Json(name = "Sunrise") val sunrise: String,
    @Json(name = "Dhuhr") val dhuhr: String,
    @Json(name = "Asr") val asr: String,
    @Json(name = "Maghrib") val maghrib: String,
    @Json(name = "Isha") val isha: String
)

@JsonClass(generateAdapter = true)
data class AladhanDateContainer(
    val hijri: AladhanHijriDate,
    val gregorian: AladhanGregorianDate
)

@JsonClass(generateAdapter = true)
data class AladhanHijriDate(
    val date: String,
    val day: String,
    val month: AladhanHijriMonth,
    val year: String
)

@JsonClass(generateAdapter = true)
data class AladhanHijriMonth(
    val number: Int,
    val en: String,
    val ar: String
)

@JsonClass(generateAdapter = true)
data class AladhanGregorianDate(
    val date: String // DD-MM-YYYY
)

interface AladhanApiService {

    @GET("v1/calendar/{year}/{month}")
    suspend fun getMonthlyCalendar(
        @Path("year") year: Int,
        @Path("month") month: Int,
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int,
        @Query("school") school: Int = 0,
        @Query("timezonestring") timezone: String,
        @Query("adjustment") adjustment: Int = 0
    ): AladhanCalendarResponse

    @GET("v1/calendarByCity/{year}/{month}")
    suspend fun getMonthlyCalendarByCity(
        @Path("year") year: Int,
        @Path("month") month: Int,
        @Query("city") city: String,
        @Query("country") country: String,
        @Query("method") method: Int,
        @Query("school") school: Int = 0,
        @Query("timezonestring") timezone: String,
        @Query("adjustment") adjustment: Int = 0
    ): AladhanCalendarResponse

    @GET("v1/timings/{date}")
    suspend fun getTimingsForDate(
        @Path("date") ddMmYyyy: String,
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int,
        @Query("school") school: Int = 0,
        @Query("timezonestring") timezone: String,
        @Query("adjustment") adjustment: Int = 0
    ): AladhanSingleDayResponse

    @GET("v1/timingsByCity/{date}")
    suspend fun getTimingsByCityForDate(
        @Path("date") ddMmYyyy: String,
        @Query("city") city: String,
        @Query("country") country: String,
        @Query("method") method: Int,
        @Query("school") school: Int = 0,
        @Query("timezonestring") timezone: String,
        @Query("adjustment") adjustment: Int = 0
    ): AladhanSingleDayResponse

    companion object {
        private const val BASE_URL = "https://api.aladhan.com/"

        fun create(): AladhanApiService {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .addInterceptor(logging)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create())
                .build()
                .create(AladhanApiService::class.java)
        }
    }
}
