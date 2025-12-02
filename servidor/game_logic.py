# game_logic.py
from models import salas, verificar_fim_de_jogo
from config import TEMPO_NOITE, TEMPO_DIA_DISCUSSAO, TEMPO_VOTACAO, TEMPO_RESULTADOS
import time
import collections
import random # Importa a biblioteca random para o sorteio

def processar_acao(codigo, jogador_nome, acao_tipo, alvo_nome=None):
    sala = salas.get(codigo)
    if not sala:
        return {"erro": "Sala não encontrada"}, 404

    jogador_info = next((j for j in sala.get("jogadores", []) if j.get("id") == jogador_nome and j.get("vivo")), None)
    if not jogador_info:
        return {"erro": "Jogador não encontrado ou morto"}, 400

    if sala.get("fase_do_jogo") in ["noite", "votacao"]:
        if any(a.get("jogador_id") == jogador_nome and a.get("rodada") == sala.get("rodada") and a.get("fase") == sala.get("fase_do_jogo") for a in sala.get("acoes", [])):
            return {"erro": "Você já realizou uma ação nesta fase."}, 400

    if acao_tipo == "matar" and jogador_info.get("papel") == "assassino" and sala.get("fase_do_jogo") == "noite":
        alvo_info = next((j for j in sala.get("jogadores", []) if j.get("id") == alvo_nome and j.get("vivo")), None)
        if not alvo_info:
            return {"erro": "Alvo inválido ou já morto."}, 400
        if alvo_info.get("id") == jogador_nome:
            return {"erro": "Você não pode se auto-eliminar."}, 400

        # --- INÍCIO DA CORREÇÃO 1: Impede que assassinos se matem ---
        if alvo_info.get("papel") == "assassino":
            return {"erro": "Assassinos não podem se matar entre si."}, 400
        # --- FIM DA CORREÇÃO 1 ---

        sala["acoes"].append({"jogador_id": jogador_nome, "acao_tipo": acao_tipo, "alvo_id": alvo_nome, "rodada": sala.get("rodada"), "fase": sala.get("fase_do_jogo")})
        jogador_info["pronto"] = True
        return {"mensagem": f"Você escolheu eliminar {alvo_info.get('nome')}.", "acao_registrada": True}, 200

    elif acao_tipo == "curar" and jogador_info.get("papel") == "medico" and sala.get("fase_do_jogo") == "noite":
        alvo_info = next((j for j in sala.get("jogadores", []) if j.get("id") == alvo_nome and j.get("vivo")), None)
        if not alvo_info:
            return {"erro": "Alvo inválido ou já morto."}, 400
        sala["acoes"].append({"jogador_id": jogador_nome, "acao_tipo": acao_tipo, "alvo_id": alvo_nome, "rodada": sala.get("rodada"), "fase": sala.get("fase_do_jogo")})
        jogador_info["pronto"] = True
        return {"mensagem": f"Você escolheu proteger {alvo_info.get('nome')}.", "acao_registrada": True}, 200

    elif acao_tipo == "investigar" and jogador_info.get("papel") == "vidente" and sala.get("fase_do_jogo") == "noite":
        alvo_info = next((j for j in sala.get("jogadores", []) if j.get("id") == alvo_nome and j.get("vivo")), None)
        if not alvo_info:
            return {"erro": "Alvo inválido ou já morto."}, 400
        if alvo_info.get("id") == jogador_nome:
            return {"erro": "Você não pode se auto-investigar."}, 400

        papel_alvo = alvo_info.get("papel")
        sala["acoes"].append({"jogador_id": jogador_nome, "acao_tipo": acao_tipo, "alvo_id": alvo_nome, "rodada": sala.get("rodada"), "fase": sala.get("fase_do_jogo"), "resultado_vidente": papel_alvo})
        jogador_info["pronto"] = True
        return {"mensagem": f"Você investigou {alvo_info.get('nome')}.", "acao_registrada": True, "papel_revelado": papel_alvo}, 200

    elif acao_tipo == "votar_expulsar" and sala.get("fase_do_jogo") == "votacao":
        alvo_info = next((j for j in sala.get("jogadores", []) if j.get("id") == alvo_nome and j.get("vivo")), None)
        if not alvo_info:
            return {"erro": "Alvo inválido ou já morto para votação."}, 400
        if alvo_info.get("id") == jogador_nome:
            return {"erro": "Você não pode votar em si mesmo para expulsão."}, 400

        sala["votacao_atual"][alvo_nome] = sala.get("votacao_atual", {}).get(alvo_nome, 0) + 1
        sala["acoes"].append({"jogador_id": jogador_nome, "acao_tipo": acao_tipo, "alvo_id": alvo_nome, "rodada": sala.get("rodada"), "fase": sala.get("fase_do_jogo")})
        jogador_info["pronto"] = True
        return {"mensagem": f"Seu voto em {alvo_info.get('nome')} foi registrado.", "acao_registrada": True}, 200

    else:
        return {"erro": "Ação inválida para o seu papel ou fase atual."}, 400

