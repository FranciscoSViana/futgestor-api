package com.futgestorapi.member.adapter.in.web.controller;

import com.futgestorapi.member.adapter.in.web.dto.request.AnonymizeMemberRequest;
import com.futgestorapi.member.adapter.in.web.dto.response.AnonymizeMemberResponse;
import com.futgestorapi.member.adapter.in.web.dto.response.MemberPersonalDataResponse;
import com.futgestorapi.member.adapter.in.web.dto.response.PrivacyAuditEntryResponse;
import com.futgestorapi.member.adapter.in.web.mapper.MemberPrivacyWebMapper;
import com.futgestorapi.member.application.command.ExportMemberDataCommand;
import com.futgestorapi.member.application.command.ListPrivacyAuditCommand;
import com.futgestorapi.member.application.port.in.AnonymizeMemberUseCase;
import com.futgestorapi.member.application.port.in.ExportMemberDataUseCase;
import com.futgestorapi.member.application.port.in.ListPrivacyAuditUseCase;
import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.TenantContext;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Privacidade dos membros (LGPD): exportar os dados de uma pessoa, anonimizá-la e ver o histórico dessas ações.
 * Só para gestor; a conferência fica nos casos de uso.
 */
@RestController
@RequestMapping("/api/v1/g/{slug}/members")
public class MemberPrivacyController {

    private final ExportMemberDataUseCase exportData;
    private final AnonymizeMemberUseCase anonymize;
    private final ListPrivacyAuditUseCase listAudit;

    public MemberPrivacyController(
            ExportMemberDataUseCase exportData, AnonymizeMemberUseCase anonymize, ListPrivacyAuditUseCase listAudit) {
        this.exportData = exportData;
        this.anonymize = anonymize;
        this.listAudit = listAudit;
    }

    @GetMapping("/{memberId}/personal-data")
    public MemberPersonalDataResponse personalData(@PathVariable UUID memberId, Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return MemberPrivacyWebMapper.toResponse(exportData.execute(
                new ExportMemberDataCommand(groupId, new MemberId(memberId), authentication.getName())));
    }

    @PostMapping("/{memberId}/anonymize")
    public AnonymizeMemberResponse anonymize(
            @PathVariable UUID memberId, @Valid @RequestBody AnonymizeMemberRequest request,
            Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return MemberPrivacyWebMapper.toResponse(anonymize.execute(
                MemberPrivacyWebMapper.toCommand(request, groupId, memberId, authentication.getName())));
    }

    @GetMapping("/privacy-audit")
    public List<PrivacyAuditEntryResponse> audit(Authentication authentication) {
        GroupId groupId = TenantContext.require();
        return listAudit.execute(new ListPrivacyAuditCommand(groupId, authentication.getName())).stream()
                .map(MemberPrivacyWebMapper::toResponse)
                .toList();
    }
}
