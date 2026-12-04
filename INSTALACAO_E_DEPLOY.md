# Astarte Beauty — Instalação, ambiente de desenvolvimento e deploy

Passo a passo para montar o ambiente do zero, criar e popular o banco, configurar as chaves e publicar o
e-commerce **Astarte Beauty** (LES, 2º semestre de 2026 — FATEC).

O sistema tem duas partes, cada uma em um repositório:

| Parte | Repositório | Endereço local |
|---|---|---|
| API (back-end) + scripts do banco | https://github.com/guimri/astartebeautyback | http://localhost:8080 |
| Interface web (front-end) e testes E2E | https://github.com/guimri/astarte-beauty-front | http://localhost:5173 |

Os comandos abaixo são para **Windows (PowerShell)**. Quando o comando for diferente no Linux/macOS (bash), as
duas versões aparecem.

---

## 1. Ferramentas e versões

| Ferramenta | Versão usada no projeto | Observação |
|---|---|---|
| Git | 2.4x ou superior | Para clonar os repositórios |
| JDK (Java) | **21 ou superior** (testado com 21 e 26) | `java -version` deve funcionar no terminal, ou `JAVA_HOME` apontar para o JDK |
| Maven | 3.9 (já vem no projeto, `mvnw`) | Não precisa instalar |
| Spring Boot | 4.1.1 | Baixado pelo Maven |
| Docker Desktop (Docker + Compose v2) | 29.x | Roda o PostgreSQL e, no deploy, a API e o front |
| PostgreSQL | 17 (imagem `postgres:17`) | Não precisa instalar: roda no Docker |
| Node.js | **24.x** (mínimo 20.19 ou 22.12) | Exigência do Vite 8 |
| npm | 11.x | Vem com o Node |
| React / Vite / TypeScript | 19.2 / 8.2 / 6.0 | Instalados pelo `npm install` |
| Recharts | 3.10 | Gráfico da análise de vendas |
| Cypress | 16.1 | Testes automatizados; instalado pelo `npm install` |
| Google Gemini | modelo `gemini-3.5-flash-lite` | IA generativa do chatbot; precisa de uma chave de API gratuita |

Portas usadas: **5432** (PostgreSQL), **8080** (API) e **5173** (front em desenvolvimento). Elas precisam
estar livres.

---

## 2. Obter o código

Clone os dois repositórios **na mesma pasta** (os scripts do banco ficam no repositório do back-end):

```powershell
mkdir astarte
cd astarte
git clone https://github.com/guimri/astartebeautyback.git
git clone https://github.com/guimri/astarte-beauty-front.git
```

Estrutura esperada:

```
astarte/
├── astartebeautyback/
│   ├── beauty/                 ← código da API (Spring Boot), docker-compose.yml e .env.example
│   ├── database/               ← 01_criacao_tabelas.sql e 02_carga_dados.sql
│   └── INSTALACAO_E_DEPLOY.md  ← este arquivo
└── astarte-beauty-front/       ← código do front (React), testes Cypress e .env.example
```

---

## 3. Criar e popular o banco de dados

Abra o Docker Desktop e espere ele iniciar. Depois, a partir da pasta `astarte`:

**3.1. Subir o PostgreSQL**

```powershell
cd astartebeautyback/beauty
docker compose up -d --wait db
```

Isso cria um container com o PostgreSQL 17 em `localhost:5432`, com a base `astarte_beauty`, o usuário
`astarte` e a senha `astarte`. Os dados ficam num volume do Docker e continuam lá quando o container é parado.

**3.2. Criar as tabelas e carregar os dados**

> Rode os scripts **antes de iniciar a API pela primeira vez**. Se a API já subiu com o banco vazio, veja o
> item 3.3.

```powershell
docker compose cp ../database/01_criacao_tabelas.sql db:/tmp/
docker compose cp ../database/02_carga_dados.sql db:/tmp/
docker compose exec db psql -U astarte -d astarte_beauty -v ON_ERROR_STOP=1 -q -f /tmp/01_criacao_tabelas.sql
docker compose exec db psql -U astarte -d astarte_beauty -v ON_ERROR_STOP=1 -q -f /tmp/02_carga_dados.sql
```

Cada `psql` imprime só um `set_config` vazio. Uma mensagem `ERROR` indica problema (veja o item 10).

