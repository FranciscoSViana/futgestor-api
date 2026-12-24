package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.command.SetCollectionConsentCommand;
import com.futgestorapi.member.application.port.out.LoadMemberPort;
import com.futgestorapi.member.application.port.out.SaveCollectionConsentPort;
import com.futgestorapi.member.application.result.CollectionConsentResult;
import com.futgestorapi.member.domain.exception.MemberNotFoundException;
import com.futgestorapi.member.domain.exception.PhoneRequiredForConsentException;
import com.futgestorapi.member.domain.model.CollectionConsent;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.member.domain.model.PhoneNumber;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class SetCollectionConsentServiceTest {

    private static final String MANAGER = "gestor@web.test";
    private static final Instant NOW = Instant.parse("2026-12-24T10:00:00Z");

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final LoadMemberPort loadMember = mock(LoadMemberPort.class);
    private final SaveCollectionConsentPort save = mock(SaveCollectionConsentPort.class);
    private final SetCollectionConsentService service = new SetCollectionConsentService(
            managerAccess, loadMember, save, Clock.fixed(NOW, ZoneOffset.UTC));

    private Member member(PhoneNumber phone) {
        Member member = Member.register(group, "Ana Souza", phone, MemberPosition.OUTFIELD, LocalDate.of(2020, 1, 1), null);
        when(loadMember.findByIdAndGroup(member.id(), group)).thenReturn(Optional.of(member));
        return member;
    }

    private void echoSave() {
        when(save.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void grantsWhenTheMemberHasAPhoneAndStampsTheCurrentTime() {
        Member ana = member(new PhoneNumber("86999998888"));
        echoSave();

        CollectionConsentResult result = service.execute(new SetCollectionConsentCommand(group, ana.id(), true, MANAGER));

        assertThat(result).isEqualTo(new CollectionConsentResult(ana.id().value(), true));
        ArgumentCaptor<CollectionConsent> saved = ArgumentCaptor.forClass(CollectionConsent.class);
        verify(save).save(saved.capture());
        assertThat(saved.getValue().updatedAt()).isEqualTo(NOW);
        assertThat(saved.getValue().groupId()).isEqualTo(group);
        verify(managerAccess).requireManager(MANAGER, group);
    }

    @Test
    void cannotGrantWithoutAPhone() {
        Member ana = member(null);

        assertThatThrownBy(() -> service.execute(new SetCollectionConsentCommand(group, ana.id(), true, MANAGER)))
                .isInstanceOf(PhoneRequiredForConsentException.class);
        verifyNoInteractions(save);
    }

    @Test
    void revokingIsAlwaysAllowedEvenWithoutAPhone() {
        Member ana = member(null);
        echoSave();

        CollectionConsentResult result = service.execute(new SetCollectionConsentCommand(group, ana.id(), false, MANAGER));

        assertThat(result.whatsapp()).isFalse();
    }

    @Test
    void aMemberOfAnotherGroupIsNotFound() {
        Member stranger = Member.register(new GroupId(UUID.randomUUID()), "Outro Grupo", null,
                MemberPosition.OUTFIELD, LocalDate.of(2020, 1, 1), null);
        when(loadMember.findByIdAndGroup(stranger.id(), group)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new SetCollectionConsentCommand(group, stranger.id(), false, MANAGER)))
                .isInstanceOf(MemberNotFoundException.class);
        verifyNoInteractions(save);
    }

    @Test
    void aNonManagerChangesNothing() {
        doThrow(new SecurityException("não é gestor")).when(managerAccess).requireManager(MANAGER, group);
        Member ana = Member.register(group, "Ana Souza", new PhoneNumber("86999998888"), MemberPosition.OUTFIELD,
                LocalDate.of(2020, 1, 1), null);

        assertThatThrownBy(() -> service.execute(new SetCollectionConsentCommand(group, ana.id(), true, MANAGER)))
                .isInstanceOf(SecurityException.class);
        verifyNoInteractions(loadMember, save);
    }
}
