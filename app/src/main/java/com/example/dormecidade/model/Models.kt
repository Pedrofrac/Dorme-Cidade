package com.example.dormecidade.model

// Não precisamos de "import com.google.gson.annotations.SerializedName" para a maioria dos campos agora,
// a menos que o nome da propriedade Kotlin PRECISA ser diferente do nome da chave JSON.
// Vou manter o import caso seja necessário para algum caso específico no futuro, mas
// a maioria das anotações @SerializedName serão removidas abaixo.

// Request e Response de criação de sala
data class CriarSalaRequest(
    val nome_jogador: String // Corresponde à chave JSON "nome_jogador"
)
data class CriarSalaResponse(
    val codigo_sala: String?, // Corresponde à chave JSON "codigo_sala"
    val mensagem: String? = null,
    val erro: String? = null
)

// Request e Response de entrada em sala
data class EntrarSalaRequest(
    val nome_jogador: String // Corresponde à chave JSON "nome_jogador"
)
data class EntrarSalaResponse(
    val sucesso: Boolean,
    val mensagem: String?,
    val erro: String? = null
)

// --- INÍCIO DA CORREÇÃO: Definição correta do SortearPapeisRequest ---
// Garante que todos os parâmetros que vamos enviar existam aqui.
// O nome do jogador foi padronizado para "nome_jogador".
data class SortearPapeisRequest(
    val nome_jogador: String,
    val num_assassinos: Int,
    val num_medicos: Int,
    val num_videntes: Int,
    val tempo_noite: Int,
    val tempo_dia: Int,
    val tempo_votacao: Int,
    val tempo_resultados: Int
)
// --- FIM DA CORREÇÃO ---

data class SortearPapeisResponse(
    val mensagem: String?,
    val jogadores: List<Jogador>? = null,
    val erro: String? = null
)

// Request e Response para ações dos jogadores
data class AcaoRequest(
    // codigo_sala não está no corpo, mas no @Path da URL
    val nome_jogador: String, // Corresponde à chave JSON "nome_jogador"
    val acao_tipo: String,    // Corresponde à chave JSON "acao_tipo"
    val alvo_nome: String? = null // Corresponde à chave JSON "alvo_nome"
)
data class AcaoResponse(
    val mensagem: String?,
    val erro: String? = null,
    val avanco_fase: Boolean? = false, // Corresponde à chave JSON "avanco_fase"
    // Se o backend retorna "papel_revelado_ao_vidente", então deve ser:
    // @SerializedName("papel_revelado_ao_vidente") val papel_revelado_ao_vidente: String? = null,
    // Se retorna "papel_revelado", então:
    val papel_revelado: String? = null, // Corresponde à chave JSON "papel_revelado"
    val acao_registrada: Boolean? = null // Corresponde à chave JSON "acao_registrada"
)

// Request para o avanço de fase seguro
data class AvancarFaseRequest(
    val fase_atual: String,
    val nome_jogador_solicitante: String // <- ADICIONADO PARA NOVA FUNCIONALIDADE
)

// Response para avanço de fase
data class AvancarResponse(
    val mensagem: String?,
    val erro: String? = null,
    val nova_fase: String? = null,    // Corresponde à chave JSON "nova_fase"
    val fim_de_jogo: Boolean? = null  // Corresponde à chave JSON "fim_de_jogo"
)

// Informações de um jogador
data class Jogador(
    val id: String,
    val nome: String,
    val papel: String?,
    val vivo: Boolean,
    val pronto: Boolean
)

// Resultado de uma rodada específica
data class ResultadoRodada(
    val rodada: Int,
    val tipo: String?, // Corresponde à chave JSON "tipo" (que você mencionou que o backend usa em vez de "fase")
    val mortos: List<String>? = null,
    val expulso: String? = null,
    val investigacoes_vidente: List<Map<String, String>>? = null, // Corresponde à chave JSON "investigacoes_vidente"
    val detalhes_votacao: Map<String, Int>? = null               // Corresponde à chave JSON "detalhes_votacao"
)

// Estado da sala retornado pelo backend (`/salas/{codigo_sala}/estado`)
data class EstadoSalaResponse(
    val codigo: String?,
    val criador: String?,
    val estado: String?,
    val fase_do_jogo: String?,      // Corresponde à chave JSON "fase_do_jogo"
    val rodada: Int?,
    val tempo_restante: Int?,      // Corresponde à chave JSON "tempo_restante"
    val tempo_inicio_fase: Long?, // Corresponde à chave JSON "tempo_inicio_fase"
    val tempo_fim_fase: Long?,    // Corresponde à chave JSON "tempo_fim_fase"
    val ultimos_mortos: List<String>? = emptyList(), // Corresponde à chave JSON "ultimos_mortos"
    val mensagem_narrador: String?,// Corresponde à chave JSON "mensagem_narrador"
    val jogadores: List<Jogador> = emptyList(),
    val papel_jogador: String? = null, // Corresponde à chave JSON "papel_jogador"
    val votacao_em_andamento: Map<String, Int>? = null, // Corresponde à chave JSON "votacao_em_andamento"
    val resultados_rodadas: List<ResultadoRodada>? = emptyList(), // Corresponde à chave JSON "resultados_rodadas"
    // Se for um objeto JSON: {"alvo": "nome_do_alvo", "papel": "papel_do_alvo"}
    // Então Map<String, String> é apropriado.
    val informacao_especial_vidente: Map<String, String>? = null, // Corresponde à chave JSON "informacao_especial_vidente"
    val erro: String? = null,
    val fim_de_jogo: Boolean? = null // <- ADICIONADO PARA NOVA FUNCIONALIDADE NA TELA DE MORTE
)

// Resumo de sala para listagem (`/salas`)
data class SalaResumo(
    val codigo: String,
    val num_jogadores: Int, // Corresponde à chave JSON "num_jogadores"
    val criador: String?
    // val estado: String? // Adicione se o backend também enviar o estado e for "estado" no JSON
)

// Modelo para o corpo da requisição de sair da sala
data class SairSalaRequest(
    val nome_jogador: String // Corresponde à chave JSON "nome_jogador"
)