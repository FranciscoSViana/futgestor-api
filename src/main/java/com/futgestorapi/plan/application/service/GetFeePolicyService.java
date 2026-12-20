package com.futgestorapi.plan.application.service;

import com.futgestorapi.plan.application.port.in.GetFeePolicyUseCase;
import com.futgestorapi.plan.application.port.out.LoadFeePolicyPort;
import com.futgestorapi.plan.application.result.FeePolicyResult;
import com.futgestorapi.plan.domain.model.FeePolicy;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class GetFeePolicyService implements GetFeePolicyUseCase {

    private final LoadFeePolicyPort loadFeePolicyPort;

    public GetFeePolicyService(LoadFeePolicyPort loadFeePolicyPort) {
        this.loadFeePolicyPort = loadFeePolicyPort;
    }

    @Override
    public FeePolicyResult execute(GroupId groupId) {
        FeePolicy policy = loadFeePolicyPort.findByGroup(groupId).orElseGet(() -> FeePolicy.defaults(groupId));
        return FeePolicyResult.from(policy);
    }
}
