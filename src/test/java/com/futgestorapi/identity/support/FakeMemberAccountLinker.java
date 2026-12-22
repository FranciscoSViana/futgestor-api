package com.futgestorapi.identity.support;

import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.MemberAccountLinker;

import java.util.*;

/**
 * Faz o papel do módulo de membros nos testes da identidade.
 */
public class FakeMemberAccountLinker implements MemberAccountLinker {

    /**
     * cadastros que "existem" no grupo (chave: grupo + cadastro).
     */
    public final Set<String> knownMembers = new HashSet<>();
    /**
     * cadastro -> conta vinculada.
     */
    public final Map<UUID, UUID> links = new HashMap<>();
    public int requireCalls;

    public UUID addMember(GroupId groupId) {
        UUID memberId = UUID.randomUUID();
        knownMembers.add(key(groupId, memberId));
        return memberId;
    }

    @Override
    public void requireLinkable(GroupId groupId, UUID memberId) {
        requireCalls++;
        if (!knownMembers.contains(key(groupId, memberId))) {
            throw new IllegalStateException("MEMBER_NOT_FOUND");
        }
        if (links.containsKey(memberId)) {
            throw new IllegalStateException("MEMBER_ALREADY_LINKED");
        }
    }

    @Override
    public void link(GroupId groupId, UUID memberId, UUID userId) {
        requireLinkable(groupId, memberId);
        links.put(memberId, userId);
    }

    private static String key(GroupId groupId, UUID memberId) {
        return groupId.value() + "/" + memberId;
    }
}
