package com.example.dormecidade.data

import com.example.dormecidade.model.*
import retrofit2.http.*

interface ApiService {

    @POST("salas")
    suspend fun criarSala(@Body request: CriarSalaRequest): CriarSalaResponse

    @POST("salas/{codigo_sala}/entrar")
    suspend fun entrarSala(
        @Path("codigo_sala") codigo_sala: String,
        @Body request: EntrarSalaRequest
    ): EntrarSalaResponse

    @POST("salas/{codigo_sala}/sortear")
    suspend fun sortearPapeis(
        @Path("codigo_sala") codigo_sala: String,
        @Body request: SortearPapeisRequest
    ): SortearPapeisResponse

    @POST("salas/{codigo_sala}/acao")
    suspend fun enviarAcao(
        @Path("codigo_sala") codigo_sala: String,
        @Body request: AcaoRequest
    ): AcaoResponse

    // --- CORREÇÃO ESTÁ AQUI ---
    // Adiciona o Header para especificar que estamos enviando JSON
    // e o @Body para enviar os dados da fase atual.
    @Headers("Content-Type: application/json")
    @POST("salas/{codigo_sala}/avancar_fase")
    suspend fun avancarFase(
        @Path("codigo_sala") codigo_sala: String,
        @Body request: AvancarFaseRequest
    ): AvancarResponse

    @GET("salas/{codigo_sala}/estado")
    suspend fun obterEstadoSala(
        @Path("codigo_sala") codigo_sala: String,
        @Query("nome_jogador") nome_jogador: String?
    ): EstadoSalaResponse

    @GET("salas")
    suspend fun listarSalas(): List<SalaResumo>

    @POST("salas/{codigo_sala}/sair")
    suspend fun sairDaSala(
        @Path("codigo_sala") codigo_sala: String,
        @Body request: SairSalaRequest
    ): AcaoResponse
}