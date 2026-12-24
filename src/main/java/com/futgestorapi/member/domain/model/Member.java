package com.futgestorapi.member.domain.model;

import com.futgestorapi.member.domain.exception.InvalidMemberDataException;
import com.futgestorapi.member.domain.exception.InvalidMemberStatusTransitionException;
import com.futgestorapi.member.domain.exception.MemberAlreadyAnonymizedException; // NOVO
import com.futgestorapi.member.domain.exception.MemberAlreadyLinkedException;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Pessoa que faz parte de um grupo. Existe com ou sem conta de login (linkedUserId opcional).
 * Imutável: cada mudança devolve uma nova instância.
 */
public record Member(
        MemberId id,
        GroupId groupId,
        String fullName,
        PhoneNumber phone,
        MemberPosition position,
        LocalDate joinedOn,
        String notes,
        MemberStatus status,
        UUID linkedUserId) {

    public static final int NAME_MAX = 120;
    public static final int NOTES_MAX = 500;
    public static final String ANONYMIZED_NAME = "Membro anonimizado"; // NOVO

    public Member {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(joinedOn, "joinedOn");
        Objects.requireNonNull(status, "status");
        fullName = normalizeName(fullName);
        notes = normalizeNotes(notes);
    }

    public static Member register(
            GroupId groupId,
            String fullName,
            PhoneNumber phone,
            MemberPosition position,
            LocalDate joinedOn,
            String notes) {
        return new Member(MemberId.newId(), groupId, fullName, phone, position, joinedOn, notes,
                MemberStatus.ACTIVE, null);
    }

    public Member updateDetails(
            String newFullName,
            PhoneNumber newPhone,
            MemberPosition newPosition,
            LocalDate newJoinedOn,
            String newNotes) {
        if (status == MemberStatus.INACTIVE) {
            throw new InvalidMemberStatusTransitionException("Membro inativo não pode ser editado. Reative-o antes.");
        }
        return new Member(id, groupId, newFullName, newPhone, newPosition, newJoinedOn, newNotes, status, linkedUserId);
    }

    public Member putOnLeave() {
        if (status != MemberStatus.ACTIVE) {
            throw new InvalidMemberStatusTransitionException("Só um membro ativo pode entrar em licença.");
        }
        return withStatus(MemberStatus.ON_LEAVE);
    }

    public Member returnFromLeave() {
        if (status != MemberStatus.ON_LEAVE) {
            throw new InvalidMemberStatusTransitionException("Só um membro em licença pode voltar da licença.");
        }
        return withStatus(MemberStatus.ACTIVE);
    }

    public Member deactivate() {
        if (status == MemberStatus.INACTIVE) {
            throw new InvalidMemberStatusTransitionException("O membro já está inativo.");
        }
        return withStatus(MemberStatus.INACTIVE);
    }

    public Member reactivate() {
        if (isAnonymized()) { // NOVO
            throw new InvalidMemberStatusTransitionException("Membro anonimizado não pode ser reativado."); // NOVO
        } // NOVO
        if (status != MemberStatus.INACTIVE) {
            throw new InvalidMemberStatusTransitionException("Só um membro inativo pode ser reativado.");
        }
        return withStatus(MemberStatus.ACTIVE);
    }

    /**
     * Vincula a conta de login. Repetir o mesmo vínculo é permitido; trocar por outra conta não.
     */
    public Member linkToUser(UUID userId) {
        Objects.requireNonNull(userId, "userId");
        if (isAnonymized()) { // NOVO
            throw new InvalidMemberStatusTransitionException("Membro anonimizado não pode ser vinculado a uma conta."); // NOVO
        } // NOVO
        if (linkedUserId != null && !linkedUserId.equals(userId)) {
            throw new MemberAlreadyLinkedException();
        }
        return new Member(id, groupId, fullName, phone, position, joinedOn, notes, status, userId);
    }

    /**
     * Anonimização (LGPD): apaga o que identifica a pessoa (nome, telefone, observações e vínculo com a conta) e
     * deixa o cadastro inativo. O id, a posição e a data de entrada ficam, para que as cobranças e o histórico
     * financeiro continuem fechando. Não tem volta.
     */
    public Member anonymize() { // NOVO
        if (isAnonymized()) { // NOVO
            throw new MemberAlreadyAnonymizedException(); // NOVO
        } // NOVO
        return new Member(id, groupId, ANONYMIZED_NAME, null, position, joinedOn, null, MemberStatus.INACTIVE, null); // NOVO
    } // NOVO

    public boolean isAnonymized() { // NOVO
        return ANONYMIZED_NAME.equals(fullName); // NOVO
    } // NOVO

    public boolean isActive() {
        return status == MemberStatus.ACTIVE;
    }

    public boolean hasLogin() {
        return linkedUserId != null;
    }

    private Member withStatus(MemberStatus newStatus) {
        return new Member(id, groupId, fullName, phone, position, joinedOn, notes, newStatus, linkedUserId);
    }

    private static String normalizeName(String raw) {
        if (raw == null) {
            throw new InvalidMemberDataException("Nome é obrigatório.");
        }
        String name = raw.trim().replaceAll("\\s+", " ");
        if (name.length() < 2 || name.length() > NAME_MAX) {
            throw new InvalidMemberDataException("Nome deve ter entre 2 e " + NAME_MAX + " caracteres.");
        }
        return name;
    }

    private static String normalizeNotes(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String notes = raw.trim();
        if (notes.length() > NOTES_MAX) {
            throw new InvalidMemberDataException("Observações devem ter no máximo " + NOTES_MAX + " caracteres.");
        }
        return notes;
    }
}
