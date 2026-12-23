package com.futgestorapi.identity.domain.exception;

import com.futgestorapi.shared.domain.exception.BusinessRuleException;

public class MemberWithoutAccountException extends BusinessRuleException {

    public MemberWithoutAccountException() {
        super("MEMBER_WITHOUT_ACCOUNT", "Este membro não tem conta de acesso ativa neste grupo. Envie um convite.");
    }
}
