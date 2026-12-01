# 02 — Ambiente de desenvolvimento local

Este guia deixa o sistema rodando no seu computador, com banco local, backend e frontend. Ele vale para Windows (PowerShell) e Linux/macOS.

## Pré-requisitos

| Ferramenta | Versão | Para quê |
|---|---|---|
| JDK | 21 | Compilar e rodar o backend |
| Maven | 3.9 ou superior | Build do backend (`mvn`) |
| Node.js | 18 ou superior (LTS recomendado) | Rodar e compilar o frontend |
| npm | junto com o Node | Dependências do frontend |
| PostgreSQL | 14 ou superior, **com ICU** | Banco de dados |
| Git | qualquer | Controle de versão (ver [17](17-como-contribuir.md)) |

Uma IDE ajuda: IntelliJ IDEA para o backend (já há uma pasta `.idea` no projeto) e VS Code para o frontend.

## 1. Banco de dados

Crie um usuário e um banco vazios. O Flyway cria todas as tabelas na primeira execução do backend.

```sql
-- conectado como superusuário (ex.: psql -U postgres)
CREATE USER manutencao WITH PASSWORD 'dev';
CREATE DATABASE manutencao OWNER manutencao;
```

Os valores `manutencao` / `manutencao` / `dev` são os padrões do perfil local. Se usar outros, defina as variáveis `DB_URL`, `DB_USER` e `DB_PASSWORD` (ver [03-configuracao.md](03-configuracao.md)).

> Se preferir Docker:
> `docker run -d --name pg-manutencao -e POSTGRES_DB=manutencao -e POSTGRES_USER=manutencao -e POSTGRES_PASSWORD=dev -p 5432:5432 postgres:16`
> A imagem oficial já tem ICU.

## 2. Backend

O backend não sobe sem um administrador. Na **primeira** execução com o banco vazio, informe as credenciais do admin inicial (a senha precisa ter 8 ou mais caracteres, com letra e número):

PowerShell:
```powershell
cd manutencao-backend
$env:APP_ADMIN_INICIAL_EMAIL = "admin@local.test"
$env:APP_ADMIN_INICIAL_SENHA = "Admin1234"
mvn spring-boot:run
```

Bash:
```bash
cd manutencao-backend
APP_ADMIN_INICIAL_EMAIL=admin@local.test APP_ADMIN_INICIAL_SENHA=Admin1234 mvn spring-boot:run
```

O que acontece:

- O `spring-boot-maven-plugin` ativa automaticamente o perfil **`local`** (configurado no `pom.xml`). Esse perfil fornece a senha `dev` do banco e uma chave JWT só para desenvolvimento.
- O Flyway aplica as migrações `V1` a `V17`.
- O `AdminSeed` cria a conta "Administrador" com o e-mail e a senha informados, se ainda não houver admin ativo.
- A API sobe em `http://localhost:8080`.

Nas execuções seguintes as variáveis do admin não são mais necessárias.

### Rodando pelo IntelliJ (botão Run)

O perfil `local` só é ativado sozinho pelo `mvn spring-boot:run`. Ao rodar a classe `ManutencaoApplication` pelo IntelliJ, o log mostra `No active profile set, falling back to 1 default profile: "default"` e a aplicação para com `Could not resolve placeholder 'JWT_SECRET'`. Para corrigir, uma vez só:

1. **Run → Edit Configurations…** e selecione a configuração `ManutencaoApplication`.
2. Se ela for do tipo **Spring Boot** (IntelliJ Ultimate): preencha **Active profiles** com `local`.
3. Se for do tipo **Application**: em **Modify options → Add VM options**, informe `-Dspring.profiles.active=local`. Ou, em **Environment variables**, `SPRING_PROFILES_ACTIVE=local`.
4. No primeiro uso com banco vazio, acrescente também em **Environment variables**: `APP_ADMIN_INICIAL_EMAIL=admin@local.test;APP_ADMIN_INICIAL_SENHA=Admin1234`.

O log deve passar a mostrar `The following 1 profile is active: "local"`.

**Conferência rápida:**

```bash
curl http://localhost:8080/actuator/health
# {"status":"UP"}

curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@local.test","senha":"Admin1234"}'
# {"token":"eyJ...","nome":"Administrador","perfil":"ADMIN","trocaSenhaObrigatoria":false}
```

## 3. Frontend

```bash
cd dashboard-web
npm install
npm run dev
```

O Vite sobe em **`http://localhost:3000`** (definido em `vite.config.js`; o README antigo dizia 5173, o que está desatualizado). Toda chamada a `/api/...` é encaminhada para `http://localhost:8080` pelo proxy do Vite, então não há problema de CORS em desenvolvimento.

> Use **npm** (`package-lock.json`). Para instalar exatamente as versões registradas, prefira `npm ci`.

## 4. Primeiro uso

1. Abra `http://localhost:3000` e entre com o admin.
2. Em **Setores**, confira se a lista de setores importada pelas migrações aparece.
3. Em **Usuários**, crie um Atendente e um Técnico.
4. Saia e, na tela de login, use **Criar conta** para cadastrar um Solicitante.
5. Entre como admin e aprove o cadastro em **Aprovação de cadastros**.
6. Entre como Solicitante e abra uma OS. Siga o roteiro completo de teste manual em [11-testes.md](11-testes.md).

## 5. Rodar os testes

```bash
cd manutencao-backend && mvn test        # testes unitários, não precisam de banco
cd dashboard-web && npm test             # teste do service worker (PWA)
cd dashboard-web && npm run build        # confere se o frontend compila
```

## Problemas comuns

Ver [19-solucao-de-problemas.md](19-solucao-de-problemas.md). Os mais frequentes no primeiro uso:

- `Configure APP_ADMIN_INICIAL_EMAIL e APP_ADMIN_INICIAL_SENHA.` → faltou definir o admin inicial no banco vazio.
- `collation "und-x-icu" for encoding "UTF8" does not exist` na migração V6 → o PostgreSQL instalado não tem ICU.
- `password authentication failed for user "manutencao"` → usuário ou senha do banco diferentes dos padrões; defina `DB_USER`/`DB_PASSWORD`.
