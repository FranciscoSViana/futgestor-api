package com.futgestorapi.plan.application.port.out;

import com.futgestorapi.plan.domain.model.MemberFeeExemption;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.List;

public interface ListFeeExemptionsPort {

    /**
     * Ordenadas pelo mês de início.
     */
    List<MemberFeeExemption> findByGroup(GroupId groupId);
}