> **Git Bash no Windows:** ele troca `/tmp/...` por um caminho do Windows e o `psql` não acha o arquivo. Use o
> PowerShell, ou rode antes `export MSYS_NO_PATHCONV=1`.

O que cada script faz:

- `01_criacao_tabelas.sql`: cria as 27 tabelas, chaves e índices.
- `02_carga_dados.sql`: carrega os dados usados na apresentação:
  - tabelas de domínio: grupos de precificação, fornecedores e parâmetros do sistema;
  - usuários internos (administrador e gerente);
  - 9 clientes com endereços, cartões e preferências;
  - 10 produtos com estoque;
  - 6 cupons de troca e promocionais;
  - 56 pedidos de nov/2025 a nov/2026, que alimentam o gráfico de análise;
  - as conversas avaliadas no chatbot e o modelo de recomendação treinado.

Para conferir:

```powershell
docker compose exec db psql -U astarte -d astarte_beauty -c "select count(*) as pedidos from orders"
```

O resultado esperado é `56`.

**3.3. Recriar o banco do zero (se precisar)**

Se a API já tiver subido com o banco vazio (ela cria as tabelas sozinha e os scripts dariam conflito), ou para
voltar aos dados originais:

```powershell
docker compose down -v
docker compose up -d --wait db
```

Depois repita o item 3.2.

> `down -v` **apaga o volume com todos os dados** do banco desse projeto.

<details>
<summary>Alternativa: PostgreSQL instalado na máquina, sem Docker</summary>

Crie o usuário e a base e rode os scripts com o `psql` da instalação:

```sql
CREATE USER astarte WITH PASSWORD 'astarte';
CREATE DATABASE astarte_beauty OWNER astarte;
```

```powershell
psql -U astarte -d astarte_beauty -v ON_ERROR_STOP=1 -f ../database/01_criacao_tabelas.sql
psql -U astarte -d astarte_beauty -v ON_ERROR_STOP=1 -f ../database/02_carga_dados.sql
```

</details>

---

## 4. Configurar variáveis e chaves de API

Nenhuma chave real fica no código. Cada repositório tem um arquivo de exemplo, o `.env.example`. Copie-o para
`.env` (o `.env` está no `.gitignore` e nunca vai para o git) e preencha os valores.

**4.1. API (`astartebeautyback/beauty/.env`)**

```powershell
cd astartebeautyback/beauty
Copy-Item .env.example .env        # bash: cp .env.example .env
```

| Variável | Obrigatória? | O que é |
|---|---|---|
| `GEMINI_API_KEY` | Só para o chatbot | Chave da API do Google Gemini. Crie de graça em https://aistudio.google.com/apikey (conta Google, sem cartão). Sem ela, o resto da loja funciona e o chatbot avisa que está indisponível. |
| `JWT_SECRET` | Em produção | Segredo que assina o token de login (32 caracteres ou mais). Enquanto a linha estiver comentada, vale a chave de desenvolvimento. |
| `CORS_ORIGINS` | Não | Endereço(s) do front liberados na API, separados por vírgula. Padrão: `http://localhost:5173`. |

Como os valores são lidos:

- **API iniciada pelo Maven (item 5):** o Spring lê o `.env` da pasta `beauty`. Uma variável já definida no
  sistema (por exemplo, `setx GEMINI_API_KEY "..."` ou `export GEMINI_API_KEY=...`) tem prioridade sobre o
  `.env`.
- **API no Docker (item 9):** o container recebe **somente** o que está no `.env`. Variáveis do sistema não são
  repassadas, então a chave do Gemini precisa estar preenchida no arquivo.

A conexão com o banco usa `localhost:5432/astarte_beauty`, usuário e senha `astarte`
(`beauty/src/main/resources/application.properties`). Para outro banco, defina `SPRING_DATASOURCE_URL`,
`SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD`.

**4.2. Front (`astarte-beauty-front/.env`)**

Só é necessário se a API **não** estiver em `http://localhost:8080`:

```powershell
cd astarte-beauty-front
Copy-Item .env.example .env        # bash: cp .env.example .env
```

| Variável | O que é |
|---|---|
| `VITE_API_URL` | Endereço da API usado pelo front. Padrão: `http://localhost:8080`. |

---

## 5. Rodar a API (back-end)

