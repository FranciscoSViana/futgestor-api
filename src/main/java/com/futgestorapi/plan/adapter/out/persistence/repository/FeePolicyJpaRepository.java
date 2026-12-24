package com.futgestorapi.plan.adapter.out.persistence.repository;

import com.futgestorapi.plan.adapter.out.persistence.entity.FeePolicyJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

/**
 * A chave é o ‘id’ do grupo: cada grupo tem no máximo uma política.
 */
public interface FeePolicyJpaRepository extends JpaRepository<FeePolicyJpaEntity, UUID> {
}
