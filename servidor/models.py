# models.py
import random
import string
import time
# Importar constantes do novo arquivo config.py
from config import TEMPO_NOITE, TEMPO_DIA_DISCUSSAO, TEMPO_VOTACAO, TEMPO_RESULTADOS

salas = {} # As salas são armazenadas em memória. Se o servidor reiniciar, elas são perdidas.

def gerar_codigo_sala():
    return ''.join(random.choices(string.ascii_uppercase, k=4))

def criar_sala(nome_criador):
    codigo = gerar_codigo_sala()
    while codigo in salas:
        codigo = gerar_codigo_sala()

    salas[codigo] = {
        "criador": nome_criador,
        "jogadores": [{"id": nome_criador, "nome": nome_criador, "papel": None, "vivo": True, "pronto": False}],
        "rodada": 0,
        "acoes": [],
        "estado": "esperando", # Estados: esperando, jogando, encerrado
        "fase_do_jogo": "aguardando_sorteio", # Fases: aguardando_sorteio, noite, dia, votacao, resultados, fim_de_jogo
        "tempo_inicio_fase": None,
        "tempo_fim_fase": None,
        "ultimos_mortos": [],
        "mensagem_narrador": "Aguardando o sorteio de papéis...",
        "resultados_rodadas": [], # Lista de dicionários com resultados de cada rodada
        "votacao_atual": {}, # Dicionário para votos da fase de votação: {jogador_alvo_id: num_votos}
        # --- INÍCIO DA ALTERAÇÃO: Adiciona um campo para guardar as configurações de tempo ---
        "config_tempos": {
            "noite": TEMPO_NOITE,
            "dia": TEMPO_DIA_DISCUSSAO,
            "votacao": TEMPO_VOTACAO,
            "resultados": TEMPO_RESULTADOS
        }
        # --- FIM DA ALTERAÇÃO ---
    }
    return codigo

def entrar_sala(codigo, nome_jogador):
    if codigo in salas:
        sala = salas[codigo]
        if sala["estado"] != "esperando":
            return {"sucesso": False, "mensagem": "Não é possível entrar, o jogo já começou ou terminou."}, 400
        if any(j["nome"] == nome_jogador for j in sala["jogadores"]): # Verifica se o nome já está em uso
            return {"sucesso": False, "mensagem": "Nome de jogador já em uso na sala."}, 400

        if len(sala["jogadores"]) >= 10: # Limite de jogadores
            return {"sucesso": False, "mensagem": "A sala está cheia."}, 400

        sala["jogadores"].append({"id": nome_jogador, "nome": nome_jogador, "papel": None, "vivo": True, "pronto": False})
        return {"sucesso": True, "mensagem": "Entrou na sala com sucesso!"}, 200
    return {"sucesso": False, "mensagem": "Sala não encontrada."}, 404

def sair_sala(codigo, nome_jogador):
    if codigo in salas:
        sala = salas[codigo]
        jogador_saindo = next((j for j in sala["jogadores"] if j["nome"] == nome_jogador), None)

        if jogador_saindo:
            sala["jogadores"].remove(jogador_saindo)
            # Se a sala ficar vazia, remove a sala
            if not sala["jogadores"]:
                del salas[codigo]
                return {"mensagem": "Saiu da sala e a sala foi fechada por estar vazia."}, 200

            # Se o criador sair e o jogo ainda não começou, transfere a liderança
            if sala["criador"] == nome_jogador and sala["estado"] == "esperando" and sala["jogadores"]:
                sala["criador"] = sala["jogadores"][0]["nome"] # Novo líder é o próximo na lista
                # Poderia adicionar uma mensagem ao narrador da sala aqui se desejado

            # Se o jogo está em andamento e o jogador estava vivo
            if sala["estado"] == "jogando" and jogador_saindo["vivo"]:
                jogador_saindo["vivo"] = False # Marca como morto
                # Adiciona uma ação de desistência para registro, se necessário
                sala["acoes"].append({
                    "jogador_id": nome_jogador, "acao_tipo": "desistencia",
                    "rodada": sala["rodada"], "fase": sala["fase_do_jogo"],
                    "timestamp": int(time.time())
                })
                sala["mensagem_narrador"] = f"{nome_jogador} abandonou o jogo."
                # Verifica se a saída do jogador encerra o jogo
                fim_msg = verificar_fim_de_jogo(sala)
                if fim_msg:
                    sala["estado"] = "encerrado"
                    sala["fase_do_jogo"] = "fim_de_jogo"
                    sala["mensagem_narrador"] = fim_msg
                    sala["tempo_fim_fase"] = int(time.time())

            return {"mensagem": f"{nome_jogador} saiu da sala."}, 200
        return {"erro": "Jogador não encontrado na sala."}, 400 # Jogador não estava na lista da sala
    return {"erro": "Sala não encontrada."}, 404

