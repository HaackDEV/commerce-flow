# Coleção Bruno do CommerceFlow

Requisições prontas para testar a API com o [Bruno](https://www.usebruno.com), um cliente HTTP open source (como o Postman) que salva cada requisição como um arquivo de texto aqui no repositório.

## Como usar

1. Instale o Bruno e clique em **Open Collection**, escolhendo esta pasta (`bruno/`).
2. No canto superior direito, escolha o ambiente:
   - **producao**: a API no Render (`https://commerce-flow-kdbb.onrender.com`)
   - **local**: a API rodando na sua máquina (`http://localhost:8080`)
3. Em **Environment Settings**, preencha `email` e `senha`. São variáveis secretas: o valor fica só no seu PC e **nunca** é gravado nestes arquivos.
4. Rode **02 Auth / Login**. O script da requisição guarda o token na variável `token`.
5. Pronto: as outras requisições herdam esse token (Bearer) da configuração da coleção.

Sem conta? Rode **02 Auth / Cadastrar usuario** antes do login.

Para rodar tudo de uma vez: clique com o botão direito na coleção → **Run**. Cada requisição tem asserts (status esperado, formato da resposta) e o Bruno mostra o que passou e o que falhou.

## Estrutura

```
bruno/
├── bruno.json                 # identifica a pasta como coleção
├── collection.bru             # auth Bearer {{token}} herdado por todas as requisições
├── environments/
│   ├── producao.bru           # baseUrl do Render + nomes das variáveis secretas
│   └── local.bru              # baseUrl local
├── 01 Saude/                  # health check (público)
├── 02 Auth/                   # cadastro e login (o login salva o token)
├── 03 Listagens/              # as 5 listagens paginadas
└── 04 Erros esperados/        # 401, 400 e 422: documentam o contrato de erro da API
```

## Versionamento

- Mudou um endpoint? Atualize o `.bru` correspondente **no mesmo PR** do código. O diff mostra a mudança da requisição junto com a mudança da API.
- Nunca coloque credenciais nos arquivos: use `vars:secret` no ambiente.
- O token também não vai para o Git: é uma variável de execução, criada pelo script do login e perdida ao fechar o Bruno.
