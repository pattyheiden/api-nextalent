# NexTalent · backend-java

API REST única do NexTalent (Perry Squad · Hackathon +Devs2Blu), em Java com Spring Boot e PostgreSQL. Atende o `frontend-flutter`. As rotas ficam em `/api/v1`.

## Requisitos

- Java 21
- PostgreSQL 16 (Amazon RDS ou local)

## Variáveis de ambiente

O modelo está em `.env.example`. O Spring não lê o arquivo `.env` sozinho: as variáveis precisam estar no ambiente do processo.

| Variável | Obrigatória | Para que serve |
|---|---|---|
| `DB_URL` | sim, fora do computador local | `jdbc:postgresql://<endpoint-rds>:5432/<banco>?sslmode=require` |
| `DB_USERNAME` | sim, fora do computador local | usuário do banco |
| `DB_PASSWORD` | sim | senha do banco |
| `JWT_SECRET` | sim | assinatura do token, com 32 caracteres ou mais; sem ela o serviço não sobe |
| `ALLOWED_ORIGINS` | sim, fora do computador local | endereço do site, sem barra no final; mais de um, separados por vírgula |
| `PORT` | não | porta do serviço, padrão 8080 |
| `SEED_DEMO_USERS` | não | `true` cria as contas de demonstração com senha `demo123`; usar só no computador local |
| `SEED_DEMO_DATA` | não | `true` carrega turmas, participantes, vagas e reservas de exemplo |
| `DAILY_API_KEY` | não | chave do Daily para as reuniões por vídeo; sem ela a chamada é de demonstração |
| `VIDEO_ROOM_URL` | não | sala pública fixa, só para teste sem a chave |
| `BOOTSTRAP_ADMIN_NAME`, `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_JOB_TITLE`, `BOOTSTRAP_ADMIN_PASSWORD` | no primeiro acesso | criam o primeiro usuário, com todas as permissões, se não houver nenhum |

## Banco de dados

O Flyway aplica as migrations de `src/main/resources/db/migration` ao iniciar. Migration que já rodou não pode ser alterada: toda mudança entra em um arquivo novo.

| Migration | O que faz |
|---|---|
| `V1__init_schema.sql` | vagas, interesses e reservas |
| `V2__single_java_service.sql` | usuários, etapas, turmas, participantes, evoluções e dossiês; cadastra as quatro etapas padrão e tira as vagas de exemplo da V1 que nunca foram usadas |
| `V3__vacancy_number.sql` | número da vaga, sem repetição |

Os dados de demonstração ficam fora das migrations, em `src/main/resources/db/demo`. Eles só entram com `SEED_DEMO_DATA=true` e com as tabelas de vagas, turmas e participantes vazias. Reiniciar não duplica nem sobrescreve nada.

## Comandos

```bash
./mvnw spring-boot:run
./mvnw clean package
```

No Windows, use `mvnw.cmd`. O `package` roda os testes em um PostgreSQL temporário, sem instalar banco nem Docker, e gera `target/nextalent-0.0.1-SNAPSHOT.jar`.

## Container e AWS

O `Dockerfile` gera a imagem usada pelo repositório `infrastructure` (ECS Fargate). O serviço escuta na porta 8080, responde `GET /health` e roda sem usuário root.

```bash
docker build -t nextalent-backend-java .
```

A infraestrutura envia o banco em `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD`. O Spring usa essas variáveis no lugar de `DB_URL`, `DB_USERNAME` e `DB_PASSWORD`, sem outra configuração.

O container também precisa receber:

| Variável | Valor na AWS |
|---|---|
| `JWT_SECRET` | segredo com 32 caracteres ou mais, no Secrets Manager |
| `ALLOWED_ORIGINS` | endereço do site |
| `SEED_DEMO_DATA` | `true`, para apresentar com os dados de exemplo |
| `BOOTSTRAP_ADMIN_NAME`, `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_JOB_TITLE` | dados do primeiro usuário |
| `BOOTSTRAP_ADMIN_PASSWORD` | senha do primeiro usuário, no Secrets Manager |

`SEED_DEMO_USERS` fica desligada na AWS. A API em C# deixou de existir: este serviço não chama `CSHARP_API_URL` nem usa os tokens fixos do contrato v1.2.

## API

- Acesso e usuários: `/auth/login`, `/auth/logout`, `/auth/me`, `/users`
- Vagas e seleção: `/vacancies`, `/process-stages`, `/availability`, `/interests`, `/compatibility`, `/reservations`
- Formação: `/cohorts`, `/participants`, `/participants/{id}/evolutions`, `/participants/{id}/dossiers`

O login devolve um token JWT, válido por 8 horas, enviado em `Authorization: Bearer <token>`. Consultar exige só estar logado, menos em `/users`. Gravar exige a permissão da área. A cada chamada, as permissões são lidas do banco, então desativar um usuário ou tirar uma permissão vale na hora.

Os erros têm sempre o formato `{"code","message","details"}`. O front usa `code` e `details.reason` para escolher a mensagem.
# api-nextalent
