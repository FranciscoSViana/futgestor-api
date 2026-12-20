package com.futgestorapi.identity.support;

import com.futgestorapi.identity.application.port.out.*;
import com.futgestorapi.identity.domain.model.*;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.*;

/**
 * "Banco" em memória que implementa todas as portas de identidade, para testes sem infraestrutura.
 */
public final class FakeIdentityStore implements
        LoadMembershipPort, SaveMembershipPort, LoadUserPort, SaveUserPort, LoadInvitationPort, SaveInvitationPort {

    public final Map<UserId, UserAccount> users = new HashMap<>();
    public final List<GroupMembership> memberships = new ArrayList<>();
    public final Map<InvitationId, Invitation> invitations = new LinkedHashMap<>();

    public UserAccount addActiveUser(String email) {
        UserAccount account = UserAccount.invite(UserId.newId(), new Email(email), "Pessoa Teste").activate("hash");
        users.put(account.id(), account);
        return account;
    }

    public UserAccount addMember(GroupId groupId, GroupRole role, boolean active, String email) {
        UserAccount account = addActiveUser(email);
        memberships.add(new GroupMembership(account.id(), groupId, role, active));
        return account;
    }

    @Override
    public Optional<GroupMembership> find(UserId userId, GroupId groupId) {
        return memberships.stream()
                .filter(m -> m.userId().equals(userId) && m.groupId().equals(groupId))
                .findFirst();
    }

    @Override
    public boolean existsActiveMemberWithEmail(GroupId groupId, Email email) {
        return memberships.stream().anyMatch(m -> m.active()
                && m.groupId().equals(groupId)
                && users.containsKey(m.userId())
                && users.get(m.userId()).email().equals(email));
    }

    @Override
    public GroupMembership save(GroupMembership membership) {
        memberships.removeIf(m -> m.userId().equals(membership.userId()) && m.groupId().equals(membership.groupId()));
        memberships.add(membership);
        return membership;
    }

    @Override
    public Optional<UserAccount> findByEmail(Email email) {
        return users.values().stream().filter(u -> u.email().equals(email)).findFirst();
    }

    @Override
    public UserAccount save(UserAccount account) {
        users.put(account.id(), account);
        return account;
    }

    @Override
    public Optional<Invitation> findByTokenHash(String tokenHash) {
        return invitations.values().stream().filter(i -> i.tokenHash().equals(tokenHash)).findFirst();
    }

    @Override
    public Invitation save(Invitation invitation) {
        invitations.put(invitation.id(), invitation);
        return invitation;
    }
}
