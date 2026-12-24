# FutGestor - publicação no Google Cloud (Cloud Run + Cloud SQL)

Estado: **arquivos preparados, ainda não executados**. Nada aqui foi testado contra uma conta real do Google Cloud;
a primeira publicação deve ser feita com calma, em um projeto de teste. Os comandos abaixo podem ser feitos também
pelo Console do Google Cloud (os nomes dos itens são os mesmos).

## Desenho

```
Navegador ──HTTPS──> futgestor-web (nginx, Cloud Run) ──/api/*──> futgestor-api (Spring, Cloud Run) ──> Cloud SQL (PostgreSQL 17)
                            │
                            └─ serve o Angular e repassa /api para a API (mesma origem: cookie de sessão e CSRF funcionam)

Cloud Scheduler ──POST + X-Scheduler-Secret──> futgestor-api (/api/v1/internal/...)
```

- O front chama `/api/v1` (caminho relativo). Por isso o nginx do front repassa `/api/` para a API. O navegador só
  enxerga um endereço.
- `/api/v1/internal/*` é bloqueado no nginx (404). O Cloud Scheduler fala direto com o endereço da API.
- Sessão: Spring Session no PostgreSQL (V17). Várias instâncias da API compartilham as sessões.

## Variáveis e segredos da API

| Nome | Onde fica | Observação |
|---|---|---|
| `SPRING_PROFILES_ACTIVE=prod` | variável | já vem na imagem |
| `DB_URL` | variável | `jdbc:postgresql://IP_PRIVADO:5432/futgestor` |
| `DB_USER` | variável | usuário do banco da aplicação |
| `DB_PASSWORD` | **Secret Manager** `futgestor-db-password` | nunca em arquivo ou variável do GitHub |
| `FUTGESTOR_CORS_ALLOWED_ORIGINS` | variável | endereço público do front, ex.: `https://app.seudominio.com.br` |
| `FUTGESTOR_WEB_BASE_URL` | variável | mesmo endereço; é o que vai nos links de e-mail (recuperar senha, convite) |
| `SCHEDULER_SECRET` | **Secret Manager** `futgestor-scheduler-secret` | segredo longo e aleatório |
| `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD`, `FUTGESTOR_MAIL_FROM` | usuário/senha no Secret Manager | só quando o envio de e-mail for ligado (perfil `email`) |

## Passo a passo

1. **Projeto e APIs.** Crie um projeto (de preferência separado do pessoal) e habilite: Cloud Run, Cloud SQL Admin,
   Artifact Registry, Secret Manager, Cloud Scheduler, IAM Credentials, Compute (rede).
2. **Cloud SQL.** Instância PostgreSQL 17 com **IP privado**; crie o banco `futgestor` e um usuário `futgestor_app`
   (senha forte). Ative backup automático e recuperação pontual.
3. **Rede.** A API chega ao banco pelo IP privado com *Direct VPC egress* no Cloud Run (na mesma VPC/sub-rede).
   Alternativa: conector de acesso VPC. (Conexão por socket `/cloudsql/...` exigiria adicionar a biblioteca
   `postgres-socket-factory` ao `build.gradle`; não está incluída.)
4. **Segredos.** Crie no Secret Manager `futgestor-db-password` e `futgestor-scheduler-secret`. Dê à conta de serviço
   de execução da API o papel *Secret Manager Secret Accessor*.
5. **Artifact Registry.** Repositório Docker `futgestor` na região escolhida.
6. **Contas de serviço.**
   - `futgestor-runtime`: executa a API (acessa segredos e banco).
   - `futgestor-deploy`: usada pelo GitHub Actions (papéis: Cloud Run Admin, Artifact Registry Writer,
     Service Account User sobre `futgestor-runtime`).
7. **GitHub sem chave (Workload Identity Federation).** Crie um pool e um provedor OIDC para o GitHub, restrito ao
   seu repositório, e permita que ele assuma `futgestor-deploy`.
8. **Variáveis do repositório no GitHub** (Settings > Secrets and variables > Actions > *Variables*; não são
   segredos): `GCP_PROJECT_ID`, `GCP_REGION`, `GCP_WORKLOAD_IDENTITY_PROVIDER`, `GCP_DEPLOY_SERVICE_ACCOUNT`,
   `GCP_RUNTIME_SERVICE_ACCOUNT`, `PROD_DB_URL`, `PROD_DB_USER`, `PROD_WEB_ORIGIN`.
9. **Primeiro deploy da API.** Actions > *Deploy da API no Cloud Run (manual)* > Run workflow. O Flyway aplica as
   migrations (V1 a V19 e as seguintes) na primeira subida. A V1 em diante já está homologada; nunca edite uma
   migration existente.
10. **Primeiro deploy do front.** No repositório do front, rode o workflow equivalente. Variáveis do front:
    `API_UPSTREAM` (endereço `https://...run.app` da API) e `API_HOST` (só o domínio, sem `https://`). Depois ajuste
    `PROD_WEB_ORIGIN` da API para o endereço final do front e faça novo deploy da API.
11. **Cloud Scheduler.** Dois jobs HTTP `POST` para o endereço da API, com o cabeçalho `X-Scheduler-Secret`
    (valor do segredo):
    - `/api/v1/internal/billing/generate-month` — dia 1 de cada mês, de madrugada.
    - `/api/v1/internal/identity/purge-reset-tokens` — diário.
12. **Domínio e TLS.** Mapeie o domínio ao serviço do front (o Cloud Run emite o certificado).
13. **Conferência.** `https://SEU-FRONT/` abre o login; `https://API/actuator/health` responde `UP`;
    login e logout funcionam; o cookie `FGSESSION` vem com `Secure` e `HttpOnly`.

## Ainda não coberto (pendências conhecidas)

- Política de CSP (cabeçalho de segurança de conteúdo) no nginx: exige testar o app inteiro com ela ligada.
- Alertas e monitoramento (Cloud Monitoring), log estruturado em JSON para o Cloud Logging.
- Ambiente de homologação separado do de produção.
- Rotação automática de segredos.
- Fixar a imagem base por *digest* (hoje por tag: `eclipse-temurin:25-jdk/25-jre`).
