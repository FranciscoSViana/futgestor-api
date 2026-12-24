package com.futgestorapi.billing.adapter.out.persistence.repository;

import com.futgestorapi.billing.adapter.out.persistence.entity.BillingSettingsJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface BillingSettingsJpaRepository extends JpaRepository<BillingSettingsJpaEntity, UUID> {
}
