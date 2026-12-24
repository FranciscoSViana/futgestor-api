package com.futgestorapi.member.application.port.out;

import com.futgestorapi.member.domain.model.PrivacyAuditEntry;

public interface SavePrivacyAuditPort {

    PrivacyAuditEntry save(PrivacyAuditEntry entry);
}
