# app.py
from flask import Flask, request, jsonify
from flask_cors import CORS
import traceback # Importa a biblioteca para rastreamento de erros

# Importa as funções do models.py
from models import (
    salas,
    criar_sala,
    entrar_sala,
    sortear_papeis,
    get_estado_sala,
    sair_sala
)
# Importa as funções do game_logic.py
from game_logic import processar_acao, avancar_fase
# Importa constantes de tempo
from config import TEMPO_NOITE, TEMPO_DIA_DISCUSSAO, TEMPO_VOTACAO, TEMPO_RESULTADOS

app = Flask(__name__)
CORS(app) # Habilita CORS para todas as rotas

# --- Rotas para Salas ---
@app.route('/salas', methods=['POST', 'GET'])
def rota_gerenciamento_salas():
    if request.method == 'POST':
        dados = request.json
        if not dados or 'nome_jogador' not in dados:
            return jsonify({"erro": "Dados inválidos ou nome do jogador criador é obrigatório"}), 400
        nome_criador = dados['nome_jogador']
        codigo_sala = criar_sala(nome_criador)
        return jsonify({"mensagem": "Sala criada com sucesso!", "codigo_sala": codigo_sala}), 201

    elif request.method == 'GET':
        lista_resumo_salas = []
        for codigo, sala_info in salas.items():
            if sala_info.get("estado") == "esperando":
                lista_resumo_salas.append({
                    "codigo": codigo,
                    "num_jogadores": len(sala_info.get("jogadores", [])),
                    "criador": sala_info.get("criador")
                })
        return jsonify(lista_resumo_salas), 200

@app.route('/salas/<string:codigo_sala>/entrar', methods=['POST'])
def rota_entrar_sala(codigo_sala):
    dados = request.json
    if not dados or 'nome_jogador' not in dados:
        return jsonify({"erro": "Dados inválidos ou nome do jogador é obrigatório"}), 400
    nome_jogador = dados['nome_jogador']
    resultado, status_code = entrar_sala(codigo_sala, nome_jogador)
    return jsonify(resultado), status_code

@app.route('/salas/<string:codigo_sala>/sair', methods=['POST'])
def rota_sair_sala(codigo_sala):
    dados = request.json
    if not dados or 'nome_jogador' not in dados:
        return jsonify({"erro": "Dados inválidos ou nome do jogador é obrigatório para sair"}), 400
    nome_jogador = dados['nome_jogador']
    resultado, status_code = sair_sala(codigo_sala, nome_jogador)
    return jsonify(resultado), status_code

@app.route('/salas/<string:codigo_sala>/estado', methods=['GET'])
def rota_get_estado_sala(codigo_sala):
    nome_jogador_solicitante = request.args.get('nome_jogador')
    resultado, status_code = get_estado_sala(codigo_sala, nome_jogador_solicitante)
    return jsonify(resultado), status_code

@app.route('/salas/<string:codigo_sala>/sortear', methods=['POST'])
def rota_sortear_papeis(codigo_sala):
    dados = request.json
    if not dados:
        return jsonify({"erro": "Dados da requisição não fornecidos."}), 400
    try:
        # --- INÍCIO DA ALTERAÇÃO ---
        # Pega as configurações de papéis
        num_assassinos = int(dados.get('num_assassinos', 1))
        num_medicos = int(dados.get('num_medicos', 1))
        num_videntes = int(dados.get('num_videntes', 1))

        # Obter os tempos da requisição ou usar os valores padrão do config.py
        tempo_noite = int(dados.get('tempo_noite', TEMPO_NOITE))
        tempo_dia = int(dados.get('tempo_dia', TEMPO_DIA_DISCUSSAO))
        tempo_votacao = int(dados.get('tempo_votacao', TEMPO_VOTACAO))
        tempo_resultados = int(dados.get('tempo_resultados', TEMPO_RESULTADOS))
        # --- FIM DA ALTERAÇÃO ---

    except (ValueError, TypeError):
        return jsonify({"erro": "Número de papéis deve ser um inteiro válido."}), 400

    # --- INÍCIO DA ALTERAÇÃO: Passa os novos parâmetros para a função ---
    resultado, status_code = sortear_papeis(
        codigo_sala, num_assassinos, num_medicos, num_videntes,
        tempo_noite, tempo_dia, tempo_votacao, tempo_resultados
    )
    # --- FIM DA ALTERAÇÃO ---
    return jsonify(resultado), status_code

# --- Rotas para Ações do Jogo ---
@app.route('/salas/<string:codigo_sala>/acao', methods=['POST'])
def rota_processar_acao(codigo_sala):
    dados = request.json
    if not dados:
        return jsonify({"erro": "Dados da requisição não fornecidos."}), 400

    nome_jogador = dados.get('nome_jogador')
    acao_tipo = dados.get('acao_tipo')
    alvo_nome = dados.get('alvo_nome')

    if not nome_jogador or not acao_tipo:
        return jsonify({"erro": "Nome do jogador e tipo de ação são obrigatórios"}), 400

    resultado, status_code = processar_acao(codigo_sala, nome_jogador, acao_tipo, alvo_nome)
    return jsonify(resultado), status_code

@app.route('/salas/<string:codigo_sala>/avancar_fase', methods=['POST'])
def rota_avancar_fase(codigo_sala):
    dados = request.json
    # Validação para garantir que o cliente está enviando os dados necessários
    if not dados or 'fase_atual' not in dados or 'nome_jogador_solicitante' not in dados:
        return jsonify({"erro": "Requisição para avançar fase está incompleta."}), 400

    fase_esperada = dados['fase_atual']
    nome_solicitante = dados['nome_jogador_solicitante']

    sala = salas.get(codigo_sala)
    if not sala:
        return jsonify({"erro": "Sala não encontrada"}), 404

    # CORREÇÃO: Apenas verificamos se o solicitante é o criador.
    # A verificação se ele está vivo foi REMOVIDA para permitir o admin fantasma.
    if sala.get("criador") != nome_solicitante:
        return jsonify({"erro": "Apenas o criador da sala pode avançar a fase."}), 403

    # Se a verificação passar, a ação é enviada para a lógica do jogo
    resultado, status_code = avancar_fase(codigo_sala, fase_esperada)
    return jsonify(resultado), status_code


# Rota para obter as constantes de tempo
@app.route('/config/tempos', methods=['GET'])
def rota_get_tempos():
    return jsonify({
        "TEMPO_NOITE": TEMPO_NOITE,
        "TEMPO_DIA_DISCUSSAO": TEMPO_DIA_DISCUSSAO,
        "TEMPO_VOTACAO": TEMPO_VOTACAO,
        "TEMPO_RESULTADOS": TEMPO_RESULTADOS
    }), 200

# --- Gerenciadores de Erro ---
@app.errorhandler(404)
def not_found(error):
    return jsonify({"erro": "Recurso não encontrado no servidor."}), 404

@app.errorhandler(405)
def method_not_allowed(error):
    return jsonify({"erro": "O método HTTP não é permitido para a URL solicitada."}), 405

# Gerenciador de erro global para impedir o servidor de travar
@app.errorhandler(Exception)
def handle_exception(e):
    # Imprime o erro completo no console para depuração
    traceback.print_exc()
    # Retorna uma mensagem de erro JSON clara para o cliente
    return jsonify({
        "erro": "Ocorreu um erro interno inesperado no servidor. A sala pode estar instável."
    }), 500

if __name__ == '__main__':
    app.run(host='0.0.0.0', port=5000, debug=True)