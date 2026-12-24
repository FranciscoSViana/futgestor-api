# Privacidade dos membros (LGPD): exportar e anonimizar

Estado: implementado no back; o front vem junto da tela "Privacidade e LGPD" (Membros).

## O que o sistema guarda de identificável sobre um membro

| Onde | O quê | Na exportação | Na anonimização |
|---|---|---|---|
| `member` | nome, telefone, observações, vínculo com a conta | sim | nome vira "Membro anonimizado"; telefone, observações e vínculo são apagados; o cadastro fica inativo |
| `member_collection_consent` | autorização de cobrança pelo WhatsApp | sim | registro apagado |
| `invitation` (convites do cadastro) | nome e e-mail do convite | sim | nome e e-mail trocados por valores genéricos; convites pendentes são revogados |
| `app_user` (conta de login) | e-mail e nome da conta | só o e-mail, na exportação | **não é alterada** (ver abaixo) |
| `billing_ledger_entries`, cobranças | `member_id`, valores, datas | não | **não são alterados** (ver abaixo) |

## Decisões

- **Ledger imutável.** Um gatilho no banco impede alterar ou apagar lançamentos. Eles guardam o `member_id`, valores e
  datas; depois da anonimização o `member_id` deixa de apontar para uma pessoa identificável. Isso mantém os saldos e
  os relatórios fechando e é a base de retenção de registros financeiros.
- **Campo `note` do ledger.** É texto livre digitado pelo gestor e não pode ser alterado. Orientação: não escrever dados
  pessoais de terceiros nesse campo.
- **Conta de login.** A conta pertence à pessoa e pode dar acesso a outros grupos, então a anonimização só a
  desvincula deste cadastro. O acesso da conta a este grupo continua existindo até o gestor tratá-lo à parte;
  a exclusão da conta em si é um pedido separado.
- **Irreversível.** A anonimização exige digitar o nome do membro. Um membro anonimizado não pode ser reativado,
  editado ou vinculado a uma conta.
- **Trilha de privacidade** (`member_privacy_audit`, imutável): guarda quem exportou ou anonimizou, quando e qual
  membro; nunca o conteúdo dos dados.
- **Logs** nunca recebem nome, telefone ou e-mail.

## Endpoints (só gestor)

- `GET  /api/v1/g/{slug}/members/{id}/personal-data`: exporta os dados (registra a ação).
- `POST /api/v1/g/{slug}/members/{id}/anonymize` com `{"confirmName": "Nome do membro"}`.
- `GET  /api/v1/g/{slug}/members/privacy-audit`: últimos 200 registros.

## Fora do escopo (pendências)

- Backups do banco guardam os dados de antes da anonimização até a retenção deles expirar.
- Pedido do próprio titular (membro pedindo seus dados pelo app) e exclusão da conta de login.
