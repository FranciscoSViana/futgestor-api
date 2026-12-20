package com.futgestorapi.group.domain.model;

import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GroupDomainTest {

    private static GroupBranding branding() {
        return new GroupBranding(null, "#1B3FA0", "#D5202A", "#B8BEC6");
    }

    @Test
    void brandingAcceptsValidHexColorsAndTurnsBlankLogoIntoNull() {
        GroupBranding branding = new GroupBranding("   ", "#1B3FA0", "#d5202a", "#B8BEC6");

        assertThat(branding.logoUrl()).isNull();
        assertThat(branding.secondaryColor()).isEqualTo("#d5202a");
    }

    @Test
    void brandingRejectsInvalidColors() {
        assertThatThrownBy(() -> new GroupBranding(null, "blue", "#D5202A", "#B8BEC6"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GroupBranding(null, "#12345", "#D5202A", "#B8BEC6"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GroupBranding(null, "#1B3FA0;}", "#D5202A", "#B8BEC6"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void groupAcceptsValidSlug() {
        FootballGroup group = new FootballGroup(new GroupId(UUID.randomUUID()), "tqfc", "TQFC", true, 2005, branding());

        assertThat(group.slug()).isEqualTo("tqfc");
    }

    @Test
    void groupRejectsInvalidSlugAndBlankName() {
        GroupId id = new GroupId(UUID.randomUUID());

        assertThatThrownBy(() -> new FootballGroup(id, "TQFC", "TQFC", true, 2005, branding()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FootballGroup(id, "-tqfc", "TQFC", true, 2005, branding()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new FootballGroup(id, "tqfc", "  ", true, 2005, branding()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
