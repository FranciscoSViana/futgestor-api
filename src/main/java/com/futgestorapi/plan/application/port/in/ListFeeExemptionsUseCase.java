package com.futgestorapi.plan.application.port.in;

import com.futgestorapi.plan.application.result.FeeExemptionResult;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.List;
import java.util.UUID;

public interface ListFeeExemptionsUseCase {

    /**
     * {@code memberId} nulo lista as isenções de todos os membros do grupo.
     */
    List<FeeExemptionResult> execute(GroupId groupId, UUID memberId);
}
