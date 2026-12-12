package com.example.appcorpaliv.network

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

data class ClimaExternoResponse(
    @SerializedName("current")
    val current: ClimaActualDto?
)

data class ClimaActualDto(
    @SerializedName("temperature_2m")
    val temperaturaC: Double?,
    @SerializedName("wind_speed_10m")
    val vientoKmh: Double?
)

interface ClimaExternaApiService {
    @GET("v1/forecast")
    suspend fun obtenerClimaActual(
        @Query("latitude") latitud: Double = -33.4489,
        @Query("longitude") longitud: Double = -70.6693,
        @Query("current") current: String = "temperature_2m,wind_speed_10m"
    ): ClimaExternoResponse
}

object ClimaExternaClient {
    private const val BASE_URL = "https://api.open-meteo.com/"

    val api: ClimaExternaApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ClimaExternaApiService::class.java)
    }
}