def get_estado_sala(codigo_sala, nome_jogador_solicitante=None):
    sala = salas.get(codigo_sala)
    if not sala:
        return {"erro": "Sala não encontrada"}, 404 # Esta linha já lida com sala não encontrada

    tempo_atual = int(time.time())
    tempo_restante = 0
    if sala["tempo_fim_fase"] and sala["estado"] == "jogando": # Calcula tempo restante apenas se jogo em andamento e tempo_fim_fase definido
        tempo_restante = max(0, sala["tempo_fim_fase"] - tempo_atual)

    papel_do_jogador_solicitante = None
    jogador_solicitante_obj = None # Objeto completo do jogador solicitante
    if nome_jogador_solicitante:
        jogador_solicitante_obj = next((j for j in sala["jogadores"] if j["nome"] == nome_jogador_solicitante), None)
        if jogador_solicitante_obj:
            papel_do_jogador_solicitante = jogador_solicitante_obj["papel"]

    # Prepara a lista de jogadores para enviar ao cliente
    jogadores_public_info = []
    for p_info in sala["jogadores"]:
        info = {"id": p_info["id"], "nome": p_info["nome"], "vivo": p_info["vivo"], "pronto": p_info.get("pronto", False)} # Adiciona get para pronto com default
        # Revela papel se jogo encerrado ou se é o próprio jogador solicitante
        if sala["estado"] == "encerrado" or \
                (jogador_solicitante_obj and p_info["id"] == jogador_solicitante_obj["id"]):
            info["papel"] = p_info["papel"]
        jogadores_public_info.append(info)

    # Informação especial para o vidente na fase de resultados
    info_vidente_no_estado = None
    # Verifica se o solicitante é vidente, está vivo e na fase correta
    if jogador_solicitante_obj and jogador_solicitante_obj["papel"] == "vidente" and \
            jogador_solicitante_obj["vivo"] and sala["fase_do_jogo"] == "resultados":
        # Busca a última ação de investigação do vidente na rodada atual
        acoes_investigacao_vidente = [
            a for a in sala.get("acoes", [])
            if a.get("jogador_id") == nome_jogador_solicitante and \
               a.get("acao_tipo") == "investigar" and \
               a.get("rodada") == sala["rodada"] and \
               "resultado_vidente" in a # Garante que o resultado da investigação está presente
        ]
        if acoes_investigacao_vidente:
            ultima_investigacao = acoes_investigacao_vidente[-1] # Pega a mais recente se houver múltiplas (não deveria)
            info_vidente_no_estado = {
                "alvo_investigado": ultima_investigacao["alvo_id"],
                "papel_revelado": ultima_investigacao["resultado_vidente"]
            }

    return {
        "codigo": codigo_sala,
        "criador": sala["criador"],
        "estado": sala["estado"],
        "fase_do_jogo": sala["fase_do_jogo"],
        "rodada": sala["rodada"],
        "tempo_restante": tempo_restante,
        "tempo_inicio_fase": sala["tempo_inicio_fase"],
        "tempo_fim_fase": sala["tempo_fim_fase"],
        "ultimos_mortos": sala.get("ultimos_mortos", []),
        "mensagem_narrador": sala["mensagem_narrador"],
        "jogadores": jogadores_public_info,
        "papel_jogador": papel_do_jogador_solicitante, # Papel do jogador que fez a requisição
        "votacao_em_andamento": sala["votacao_atual"] if sala["fase_do_jogo"] == "votacao" else None,
        "resultados_rodadas": sala.get("resultados_rodadas", []),
        "informacao_especial_vidente": info_vidente_no_estado # Adicionado para o vidente
        # Não precisa de campo "erro" aqui se sucesso, o status code 200 já indica
    }, 200

