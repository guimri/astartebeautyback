# Astarte Beauty — API (back-end)

API REST do e-commerce de produtos de beleza **Astarte Beauty**, desenvolvido para a disciplina **Laboratório de Engenharia de Software (LES), 2º semestre de 2026 — FATEC**.

Aqui ficam os dados e as regras de negócio. A interface web (loja e administração) está em [astarte-beauty-front](https://github.com/guimri/astarte-beauty-front).

## Tecnologias

- Java 21 + Spring Boot 4.1 (Web MVC, Data JPA/Hibernate, Security, Validation)
- PostgreSQL 17 (via Docker Compose)
- JWT (jjwt 0.12) para autenticação
- springdoc-openapi (Swagger UI)
- Lombok
- Google Gemini (IA generativa do chatbot)
- Maven Wrapper (`mvnw`)

## Como funciona

### Camadas

O código fica em `beauty/src/main/java/com/astarte/beauty/`:

| Pacote | Papel |
|---|---|
| `controller/` | Endpoints REST |
| `dto/` | Objetos de requisição e resposta, por domínio, com Bean Validation |
| `service/` | Regras de negócio (cadastros, carrinho, checkout, pagamento, trocas, análise, chatbot, recomendação) |
| `model/` | Entidades JPA e enums |
| `repository/` | Repositórios Spring Data, specifications de filtro e consultas de agregação |
| `mapper/` | Conversão entidade → DTO |
| `security/` | Spring Security: filtro JWT, perfis, CORS e usuário atual |
| `config/` | Carga inicial de domínio e configuração do OpenAPI |
| `exception/` | Tratamento global de erros, com respostas em JSON |
| `validation/` | Política de senha forte |

### Banco de dados

As tabelas são criadas e atualizadas pelo Hibernate (`spring.jpa.hibernate.ddl-auto=update`), sem scripts de migração. Na inicialização, o `DomainDataLoader` carrega o que ainda não existir:

- grupos de precificação (Essencial, Premium, Perfumaria, Promocional) e fornecedores
- usuários internos (administrador e gerente de vendas)
- parâmetros do sistema e índices usados pela análise de vendas

### Perfis e segurança

O login (`POST /api/auth/login`) devolve um token JWT, válido por 120 minutos, que vai no cabeçalho `Authorization: Bearer <token>`. Os perfis são:

| Perfil | Acesso |
|---|---|
| `CLIENTE` | Loja, Minha Conta, carrinho, pedidos, trocas e chatbot (`/api/chat/**`) |
| `GERENTE` | Administração (`/api/admin/**`), exceto a análise de vendas |
| `ADMINISTRADOR` | Toda a administração, inclusive `/api/admin/analise/**` |

O catálogo (`GET /api/produtos/**`) e o Swagger são públicos. O CORS libera `http://localhost:5173`, onde roda o front.

> **Atenção:** `/api/clientes/**` está liberado sem autenticação (`permitAll`) de forma temporária, para os testes automatizados. Isso precisa ser revisto antes de qualquer uso real.

### Tarefas agendadas

| Tarefa | Intervalo | O que faz |
|---|---|---|
| `ProcessadorPagamentos` | 5 s | Aprova ou reprova os pedidos EM PROCESSAMENTO depois de ~15 s (operadora simulada; cartões com final `0002` são sempre recusados) |
| `ExpiracaoCarrinhos` | 30 s | Avisa o cliente antes de o bloqueio dos itens expirar e libera para outros clientes os itens cujo bloqueio expirou |
| `RecomendacaoService` | 60 s | Retreina o modelo de recomendação quando há vendas, preferências ou produtos novos |

### Chatbot e recomendação

- **Modelo próprio** (`ModeloFatoracao`, `RecomendacaoService`): fatoração de matrizes treinada com compras, preferências e avaliações do chatbot. Cada treino gera uma versão em `modelos_recomendacao`. O modelo também é retreinado na hora quando o cliente avalia uma resposta, e o administrador pode treinar manualmente.
- **IA generativa** (`ChatbotService`, `GeminiClient`): o Gemini redige a resposta a partir do catálogo, do histórico do cliente e do ranking do modelo. Antes de responder, avalia se o pedido envolve risco e, nesse caso, devolve um alerta de segurança e uma alternativa segura. Se o modelo principal estiver sobrecarregado, usa os modelos de reserva.

Todas as inserções e alterações ficam registradas no log de transações (`GET /api/admin/logs`).

## Como rodar

### Pré-requisitos

- JDK 21 ou superior (o `pom.xml` declara o Lombok como annotation processor, então a build funciona também em JDK 23+)
- Docker (para o PostgreSQL)
- Chave da API do Gemini, só para o chatbot: crie uma em https://aistudio.google.com/apikey

### 1. Subir o banco

```bash
cd beauty
docker compose up -d db
```

Isso sobe o PostgreSQL 17 em `localhost:5432` (base `astarte_beauty`, usuário e senha `astarte`), com os dados num volume do Docker.

### 2. Configurar a chave do Gemini (opcional)

A chave vem da variável de ambiente `GEMINI_API_KEY` e nunca deve ser escrita no `application.properties`. Sem ela, a API funciona normalmente, mas o chatbot fica indisponível.

```powershell
# PowerShell, só para a sessão atual
$env:GEMINI_API_KEY = "sua-chave"
# ou de forma permanente (abra um novo terminal depois)
setx GEMINI_API_KEY "sua-chave"
```

```bash
# bash
export GEMINI_API_KEY="sua-chave"
```

### 3. Rodar a API

```bash
cd beauty
./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
```

A API sobe em **http://localhost:8080**. A primeira execução baixa as dependências do Maven. Também é possível abrir a pasta no IntelliJ e rodar `AstarteBeautyApiApplication`.

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI (JSON): http://localhost:8080/v3/api-docs

### Alternativa: tudo no Docker

```bash
cd beauty
docker compose up -d --build
```

Sobe o banco e a API (imagem construída pelo `Dockerfile`). Nesse modo, a `GEMINI_API_KEY` não é repassada ao container, então o chatbot fica indisponível. Para desenvolver, prefira subir só o serviço `db` e rodar a API pelo Maven. Se o container `api` estiver ocupando a porta 8080, pare-o com `docker compose stop api`.

### Acessos iniciais

| Perfil | E-mail | Senha |
|---|---|---|
| Administrador | `admin@astarte.com` | `Admin@2026` |
| Gerente de vendas | `gerente@astarte.com` | `Gerente@2026` |

Clientes se cadastram pelo front (`/cadastrar`) ou por `POST /api/clientes`. O front tem scripts que populam a base com vendas e clientes de demonstração (`npm run massa:analise` e `npm run massa:chatbot`).

## Configuração

Principais propriedades de `beauty/src/main/resources/application.properties`:

| Propriedade | Padrão | Descrição |
|---|---|---|
| `spring.datasource.*` | `localhost:5432/astarte_beauty`, `astarte`/`astarte` | Conexão com o PostgreSQL |
| `astarte.jwt.secret` | chave de desenvolvimento | Chave de assinatura do JWT (**troque em produção**) |
| `astarte.jwt.expiration-minutes` | `120` | Validade do token |
| `astarte.pagamento.atraso-validacao-segundos` | `15` | Tempo até a operadora simulada responder |
| `astarte.operadora.finais-recusados` | `0002` | Finais de cartão sempre recusados |
| `astarte.carrinho.intervalo-expiracao-ms` | `30000` | Verificação dos bloqueios do carrinho |
| `astarte.gemini.api-key` | `${GEMINI_API_KEY}` | Chave do Gemini (variável de ambiente) |
| `astarte.gemini.modelo` / `modelo-reserva` | `gemini-3.5-flash-lite` / reservas | Modelos do chatbot, em ordem de uso |
| `astarte.recomendacao.intervalo-verificacao-ms` | `60000` | Verificação para retreinar o modelo |

O prazo de bloqueio do carrinho e outros parâmetros de negócio ficam no banco e são alterados pela tela de parâmetros da administração (`/api/admin/parametros`).

## Principais endpoints

A lista completa, com os formatos, está no Swagger.

| Recurso | Rotas |
|---|---|
| Autenticação | `POST /api/auth/login`, `GET /api/auth/me` |
| Clientes | `/api/clientes` (CRUD, senha, inativação) e, por cliente, `/enderecos`, `/cartoes`, `/preferencias`, `/notificacoes`, `/cupons` |
| Catálogo | `GET /api/produtos`, `GET /api/produtos/{id}` |
| Carrinho e compra | `/api/clientes/{id}/carrinho`, `/frete`, `/pedidos`, `/pedidos/{pedidoId}/trocas` |
| Chatbot | `POST /api/chat/mensagens`, `PATCH /api/chat/interacoes/{id}/avaliacao` |
| Administração | `/api/admin/produtos`, `/estoque`, `/pedidos`, `/trocas`, `/parametros`, `/logs` |
| Análise de vendas | `GET /api/admin/analise/vendas`, `GET /api/admin/analise/categorias` |
| Recomendação | `/api/admin/recomendacao/modelos`, `/modelos/treinar`, `/avaliacoes`, `/clientes` |
| Domínio | `GET /api/admin/grupos-precificacao`, `GET /api/admin/fornecedores` |

## Testes

```bash
cd beauty
./mvnw test
```

Aqui há apenas o teste de carga do contexto do Spring. Os testes de ponta a ponta (Cypress) ficam no repositório do front e exigem esta API e o banco rodando.
