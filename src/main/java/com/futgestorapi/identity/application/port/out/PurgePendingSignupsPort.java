package com.futgestorapi.identity.application.port.out;

import java.time.Instant;

public interface PurgePendingSignupsPort {

    int deleteExpiredBefore(Instant cutoff);
}
