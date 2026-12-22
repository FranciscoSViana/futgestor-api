package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.ExportMonthChargesCommand;
import com.futgestorapi.billing.application.port.in.ListMonthChargesUseCase;
import com.futgestorapi.billing.application.port.out.RenderMonthChargesPdfPort;
import com.futgestorapi.billing.application.result.ChargeResult;
import com.futgestorapi.billing.application.result.ExportFileResult;
import com.futgestorapi.billing.domain.model.ChargeStatus;
import com.futgestorapi.billing.domain.model.ExportFormat;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.MemberName;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberDirectoryLookup;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ExportMonthChargesServiceTest {

    private static final String MANAGER = "gestor@web.test";
    private static final YearMonth MONTH = YearMonth.of(2027, 1);
    private static final ChargeStatus STATUS = ChargeStatus.values()[0];

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID bruno = UUID.randomUUID();
    private final UUID alvaro = UUID.randomUUID();
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final ListMonthChargesUseCase listCharges = mock(ListMonthChargesUseCase.class);
    private final MemberDirectoryLookup directory = mock(MemberDirectoryLookup.class);
    private final RenderMonthChargesPdfPort pdf = mock(RenderMonthChargesPdfPort.class);
    private final ExportMonthChargesService service =
            new ExportMonthChargesService(managerAccess, listCharges, directory, pdf);

    private ChargeResult charge(UUID memberId, String total, String paid) {
        BigDecimal totalValue = new BigDecimal(total);
        BigDecimal paidValue = new BigDecimal(paid);
        return new ChargeResult(UUID.randomUUID(), memberId, MONTH, LocalDate.of(2027, 1, 10), List.of(),
                totalValue, paidValue, totalValue.subtract(paidValue), STATUS, null);
    }

    private void givenTwoCharges() {
        when(directory.findAllOf(group)).thenReturn(List.of(
                new MemberName(bruno, "Bruno Lima"), new MemberName(alvaro, "Álvaro Souza")));
        when(listCharges.execute(group, MONTH)).thenReturn(List.of(
                charge(bruno, "100.00", "50.00"), charge(alvaro, "200.00", "0.00")));
    }

    @Test
    void csvListsMembersInAlphabeticalOrderWithTotalsPerStatus() {
        givenTwoCharges();

        ExportFileResult result = service.execute(new ExportMonthChargesCommand(group, MONTH, ExportFormat.CSV, MANAGER));

        String csv = new String(result.content(), StandardCharsets.UTF_8);
        assertThat(csv).startsWith("\uFEFFCobranças do mês;01/2027\r\n")
                .contains("Álvaro Souza;10/01/2027;200,00;0,00;200,00;" + STATUS.name() + ";Não\r\n")
                .contains("Bruno Lima;10/01/2027;100,00;50,00;50,00;" + STATUS.name() + ";Não\r\n")
                .contains("Situação;Quantidade;Total;Pago;Em aberto\r\n")
                .contains(STATUS.name() + ";2;300,00;50,00;250,00\r\n");
        assertThat(csv.indexOf("Álvaro")).isLessThan(csv.indexOf("Bruno"));
        assertThat(result.fileName()).isEqualTo("cobrancas-2027-01.csv");
        assertThat(result.contentType()).isEqualTo("text/csv;charset=UTF-8");
    }

    @Test
    void emptyMonthHasOnlyHeadersAndNoTotals() {
        when(directory.findAllOf(group)).thenReturn(List.of());
        when(listCharges.execute(group, MONTH)).thenReturn(List.of());

        ExportFileResult result = service.execute(new ExportMonthChargesCommand(group, MONTH, ExportFormat.CSV, MANAGER));

        String csv = new String(result.content(), StandardCharsets.UTF_8);
        assertThat(csv).contains("Membro;Vencimento;Total;Pago;Em aberto;Situação;Ajuste\r\n")
                .endsWith("Situação;Quantidade;Total;Pago;Em aberto\r\n");
    }

    @Test
    void pdfIsRenderedByThePortAndReturnedAsIs() {
        givenTwoCharges();
        byte[] fakePdf = {9, 8, 7};
        when(pdf.render(eq(MONTH), any(), any(), any(), any(LocalDate.class))).thenReturn(fakePdf);

        ExportFileResult result = service.execute(new ExportMonthChargesCommand(group, MONTH, ExportFormat.PDF, MANAGER));

        assertThat(result.content()).isEqualTo(fakePdf);
        assertThat(result.fileName()).isEqualTo("cobrancas-2027-01.pdf");
        assertThat(result.contentType()).isEqualTo("application/pdf");
    }

    @Test
    void nonManagerIsBlockedBeforeAnythingIsRead() {
        doThrow(new IllegalStateException("sem acesso")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> service.execute(
                new ExportMonthChargesCommand(group, MONTH, ExportFormat.CSV, "intruso")))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(listCharges, directory, pdf);
    }
}
