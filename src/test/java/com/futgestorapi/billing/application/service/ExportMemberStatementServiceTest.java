package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.ExportMemberStatementCommand;
import com.futgestorapi.billing.application.port.in.GetMemberStatementUseCase;
import com.futgestorapi.billing.application.port.out.RenderMemberStatementPdfPort;
import com.futgestorapi.billing.application.result.ExportFileResult;
import com.futgestorapi.billing.application.result.MemberStatementResult;
import com.futgestorapi.billing.application.result.StatementChargeResult;
import com.futgestorapi.billing.application.result.StatementEntryResult;
import com.futgestorapi.billing.domain.model.ChargeStatus;
import com.futgestorapi.billing.domain.model.ExportFormat;
import com.futgestorapi.billing.domain.model.LedgerEntryKind;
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

class ExportMemberStatementServiceTest {

    private static final String MANAGER = "gestor@web.test";
    private static final ChargeStatus STATUS = ChargeStatus.values()[0];

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID memberId = UUID.randomUUID();
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final GetMemberStatementUseCase getStatement = mock(GetMemberStatementUseCase.class);
    private final MemberDirectoryLookup directory = mock(MemberDirectoryLookup.class);
    private final RenderMemberStatementPdfPort pdf = mock(RenderMemberStatementPdfPort.class);
    private final ExportMemberStatementService service =
            new ExportMemberStatementService(managerAccess, getStatement, directory, pdf);

    private MemberStatementResult statement() {
        UUID chargeId = UUID.randomUUID();
        return new MemberStatementResult(
                memberId, new BigDecimal("100.00"), new BigDecimal("40.00"), new BigDecimal("60.00"),
                new BigDecimal("5.00"),
                List.of(new StatementChargeResult(chargeId, YearMonth.of(2027, 1), LocalDate.of(2027, 1, 10),
                        new BigDecimal("100.00"), new BigDecimal("40.00"), new BigDecimal("60.00"), STATUS, false)),
                List.of(
                        new StatementEntryResult(UUID.randomUUID(), LedgerEntryKind.PAYMENT,
                                new BigDecimal("50.00"), new BigDecimal("50.00"), LocalDate.of(2027, 1, 12),
                                null, "pago em mãos", chargeId, null),
                        new StatementEntryResult(UUID.randomUUID(), LedgerEntryKind.REVERSAL,
                                new BigDecimal("10.00"), new BigDecimal("-10.00"), LocalDate.of(2027, 1, 13),
                                null, "=erro", chargeId, UUID.randomUUID())));
    }

    private void givenStatementAndName(String name) {
        when(getStatement.execute(any())).thenReturn(statement());
        when(directory.findAllOf(group)).thenReturn(List.of(new MemberName(memberId, name)));
    }

    private static String text(ExportFileResult result) {
        return new String(result.content(), StandardCharsets.UTF_8);
    }

    @Test
    void csvHasSummaryChargesAndEntries() {
        givenStatementAndName("Ana Souza");

        ExportFileResult result = service.execute(
                new ExportMemberStatementCommand(group, memberId, ExportFormat.CSV, MANAGER));

        String csv = text(result);
        assertThat(csv).startsWith("\uFEFFExtrato do membro;Ana Souza\r\n")
                .contains("Total cobrado;100,00\r\n")
                .contains("Total pago;40,00\r\n")
                .contains("Em aberto;60,00\r\n")
                .contains("Crédito a favor;5,00\r\n")
                .contains("01/2027;10/01/2027;100,00;40,00;60,00;" + STATUS.name() + ";Não\r\n")
                .contains("12/01/2027;Pagamento;50,00;;01/2027;pago em mãos\r\n")
                .contains("13/01/2027;Estorno;-10,00;;01/2027;'=erro\r\n");
    }

    @Test
    void csvIsNamedAfterTheMemberAndHasTheCsvContentType() {
        givenStatementAndName("José d'Ávila");

        ExportFileResult result = service.execute(
                new ExportMemberStatementCommand(group, memberId, ExportFormat.CSV, MANAGER));

        assertThat(result.fileName()).isEqualTo("extrato-jose-d-avila.csv");
        assertThat(result.contentType()).isEqualTo("text/csv;charset=UTF-8");
        assertThat(result.content()[0]).isEqualTo((byte) 0xEF);
    }

    @Test
    void pdfIsRenderedByThePortAndReturnedAsIs() {
        givenStatementAndName("Ana Souza");
        byte[] fakePdf = {1, 2, 3};
        when(pdf.render(eq("Ana Souza"), any(), any(LocalDate.class))).thenReturn(fakePdf);

        ExportFileResult result = service.execute(
                new ExportMemberStatementCommand(group, memberId, ExportFormat.PDF, MANAGER));

        assertThat(result.content()).isEqualTo(fakePdf);
        assertThat(result.fileName()).isEqualTo("extrato-ana-souza.pdf");
        assertThat(result.contentType()).isEqualTo("application/pdf");
    }

    @Test
    void memberMissingFromTheDirectoryFallsBackToTheId() {
        when(getStatement.execute(any())).thenReturn(statement());
        when(directory.findAllOf(group)).thenReturn(List.of());

        ExportFileResult result = service.execute(
                new ExportMemberStatementCommand(group, memberId, ExportFormat.CSV, MANAGER));

        assertThat(text(result)).contains("Extrato do membro;" + memberId + "\r\n");
        assertThat(result.fileName()).isEqualTo("extrato-" + memberId + ".csv");
    }

    @Test
    void nonManagerIsBlockedBeforeAnythingIsRead() {
        doThrow(new IllegalStateException("sem acesso")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> service.execute(
                new ExportMemberStatementCommand(group, memberId, ExportFormat.CSV, "intruso")))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(getStatement, directory, pdf);
    }
}
