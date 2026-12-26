package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

// equran.id v2 (official Kemenag RI Arabic text, Latin transliteration, Indonesian translation, & tafsir)
@JsonClass(generateAdapter = true)
data class EQuranSurahResponse(
    @Json(name = "code") val code: Int = 200,
    @Json(name = "data") val data: EQuranSurahData? = null
)

@JsonClass(generateAdapter = true)
data class EQuranSurahData(
    @Json(name = "nomor") val number: Int,
    @Json(name = "namaLatin") val nameLatin: String = "",
    @Json(name = "jumlahAyat") val ayahCount: Int = 0,
    @Json(name = "ayat") val ayahs: List<EQuranAyahDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class EQuranAyahDto(
    @Json(name = "nomorAyat") val ayahNumber: Int,
    @Json(name = "teksArab") val textArabic: String = "",
    @Json(name = "teksLatin") val textLatin: String = "",
    @Json(name = "teksIndonesia") val textIndonesia: String = ""
)

@JsonClass(generateAdapter = true)
data class EQuranTafsirResponse(
    @Json(name = "code") val code: Int = 200,
    @Json(name = "data") val data: EQuranTafsirData? = null
)

@JsonClass(generateAdapter = true)
data class EQuranTafsirData(
    @Json(name = "nomor") val number: Int,
    @Json(name = "tafsir") val tafsir: List<EQuranTafsirItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class EQuranTafsirItemDto(
    @Json(name = "ayat") val ayah: Int,
    @Json(name = "teks") val text: String = ""
)

interface EQuranApi {
    @GET("surat/{number}")
    suspend fun getSurah(@Path("number") surahNumber: Int): EQuranSurahResponse

    @GET("tafsir/{number}")
    suspend fun getTafsir(@Path("number") surahNumber: Int): EQuranTafsirResponse

    companion object {
        private const val BASE_URL = "https://equran.id/api/v2/"

        fun create(): EQuranApi {
            val client = OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(25, TimeUnit.SECONDS)
                .build()

            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(EQuranApi::class.java)
        }
    }
}

// AlQuran.cloud optional English translation (Sahih International)
@JsonClass(generateAdapter = true)
data class AlQuranCloudResponse(
    @Json(name = "code") val code: Int = 200,
    @Json(name = "data") val data: AlQuranCloudSurahData? = null
)

@JsonClass(generateAdapter = true)
data class AlQuranCloudSurahData(
    @Json(name = "number") val number: Int = 0,
    @Json(name = "ayahs") val ayahs: List<AlQuranCloudAyahDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AlQuranCloudAyahDto(
    @Json(name = "numberInSurah") val numberInSurah: Int,
    @Json(name = "text") val text: String = ""
)

interface AlQuranCloudApi {
    @GET("surah/{number}/en.sahih")
    suspend fun getEnglishSurah(@Path("number") surahNumber: Int): AlQuranCloudResponse

    companion object {
        private const val BASE_URL = "https://api.alquran.cloud/v1/"

        fun create(): AlQuranCloudApi {
            val client = OkHttpClient.Builder()
                .connectTimeout(12, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .build()

            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(AlQuranCloudApi::class.java)
        }
    }
}
