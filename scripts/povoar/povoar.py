#!/usr/bin/env python3
"""
Povoa o CommerceFlow com dados de demonstração, usando a própria API.

Tudo passa pelas regras reais: o valor total do pedido é calculado pelo sistema,
cada cliente nasce na carteira de quem fez login e a validação roda.

Antes: rodar o catalogo.sql no banco (o catálogo é só do ADMIN).

Uso:
    SENHA_REPRESENTANTES='...' python3 scripts/povoar/povoar.py
    BASE_URL=http://localhost:8080 SENHA_REPRESENTANTES='...' python3 scripts/povoar/povoar.py

Pode rodar mais de uma vez: usuário que já existe só faz login, e cliente que já
existe (mesmo CNPJ) é pulado junto com os pedidos e desenvolvimentos dele.

Só usa a biblioteca padrão do Python.
"""

import json
import os
import sys
import time
import urllib.error
import urllib.request

BASE_URL = os.environ.get("BASE_URL", "https://commerce-flow-kdbb.onrender.com").rstrip("/")

# Conta pública de demonstração (está no README de propósito)
DEMO = {"nome": "Representante Demo", "email": "demo@example.com", "senha": "demo1234"}

# Outros representantes: existem para mostrar que a demo não enxerga a carteira deles.
# A senha não fica no repositório.
OUTROS = [
    {"nome": "Carlos Andrade", "email": "carlos@example.com"},
    {"nome": "Beatriz Lima", "email": "beatriz@example.com"},
]

# Produtos do catalogo.sql que o script usa
CODIGOS_DO_CATALOGO = [
    "ALF-101", "ALF-102", "ALF-103", "ALF-104",
    "BET-201", "BET-202", "BET-203", "BET-204",
    "GAM-301", "GAM-302", "GAM-303", "GAM-304",
    "DEL-401", "DEL-402", "DEL-403", "DEL-404",
]


# ---------------------------------------------------------------
# Dados (todos fictícios)
# ---------------------------------------------------------------

def cnpj_ficticio(numero):
    """CNPJ de 14 dígitos com o dígito verificador ERRADO de propósito:
    assim nunca coincide com uma empresa real."""
    base = f"{numero:08d}0001"
    pesos1 = [5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2]
    pesos2 = [6] + pesos1
    soma = sum(int(d) * p for d, p in zip(base, pesos1))
    dv1 = 0 if soma % 11 < 2 else 11 - soma % 11
    soma = sum(int(d) * p for d, p in zip(base + str(dv1), pesos2))
    dv2 = 0 if soma % 11 < 2 else 11 - soma % 11
    return base + str(dv1) + str((dv2 + 1) % 10)


def cliente(numero, razao, fantasia, cidade, contato, pagamento, pedidos=(), desenvolvimentos=()):
    return {
        "dados": {
            "razaoSocial": razao,
            "nomeFantasia": fantasia,
            "cnpj": cnpj_ficticio(numero),
            "enderecoCompleto": "Rua Exemplo, " + str(numero * 10) + " - Centro",
            "cidade": cidade,
            "estado": "SC",
            "telefoneGeral": "47" + f"{numero:08d}",
            "emailGeral": f"contato{numero}@example.com",
            "contatoDesenvolvimento": contato,
            "contatoCompras": contato,
            "condicoesPagamento": pagamento,
        },
        "pedidos": pedidos,
        "desenvolvimentos": desenvolvimentos,
    }


def pedido(data, pagamento, parcelas, *itens):
    """itens: pares (codigo do produto, quantidade). O preço é o valor de venda do catálogo."""
    return {"data": data, "pagamento": pagamento, "parcelas": parcelas, "itens": itens}


def desenvolvimento(codigo, tipo, data, status, motivo=None, valor=None, converter=False):
    return {"codigo": codigo, "tipo": tipo, "data": data, "status": status,
            "motivo": motivo, "valor": valor, "converter": converter}


