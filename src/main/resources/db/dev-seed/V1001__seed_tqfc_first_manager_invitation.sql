-- SOMENTE DESENVOLVIMENTO (pasta db/dev-seed nunca é carregada fora do perfil dev).
-- Convite de sistema (invited_by nulo) para o primeiro gestor do TQFC.
-- Token de teste: devTqfcPrimeiroGestorToken0000000000000000a
-- No banco fica apenas o SHA-256 dele.
-- ATENÇÃO: troque o e-mail abaixo pelo seu ANTES de iniciar a aplicação.
-- Depois de aplicada, uma migration não pode mais ser editada.
INSERT INTO invitation (id, group_id, email, full_name, role, token_hash, invited_by,
                        created_at, expires_at, status, accepted_at)
SELECT gen_random_uuid(),
       g.id,
       'gestor@tqfc.dev',
       'Gestor TQFC',
       'MANAGER',
       '018851cddd88fe75b201b3666b3ca6cc3273e1a16e212b2c5004429b4c92faa0',
       NULL,
       now(),
       now() + interval '365 days', 'PENDING', NULL
FROM football_group g
WHERE g.slug = 'tqfc';