# --- INÍCIO DA ALTERAÇÃO: A função agora aceita os parâmetros de tempo ---
def sortear_papeis(codigo, num_assassinos, num_medicos, num_videntes, tempo_noite, tempo_dia, tempo_votacao, tempo_resultados):
    # --- FIM DA ALTERAÇÃO ---
    sala = salas.get(codigo)
    if not sala:
        return {"erro": "Sala não encontrada"}, 404

    if sala["estado"] != "esperando":
        return {"erro": "Não é possível sortear papéis nesta fase."}, 400

    # Verifica se todos os jogadores estão prontos (se você implementar essa lógica)
    # if not all(j.get("pronto", False) for j in sala["jogadores"]):
    #    return {"erro": "Nem todos os jogadores estão prontos."}, 400

    total_jogadores = len(sala["jogadores"])
    min_jogadores = 4 # Definido como 4 no seu código original
    if total_jogadores < min_jogadores:
        return {"erro": f"São necessários pelo menos {min_jogadores} jogadores. Atualmente: {total_jogadores}."}, 400
    if num_assassinos < 1:
        return {"erro": "É necessário pelo menos 1 assassino."}, 400

    total_papeis_especiais = num_assassinos + num_medicos + num_videntes
    if total_papeis_especiais >= total_jogadores: # Não pode haver mais papéis especiais do que jogadores
        return {"erro": "O número de papéis especiais não pode ser igual ou maior que o total de jogadores."}, 400

    num_vitimas = total_jogadores - total_papeis_especiais
    if num_vitimas < 0: # Checagem extra, embora a anterior já cubra
        return {"erro": "Configuração de papéis inválida resulta em vítimas negativas."}, 400


    papeis = (["assassino"] * num_assassinos +
              ["medico"] * num_medicos +
              ["vidente"] * num_videntes +
              ["vitima"] * num_vitimas)
    random.shuffle(papeis)

    for i, jogador_obj in enumerate(sala["jogadores"]):
        jogador_obj["papel"] = papeis[i]
        jogador_obj["vivo"] = True
        jogador_obj["pronto"] = False # Reseta o "pronto" para a próxima fase/jogo

    # --- INÍCIO DA ALTERAÇÃO: Armazena os tempos customizados e usa na primeira fase ---
    sala["config_tempos"] = {
        "noite": tempo_noite,
        "dia": tempo_dia,
        "votacao": tempo_votacao,
        "resultados": tempo_resultados
    }
    # --- FIM DA ALTERAÇÃO ---

    sala["estado"] = "jogando"
    sala["rodada"] = 1
    sala["fase_do_jogo"] = "noite" # O jogo começa à noite
    sala["tempo_inicio_fase"] = int(time.time())

    # --- INÍCIO DA ALTERAÇÃO: Usa o tempo de "noite" configurado para a sala ---
    sala["tempo_fim_fase"] = sala["tempo_inicio_fase"] + sala["config_tempos"]["noite"] # Usando constante importada
    # --- FIM DA ALTERAÇÃO ---

    sala["mensagem_narrador"] = "Os papéis foram sorteados! A noite caiu sobre a cidade. Façam suas ações."
    sala["ultimos_mortos"] = []
    sala["resultados_rodadas"] = [] # Limpa resultados de jogos anteriores
    sala["votacao_atual"] = {}     # Limpa votação
    sala["acoes"] = []             # Limpa ações anteriores

    return {"mensagem": "Papéis sorteados e jogo iniciado!", "codigo_sala": codigo}, 200


def verificar_fim_de_jogo(sala):
    """
    Verifica se o jogo terminou e retorna a mensagem de fim ou None.
    Esta função é chamada após ações da noite ou votações.
    Assume que `sala["jogadores"]` tem o estado atual de quem está vivo.
    """
    if sala["estado"] == "encerrado": # Se já está encerrado, retorna a mensagem existente
        return sala.get("mensagem_narrador", "O jogo já havia terminado.")

    jogadores_vivos = [j for j in sala["jogadores"] if j["vivo"]]
    if not jogadores_vivos:
        return "Todos os jogadores morreram! Empate trágico." # Caso raro

    assassinos_vivos = [j for j in jogadores_vivos if j["papel"] == "assassino"]
    # Civis são todos os não-assassinos (vítimas, médicos, videntes)
    civis_vivos = [j for j in jogadores_vivos if j["papel"] != "assassino"]

    num_assassinos_vivos = len(assassinos_vivos)
    num_civis_vivos = len(civis_vivos)

    # Condição de vitória dos Assassinos: Não há mais civis vivos
    if num_civis_vivos == 0 and num_assassinos_vivos > 0: # Garante que há assassinos para clamar vitória
        nomes_assassinos = ", ".join([a["nome"] for a in assassinos_vivos])
        return f"Todos os civis foram eliminados! Vitória dos Assassinos: {nomes_assassinos}!"

    # Condição de vitória dos Assassinos: Número de assassinos é igual ou maior que o de civis
    # e ainda existem assassinos vivos.
    if num_assassinos_vivos >= num_civis_vivos and num_assassinos_vivos > 0 :
        nomes_assassinos = ", ".join([a["nome"] for a in assassinos_vivos])
        return f"Os Assassinos alcançaram a maioria! Vitória dos Assassinos: {nomes_assassinos}!"

    # Condição de vitória dos Civis: Não há mais assassinos vivos
    # e ainda existem civis vivos.
    if num_assassinos_vivos == 0 and num_civis_vivos > 0:
        nomes_civis = ", ".join([c["nome"] for c in civis_vivos])
        return f"Todos os Assassinos foram eliminados! Vitória dos Civis: {nomes_civis}!"

    return None # Jogo continua