```powershell
cd astartebeautyback/beauty
.\mvnw.cmd spring-boot:run          # bash: ./mvnw spring-boot:run
```

Se aparecer `JAVA_HOME is not defined`, aponte para a pasta do JDK só para esse terminal e rode de novo. Por
exemplo: `$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.8.9-hotspot"` (bash:
`export JAVA_HOME=/caminho/do/jdk`).

Na primeira vez, o Maven baixa as dependências, o que leva alguns minutos. A API está pronta quando aparece
`Started AstarteBeautyApiApplication` no terminal. Deixe esse terminal aberto.

| Endereço | O que é |
|---|---|
| http://localhost:8080/swagger-ui.html | Documentação interativa dos endpoints |
| http://localhost:8080/api/produtos | Catálogo; deve devolver 10 produtos em JSON |

Na inicialização, a API confere as tabelas de domínio e os usuários internos e só insere o que faltar. Como a
carga já trouxe esses dados, nada é duplicado.

---

## 6. Rodar o front-end

Em outro terminal:

```powershell
cd astarte-beauty-front
npm install
npm run dev
```

Abra **http://localhost:5173**.

### Acessos

| Perfil | E-mail | Senha |
|---|---|---|
| Administrador | `admin@astarte.com` | `Admin@2026` |
| Gerente de vendas | `gerente@astarte.com` | `Gerente@2026` |
| Clientes da carga (todos com a mesma senha) | `camila.rocha@clientes.astarte.com`, `lucas.ferreira@clientes.astarte.com`, `helena.martins@massa.astarte.com` e os demais listados no cabeçalho de `02_carga_dados.sql` | `SenhaForte@123` |

Novos clientes se cadastram em **Cadastrar** (`/cadastrar`).

---

## 7. Conferência rápida

1. **Loja:** o catálogo mostra 10 produtos.
2. **Cupons:** entre como `camila.rocha@clientes.astarte.com`. Em **Minha Conta**, aparecem os cupons
   `TROCA-CAMILA40` e `PROMO-CAMILA20`.
3. **Chatbot:** com a mesma cliente, abra o chat (botão no canto da tela) e peça "O que você me recomenda?".
   Precisa da `GEMINI_API_KEY`.
4. **Gráfico:** entre como `admin@astarte.com`, abra **Administração → Análise de vendas** e consulte o período
   de **10/11/2025 a 15/03/2026** com todas as categorias. O gráfico mostra uma linha por categoria, mês a mês.

---

## 8. Testes automatizados (Cypress)

Pré-requisitos: banco, API (item 5) e front (item 6) rodando.

```powershell
cd astarte-beauty-front
npx cypress run                                    # todos os cenários, sem abrir janela
npx cypress run --spec "cypress/e2e/vendas/**"     # uma pasta
npm run cypress:open                               # modo interativo, com o navegador visível
```

| Pasta | O que cobre |
|---|---|
| `cypress/e2e/clientes/` | Cadastro, consulta, alteração, inativação e exclusão de clientes |
| `cypress/e2e/vendas/` | Carrinho, compra, cupons, múltiplos cartões e requisitos não funcionais |
| `cypress/e2e/posvenda/` | Bloqueio do carrinho, validação do pagamento, entrega e trocas |
| `cypress/e2e/analise/` | Gráfico de análise de vendas |

Observações:

- Os testes cadastram clientes, produtos e pedidos próprios na mesma base. Para voltar aos dados da carga,
  recrie o banco (item 3.3).
- Algumas preparações de cenário acessam o PostgreSQL diretamente (`localhost:5432`, usuário `astarte`), pelas
  tasks do `cypress.config.ts`.
- A validação simulada do pagamento leva cerca de 15 segundos por pedido, então a suíte completa demora alguns
  minutos.

---

## 9. Publicar a aplicação (deploy)

O deploy usa Docker em um servidor (máquina virtual na nuvem ou um computador da rede) com Docker e Git
instalados. A API e o banco sobem com o Docker Compose do back-end. O front é compilado e servido por um
container nginx.

Nos exemplos, `SERVIDOR` é o endereço público do servidor (IP ou domínio).

**9.1. Banco e API**

```bash
git clone https://github.com/guimri/astartebeautyback.git
git clone https://github.com/guimri/astarte-beauty-front.git
cd astartebeautyback/beauty
cp .env.example .env
```

