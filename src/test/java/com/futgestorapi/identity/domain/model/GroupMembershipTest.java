package com.futgestorapi.identity.domain.model;

import java.util.UUID;

import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GroupMembershipTest {

    private final GroupId groupA = new GroupId(UUID.randomUUID());
    private final GroupId groupB = new GroupId(UUID.randomUUID());

    @Test
    void onlyAnActiveManagerCanManageTheGroup() {
        UserId user = UserId.newId();

        assertThat(new GroupMembership(user, groupA, GroupRole.MANAGER, true).canManageGroup()).isTrue();
        assertThat(new GroupMembership(user, groupA, GroupRole.MEMBER, true).canManageGroup()).isFalse();
        assertThat(new GroupMembership(user, groupA, GroupRole.MANAGER, false).canManageGroup()).isFalse();
    }

    @Test
    void membershipBelongsToItsGroupOnly() {
        GroupMembership membership = new GroupMembership(UserId.newId(), groupA, GroupRole.MEMBER, true);

        assertThat(membership.belongsTo(groupA)).isTrue();
        assertThat(membership.belongsTo(groupB)).isFalse();
    }

    @Test
    void deactivatingRemovesManagementPower() {
        GroupMembership manager = new GroupMembership(UserId.newId(), groupA, GroupRole.MANAGER, true);

        assertThat(manager.deactivate().canManageGroup()).isFalse();
    }
}
