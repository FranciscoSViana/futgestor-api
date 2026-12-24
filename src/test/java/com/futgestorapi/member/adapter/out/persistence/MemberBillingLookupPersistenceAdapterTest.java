package com.futgestorapi.member.adapter.out.persistence;

import com.futgestorapi.member.application.port.out.ListMembersPort;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.MemberPosition;
import com.futgestorapi.shared.domain.model.BillableMember;
import com.futgestorapi.shared.domain.model.BillableMemberStatus;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MemberBillingLookupPersistenceAdapterTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final LocalDate JOINED = LocalDate.of(2024, 5, 10);

    private final ListMembersPort listMembers = mock(ListMembersPort.class);
    private final MemberBillingLookupPersistenceAdapter adapter =
            new MemberBillingLookupPersistenceAdapter(listMembers);

    private static Member member(MemberPosition position) {
        return Member.register(GROUP, "Fulano de Tal", null, position, JOINED, null);
    }

    @Test
    void mapsGoalkeeperAndActiveStatus() {
        Member goalkeeper = member(MemberPosition.GOALKEEPER);
        when(listMembers.findByGroup(GROUP)).thenReturn(List.of(goalkeeper));

        List<BillableMember> result = adapter.findAllOf(GROUP);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).memberId()).isEqualTo(goalkeeper.id().value());
        assertThat(result.get(0).goalkeeper()).isTrue();
        assertThat(result.get(0).status()).isEqualTo(BillableMemberStatus.ACTIVE);
        assertThat(result.get(0).joinedOn()).isEqualTo(JOINED);
    }

    @Test
    void mapsOutfieldOnLeaveAndInactive() {
        Member onLeave = member(MemberPosition.OUTFIELD).putOnLeave();
        Member inactive = member(MemberPosition.OUTFIELD).deactivate();
        when(listMembers.findByGroup(GROUP)).thenReturn(List.of(onLeave, inactive));

        List<BillableMember> result = adapter.findAllOf(GROUP);

        assertThat(result).extracting(BillableMember::goalkeeper).containsOnly(false);
        assertThat(result).extracting(BillableMember::status)
                .containsExactly(BillableMemberStatus.ON_LEAVE, BillableMemberStatus.INACTIVE);
    }

    @Test
    void returnsEmptyListForGroupWithoutMembers() {
        when(listMembers.findByGroup(GROUP)).thenReturn(List.of());

        assertThat(adapter.findAllOf(GROUP)).isEmpty();
    }
}
