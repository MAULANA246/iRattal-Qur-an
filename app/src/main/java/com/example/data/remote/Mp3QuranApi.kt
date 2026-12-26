package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class RecitersResponse(
    @Json(name = "reciters") val reciters: List<ReciterDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ReciterDto(
    @Json(name = "id") val id: Int,
    @Json(name = "name") val name: String,
    @Json(name = "letter") val letter: String = "",
    @Json(name = "moshaf") val moshaf: List<MoshafDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MoshafDto(
    @Json(name = "id") val id: Int,
    @Json(name = "name") val name: String,
    @Json(name = "server") val server: String,
    @Json(name = "surah_total") val surahTotal: Int = 0,
    @Json(name = "moshaf_type") val moshafType: Int = 0,
    @Json(name = "surah_list") val surahList: String = ""
)

@JsonClass(generateAdapter = true)
data class SuwarResponse(
    @Json(name = "suwar") val suwar: List<SurahDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SurahDto(
    @Json(name = "id") val id: Int,
    @Json(name = "name") val name: String,
    @Json(name = "makkia") val makkia: Int = 1
)

@JsonClass(generateAdapter = true)
data class TimingReadDto(
    @Json(name = "id") val id: Int,
    @Json(name = "name") val name: String = "",
    @Json(name = "rewaya") val rewaya: String = "",
    @Json(name = "folder_url") val folderUrl: String = "",
    @Json(name = "Server") val server: String = "",
    @Json(name = "soar_count") val soarCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class AyahTimingDto(
    @Json(name = "ayah") val ayah: Int,
    @Json(name = "start_time") val startTime: Long = 0L,
    @Json(name = "end_time") val endTime: Long = 0L
)

interface Mp3QuranApi {
    @GET("reciters")
    suspend fun getReciters(
        @Query("language") language: String = "eng"
    ): RecitersResponse

    @GET("suwar")
    suspend fun getSuwar(
        @Query("language") language: String = "eng"
    ): SuwarResponse

    @GET("ayat_timing/reads")
    suspend fun getTimingReads(): List<TimingReadDto>

    @GET("ayat_timing")
    suspend fun getAyahTimings(
        @Query("surah") surah: Int,
        @Query("read") readId: Int
    ): List<AyahTimingDto>

    companion object {
        private const val BASE_URL = "https://www.mp3quran.net/api/v3/"

        fun create(): Mp3QuranApi {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build()

            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(Mp3QuranApi::class.java)
        }
    }
}
