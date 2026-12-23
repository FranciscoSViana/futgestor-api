package com.futgestorapi.billing.domain.exception;

import com.futgestorapi.shared.domain.exception.NotFoundException;

/**
 * O usuário não tem cadastro de membro vinculado neste grupo. Mesmo código da tela de membros,
 * para o front tratar os dois do mesmo jeito.
 */
public class BillingMemberNotLinkedException extends NotFoundException {

    public BillingMemberNotLinkedException() {
        super("MEMBER_NOT_LINKED", "Seu usuário ainda não está vinculado a um cadastro de membro.");
    }
}
