package com.sistema.sistematicket.data.remote

import com.sistema.sistematicket.BuildConfig
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

data class TicketEventoDto(
    val id: Long? = null,
    val estado: String,
    val descripcion: String,
    val autor: String,
    val fecha: Long
)

data class TicketDto(
    val codigo: String,
    val solicitanteCorreo: String,
    val solicitanteNombre: String,
    val titulo: String,
    val descripcion: String,
    val categoria: String,
    val ubicacion: String,
    val fotoBase64: String? = null,
    val prioridad: String = "MEDIA",
    val estado: String = "PENDIENTE",
    val asignadoA: String? = null,
    val comentario: String = "",
    val creadoEn: Long,
    val actualizadoEn: Long,
    val historial: List<TicketEventoDto> = emptyList(),
    val evidenciaBase64: String? = null
)

interface TicketApiService {
    @GET("api/tickets")
    suspend fun listar(
        @Query("solicitanteCorreo") solicitanteCorreo: String? = null,
        @Query("asignadoA") asignadoA: String? = null
    ): List<TicketDto>

    @GET("api/tickets/{codigo}")
    suspend fun buscar(@Path("codigo") codigo: String): TicketDto

    @POST("api/tickets")
    suspend fun crear(@Body ticket: TicketDto): TicketDto

    @PUT("api/tickets/{codigo}")
    suspend fun actualizar(@Path("codigo") codigo: String, @Body ticket: TicketDto): TicketDto

    @DELETE("api/tickets/{codigo}")
    suspend fun eliminar(@Path("codigo") codigo: String)
}

data class ExternalPost(
    val userId: Int,
    val id: Int,
    val title: String,
    val body: String
)

interface ExternalPostApiService {
    @GET("posts/{id}")
    suspend fun obtener(@Path("id") id: Int = 1): ExternalPost
}

object NetworkModule {
    private fun retrofit(url: String) = Retrofit.Builder()
        .baseUrl(url)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val ticketApi: TicketApiService by lazy {
        retrofit(BuildConfig.API_BASE_URL).create(TicketApiService::class.java)
    }

    val externalPostApi: ExternalPostApiService by lazy {
        retrofit("https://jsonplaceholder.typicode.com/").create(ExternalPostApiService::class.java)
    }
}
