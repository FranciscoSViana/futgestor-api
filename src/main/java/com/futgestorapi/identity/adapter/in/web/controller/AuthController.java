package com.futgestorapi.identity.adapter.in.web.controller;

import com.futgestorapi.identity.adapter.in.web.dto.request.LoginRequest;
import com.futgestorapi.identity.adapter.in.web.dto.response.MeResponse;
import com.futgestorapi.identity.adapter.in.web.mapper.AuthWebMapper;
import com.futgestorapi.identity.application.port.in.GetCurrentUserUseCase;
import com.futgestorapi.identity.application.result.CurrentUserResult; // NOVO
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.shared.domain.model.GroupId; // NOVO
import com.futgestorapi.shared.tenant.GroupSummaryLookup; // NOVO
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List; // NOVO
import java.util.Locale;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final GetCurrentUserUseCase getCurrentUserUseCase;
    private final GroupSummaryLookup groupSummaryLookup; // NOVO
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();
    private final SecurityContextHolderStrategy securityContextHolderStrategy =
            SecurityContextHolder.getContextHolderStrategy();

    public AuthController(
            AuthenticationManager authenticationManager,
            GetCurrentUserUseCase getCurrentUserUseCase,
            GroupSummaryLookup groupSummaryLookup) { // NOVO
        this.authenticationManager = authenticationManager;
        this.getCurrentUserUseCase = getCurrentUserUseCase;
        this.groupSummaryLookup = groupSummaryLookup; // NOVO
    }

    /**
     * Falha de credencial lança AuthenticationException, que o GlobalExceptionHandler devolve como 401.
     */
    @PostMapping("/login")
    public MeResponse login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                        request.email().trim().toLowerCase(Locale.ROOT), request.password()));

        if (httpRequest.getSession(false) != null) {
            httpRequest.changeSessionId(); // evita fixação de sessão
        }
        SecurityContext context = securityContextHolderStrategy.createEmptyContext();
        context.setAuthentication(authentication);
        securityContextHolderStrategy.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);

        return currentUser(authentication.getName()); // NOVO
    }

    @GetMapping("/me")
    public MeResponse me(Authentication authentication) {
        return currentUser(authentication.getName()); // NOVO
    }

    /** NOVO: monta a resposta com slug e nome dos grupos ativos de cada vínculo. */
    private MeResponse currentUser(String email) {
        CurrentUserResult result = getCurrentUserUseCase.execute(new Email(email));
        List<GroupId> groupIds = result.memberships().stream().map(membership -> membership.groupId()).toList();
        return AuthWebMapper.toResponse(result, groupSummaryLookup.findActiveByIds(groupIds));
    }
}