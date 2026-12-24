package com.futgestorapi.plan.adapter.out.persistence.repository;

import com.futgestorapi.plan.adapter.out.persistence.entity.MonthlyFeePlanJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * A chave é o ‘id’ do grupo: cada grupo tem no máximo um plano de mensalidade.
 */
public interface MonthlyFeePlanJpaRepository extends JpaRepository<MonthlyFeePlanJpaEntity, UUID> {
}
