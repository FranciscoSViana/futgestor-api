package com.futgestorapi.member.domain.model;

/**
 * As quatro mudanças de status permitidas; cada uma delega a regra ao próprio {@link Member}.
 */
public enum MemberStatusAction {

    PUT_ON_LEAVE {
        @Override
        public Member applyTo(Member member) {
            return member.putOnLeave();
        }
    },
    RETURN_FROM_LEAVE {
        @Override
        public Member applyTo(Member member) {
            return member.returnFromLeave();
        }
    },
    DEACTIVATE {
        @Override
        public Member applyTo(Member member) {
            return member.deactivate();
        }
    },
    REACTIVATE {
        @Override
        public Member applyTo(Member member) {
            return member.reactivate();
        }
    };

    public abstract Member applyTo(Member member);
}
