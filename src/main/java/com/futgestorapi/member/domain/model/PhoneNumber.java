package com.futgestorapi.member.domain.model;

import com.futgestorapi.member.domain.exception.InvalidMemberDataException;

public record PhoneNumber(String digits) {

    public PhoneNumber {
        if (digits == null) {
            throw new InvalidMemberDataException("Telefone inválido.");
        }
        String only = digits.replaceAll("\\D", "");
        if (only.startsWith("55") && only.length() >= 12) {
            only = only.substring(2);
        }
        if (only.length() < 10 || only.length() > 11) {
            throw new InvalidMemberDataException("Telefone inválido. Informe DDD e número.");
        }
        digits = only;
    }

    /**
     * Telefone é opcional: texto vazio ou nulo significa "sem telefone".
     */
    public static PhoneNumber optional(String raw) {
        return raw == null || raw.isBlank() ? null : new PhoneNumber(raw);
    }

    /**
     * Formato para link de WhatsApp (wa.me): código do país + DDD + número.
     */
    public String international() {
        return "55" + digits;
    }

    @Override
    public String toString() {
        return "PhoneNumber[***" + digits.substring(digits.length() - 4) + "]";
    }
}
