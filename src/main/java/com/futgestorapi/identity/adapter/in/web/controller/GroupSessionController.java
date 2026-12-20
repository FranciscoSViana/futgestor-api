package com.futgestorapi.identity.adapter.in.web.controller;

import com.futgestorapi.identity.adapter.in.web.dto.response.GroupMeResponse;
import com.futgestorapi.identity.application.port.in.GetCurrentUserUseCase;
import com.futgestorapi.identity.application.result.CurrentUserResult;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.GroupMembership;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.TenantContext;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/g/{slug}")
public class GroupSessionController {

    private final GetCurrentUserUseCase getCurrentUserUseCase;

    public GroupSessionController(GetCurrentUserUseCase getCurrentUserUseCase) {
        this.getCurrentUserUseCase = getCurrentUserUseCase;
    }

    /**
     * O filtro de tenant já garantiu o vínculo ativo; o grupo vem do TenantContext, não da URL.
     */
    @GetMapping("/me")
    public GroupMeResponse me(@PathVariable String slug, Authentication authentication) {
        GroupId groupId = TenantContext.require();
        CurrentUserResult user = getCurrentUserUseCase.execute(new Email(authentication.getName()));
        GroupMembership membership = user.memberships().stream()
                .filter(candidate -> candidate.groupId().equals(groupId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Vínculo ausente depois da verificação do tenant."));
        return new GroupMeResponse(groupId.value(), slug, user.fullName(), membership.role().name());
    }
}
