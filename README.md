# Task API

API REST para autenticação, autorização e gerenciamento de tarefas. Construída com Kotlin 2.4.21, Spring Boot 4.2.0 e Java 25. Usa Spring MVC, Spring Security, Spring Data JPA, Flyway e PostgreSQL. Os testes usam H2 em memória por padrão.

## Mapa do projeto

```text
.
├── src/main/kotlin/io/miguelsouza/task
│   ├── auth/
│   │   ├── config/       # propriedades, encoder e provisionamento opcional de admin
│   │   ├── controller/   # autenticação e administração de usuários
│   │   ├── domain/       # entidades, eventos e políticas
│   │   ├── repository/   # persistência e consultas de autenticação
│   │   ├── security/     # filtro Bearer, principal e regras de acesso
│   │   └── service/      # cadastro, login, sessões, e-mail e recuperação
│   ├── shared/           # erros HTTP, relógio e validação compartilhada
│   ├── task/             # controller, serviço, repositório e entidade de tarefas
│   └── TaskApplication.kt
├── src/main/resources/
│   ├── application.yaml  # configuração padrão e variáveis de ambiente
│   └── db/migration/     # migrations Flyway V1–V3
├── src/test/kotlin/      # testes HTTP, migrações e caixa de e-mail de teste
├── src/test/resources/   # configuração do perfil test
├── compose.yaml          # PostgreSQL 18 e Mailpit para desenvolvimento local
├── docker-compose.yml    # arquivo Compose adicional com configuração diferente
├── pom.xml               # dependências e plugins Maven/Kotlin
└── mvnw.cmd              # Maven Wrapper para Windows
```

O fluxo principal é `Controller → Service → Repository → PostgreSQL`. A autenticação usa sessões stateless com tokens Bearer opacos: o cliente recebe o token, o banco armazena seu hash SHA-256 e o filtro valida sessão, validade, revogação e estado do usuário em cada requisição. As tarefas são sempre acessadas no escopo do usuário autenticado. O Flyway aplica as migrations de `src/main/resources/db/migration`; o Hibernate valida o schema sem criá-lo.

## Executar localmente no Windows

Requer JDK 25 e Docker Desktop em modo Linux. Execute os comandos na raiz do projeto.

1. Na primeira instalação, copie `.env.example` para `.env` e preencha `POSTGRES_PASSWORD`. Preserve um `.env` já existente; esse arquivo é ignorado pelo Git.
2. Inicie o PostgreSQL e o Mailpit pelo `compose.yaml`.
3. Configure as variáveis do processo da API. O Spring Boot não carrega `.env` automaticamente; o Docker Compose usa esse arquivo para interpolar as variáveis dos containers.

```powershell
# Somente quando .env ainda não existir
Copy-Item .env.example .env
# Edite POSTGRES_PASSWORD em .env antes de continuar
docker compose -f compose.yaml config --quiet
docker compose -f compose.yaml up -d --wait
docker compose -f compose.yaml ps

# Use os mesmos valores definidos em .env
$env:POSTGRES_DB = 'task'
$env:POSTGRES_USER = 'task'
$env:POSTGRES_PASSWORD = '<senha definida em .env>'
$env:POSTGRES_PORT = '5433'
$env:MAIL_HOST = 'localhost'
$env:MAIL_PORT = '1025'
$env:AUTH_EMAIL_ENABLED = 'true'
.\mvnw.cmd -B -ntp spring-boot:run
```

A API fica em `http://localhost:8080`; o PostgreSQL fica em `localhost:5433`, o SMTP local em `localhost:1025` e a interface do Mailpit em `http://localhost:8025`. As portas dos containers podem ser alteradas no `.env`. O envio de e-mail está desabilitado por padrão; `AUTH_EMAIL_ENABLED=true` é necessário para cadastro, verificação de e-mail e recuperação de senha.

No IntelliJ, importe o `pom.xml`, selecione JDK 25, configure as mesmas variáveis de ambiente na configuração de execução e execute `TaskApplicationKt` com o diretório de trabalho na raiz do projeto. O volume de dados do Compose é `postgres18_data`; para parar os serviços sem remover os dados, execute `docker compose -f compose.yaml stop`.

## Configuração

As configurações estão em `src/main/resources/application.yaml`; valores sensíveis e endereços podem ser fornecidos por variáveis de ambiente.

