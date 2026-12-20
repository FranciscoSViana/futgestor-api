package com.futgestorapi.shared.tenant;

public interface TenantAccessResolver {

    /**
     * Decide se a pessoa autenticada (pelo nome de usuário) pode atuar no grupo identificado pelo slug.
     */
    TenantAccess resolve(String username, String groupSlug);
}
