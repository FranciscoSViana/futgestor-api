package com.futgestorapi.identity.adapter.in.web.controller;

import com.futgestorapi.identity.adapter.in.web.dto.request.ChangeMemberRoleRequest;
import com.futgestorapi.identity.adapter.in.web.dto.response.MemberRoleResponse;
import com.futgestorapi.identity.adapter.in.web.mapper.MemberRoleWebMapper;
import com.futgestorapi.identity.application.command.ListMemberRolesCommand;
import com.futgestorapi.identity.application.port.in.ChangeMemberRoleUseCase;
import com.futgestorapi.identity.application.port.in.ListMemberRolesUseCase;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.TenantContext;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Papéis (gestor/membro) de quem já tem conta no grupo. Só para gestor; a conferência fica nos casos de uso.
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/members")
public class MemberRoleController {

    private final ChangeMemberRoleUseCase changeMemberRole;
    private final ListMemberRolesUseCase listMemberRoles;

    public MemberRoleController(ChangeMemberRoleUseCase changeMemberRole, ListMemberRolesUseCase listMemberRoles) {
        this.changeMemberRole = changeMemberRole;
        this.listMemberRoles = listMemberRoles;
    }

    @GetMapping("/roles")
    public List<MemberRoleResponse> list(Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return listMemberRoles.execute(new ListMemberRolesCommand(groupId, authentication.getName())).stream()
                .map(MemberRoleWebMapper::toResponse)
                .toList();
    }

    @PutMapping("/{memberId}/role")
    public MemberRoleResponse change(
            @PathVariable UUID memberId, @Valid @RequestBody ChangeMemberRoleRequest request,
            Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return MemberRoleWebMapper.toResponse(changeMemberRole.execute(
                MemberRoleWebMapper.toCommand(request, groupId, authentication.getName(), memberId)));
    }
}