| Variável | Uso | Padrão |
|---|---|---|
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Banco da aplicação | `task`, `task`, vazio |
| `POSTGRES_PORT` | Porta local do PostgreSQL | `5433` |
| `MAIL_HOST`, `MAIL_PORT` | SMTP para mensagens de autenticação | `localhost`, `587` |
| `AUTH_EMAIL_ENABLED` | Ativa o envio de e-mail | `false` |
| `AUTH_SESSION_TTL_HOURS` | Validade de uma sessão | `24` |
| `AUTH_LOGIN_MAX_FAILURES`, `AUTH_LOGIN_WINDOW_MINUTES` | Limite de falhas de login e janela | `5`, `15` |
| `AUTH_PASSWORD_RESET_TTL_MINUTES` | Validade do token de recuperação | `15` |
| `AUTH_EMAIL_VERIFICATION_TTL_HOURS` | Validade do token de verificação | `24` |
| `AUTH_BOOTSTRAP_ADMIN_EMAIL`, `AUTH_BOOTSTRAP_ADMIN_PASSWORD` | Provisiona a conta administradora inicial | não configurado |

Para provisionar um administrador, configure as duas variáveis `AUTH_BOOTSTRAP_ADMIN_*`; a senha precisa ter pelo menos 12 caracteres e no máximo 72 bytes UTF-8. O perfil `test` usa H2 em memória, ativa o envio de e-mail de teste e carrega as migrations do mesmo diretório padrão.

## Endpoints

As rotas públicas recebem JSON. Para rotas protegidas, envie `Authorization: Bearer <accessToken>`.

| Método | Rota | Acesso | Resultado |
|---|---|---|---|
| `POST` | `/auth/register` | Público | `202`, cadastro pendente e solicitação de verificação |
| `POST` | `/auth/email-verification/request` | Público | `202`, mensagem genérica |
| `POST` | `/auth/verify-email` | Público | `204`, ativa a conta |
| `POST` | `/auth/login` | Público | `200`, token de acesso, expiração e perfil |
| `POST` | `/auth/password-reset/request` | Público | `202`, resposta igual para e-mail conhecido ou desconhecido |
| `POST` | `/auth/password-reset/confirm` | Público | `204`, altera a senha e revoga sessões anteriores |
| `GET` | `/auth/me` | Autenticado | `200`, perfil e papéis |
| `POST` | `/auth/logout` | Autenticado | `204`, revoga a sessão atual |
| `GET` | `/auth/admin/users` | `ADMIN` | `200`, lista usuários |
| `PATCH` | `/auth/admin/users/{id}/unblock` | `ADMIN` | `204`, desbloqueia a conta |
| `POST` | `/tasks` | Autenticado | `201`, cria tarefa própria |
| `GET` | `/tasks` | Autenticado | `200`, lista tarefas próprias |
| `PATCH` | `/tasks/{id}/complete` | Autenticado | `200`, conclui tarefa própria |
| `DELETE` | `/tasks/{id}` | Autenticado | `204`, exclui tarefa própria |

O corpo de cadastro contém `name`, `email` e `password`; o de login contém `email` e `password`. Criar uma tarefa requer `title` e `description`. Tokens de verificação e recuperação são entregues pelo e-mail, não pela resposta HTTP. Os erros da API usam um formato JSON comum, com status, mensagem, caminho e horário.

## Regras principais

- Senhas são armazenadas com BCrypt. A política exige no mínimo 12 caracteres e limita a senha a 72 bytes UTF-8.
- Cada login cria uma sessão independente. Logout revoga apenas a sessão do token enviado; a troca de senha revoga todas as sessões.
- Tokens de verificação e recuperação são armazenados somente como hashes e só podem ser consumidos uma vez.
- Tentativas de login, inclusive para e-mails inexistentes, são registradas. Cinco falhas em 15 minutos bloqueiam a conta e revogam suas sessões; um administrador pode desbloqueá-la.
- Mensagens de falha de login e de solicitação de recuperação evitam revelar se uma conta existe. Se o SMTP falhar após o commit, a resposta pública permanece genérica.
- A aplicação é stateless e não cria cookies de autenticação; a autenticação é feita pelo cabeçalho Bearer.

## Testes e banco de dados

Execute a suíte pelo Maven Wrapper:

```powershell
.\mvnw.cmd -B -ntp verify
```

Os testes cobrem fluxos HTTP em porta aleatória, autorização, tarefas, sessões, tokens expirados/reutilizados e concorrência no consumo de tokens. `LegacyMigrationTests` verifica a atualização do schema de V1 para as migrations atuais preservando dados existentes.

O histórico único de migrations está em `src/main/resources/db/migration`: V1 cria as tabelas, V2 ajusta os tipos dos hashes dos tokens e V3 adiciona o registro de desbloqueio do usuário. O perfil padrão conecta ao PostgreSQL; o perfil de teste usa H2. Para executar os testes contra um banco PostgreSQL exclusivo, configure `TEST_DB_URL`, `TEST_DB_USER` e `TEST_DB_PASSWORD`; mantenha `TEST_FLYWAY_LOCATIONS=classpath:db/migration` se definir essa variável.
