package com.futgestorapi.billing.adapter.out.persistence.repository;

import com.futgestorapi.billing.adapter.out.persistence.entity.BillingNotificationSettingsJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface BillingNotificationSettingsJpaRepository
        extends JpaRepository<BillingNotificationSettingsJpaEntity, UUID> {
}
