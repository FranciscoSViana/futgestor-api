package com.futgestorapi.shared.tenant;

import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TenantContextTest {

    @AfterEach
    void cleanUp() {
        TenantContext.clear();
    }

    @Test
    void requireFailsWhenNoGroupIsBound() {
        assertThat(TenantContext.current()).isEmpty();
        assertThatThrownBy(TenantContext::require).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void returnsTheBoundGroupUntilCleared() {
        GroupId group = new GroupId(UUID.randomUUID());

        TenantContext.set(group);
        assertThat(TenantContext.require()).isEqualTo(group);

        TenantContext.clear();
        assertThat(TenantContext.current()).isEmpty();
    }

    @Test
    void doesNotLeakAcrossThreads() throws InterruptedException {
        TenantContext.set(new GroupId(UUID.randomUUID()));
        boolean[] visibleInOtherThread = {true};

        Thread other = new Thread(() -> visibleInOtherThread[0] = TenantContext.current().isPresent());
        other.start();
        other.join();

        assertThat(visibleInOtherThread[0]).isFalse();
    }
}