def avancar_fase(codigo, fase_esperada_pelo_cliente):
    sala = salas.get(codigo)
    if not sala:
        return {"erro": "Sala não encontrada"}, 404

    config_tempos = sala.get("config_tempos", {
        "noite": TEMPO_NOITE, "dia": TEMPO_DIA_DISCUSSAO,
        "votacao": TEMPO_VOTACAO, "resultados": TEMPO_RESULTADOS
    })

    if sala.get("fase_do_jogo") != fase_esperada_pelo_cliente:
        return {"mensagem": "A fase já foi avançada por outra ação.", "nova_fase": sala.get('fase_do_jogo')}, 200

    if sala.get("estado") != "jogando":
        return {"mensagem": f"O jogo não está em andamento (estado: {sala.get('estado')}) ou já terminou."}, 200

    fase_anterior = sala.get("fase_do_jogo")
    rodada_atual = sala.get("rodada", 0)

    sala["ultimos_mortos"] = []

    if fase_anterior == "noite":
        mortos_na_noite = []
        protegidos = set()

        # --- INÍCIO DA CORREÇÃO 2: Lógica de assassinato por sorteio ---
        alvos_dos_assassinos = []
        # --- FIM DA CORREÇÃO 2 ---

        acoes_videntes_resultado = []

        acoes_da_noite = [a for a in sala.get("acoes", []) if a.get("rodada") == rodada_atual and a.get("fase") == "noite"]

        for acao in acoes_da_noite:
            if acao.get("acao_tipo") == "curar":
                protegidos.add(acao.get("alvo_id"))
            # --- INÍCIO DA CORREÇÃO 2: Coleta todos os alvos dos assassinos ---
            elif acao.get("acao_tipo") == "matar":
                alvos_dos_assassinos.append(acao.get("alvo_id"))
            # --- FIM DA CORREÇÃO 2 ---
            elif acao.get("acao_tipo") == "investigar" and "resultado_vidente" in acao:
                acoes_videntes_resultado.append({
                    "vidente": acao.get("jogador_id"),
                    "alvo_investigado": acao.get("alvo_id"),
                    "papel_revelado": acao.get("resultado_vidente")
                })

        # --- INÍCIO DA CORREÇÃO 2: Nova lógica para decidir quem morre ---
        # 1. Filtra os alvos que não foram protegidos pelo médico.
        alvos_validos = [alvo for alvo in alvos_dos_assassinos if alvo not in protegidos]

        # 2. Se houver algum alvo válido, sorteia um para morrer.
        if alvos_validos:
            jogador_morto_id = random.choice(alvos_validos)
            for jogador in sala.get("jogadores", []):
                if jogador.get("id") == jogador_morto_id and jogador.get("vivo"):
                    jogador["vivo"] = False
                    mortos_na_noite.append(jogador.get("nome"))
                    break
        # --- FIM DA CORREÇÃO 2 ---

        sala["ultimos_mortos"] = mortos_na_noite
        sala["mensagem_narrador"] = "A noite terminou. A cidade acorda... "
        if mortos_na_noite:
            nomes_mortos = ", ".join(filter(None, mortos_na_noite))
            sala["mensagem_narrador"] += f"{nomes_mortos} foi encontrado morto."
        else:
            sala["mensagem_narrador"] += "Ninguém morreu esta noite."

        sala["resultados_rodadas"].append({
            "rodada": rodada_atual,
            "tipo": "noite",
            "mortos": list(mortos_na_noite),
            "protegidos": list(protegidos),
            "investigacoes_vidente": acoes_videntes_resultado
        })

    elif fase_anterior == "dia":
        sala["fase_do_jogo"] = "votacao"
        sala["mensagem_narrador"] = "A discussão terminou. É hora de votar para expulsar alguém!"
        sala["votacao_atual"] = {}
        duracao_votacao = config_tempos["votacao"]
        sala["tempo_fim_fase"] = (int(time.time()) + duracao_votacao) if duracao_votacao != -1 else None

    elif fase_anterior == "votacao":
        nome_expulso = None
        votos_da_rodada = sala.get("votacao_atual", {})

        if votos_da_rodada:
            max_votos = max(votos_da_rodada.values())
            candidatos_expulsao = [jogador for jogador, votos in votos_da_rodada.items() if votos == max_votos]

            if len(candidatos_expulsao) == 1 and max_votos > 0:
                expulso_id = candidatos_expulsao[0]
                for jogador in sala.get("jogadores", []):
                    if jogador.get("id") == expulso_id and jogador.get("vivo"):
                        jogador["vivo"] = False
                        nome_expulso = jogador.get("nome")
                        sala["ultimos_mortos"] = [nome_expulso] if nome_expulso else []
                        break

        if nome_expulso:
            sala["mensagem_narrador"] = f"A votação terminou. {nome_expulso} foi expulso da cidade."
        else:
            sala["mensagem_narrador"] = "A votação terminou em empate ou sem votos. Ninguém foi expulso."

        sala["resultados_rodadas"].append({
            "rodada": rodada_atual,
            "tipo": "votacao",
            "expulso": nome_expulso,
            "detalhes_votacao": dict(votos_da_rodada)
        })
        sala["votacao_atual"] = {}

    elif fase_anterior == "resultados":
        sala["rodada"] += 1
        sala["fase_do_jogo"] = "noite"
        sala["mensagem_narrador"] = f"A noite cai novamente. Rodada {sala.get('rodada')}."
        duracao_noite = config_tempos["noite"]
        sala["tempo_fim_fase"] = (int(time.time()) + duracao_noite) if duracao_noite != -1 else None

    else:
        return {"erro": f"Não é possível avançar da fase: {fase_anterior}."}, 400

    fim_jogo_msg = verificar_fim_de_jogo(sala)
    if fim_jogo_msg:
        sala["fase_do_jogo"] = "fim_de_jogo"
        sala["estado"] = "encerrado"
        sala["mensagem_narrador"] = fim_jogo_msg
        sala["tempo_fim_fase"] = int(time.time())
    else:
        if fase_anterior == "noite":
            sala["fase_do_jogo"] = "dia"
            duracao_dia = config_tempos["dia"]
            sala["tempo_fim_fase"] = (int(time.time()) + duracao_dia) if duracao_dia != -1 else None
        elif fase_anterior == "votacao":
            sala["fase_do_jogo"] = "resultados"
            duracao_resultados = config_tempos["resultados"]
            sala["tempo_fim_fase"] = (int(time.time()) + duracao_resultados) if duracao_resultados != -1 else None

    if sala.get("fase_do_jogo") in ["noite", "votacao"]:
        for j in sala.get("jogadores", []):
            if j.get("vivo"):
                j["pronto"] = False

    return {"mensagem": f"Avançou para a fase: {sala.get('fase_do_jogo')}", "nova_fase": sala.get('fase_do_jogo')}, 200