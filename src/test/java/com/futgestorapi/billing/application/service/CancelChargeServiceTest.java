package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.CancelChargeCommand;
import com.futgestorapi.billing.application.port.out.LoadChargePort;
import com.futgestorapi.billing.application.port.out.SaveChargePort;
import com.futgestorapi.billing.application.result.CancelChargeResult;
import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.billing.domain.model.ChargeKind;
import com.futgestorapi.billing.domain.model.ChargeLine;
import com.futgestorapi.billing.domain.model.ChargeStatus;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.exception.NotFoundException;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CancelChargeServiceTest {

    private static final String MANAGER = "gestor@web.test";

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID member = UUID.randomUUID();

    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final LoadChargePort loadCharge = mock(LoadChargePort.class);
    private final SaveChargePort saveCharge = mock(SaveChargePort.class);
    private final MonthClosureGuardService monthGuard = mock(MonthClosureGuardService.class);

    private final CancelChargeService service = new CancelChargeService(managerAccess, loadCharge, saveCharge, monthGuard);

    @BeforeEach
    void stubSave() {
        when(saveCharge.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    private Charge charge() {
        return Charge.issue(group, member, YearMonth.of(2027, 1), LocalDate.of(2027, 1, 10),
                List.of(new ChargeLine(ChargeKind.MONTHLY_FEE, "Mensalidade", null, new BigDecimal("70.00"))));
    }

    private CancelChargeResult cancel(Charge charge) {
        when(loadCharge.findByIdAndGroupForUpdate(charge.id(), group)).thenReturn(Optional.of(charge));
        return service.execute(new CancelChargeCommand(group, charge.id().value(), MANAGER));
    }

    private static void assertCode(Throwable thrown, String code) {
        assertThat(thrown).isInstanceOfSatisfying(BusinessRuleException.class,
                exception -> assertThat(exception.code()).isEqualTo(code));
    }

    @Test
    void cancelsAnUnpaidCharge() {
        assertThat(cancel(charge()).status()).isEqualTo(ChargeStatus.CANCELLED);
    }

    @Test
    void chargeWithPaymentCannotBeCancelled() {
        Charge paid = charge().applyPayment(new BigDecimal("10.00"));

        assertThatThrownBy(() -> cancel(paid)).satisfies(thrown -> assertCode(thrown, "CHARGE_HAS_PAYMENTS"));
        verify(saveCharge, never()).save(any());
    }

    @Test
    void alreadyCancelledChargeIsRejected() {
        Charge cancelled = charge().cancel();

        assertThatThrownBy(() -> cancel(cancelled)).satisfies(thrown -> assertCode(thrown, "CHARGE_ALREADY_CANCELLED"));
    }

    @Test
    void unknownChargeIsNotFound() {
        UUID id = UUID.randomUUID();
        when(loadCharge.findByIdAndGroupForUpdate(any(), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new CancelChargeCommand(group, id, MANAGER)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void nonManagerCannotCancel() {
        doThrow(new IllegalStateException("negado")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> service.execute(new CancelChargeCommand(group, UUID.randomUUID(), "comum@web.test")))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(loadCharge, saveCharge);
    }
}
