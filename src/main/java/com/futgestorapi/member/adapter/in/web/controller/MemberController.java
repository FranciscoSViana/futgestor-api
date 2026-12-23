package com.futgestorapi.member.adapter.in.web.controller;

import com.futgestorapi.member.adapter.in.web.dto.request.ChangeMemberStatusRequest;
import com.futgestorapi.member.adapter.in.web.dto.request.RegisterMemberRequest;
import com.futgestorapi.member.adapter.in.web.dto.request.UpdateMemberRequest;
import com.futgestorapi.member.adapter.in.web.dto.response.MemberResponse;
import com.futgestorapi.member.adapter.in.web.mapper.MemberWebMapper;
import com.futgestorapi.member.application.command.LinkMyAccountCommand;
import com.futgestorapi.member.application.port.in.*;
import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.member.domain.model.MemberStatus;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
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
 * Leitura: telefone e observações são dados privados. Só o gestor os recebe; a própria pessoa recebe
 * só o seu telefone (em /me).
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/members")
public class MemberController {

    private final RegisterMemberUseCase registerMemberUseCase;
    private final UpdateMemberUseCase updateMemberUseCase;
    private final ChangeMemberStatusUseCase changeMemberStatusUseCase;
    private final GetMemberUseCase getMemberUseCase;
    private final ListMembersUseCase listMembersUseCase;
    private final LinkMyAccountUseCase linkMyAccountUseCase;
    private final GetMyMemberUseCase getMyMemberUseCase; // NOVO
    private final ManagerAccess managerAccess; // NOVO

    public MemberController(
            RegisterMemberUseCase registerMemberUseCase,
            UpdateMemberUseCase updateMemberUseCase,
            ChangeMemberStatusUseCase changeMemberStatusUseCase,
            GetMemberUseCase getMemberUseCase,
            ListMembersUseCase listMembersUseCase, LinkMyAccountUseCase linkMyAccountUseCase,
            GetMyMemberUseCase getMyMemberUseCase, // NOVO
            ManagerAccess managerAccess) { // NOVO
        this.registerMemberUseCase = registerMemberUseCase;
        this.updateMemberUseCase = updateMemberUseCase;
        this.changeMemberStatusUseCase = changeMemberStatusUseCase;
        this.getMemberUseCase = getMemberUseCase;
        this.listMembersUseCase = listMembersUseCase;
        this.linkMyAccountUseCase = linkMyAccountUseCase;
        this.getMyMemberUseCase = getMyMemberUseCase;
        this.managerAccess = managerAccess;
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

    /**
     * O gestor liga a própria conta ao cadastro {@code id} (quem também joga). Só gestor; as demais pessoas
     * entram por convite.
     */
    @PostMapping("/{id}/link-me") // NOVO
    public MemberResponse linkMyAccount(@PathVariable("id") UUID id, Authentication authentication) { // NOVO
        return MemberWebMapper.toResponse(linkMyAccountUseCase.execute( // NOVO
                new LinkMyAccountCommand(TenantContext.require(), new MemberId(id), authentication.getName()))); // NOVO
    } // NOVO

    @GetMapping
    public List<MemberResponse> list(
            @RequestParam(name = "status", required = false) MemberStatus status,
            Authentication authentication) { // NOVO
        GroupId groupId = TenantContext.require();
        boolean manager = managerAccess.isManager(authentication.getName(), groupId);
        return listMembersUseCase.execute(groupId, status).stream()
                .map(result -> MemberWebMapper.toResponse(result, manager, manager))
                .toList();
    }

    /**
     * Cadastro da pessoa logada neste grupo. Declarado antes de "/{id}" só por clareza: o caminho literal
     * "/me" já tem prioridade sobre a variável.
     */
    @GetMapping("/me") // NOVO
    public MemberResponse me(Authentication authentication) {
        GroupId groupId = TenantContext.require();
        boolean manager = managerAccess.isManager(authentication.getName(), groupId);
        return MemberWebMapper.toResponse(
                getMyMemberUseCase.execute(groupId, authentication.getName()), true, manager);
    }

    @GetMapping("/{id}")
    public MemberResponse get(@PathVariable("id") UUID id, Authentication authentication) { // NOVO: Authentication
        GroupId groupId = TenantContext.require();
        boolean manager = managerAccess.isManager(authentication.getName(), groupId);
        return MemberWebMapper.toResponse(getMemberUseCase.execute(groupId, new MemberId(id)), manager, manager);
    }
}
