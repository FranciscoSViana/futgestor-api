package com.futgestorapi.billing.adapter.out.persistence.mapper;

import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.billing.domain.model.ChargeId;
import com.futgestorapi.billing.domain.model.ChargeKind;
import com.futgestorapi.billing.domain.model.ChargeLine;
import com.futgestorapi.shared.domain.model.GroupId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ChargePersistenceMapperTest {

    private static final GroupId GROUP = new GroupId(UUID.randomUUID());
    private static final YearMonth JAN = YearMonth.of(2027, 1);
    private static final LocalDate DUE = LocalDate.of(2027, 1, 10);

    private final ChargePersistenceMapper mapper = new ChargePersistenceMapper();

    private static Charge twoLineCharge() {
        List<ChargeLine> lines = List.of(
                new ChargeLine(ChargeKind.MONTHLY_FEE, "Mensalidade 01/2027", null, new BigDecimal("70.00")),
                new ChargeLine(ChargeKind.SURCHARGE, "Churrasco", UUID.randomUUID(), new BigDecimal("15.00")));
        return new Charge(ChargeId.newId(), GROUP, UUID.randomUUID(), JAN, DUE, lines,
                new BigDecimal("0.00"), false, null);
    }

    @Test
    void roundTripPreservesTheCharge() {
        Charge charge = twoLineCharge();

        assertThat(mapper.toDomain(mapper.toEntity(charge))).isEqualTo(charge);
    }

    @Test
    void monthIsStoredAsFirstDayOfMonth() {
        assertThat(mapper.toEntity(twoLineCharge()).getReferenceMonth()).isEqualTo(LocalDate.of(2027, 1, 1));
    }

    @Test
    void linesKeepTheirOrder() {
        Charge charge = twoLineCharge();

        List<ChargeKind> kinds = mapper.toDomain(mapper.toEntity(charge)).lines().stream()
                .map(ChargeLine::kind)
                .toList();

        assertThat(kinds).containsExactly(ChargeKind.MONTHLY_FEE, ChargeKind.SURCHARGE);
    }

    @Test
    void adjustmentLinkSurvivesRoundTrip() {
        ChargeId original = ChargeId.newId();
        Charge adjustment = new Charge(ChargeId.newId(), GROUP, UUID.randomUUID(), JAN, DUE,
                List.of(new ChargeLine(ChargeKind.ADJUSTMENT, "Diferença do reajuste", null, new BigDecimal("5.00"))),
                new BigDecimal("0.00"), false, original);

        Charge restored = mapper.toDomain(mapper.toEntity(adjustment));

        assertThat(restored.adjustsChargeId()).isEqualTo(original);
    }
}
