package com.futgestorapi.member.adapter.in.web.mapper;

import com.futgestorapi.member.adapter.in.web.dto.request.SetCollectionConsentRequest;
import com.futgestorapi.member.adapter.in.web.dto.response.CollectionConsentResponse;
import com.futgestorapi.member.application.command.SetCollectionConsentCommand;
import com.futgestorapi.member.application.result.CollectionConsentResult;
import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.UUID;

public final class CollectionConsentWebMapper {

    private CollectionConsentWebMapper() {
    }

    public static SetCollectionConsentCommand toCommand(
            SetCollectionConsentRequest request, GroupId groupId, UUID memberId, String requestedBy) {
        return new SetCollectionConsentCommand(groupId, new MemberId(memberId), request.whatsapp(), requestedBy);
    }

    public static CollectionConsentResponse toResponse(CollectionConsentResult result) {
        return new CollectionConsentResponse(result.memberId(), result.whatsapp());
    }
}
