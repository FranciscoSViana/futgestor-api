package com.futgestorapi.billing.domain.model;

/**
 * Tratamento do mês de um membro, escolhido pelo gestor. {@code DEFAULT} = seguir a política do grupo.
 */
public enum MonthTreatment {
    DEFAULT,
    PRORATED,
    FULL,
    EXEMPT;

    /**
     * Troca {@code DEFAULT} pelo tratamento padrão informado; os demais passam como estão.
     */
    public MonthTreatment resolve(MonthTreatment fallback) {
        return this == DEFAULT ? fallback : this;
    }
}
