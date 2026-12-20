package com.futgestorapi.shared.adapter.in.web.filter;

import com.futgestorapi.shared.tenant.TenantAccess;
import com.futgestorapi.shared.tenant.TenantAccessResolver;
import com.futgestorapi.shared.tenant.TenantContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.regex.Pattern;

/**
 * Só atua em /api/v1/g/{slug}/**. O grupo vem do vínculo da pessoa autenticada, nunca apenas do que o
 * navegador envia. Não é um bean: é registrado só na cadeia do Spring Security, para não rodar duas vezes.
 */
public final class TenantResolutionFilter extends OncePerRequestFilter {

    private static final String PREFIX = "/api/v1/g/";
    private static final Pattern SLUG = Pattern.compile("^[a-z0-9]+(-[a-z0-9]+)*$");

    private final TenantAccessResolver resolver;

    public TenantResolutionFilter(TenantAccessResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !pathWithinApp(request).startsWith(PREFIX);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            reject(response, HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Não autenticado",
                    "Faça login para continuar.");
            return;
        }

        String slug = extractSlug(pathWithinApp(request));
        TenantAccess access = SLUG.matcher(slug).matches()
                ? resolver.resolve(authentication.getName(), slug)
                : TenantAccess.groupNotFound();

        switch (access.status()) {
            case GROUP_NOT_FOUND -> reject(response, HttpStatus.NOT_FOUND, "GROUP_NOT_FOUND",
                    "Grupo não encontrado", "Não encontramos este grupo.");
            case NOT_A_MEMBER -> reject(response, HttpStatus.FORBIDDEN, "NOT_GROUP_MEMBER",
                    "Acesso negado", "Você não faz parte deste grupo.");
            case GRANTED -> {
                TenantContext.set(access.groupId());
                try {
                    chain.doFilter(request, response);
                } finally {
                    TenantContext.clear();
                }
            }
        }
    }

    private static String pathWithinApp(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }

    private static String extractSlug(String path) {
        String rest = path.substring(PREFIX.length());
        int slash = rest.indexOf('/');
        return slash < 0 ? rest : rest.substring(0, slash);
    }

    /**
     * Só textos fixos: nada vindo do usuário entra no corpo da resposta.
     */
    private static void reject(HttpServletResponse response, HttpStatus status, String code, String title,
                               String detail) throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/problem+json;charset=UTF-8");
        response.getWriter().write("{\"title\":\"" + title + "\",\"status\":" + status.value()
                + ",\"detail\":\"" + detail + "\",\"code\":\"" + code + "\"}");
    }
}