Edite o `.env`:

```
GEMINI_API_KEY=<sua chave>
JWT_SECRET=<texto longo e aleatório>
CORS_ORIGINS=http://SERVIDOR
```

Suba o banco, carregue os dados (o mesmo item 3.2) e só então suba a API:

```bash
docker compose up -d --wait db
docker compose cp ../database/01_criacao_tabelas.sql db:/tmp/
docker compose cp ../database/02_carga_dados.sql db:/tmp/
docker compose exec db psql -U astarte -d astarte_beauty -v ON_ERROR_STOP=1 -q -f /tmp/01_criacao_tabelas.sql
docker compose exec db psql -U astarte -d astarte_beauty -v ON_ERROR_STOP=1 -q -f /tmp/02_carga_dados.sql
docker compose up -d --build api
```

A imagem da API é construída pelo `beauty/Dockerfile`: o Maven compila o jar e a imagem final roda só com o
JRE 21. A API fica em `http://SERVIDOR:8080`.

**9.2. Front**

```bash
cd ../../astarte-beauty-front
docker build --build-arg VITE_API_URL=http://SERVIDOR:8080 -t astarte-front .
docker run -d --name astarte-front --restart unless-stopped -p 80:80 astarte-front
```

O `Dockerfile` do front faz o build de produção (`npm run build`), gravando o endereço da API, e copia os
arquivos para um nginx. O `nginx.conf` devolve o `index.html` para as rotas do React Router. A loja fica em
`http://SERVIDOR`.

> Sem Docker para o front: rode `npm run build` com o `.env` apontando para a API e publique a pasta `dist/` em
> qualquer hospedagem de site estático (nginx, Apache, Netlify, Vercel...). Configure a hospedagem para devolver
> o `index.html` nas rotas que não forem arquivos.

**9.3. Atualizar uma versão publicada**

```bash
git pull
# back-end, na pasta astartebeautyback/beauty:
docker compose up -d --build api
# front-end, na pasta astarte-beauty-front:
docker build --build-arg VITE_API_URL=http://SERVIDOR:8080 -t astarte-front .
docker rm -f astarte-front
docker run -d --name astarte-front --restart unless-stopped -p 80:80 astarte-front
```

Os dados do banco ficam no volume do Docker e não se perdem ao atualizar.

**9.4. Antes de abrir o sistema ao público**

- Use um `JWT_SECRET` próprio.
- Troque a senha do banco (no `docker-compose.yml` e em `SPRING_DATASOURCE_PASSWORD`).
- Use HTTPS (por exemplo, com um proxy reverso).
- Revise a segurança das rotas `/api/clientes/**`. Hoje elas são liberadas sem login porque os testes
  automatizados preparam os dados por elas (ver o README do back-end).

---

## 10. Problemas comuns

| Sintoma | Causa e solução |
|---|---|
| `Port 8080 already in use` ao iniciar a API | Outra API está rodando (por exemplo, o container `api` do Compose). Pare com `docker compose stop api` ou feche o outro processo. |
| `port is already allocated` / porta 5432 ocupada | Há outro PostgreSQL na máquina. Pare-o ou mude a porta no `docker-compose.yml` e no `SPRING_DATASOURCE_URL`. |
| `duplicate key` ao rodar `02_carga_dados.sql` | A API já subiu antes e criou dados. Recrie o banco (item 3.3) e rode os scripts antes de iniciar a API. |
| `JAVA_HOME is not defined` / `java` não encontrado | Instale um JDK 21+ e defina `JAVA_HOME` (ou abra o projeto no IntelliJ, que usa o próprio JDK). |
| Chatbot responde que está indisponível | `GEMINI_API_KEY` ausente ou inválida no `.env`, ou o limite do plano gratuito foi atingido. Confira a chave e reinicie a API. |
| Tela de login dá erro de rede / CORS | O endereço do front não está em `CORS_ORIGINS`, ou o `VITE_API_URL` do front não aponta para a API. |
| Pedido fica "EM PROCESSAMENTO" | É o comportamento esperado por ~15 s: a operadora de cartão é simulada. Cartões com final `0002` são sempre recusados. |
| `npm install` falha com versão do Node | Atualize o Node para 22.12+ ou 24.x. |
