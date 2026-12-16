# CommerceFlow — Sistema de Gestão Comercial

[![CI](https://github.com/HaackDEV/commerce-flow/actions/workflows/ci.yml/badge.svg)](https://github.com/HaackDEV/commerce-flow/actions/workflows/ci.yml)
![Java](https://img.shields.io/badge/Java-25-orange?style=for-the-badge&logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.0.3-green?style=for-the-badge&logo=springboot)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-blue?style=for-the-badge&logo=postgresql)
![Docker](https://img.shields.io/badge/Docker-Compose-blue?style=for-the-badge&logo=docker)
![Render](https://img.shields.io/badge/Deploy-Render-46E3B7?style=for-the-badge&logo=render)

> API REST para gestão comercial de representantes autônomos — controle de fornecedores, clientes, produtos, amostras e pedidos com conversão automática de desenvolvimento em pedido.

**🌐 [Swagger UI — Live Demo](https://commerce-flow-kdbb.onrender.com/swagger-ui/index.html)**

**🔑 Conta de demonstração:** `demo@example.com` / `demo1234`. É um representante com 6 clientes, pedidos e desenvolvimentos. Faça login em `POST /auth/login`, clique em **Authorize** e cole o token. Ele só enxerga a própria carteira: os clientes de outros representantes respondem 404.

> A primeira requisição pode levar até um minuto: no plano gratuito, o Render desliga a API quando ela fica sem uso.

---

## 💡 Problema que resolve

Representantes comerciais autônomos gerenciam amostras, pilotagens e pedidos de forma manual — planilhas, cadernos e WhatsApp. O **CommerceFlow** centraliza esse fluxo em uma API, automatizando desde o cadastro de amostras até a emissão de pedidos com cálculo automático de totais.

---

## 🚀 Funcionalidades

- **Fornecedores** — Cadastro e vínculo com produtos
- **Clientes** — Dados de faturamento, contato e condições comerciais
- **Produtos** — Catálogo com preço de custo, venda e materiais
- **Desenvolvimentos** — Acompanhamento de amostras e pilotagens
- **Pedidos** — Emissão com cálculo automático de totais
- **Conversão automática** — Desenvolvimento → Pedido com um endpoint (retorna `201 Created + Location`)
- **Listagens paginadas** — `?page=0&size=20&sort=nomeFantasia,desc` (padrão: 20 por página, máximo 100, ordem por `id`)
- **Busca nas listagens** — filtros opcionais que combinam entre si e com a paginação

| Listagem | Filtros |
|---|---|
| `GET /clientes` | `busca` (razão social, nome fantasia ou CNPJ), `cidade` |
| `GET /pedidos` | `clienteId`, `dataInicio`, `dataFim` |
| `GET /desenvolvimentos` | `clienteId`, `status` (`EM_ANALISE`, `APROVADO`, `REPROVADO`), `dataInicio`, `dataFim` |
| `GET /produtos` | `busca` (código ou descrição), `fornecedorId` |

Exemplo: `GET /clientes?busca=calcados&cidade=blumenau&size=10`.

- O texto ignora maiúsculas e acentos: `calcados` acha "Calçados".
- O CNPJ ignora a pontuação: `12.345.678/0001-90` e `12345678` acham o mesmo cliente.
- As datas vão no formato `AAAA-MM-DD` e incluem o próprio dia. Valor inválido responde **422** dizendo qual campo.
- O filtro só procura dentro da carteira de quem está logado: filtrar pelo cliente de outro representante devolve lista vazia.

---

## 🛠️ Stack & Decisões Técnicas

| Camada | Tecnologia | Por que escolhi? (Decisão Técnica) |
|---|---|---|
| **Linguagem** | Java 25 | Uso de features modernas (Records, Pattern Matching) para código limpo e conciso. |
| **Framework** | Spring Boot 4.0.3 | Ecossistema maduro, produtividade e injeção de dependências robusta. |
| **Persistência** | Spring Data JPA + Hibernate 7 | Abstração eficiente para acesso a dados e mapeamento objeto-relacional (ORM). |
| **Banco** | PostgreSQL 17 (Supabase) | Integridade referencial, robustez e suporte avançado para dados complexos. |
| **Migrações** | Flyway | Schema versionado em arquivos SQL no repositório; o Hibernate só valida (`ddl-auto=validate`) e nunca altera o banco sozinho. |
| **Segurança** | Spring Security + JWT (jjwt) | Autenticação *stateless*: a API não guarda sessão, cada requisição traz seu token assinado (HS256). Senhas com hash BCrypt. |
| **Validação** | Jakarta Bean Validation | Garantia de integridade dos dados na entrada da API (*Fail-fast validation*). |
| **Mapeamento** | MapStruct 1.6 | Conversão de DTOs em tempo de compilação, garantindo alta performance e segurança de tipos (*type-safety*). |
| **Documentação** | Springdoc OpenAPI 3 (Swagger UI) | Contrato de API vivo e interativo, facilitando a integração para clientes/front-end. |
| **Containers** | Docker + Docker Compose | Padronização de ambiente (o código funciona em qualquer máquina) e onboarding rápido. |
| **Deploy** | Render (Dockerfile multi-stage) | Deploy automático a cada merge na `main`, **só depois do CI passar**; o health check em `/actuator/health` mantém a versão anterior no ar se a nova não subir. Imagem Docker multi-stage, mais leve. |
| **Testes** | JUnit 5 + Mockito + MockMvc | Testes unitários das regras de negócio, testes da camada web e testes de integração da segurança com H2. |
| **CI** | GitHub Actions | Build e todos os testes rodam a cada push e Pull Request; nada entra na `main` com teste quebrado. |

---

## 🏛️ Arquitetura & Boas Práticas

Para garantir um código escalável e de fácil manutenção, o projeto segue o fluxo:
```
Resource (Controller) → Service → Repository → Entity
```

- **Princípios SOLID** — Responsabilidades estritamente segregadas por camada, facilitando testes e evolução.
- **DTOs com Java Records** — Isolamento total entre o contrato da API e o modelo do banco de dados, garantindo imutabilidade.
- **Constructor Injection** — Evita problemas de testes e acoplamento gerados pelo uso de `@Autowired` em propriedades (*Field Injection*).
- **Rich Domain Model** — Regras de negócio essenciais são encapsuladas nas próprias entidades, evitando o antipattern de *Anemic Domain Model*.
- **Global Exception Handler (`@ControllerAdvice`)** — Padronização de erros da API com respostas HTTP semânticas (400, 401, 404, 422, 500) e tratadas de forma centralizada, sempre no mesmo formato JSON.
- **Idempotência no Seed** — O `DataSeedConfig` garante que a população de dados inicial (cargos, configurações) seja segura e não cause duplicações em novos deploys.

---

## 🔐 Segurança e autenticação

Todas as rotas da API exigem um **token JWT**, exceto as públicas: cadastro (`POST /usuarios`), login (`POST /auth/login`), Swagger, `/actuator/health` e a raiz `/` (que redireciona para o Swagger).

```
1. POST /usuarios      {"nome", "email", "senha"}   → 201 (senha salva com hash BCrypt)
2. POST /auth/login    {"email", "senha"}           → 200 {"token": "eyJ..."}
3. GET  /clientes      Authorization: Bearer eyJ... → 200
```

O token é validado a cada requisição pelo `JwtAuthFilter` (assinatura, expiração e se o usuário ainda existe). Respostas de erro:

| Situação | Status | Mensagem |
|---|---|---|
| Rota protegida sem token, ou com token inválido/expirado | **401** | `Token ausente, inválido ou expirado` |
| Login com email ou senha errados | **401** | `Email ou senha inválidos` (a mesma nos dois casos, para não revelar quais emails existem) |
| Logado, mas o perfil não permite (ex.: REPRESENTANTE apagando) | **403** | `Seu perfil não tem permissão para esta operação` |
| Body inválido (Bean Validation) | **422** | Lista de campos em `errors[]` |

No Swagger: faça login, copie o token e use o botão **Authorize**.

Para saber quem está logado, use `GET /usuarios/me`. Ele devolve `id`, `nome`, `email` e `perfil` (`REPRESENTANTE` ou `ADMIN`), e o front usa para decidir o que mostrar.

Cada endpoint no Swagger mostra os erros que pode devolver (401, 403, 404, 422, 400) com o formato do corpo. Essas respostas vêm de uma regra central (`OpenApiErrorResponsesConfig`), e um teste chama todos os endpoints para garantir que o Swagger não fica desatualizado em relação às regras de segurança.

### Perfis de acesso (roles)

Todo cadastro entra como **REPRESENTANTE**. O que cada perfil pode fazer:

| Operação | REPRESENTANTE | ADMIN |
|---|---|---|
| Ver clientes, pedidos e desenvolvimentos | Só da carteira dele | Todos |
| Ver fornecedores e produtos (catálogo) | ✅ | ✅ |
| Criar e editar clientes, desenvolvimentos e pedidos | ✅ (na carteira dele) | ✅ |
| Criar e editar fornecedores e produtos (catálogo) | ❌ | ✅ |
| Transferir um cliente para outro representante | ❌ | ✅ |
| Listar os usuários (`GET /usuarios`) | ❌ | ✅ |
| Apagar qualquer registro | ❌ | ✅ |

Sem permissão, a API responde **403** `Seu perfil não tem permissão para esta operação`. As regras ficam centralizadas no `WebSecurityConfig`.

Não existe endpoint para virar ADMIN, de propósito. O primeiro admin é promovido direto no banco por quem tem acesso a ele:

```sql
update tb_usuario set role = 'ROLE_ADMIN' where email = 'email-do-usuario';
```

Vale na hora, sem precisar logar de novo: o `JwtAuthFilter` busca o usuário (e o perfil) no banco a cada requisição; o token só carrega o email.

### Carteira de cada representante

Cada cliente pertence a um representante: quem o cadastrou. Pedidos e desenvolvimentos seguem o dono do cliente, sem coluna própria.

- O representante só vê e edita os clientes dele (e os pedidos e desenvolvimentos desses clientes).
- Pedir um dado de outro representante responde **404**, como se ele não existisse. É o que o GitHub faz com repositório privado: um 403 confirmaria que o id existe.
- O ADMIN vê tudo e passa um cliente para outro representante com `PUT /clientes/{id}/representante`.

O filtro fica nos services (`buscarVisivel`), e o `IsolamentoPorRepresentanteTest` cobre os casos com dois representantes reais.

---

## 🗄️ Banco de dados e migrações

O schema é versionado com **Flyway**, em `src/main/resources/db/migration`:

- `V1__schema_inicial.sql` cria todas as tabelas. Num banco vazio ela roda no primeiro start; no banco de produção, que já existia, o Flyway apenas registrou a versão 1 como *baseline*.
- `V2__representante_do_cliente.sql` dá um dono a cada cliente. Os clientes que já existiam vão para o ADMIN mais antigo. Se houver clientes e nenhum ADMIN, a migration falha inteira e o deploy não sobe (a versão anterior segue no ar).
- Toda mudança de schema entra como um novo arquivo (`V2__...sql`, `V3__...sql`), nunca editando um já aplicado.
- O Hibernate roda com `ddl-auto=validate`: se as entidades não baterem com o banco, a aplicação não sobe, em vez de alterar o banco por conta própria.

---

## 🌱 Dados de demonstração

Os dados de produção são fictícios e criados em dois passos, em `scripts/povoar/`:

1. `catalogo.sql`: fornecedores e produtos, rodado no banco. Criar catálogo é só do ADMIN, e o script não usa a senha do ADMIN.
2. `povoar.py`: representantes, clientes, pedidos e desenvolvimentos, criados **pela própria API**. Assim o valor total é calculado pelo sistema e cada cliente nasce na carteira de quem fez login.

```bash
SENHA_REPRESENTANTES='...' python3 scripts/povoar/povoar.py                                  # produção
BASE_URL=http://localhost:8080 SENHA_REPRESENTANTES='...' python3 scripts/povoar/povoar.py   # local
```

Os dois podem rodar de novo: o que já existe é pulado. Os CNPJs têm o dígito verificador errado de propósito, para nunca coincidirem com empresas reais.

---

## ⚙️ Como rodar localmente

**Pré-requisitos:** Docker e Java 25

```bash
# 1. Clone o repositório
git clone https://github.com/HaackDEV/commerce-flow.git
cd commerce-flow

# 2. Configure as variáveis de ambiente
cp .env.example .env
# Edite o .env com seus valores (DB_URL, DB_USER, DB_PASS, JWT_SECRET)

# 3. Suba o banco
docker compose up -d

# 4. Rode a aplicação (o Flyway cria as tabelas no primeiro start)
./mvnw spring-boot:run        # Linux/macOS
mvnw.cmd spring-boot:run      # Windows

# 5. Acesse o Swagger
http://localhost:8080/swagger-ui.html
```

---

## 🧪 Testes

```bash
./mvnw verify
```

**201 testes**, rodando a cada push e Pull Request no [GitHub Actions](https://github.com/HaackDEV/commerce-flow/actions/workflows/ci.yml):

- **Services** — regras de negócio com Mockito (incluindo senha com hash e role padrão no cadastro).
- **Controllers** — `@WebMvcTest` com MockMvc: status, JSON de resposta e **422** para body inválido em todos os endpoints com `@Valid`.
- **JWT** — geração e validação de token; rejeita token expirado, malformado ou assinado com outra chave.
- **Busca (integração)** — `BuscaNasListagensTest` confere acentos, CNPJ com pontuação, períodos, status e a carteira junto com os filtros.
- **Segurança (integração)** — `SecurityRulesTest` sobe a aplicação com os filtros reais e H2: rotas públicas, **401** sem token e o fluxo completo cadastro → login → rota protegida.
- **Banco** — o H2 dos testes é criado pela própria migração do Flyway, então o CI quebra se migração e entidades saírem de sincronia.

---

## 📖 Documentação adicional

- [📌 Roadmap do projeto (COMMERCEFLOW.md)](docs/COMMERCEFLOW.md)
- [🔍 Revisão técnica (backend_review.md)](docs/backend_review.md)
