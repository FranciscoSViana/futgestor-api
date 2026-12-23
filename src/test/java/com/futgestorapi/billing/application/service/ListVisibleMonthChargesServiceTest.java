package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.result.ChargeResult;
import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.billing.domain.model.ChargeKind;
import com.futgestorapi.billing.domain.model.ChargeLine;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MyMemberLookup;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ListVisibleMonthChargesServiceTest {

    private static final YearMonth JAN = YearMonth.of(2027, 1);

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID ana = UUID.randomUUID();
    private final UUID bruno = UUID.randomUUID();

    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final MyMemberLookup myMemberLookup = mock(MyMemberLookup.class);
    private final ListChargesPort listCharges = mock(ListChargesPort.class);
    private final ListVisibleMonthChargesService service =
            new ListVisibleMonthChargesService(managerAccess, myMemberLookup, listCharges);

    private Charge charge(UUID member, int month) {
        return Charge.issue(group, member, YearMonth.of(2027, month), LocalDate.of(2027, month, 10),
                List.of(new ChargeLine(ChargeKind.MONTHLY_FEE, "Mensalidade", null, new BigDecimal("70.00"))));
    }

    @Test
    void managerSeesTheWholeMonth() {
        when(managerAccess.isManager("gestor@web.test", group)).thenReturn(true);
        when(listCharges.findByGroupAndMonth(group, JAN)).thenReturn(List.of(charge(ana, 1), charge(bruno, 1)));

        List<ChargeResult> result = service.execute(group, JAN, "gestor@web.test");

        assertThat(result).extracting(ChargeResult::memberId).containsExactlyInAnyOrder(ana, bruno);
        verifyNoInteractions(myMemberLookup);
    }

    @Test
    void memberSeesOnlyHisOwnChargesOfThatMonth() {
        when(managerAccess.isManager("ana@web.test", group)).thenReturn(false);
        when(myMemberLookup.findMemberId(group, "ana@web.test")).thenReturn(Optional.of(ana));
        when(listCharges.findByGroupAndMember(group, ana)).thenReturn(List.of(charge(ana, 1), charge(ana, 2)));

        List<ChargeResult> result = service.execute(group, JAN, "ana@web.test");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).memberId()).isEqualTo(ana);
        assertThat(result.get(0).month()).isEqualTo(JAN);
        verify(listCharges, never()).findByGroupAndMonth(any(), any());
    }

    @Test
    void memberWithoutALinkedCadastroSeesNothingAndTouchesNoCharges() {
        when(managerAccess.isManager("novo@web.test", group)).thenReturn(false);
        when(myMemberLookup.findMemberId(group, "novo@web.test")).thenReturn(Optional.empty());

        assertThat(service.execute(group, JAN, "novo@web.test")).isEmpty();
        verifyNoInteractions(listCharges);
    }
}
