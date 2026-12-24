# Cadastro de gestor e e-mail pelo Brevo

## Fluxo

1. A pessoa preenche nome, e-mail, senha e nome do grupo, e aceita os Termos e a Política de Privacidade.
2. `POST /api/v1/public/signups` responde sempre **202**, tenha o e-mail conta ou não. O pedido fica em `pending_signup`
   (só hashes de senha, token e IP). Nada é criado em `app_user` nem em `football_group`.
3. A pessoa recebe o e-mail "Confirme seu cadastro" com o link `/cadastro/confirmar?token=...` (vale 24 h, uso único).
4. `POST /api/v1/public/signups/confirm` cria, numa transação só, o grupo (slug automático; `-2`, `-3`... se já existir),
   a conta ativa e o vínculo de gestor, e envia o e-mail de boas-vindas.
5. Se o e-mail já tem conta, o pedido não grava nada e a pessoa recebe o e-mail "Você já tem conta".

Limites por hora (configuráveis): 10 pedidos por IP (acima disso, erro `SIGNUP_RATE_LIMITED`) e 3 por e-mail
(acima disso, resposta igual mas sem envio). Captcha entra depois, na frente do limite.

## Modelos de e-mail

Ficam no repositório, em `src/main/resources/mail/`: `signup-confirm`, `signup-welcome` e `signup-already-registered`
(cada um com `.html` e `.txt`) e o `layout.html` com o cabeçalho e o rodapé. Os marcadores são `{{name}}`, `{{link}}`,
`{{hours}}` e `{{group}}`. Para mudar um texto, edite o arquivo e faça o deploy. O assunto de cada e-mail está em
`SmtpSignupMailAdapter`.

## Configurar o Brevo (uma vez)

1. Crie a conta em brevo.com (plano Free: 300 e-mails por dia; os e-mails levam o selo "Sent with Brevo").
2. **Senders, domains & dedicated IPs → Domains**: adicione o seu domínio e crie no DNS os registros que o Brevo mostrar
   (código Brevo, DKIM e DMARC). Pode levar até 48 h. Sem isso, os e-mails caem no spam.
3. **Senders**: crie o remetente (por exemplo `nao-responda@seudominio.com.br`) no domínio autenticado.
4. **Settings → SMTP & API → SMTP**: anote o **login SMTP** (não é o e-mail da conta) e gere uma **chave SMTP**
   (não use a chave de API).

## Variáveis de ambiente (nunca no código nem no Git)

| Variável | Valor |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod,email` |
| `SPRING_MAIL_HOST` | `smtp-relay.brevo.com` |
| `SPRING_MAIL_PORT` | `587` |
| `SPRING_MAIL_USERNAME` | login SMTP do Brevo |
| `SPRING_MAIL_PASSWORD` | chave SMTP do Brevo |
| `FUTGESTOR_MAIL_FROM` | o remetente criado no passo 3 |
| `FUTGESTOR_WEB_BASE_URL` | endereço público do front (usado nos links) |

Sem o perfil `email`, o cadastro não envia nada e registra um aviso no log. Em desenvolvimento (perfil `dev`, sem `email`)
os e-mails são gravados em `dev-outbox/signup-mails.txt`.

## Manutenção

`POST /api/v1/internal/signups/purge` (cabeçalho `X-Scheduler-Secret`) apaga pedidos vencidos (retenção
`futgestor.signup.retention`, 1 dia). Agende junto com a limpeza dos links de senha.

## Pendências

- Páginas de Termos e Privacidade (textos precisam de revisão jurídica) e `futgestor.signup.terms-version`.
- Guardar o aceite dos termos de forma permanente (hoje fica em `pending_signup` até a limpeza).
- Captcha; troca do limite em memória por Redis/banco se houver mais de uma instância.
- Migrar o e-mail de recuperação de senha para os mesmos modelos.
