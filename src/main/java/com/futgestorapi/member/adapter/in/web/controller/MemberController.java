package com.futgestorapi.member.adapter.in.web.controller;

import com.futgestorapi.member.adapter.in.web.dto.request.ChangeMemberStatusRequest;
import com.futgestorapi.member.adapter.in.web.dto.request.RegisterMemberRequest;
import com.futgestorapi.member.adapter.in.web.dto.request.UpdateMemberRequest;
import com.futgestorapi.member.adapter.in.web.dto.response.MemberResponse;
import com.futgestorapi.member.adapter.in.web.mapper.MemberWebMapper;
import com.futgestorapi.member.application.port.in.*;
import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.member.domain.model.MemberStatus;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.TenantContext;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Grupo = TenantContext (preenchido pelo filtro, só para quem é membro). Escrita: o papel de gestor é
 * conferido nos serviços e vira 403 pelo GlobalExceptionHandler.
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/members")
public class MemberController {

    private final RegisterMemberUseCase registerMemberUseCase;
    private final UpdateMemberUseCase updateMemberUseCase;
    private final ChangeMemberStatusUseCase changeMemberStatusUseCase;
    private final GetMemberUseCase getMemberUseCase;
    private final ListMembersUseCase listMembersUseCase;

    public MemberController(
            RegisterMemberUseCase registerMemberUseCase,
            UpdateMemberUseCase updateMemberUseCase,
            ChangeMemberStatusUseCase changeMemberStatusUseCase,
            GetMemberUseCase getMemberUseCase,
            ListMembersUseCase listMembersUseCase) {
        this.registerMemberUseCase = registerMemberUseCase;
        this.updateMemberUseCase = updateMemberUseCase;
        this.changeMemberStatusUseCase = changeMemberStatusUseCase;
        this.getMemberUseCase = getMemberUseCase;
        this.listMembersUseCase = listMembersUseCase;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MemberResponse register(
            @Valid @RequestBody RegisterMemberRequest request, Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return MemberWebMapper.toResponse(registerMemberUseCase.execute(
                MemberWebMapper.toCommand(request, groupId, authentication.getName())));
    }

    @PutMapping("/{id}")
    public MemberResponse update(
            @PathVariable("id") UUID id,
            @Valid @RequestBody UpdateMemberRequest request,
            Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return MemberWebMapper.toResponse(updateMemberUseCase.execute(
                MemberWebMapper.toCommand(request, groupId, new MemberId(id), authentication.getName())));
    }

    @PostMapping("/{id}/status")
    public MemberResponse changeStatus(
            @PathVariable("id") UUID id,
            @Valid @RequestBody ChangeMemberStatusRequest request,
            Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return MemberWebMapper.toResponse(changeMemberStatusUseCase.execute(
                MemberWebMapper.toCommand(request, groupId, new MemberId(id), authentication.getName())));
    }

    @GetMapping
    public List<MemberResponse> list(@RequestParam(name = "status", required = false) MemberStatus status) {
        return listMembersUseCase.execute(TenantContext.require(), status).stream()
                .map(MemberWebMapper::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public MemberResponse get(@PathVariable("id") UUID id) {
        return MemberWebMapper.toResponse(getMemberUseCase.execute(TenantContext.require(), new MemberId(id)));
    }
}
