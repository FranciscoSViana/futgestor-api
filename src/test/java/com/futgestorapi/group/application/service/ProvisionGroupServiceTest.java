package com.futgestorapi.group.application.service;

import com.futgestorapi.group.application.port.out.SaveGroupPort;
import com.futgestorapi.group.domain.model.FootballGroup;
import com.futgestorapi.shared.tenant.GroupSummary;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProvisionGroupServiceTest {

    private static final class FakeSaveGroupPort implements SaveGroupPort {
        final Set<String> taken = new HashSet<>();
        final List<FootballGroup> saved = new ArrayList<>();

        @Override
        public boolean slugExists(String slug) {
            return taken.contains(slug);
        }

        @Override
        public FootballGroup save(FootballGroup group) {
            saved.add(group);
            taken.add(group.slug());
            return group;
        }
    }

    private final FakeSaveGroupPort port = new FakeSaveGroupPort();
    private final ProvisionGroupService service = new ProvisionGroupService(port);

    @Test
    void createsActiveGroupWithDefaultPalette() {
        GroupSummary summary = service.createGroup("  Racha do Bairro ");

        assertThat(summary.slug()).isEqualTo("racha-do-bairro");
        assertThat(summary.name()).isEqualTo("Racha do Bairro");
        FootballGroup group = port.saved.get(0);
        assertThat(group.active()).isTrue();
        assertThat(group.branding().primaryColor()).isEqualTo(ProvisionGroupService.PRIMARY);
    }

    @Test
    void addsNumericSuffixWhenSlugIsTaken() {
        assertThat(service.createGroup("Racha").slug()).isEqualTo("racha");
        assertThat(service.createGroup("Racha").slug()).isEqualTo("racha-2");
        assertThat(service.createGroup("racha").slug()).isEqualTo("racha-3");
    }

    @Test
    void blankNameIsRejected() {
        assertThatThrownBy(() -> service.createGroup("   ")).isInstanceOf(IllegalArgumentException.class);
    }
}
