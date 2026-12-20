package com.futgestorapi.group.application.service;

import com.futgestorapi.group.domain.model.FootballGroup;
import com.futgestorapi.group.domain.model.GroupBranding;
import com.futgestorapi.group.domain.exception.GroupNotFoundException;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GetGroupBrandingServiceTest {

    private static final FootballGroup TQFC = new FootballGroup(
            new GroupId(UUID.randomUUID()), "tqfc", "TQFC", true, 2005,
            new GroupBranding(null, "#1B3FA0", "#D5202A", "#B8BEC6"));

    @Test
    void returnsTheGroupFoundBySlug() {
        GetGroupBrandingService service = new GetGroupBrandingService(
                slug -> "tqfc".equals(slug) ? Optional.of(TQFC) : Optional.empty());

        assertThat(service.execute("tqfc")).isEqualTo(TQFC);
    }

    @Test
    void normalizesSlugBeforeLookingItUp() {
        AtomicReference<String> received = new AtomicReference<>();
        GetGroupBrandingService service = new GetGroupBrandingService(slug -> {
            received.set(slug);
            return Optional.of(TQFC);
        });

        service.execute("  TQFC ");

        assertThat(received.get()).isEqualTo("tqfc");
    }

    @Test
    void failsWhenTheGroupDoesNotExistOrIsInactive() {
        GetGroupBrandingService service = new GetGroupBrandingService(slug -> Optional.empty());

        assertThatThrownBy(() -> service.execute("nao-existe")).isInstanceOf(GroupNotFoundException.class);
    }
}
