package com.futgestorapi.identity.domain.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserAccountTest {

    private static UserAccount invited() {
        return UserAccount.invite(UserId.newId(), new Email("joao@exemplo.com"), "  João da Silva ");
    }

    @Test
    void invitedAccountIsPendingWithoutPasswordAndCannotLogin() {
        UserAccount account = invited();

        assertThat(account.status()).isEqualTo(UserStatus.PENDING);
        assertThat(account.passwordHash()).isNull();
        assertThat(account.canLogin()).isFalse();
        assertThat(account.fullName()).isEqualTo("João da Silva");
    }

    @Test
    void activatingSetsPasswordHashAndAllowsLogin() {
        UserAccount account = invited().activate("$2a$hash");

        assertThat(account.status()).isEqualTo(UserStatus.ACTIVE);
        assertThat(account.canLogin()).isTrue();
    }

    @Test
    void cannotActivateTwice() {
        UserAccount active = invited().activate("$2a$hash");

        assertThatThrownBy(() -> active.activate("outro")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void activeAccountRequiresPasswordHash() {
        assertThatThrownBy(() -> invited().activate(" ")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> invited().activate(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void disabledAccountCannotLogin() {
        assertThat(invited().activate("$2a$hash").disable().canLogin()).isFalse();
    }

    @Test
    void toStringNeverExposesPasswordHash() {
        assertThat(invited().activate("segredo-do-hash").toString()).doesNotContain("segredo-do-hash");
    }

    @Test
    void rejectsBlankName() {
        assertThatThrownBy(() -> UserAccount.invite(UserId.newId(), new Email("a@b.com"), "   "))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
