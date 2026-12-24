package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.command.ListCollectionConsentsCommand;
import com.futgestorapi.member.application.port.out.ListCollectionConsentsPort;
import com.futgestorapi.member.application.result.CollectionConsentResult;
import com.futgestorapi.member.domain.model.CollectionConsent;
import com.futgestorapi.member.domain.model.MemberId;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ListCollectionConsentsServiceTest {

    private static final String MANAGER = "gestor@web.test";

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final ListCollectionConsentsPort port = mock(ListCollectionConsentsPort.class);
    private final ListCollectionConsentsService service = new ListCollectionConsentsService(managerAccess, port);

    @Test
    void returnsOnlyWhatThePortGrants() {
        MemberId ana = MemberId.newId();
        when(port.findGrantedByGroup(group)).thenReturn(List.of(
                new CollectionConsent(ana, group, true, Instant.parse("2026-12-24T10:00:00Z"))));

        List<CollectionConsentResult> result = service.execute(new ListCollectionConsentsCommand(group, MANAGER));

        assertThat(result).containsExactly(new CollectionConsentResult(ana.value(), true));
    }

    @Test
    void aNonManagerSeesNothing() {
        doThrow(new SecurityException("não é gestor")).when(managerAccess).requireManager(MANAGER, group);

        assertThatThrownBy(() -> service.execute(new ListCollectionConsentsCommand(group, MANAGER)))
                .isInstanceOf(SecurityException.class);
        verifyNoInteractions(port);
    }
}