CARTEIRAS = {
    "demo@example.com": [
        cliente(101, "Sapataria Central de Blumenau LTDA", "Sapataria Central", "Blumenau", "Ana Souza", "30/60/90",
                pedidos=[pedido("2026-07-08", "Boleto", "3x", ("ALF-101", 24), ("ALF-102", 12)),
                         pedido("2026-09-15", "Boleto", "3x", ("ALF-103", 18)),
                         pedido("2026-11-20", "Boleto", "2x", ("ALF-104", 10), ("GAM-304", 30))],
                desenvolvimentos=[desenvolvimento("ALF-104", "Amostra", "2026-10-01", "APROVADO", valor=2799.00, converter=True),
                                  desenvolvimento("ALF-102", "Pilotagem", "2026-12-02", "EM_ANALISE")]),
        cliente(102, "Passo Certo Comércio de Calçados LTDA", "Passo Certo", "Joinville", "Bruno Costa", "28 dias",
                pedidos=[pedido("2026-08-05", "Pix", "1x", ("BET-201", 36), ("BET-202", 24)),
                         pedido("2026-10-22", "Boleto", "2x", ("BET-204", 48))],
                desenvolvimentos=[desenvolvimento("BET-203", "Amostra", "2026-09-10", "REPROVADO",
                                                  motivo="Cor fora da coleção da loja")]),
        cliente(103, "Mundo Infantil Calçados ME", "Mundo Infantil", "Itajaí", "Carla Dias", "30/60",
                pedidos=[pedido("2026-09-02", "Boleto", "2x", ("BET-203", 60)),
                         pedido("2026-12-04", "Cartão", "3x", ("BET-203", 40), ("DEL-403", 80))],
                desenvolvimentos=[desenvolvimento("BET-203", "Desenvolvimento", "2026-11-12", "APROVADO", valor=1798.00)]),
        cliente(104, "Bota Forte Equipamentos LTDA", "Bota Forte", "Brusque", "Diego Alves", "30 dias",
                pedidos=[pedido("2026-07-29", "Boleto", "1x", ("GAM-302", 20)),
                         pedido("2026-11-03", "Boleto", "2x", ("GAM-301", 15), ("GAM-302", 15))]),
        cliente(105, "Verão Praia Moda LTDA", "Verão Praia", "Balneário Camboriú", "Elisa Rocha", "À vista",
                pedidos=[pedido("2026-10-10", "Pix", "1x", ("DEL-401", 50), ("DEL-402", 20), ("DEL-404", 30))],
                desenvolvimentos=[desenvolvimento("DEL-402", "Amostra", "2026-12-08", "EM_ANALISE")]),
        cliente(106, "Elegance Calçados Finos LTDA", "Elegance", "Blumenau", "Fábio Nunes", "30/60/90",
                desenvolvimentos=[desenvolvimento("ALF-102", "Pilotagem", "2026-11-25", "APROVADO", valor=4998.00, converter=True)]),
    ],
    "carlos@example.com": [
        cliente(201, "Calçados Vale Verde LTDA", "Vale Verde", "Pomerode", "Gabriel Melo", "30/60",
                pedidos=[pedido("2026-08-18", "Boleto", "2x", ("GAM-301", 12), ("GAM-303", 12))]),
        cliente(202, "Loja do Trabalhador ME", "Loja do Trabalhador", "Gaspar", "Helena Prado", "28 dias",
                pedidos=[pedido("2026-10-30", "Boleto", "1x", ("GAM-302", 25))],
                desenvolvimentos=[desenvolvimento("GAM-302", "Desenvolvimento", "2026-12-01", "EM_ANALISE")]),
        cliente(203, "Esporte Total Comércio LTDA", "Esporte Total", "Jaraguá do Sul", "Igor Ramos", "30 dias",
                pedidos=[pedido("2026-11-14", "Cartão", "3x", ("BET-201", 30), ("BET-202", 30))]),
        cliente(204, "Pé no Chão Calçados ME", "Pé no Chão", "Indaial", "Júlia Torres", "À vista"),
    ],
    "beatriz@example.com": [
        cliente(301, "Sol e Mar Sandálias LTDA", "Sol e Mar", "Florianópolis", "Kátia Lopes", "30/60",
                pedidos=[pedido("2026-09-25", "Pix", "1x", ("DEL-401", 80), ("DEL-403", 120))]),
        cliente(302, "Clássico Masculino LTDA", "Clássico Masculino", "São José", "Lucas Martins", "30/60/90",
                pedidos=[pedido("2026-10-05", "Boleto", "3x", ("ALF-102", 16), ("ALF-104", 8))],
                desenvolvimentos=[desenvolvimento("ALF-103", "Amostra", "2026-11-18", "REPROVADO",
                                                  motivo="Preço acima do público da loja")]),
        cliente(303, "Rua Urbana Streetwear ME", "Rua Urbana", "Palhoça", "Marina Freitas", "28 dias",
                pedidos=[pedido("2026-12-10", "Cartão", "2x", ("BET-204", 40), ("GAM-303", 10))]),
        cliente(304, "Família Calçados LTDA", "Família Calçados", "Tijucas", "Nelson Pires", "30 dias"),
    ],
}


# ---------------------------------------------------------------
# HTTP
# ---------------------------------------------------------------

def chamar(metodo, caminho, corpo=None, token=None):
    """Faz a requisição e devolve (status, json ou None). Não lança erro em 4xx."""
    dados = json.dumps(corpo).encode() if corpo is not None else None
    req = urllib.request.Request(BASE_URL + caminho, data=dados, method=metodo)
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(req, timeout=90) as resp:
            texto = resp.read().decode()
            return resp.status, (json.loads(texto) if texto else None)
    except urllib.error.HTTPError as e:
        texto = e.read().decode()
        try:
            return e.code, json.loads(texto)
        except ValueError:
            return e.code, texto


def exigir(esperado, resposta, contexto):
    status, corpo = resposta
    if status != esperado:
        sys.exit(f"ERRO em {contexto}: esperava {esperado}, veio {status}: {corpo}")
    return corpo


