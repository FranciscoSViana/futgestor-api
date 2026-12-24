package com.futgestorapi.billing.adapter.out.persistence.mapper;

import com.futgestorapi.billing.adapter.out.persistence.entity.MemberMonthSettingJpaEntity;
import com.futgestorapi.billing.domain.model.MemberMonthSetting;
import com.futgestorapi.billing.domain.model.MonthTreatment;
import com.futgestorapi.shared.domain.model.GroupId;
import org.springframework.stereotype.Component;

import java.time.YearMonth;
import java.util.UUID;

@Component
public class MemberMonthSettingPersistenceMapper {

    public MemberMonthSettingJpaEntity toEntity(
            UUID id, GroupId groupId, YearMonth month, MemberMonthSetting setting) {
        return new MemberMonthSettingJpaEntity(
                id,
                groupId.value(),
                setting.memberId(),
                month.atDay(1),
                setting.treatment().name(),
                setting.dueDay(),
                setting.billableDays());
    }

    public MemberMonthSetting toDomain(MemberMonthSettingJpaEntity entity) {
        return new MemberMonthSetting(
                entity.getMemberId(),
                MonthTreatment.valueOf(entity.getTreatment()),
                entity.getDueDay(),
                entity.getBillableDays());
    }
}
