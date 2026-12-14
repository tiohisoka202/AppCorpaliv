package com.example.appcorpaliv.network

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

data class VoluntariadoSearchResponse(
    @SerializedName("results")
    val results: List<OportunidadVoluntariadoDto>?
)

data class OportunidadVoluntariadoDto(
    @SerializedName("title")
    val titulo: String?,
    @SerializedName("remote_or_online")
    val esRemoto: Boolean?,
    @SerializedName("organization")
    val organizacion: OrganizacionExternaDto?
)

data class OrganizacionExternaDto(
    @SerializedName("name")
    val nombre: String?
)

interface VoluntariadoExternaApiService {
    @GET("api/search/")
    suspend fun buscarOportunidades(
        @Query("limit") limite: Int = 3
    ): VoluntariadoSearchResponse
}

object VoluntariadoExternaClient {
    private const val BASE_URL = "https://www.volunteerconnector.org/"

    val api: VoluntariadoExternaApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(VoluntariadoExternaApiService::class.java)
    }
}