def esperar_api():
    """O Render dorme sem uso: a primeira requisição pode levar quase um minuto."""
    for tentativa in range(10):
        try:
            if chamar("GET", "/actuator/health")[0] == 200:
                return
        except (urllib.error.URLError, TimeoutError):
            pass
        print("  API ainda acordando...")
        time.sleep(10)
    sys.exit("ERRO: a API não respondeu ao /actuator/health")


def entrar(nome, email, senha):
    """Faz login; se o usuário não existe, cadastra antes. Devolve o token."""
    status, corpo = chamar("POST", "/auth/login", {"email": email, "senha": senha})
    if status == 200:
        print(f"  {email}: já existia, login ok")
        return corpo["token"]
    exigir(201, chamar("POST", "/usuarios", {"nome": nome, "email": email, "senha": senha}), f"cadastro de {email}")
    print(f"  {email}: cadastrado")
    return exigir(200, chamar("POST", "/auth/login", {"email": email, "senha": senha}), f"login de {email}")["token"]


# ---------------------------------------------------------------
# Povoamento
# ---------------------------------------------------------------

def carregar_catalogo(token):
    pagina = exigir(200, chamar("GET", "/produtos?size=100", token=token), "listagem de produtos")
    produtos = {p["codigoProduto"]: p for p in pagina["content"]}
    faltando = [c for c in CODIGOS_DO_CATALOGO if c not in produtos]
    if faltando:
        sys.exit(f"ERRO: faltam produtos do catálogo ({', '.join(faltando)}). Rode o catalogo.sql antes.")
    return produtos


def povoar_carteira(token, clientes, produtos, contagem):
    pagina = exigir(200, chamar("GET", "/clientes?size=100", token=token), "listagem de clientes")
    cnpjs_existentes = {c["cnpj"] for c in pagina["content"]}

    for c in clientes:
        dados = c["dados"]
        if dados["cnpj"] in cnpjs_existentes:
            print(f"    {dados['nomeFantasia']}: já existia, pulado")
            contagem["pulados"] += 1
            continue

        cliente_id = exigir(201, chamar("POST", "/clientes", dados, token), f"cliente {dados['nomeFantasia']}")["id"]
        contagem["clientes"] += 1

        for p in c["pedidos"]:
            itens = [{"produtoId": produtos[codigo]["id"], "quantidade": qtd,
                      "valorUnitario": produtos[codigo]["valorVenda"]} for codigo, qtd in p["itens"]]
            corpo = {"clienteId": cliente_id, "dataPedido": p["data"], "condicaoPagamento": p["pagamento"],
                     "parcelas": p["parcelas"], "itens": itens}
            exigir(201, chamar("POST", "/pedidos", corpo, token), f"pedido de {dados['nomeFantasia']}")
            contagem["pedidos"] += 1

        for d in c["desenvolvimentos"]:
            corpo = {"clienteId": cliente_id, "produtoId": produtos[d["codigo"]]["id"], "tipo": d["tipo"],
                     "dataSolicitacao": d["data"], "status": d["status"], "motivoReprovacao": d["motivo"],
                     "virouPedido": False, "valorConvertido": d["valor"], "dataConversao": None}
            dev_id = exigir(201, chamar("POST", "/desenvolvimentos", corpo, token),
                            f"desenvolvimento de {dados['nomeFantasia']}")["id"]
            contagem["desenvolvimentos"] += 1
            if d["valor"] is not None:
                # A API ignora o valorConvertido no cadastro: o valor entra numa edição,
                # que é o fluxo esperado antes de converter em pedido.
                exigir(200, chamar("PUT", f"/desenvolvimentos/{dev_id}", corpo, token),
                       f"valor do desenvolvimento {dev_id}")
            if d["converter"]:
                exigir(201, chamar("POST", f"/desenvolvimentos/{dev_id}/converter-em-pedido", token=token),
                       f"conversão do desenvolvimento {dev_id}")
                contagem["convertidos"] += 1

        print(f"    {dados['nomeFantasia']}: criado com {len(c['pedidos'])} pedido(s) e "
              f"{len(c['desenvolvimentos'])} desenvolvimento(s)")


def main():
    senha_outros = os.environ.get("SENHA_REPRESENTANTES")
    if not senha_outros:
        sys.exit("ERRO: defina SENHA_REPRESENTANTES (senha dos representantes que não são a demo).")

    print(f"API: {BASE_URL}")
    esperar_api()

    print("Usuários")
    tokens = {DEMO["email"]: entrar(DEMO["nome"], DEMO["email"], DEMO["senha"])}
    for rep in OUTROS:
        tokens[rep["email"]] = entrar(rep["nome"], rep["email"], senha_outros)

    produtos = carregar_catalogo(tokens[DEMO["email"]])

    contagem = {"clientes": 0, "pulados": 0, "pedidos": 0, "desenvolvimentos": 0, "convertidos": 0}
    for email, clientes in CARTEIRAS.items():
        print(f"Carteira de {email}")
        povoar_carteira(tokens[email], clientes, produtos, contagem)

    print("Pronto:", ", ".join(f"{v} {k}" for k, v in contagem.items()))


if __name__ == "__main__":
    main()
