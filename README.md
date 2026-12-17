# NexTalent · backend-java

API REST única do NexTalent (Perry Squad · Hackathon +Devs2Blu), em Java com Spring Boot e PostgreSQL. Atende o `frontend-flutter`. As rotas da API ficam em `/api/v1`, exceto `GET /health`.

## Requisitos

- Java 21
- PostgreSQL 16 (Amazon RDS ou local)

## Variáveis de ambiente

O modelo está em `.env.example`. O Spring não lê o arquivo `.env` sozinho: as variáveis precisam estar no ambiente do processo.

| Variável | Obrigatória | Para que serve |
|---|---|---|
| `DB_URL` | sim, fora do computador local | URL JDBC do banco; por exemplo `jdbc:postgresql://<endpoint-rds>:5432/<banco>?sslmode=require` |
| `DB_USERNAME` | sim, fora do computador local | usuário do banco |
| `DB_PASSWORD` | sim | senha do banco |
| `JWT_SECRET` | sim | assinatura do token, com 32 caracteres ou mais; sem ela o serviço não sobe |
| `ALLOWED_ORIGINS` | sim, fora do computador local | endereço do site, sem barra no final; mais de um, separados por vírgula |
| `PORT` | não | porta do serviço, padrão 8080 |
| `SEED_DEMO_USERS` | não | `true` cria contas de demonstração com senha `demo123`; usar só no computador local |
| `SEED_DEMO_DATA` | não | `true` carrega dados de exemplo se as tabelas de participantes, turmas e vagas estiverem vazias |
| `DAILY_API_KEY` | não | chave do Daily para as reuniões por vídeo; sem ela, o serviço usa `VIDEO_ROOM_URL` se configurada |
| `VIDEO_ROOM_URL` | não | URL fixa da sala de vídeo usada sem a chave do Daily |
| `BOOTSTRAP_ADMIN_EMAIL` | não | quando preenchida e ainda não há usuários, ativa a criação do primeiro administrador |
| `BOOTSTRAP_ADMIN_NAME` | quando o bootstrap é ativado | nome do primeiro administrador |
| `BOOTSTRAP_ADMIN_JOB_TITLE` | quando o bootstrap é ativado | cargo do primeiro administrador |
| `BOOTSTRAP_ADMIN_PASSWORD` | quando o bootstrap é ativado | senha do primeiro administrador, com pelo menos 6 caracteres |

As opções de seed têm padrão `false`. O administrador inicial recebe todas as permissões. O bootstrap só é tentado se `BOOTSTRAP_ADMIN_EMAIL` estiver preenchido e a tabela de usuários estiver vazia.

## Banco de dados

O Flyway aplica as migrations de `src/main/resources/db/migration` ao iniciar. Migration que já rodou não pode ser alterada: toda mudança entra em um arquivo novo.

| Migration | O que faz |
|---|---|
| `V1__init_schema.sql` | vagas, interesses e reservas |
| `V2__single_java_service.sql` | usuários, etapas, turmas, participantes, evoluções e dossiês; cadastra as quatro etapas padrão e tira as vagas de exemplo da V1 que nunca foram usadas |
| `V3__vacancy_number.sql` | número da vaga, sem repetição |
| `V4__talent_flow.sql` | avaliações, recomendações, lista de espera e acompanhamentos |
| `V5__meetings.sql` | reuniões, participantes e permissão de agenda |
| `V6__messages.sql` | mensagens entre usuários |

Os dados de demonstração ficam fora das migrations, em `src/main/resources/db/demo`. Eles só entram com `SEED_DEMO_DATA=true` e com as tabelas de vagas, turmas e participantes vazias. Os scripts incluem exemplos de fluxo de talentos, reuniões e mensagens. Reiniciar não duplica nem sobrescreve dados existentes.

## Comandos

```bash
./mvnw spring-boot:run
./mvnw clean package
```

No Windows, use `mvnw.cmd`. O `package` roda os testes usando um PostgreSQL temporário e gera `target/nextalent-0.0.1-SNAPSHOT.jar`.

## Container e AWS

O `Dockerfile` gera a imagem usada pelo repositório `infrastructure` (ECS Fargate). O serviço escuta na porta 8080, responde `GET /health` (retorna `UP` ou `DOWN` conforme a conexão com o banco) e roda sem usuário root.

```bash
docker build -t nextalent-backend-java .
```

A infraestrutura envia o banco em `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD`. O Spring usa essas variáveis no lugar de `DB_URL`, `DB_USERNAME` e `DB_PASSWORD`, sem outra configuração.

O container também precisa receber:

| Variável | Valor na AWS |
|---|---|
| `JWT_SECRET` | segredo com 32 caracteres ou mais, no Secrets Manager |
| `ALLOWED_ORIGINS` | endereço do site |
| `SEED_DEMO_DATA` | `true` para apresentar com os dados de exemplo; caso contrário, `false` |
| `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_NAME`, `BOOTSTRAP_ADMIN_JOB_TITLE` | dados do primeiro usuário |
| `BOOTSTRAP_ADMIN_PASSWORD` | senha do primeiro usuário, no Secrets Manager |
| `DAILY_API_KEY` | chave do Daily, se as reuniões de vídeo forem usar salas gerenciadas pelo serviço |

`SEED_DEMO_USERS` fica desligada na AWS. A API em C# deixou de existir: este serviço não chama `CSHARP_API_URL` nem usa os tokens fixos do contrato v1.2.

## API

Todos os endpoints abaixo usam o prefixo `/api/v1`, salvo indicação diferente:

- Acesso e usuários: `/auth/login`, `/auth/logout`, `/auth/me`, `/users`
- Vagas e seleção: `/vacancies`, `/process-stages`, `/availability`, `/interests`, `/compatibility`, `/reservations`
- Formação: `/cohorts`, `/participants`, `/participants/{id}/evolutions`, `/participants/{id}/dossiers`
- Recomendações e fluxo de talentos: `/recommendations`, `/waitlist`, `/follow-ups`
- Agenda e reuniões: `/meetings`, `/meetings/people`; acesso público à reunião em `/public/meetings/{code}`
- Conversas: `/conversations`, `/conversations/contacts`, `/conversations/{contactId}/messages`
- Health check: `GET /health` (fora de `/api/v1`)

O login devolve um token JWT, válido por 8 horas, enviado em `Authorization: Bearer <token>`. Consultar exige só estar logado, menos em `/users`. Gravar exige a permissão da área. A cada chamada, as permissões são lidas do banco, então desativar um usuário ou tirar uma permissão vale na hora.

Os erros têm sempre o formato `{"code","message","details"}`. O front usa `code` e `details.reason` para escolher a mensagem.
