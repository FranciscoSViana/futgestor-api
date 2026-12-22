ALTER TABLE invitation
    ADD COLUMN member_id UUID;

COMMENT
ON COLUMN invitation.member_id IS
    'Cadastro (member) que a conta vai assumir ao aceitar o convite. Sem FK de propósito: identidade e membros são módulos separados; o vínculo é conferido pelo serviço.';
