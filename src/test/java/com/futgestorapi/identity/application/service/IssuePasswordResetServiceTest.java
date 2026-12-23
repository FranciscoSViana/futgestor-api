package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.command.IssuePasswordResetCommand;
import com.futgestorapi.identity.application.port.out.RecoveryDeliveryPort;
import com.futgestorapi.identity.application.result.PasswordResetIssuedResult;
import com.futgestorapi.identity.domain.exception.*;
import com.futgestorapi.identity.domain.model.GroupMembership;
import com.futgestorapi.identity.domain.model.GroupRole;
import com.futgestorapi.identity.domain.model.RecoveryChannel;
import com.futgestorapi.identity.domain.model.UserAccount;
import com.futgestorapi.identity.support.*;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IssuePasswordResetServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-23T12:00:00Z");

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final GroupId otherGroup = new GroupId(UUID.randomUUID());
    private final FakeIdentityStore identity = new FakeIdentityStore();
    private final FakeRecoveryStore recovery = new FakeRecoveryStore(identity);
    private final FakeRecoveryDelivery email = new FakeRecoveryDelivery(RecoveryChannel.EMAIL);
    private final FakeRecoveryDelivery telegram = new FakeRecoveryDelivery(RecoveryChannel.TELEGRAM);
    private final Map<UUID, UUID> memberToUser = new HashMap<>();
    private final RecoveryLinkService links = new RecoveryLinkService(
            recovery, new FakeTokenGenerator(), List.<RecoveryDeliveryPort>of(email, telegram),
            new TestClock(NOW), Duration.ofMinutes(30), "https://app.exemplo.com");
    private final IssuePasswordResetService service = new IssuePasswordResetService(
            identity, recovery, identity, recovery,
            (groupId, memberId) -> Optional.ofNullable(memberToUser.get(memberId)), links);

    private final UserAccount manager = identity.addMember(group, GroupRole.MANAGER, true, "gestor@exemplo.com");

    private UUID memberWithAccount(UserAccount account) {
        UUID memberId = UUID.randomUUID();
        memberToUser.put(memberId, account.id().value());
        return memberId;
    }

    private IssuePasswordResetCommand command(UUID memberId, RecoveryChannel channel) {
        return new IssuePasswordResetCommand(group, "gestor@exemplo.com", memberId, channel);
    }

    @Test
    void managerGetsTheLinkForAMemberWhoOnlyBelongsToThisGroup() {
        UserAccount ana = identity.addMember(group, GroupRole.MEMBER, true, "ana@exemplo.com");

        PasswordResetIssuedResult result = service.execute(command(memberWithAccount(ana), RecoveryChannel.MANUAL));

        assertThat(result.token()).isEqualTo("token-1");
        assertThat(result.delivered()).isFalse();
        assertThat(recovery.tokens.values()).singleElement().satisfies(t -> {
            assertThat(t.userId()).isEqualTo(ana.id());
            assertThat(t.requestedBy()).isEqualTo(manager.id());
        });
    }

    @Test
    void emailChannelDeliversToThePersonAndHidesTheTokenFromTheManager() {
        UserAccount ana = identity.addMember(group, GroupRole.MEMBER, true, "ana@exemplo.com");

        PasswordResetIssuedResult result = service.execute(command(memberWithAccount(ana), RecoveryChannel.EMAIL));

        assertThat(result.delivered()).isTrue();
        assertThat(result.token()).isNull();
        assertThat(email.emails).containsExactly("ana@exemplo.com");
        assertThat(email.links.get(0)).startsWith("https://app.exemplo.com/redefinir-senha?token=");
    }

    @Test
    void aFutureChannelPlugsInWithoutChangingTheFlow() {
        UserAccount ana = identity.addMember(group, GroupRole.MEMBER, true, "ana@exemplo.com");

        PasswordResetIssuedResult result = service.execute(command(memberWithAccount(ana), RecoveryChannel.TELEGRAM));

        assertThat(result.delivered()).isTrue();
        assertThat(telegram.links).hasSize(1);
        assertThat(email.links).isEmpty();
    }

    @Test
    void aChannelWithoutAnAdapterIsRefusedAndNothingIsStored() {
        UserAccount ana = identity.addMember(group, GroupRole.MEMBER, true, "ana@exemplo.com");

        assertThatThrownBy(() -> service.execute(command(memberWithAccount(ana), RecoveryChannel.WHATSAPP)))
                .isInstanceOf(RecoveryChannelUnavailableException.class);
        assertThat(recovery.tokens).isEmpty();
    }

    @Test
    void aFailedDeliveryIsReportedAsNotDelivered() {
        UserAccount ana = identity.addMember(group, GroupRole.MEMBER, true, "ana@exemplo.com");
        email.failing = true;

        PasswordResetIssuedResult result = service.execute(command(memberWithAccount(ana), RecoveryChannel.EMAIL));

        assertThat(result.delivered()).isFalse();
        assertThat(result.token()).isNull();
    }

    @Test
    void manualLinkIsRefusedWhenThePersonAlsoBelongsToAnotherGroup() {
        UserAccount ana = identity.addMember(group, GroupRole.MEMBER, true, "ana@exemplo.com");
        identity.save(new GroupMembership(ana.id(), otherGroup, GroupRole.MANAGER, true));

        assertThatThrownBy(() -> service.execute(command(memberWithAccount(ana), RecoveryChannel.MANUAL)))
                .isInstanceOf(ManualRecoveryNotAllowedException.class);
        assertThat(recovery.tokens).isEmpty();
    }

    @Test
    void manualLinkIsRefusedForAnotherManager() {
        UserAccount other = identity.addMember(group, GroupRole.MANAGER, true, "outro@exemplo.com");

        assertThatThrownBy(() -> service.execute(command(memberWithAccount(other), RecoveryChannel.MANUAL)))
                .isInstanceOf(ManualRecoveryNotAllowedException.class);
    }

    @Test
    void onlyAManagerOfTheGroupCanAsk() {
        identity.addMember(group, GroupRole.MEMBER, true, "comum@exemplo.com");
        UserAccount ana = identity.addMember(group, GroupRole.MEMBER, true, "ana@exemplo.com");

        assertThatThrownBy(() -> service.execute(new IssuePasswordResetCommand(
                group, "comum@exemplo.com", memberWithAccount(ana), RecoveryChannel.MANUAL)))
                .isInstanceOf(NotGroupManagerException.class);
        assertThatThrownBy(() -> service.execute(new IssuePasswordResetCommand(
                otherGroup, "gestor@exemplo.com", memberWithAccount(ana), RecoveryChannel.MANUAL)))
                .isInstanceOf(NotGroupManagerException.class);
    }

    @Test
    void aMemberWithoutAnAccountIsRefused() {
        assertThatThrownBy(() -> service.execute(command(UUID.randomUUID(), RecoveryChannel.MANUAL)))
                .isInstanceOf(MemberWithoutAccountException.class);
    }

    @Test
    void anAccountThatIsNotActiveInThisGroupIsRefused() {
        UserAccount ana = identity.addMember(group, GroupRole.MEMBER, false, "ana@exemplo.com");

        assertThatThrownBy(() -> service.execute(command(memberWithAccount(ana), RecoveryChannel.EMAIL)))
                .isInstanceOf(MemberWithoutAccountException.class);
    }
}
