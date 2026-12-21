package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.ImportOpeningBalancesCommand;
import com.futgestorapi.billing.application.port.out.ListChargesPort;
import com.futgestorapi.billing.application.port.out.ListLedgerEntriesPort;
import com.futgestorapi.billing.application.port.out.SaveChargePort;
import com.futgestorapi.billing.application.port.out.SaveLedgerEntryPort;
import com.futgestorapi.billing.application.result.ImportOpeningBalancesResult;
import com.futgestorapi.billing.application.result.ImportRowErrorResult;
import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.billing.domain.model.LedgerEntry;
import com.futgestorapi.billing.domain.model.LedgerEntryKind;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.BillableMember;
import com.futgestorapi.shared.domain.model.BillableMemberStatus;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.BillableMemberLookup;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ImportOpeningBalancesServiceTest {

    private static final LocalDate CUTOFF = LocalDate.of(2027, 1, 1);
    private static final String MANAGER = "gestor@web.test";
    private static final String HEADER = "id;nome;tipo;valor;observacao";

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final UUID memberA = UUID.randomUUID();
    private final UUID memberB = UUID.randomUUID();

    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final BillableMemberLookup members = mock(BillableMemberLookup.class);
    private final ListChargesPort listCharges = mock(ListChargesPort.class);
    private final SaveChargePort saveCharge = mock(SaveChargePort.class);
    private final ListLedgerEntriesPort listLedger = mock(ListLedgerEntriesPort.class);
    private final SaveLedgerEntryPort saveLedger = mock(SaveLedgerEntryPort.class);
    private final MonthClosureGuardService monthGuard = mock(MonthClosureGuardService.class);

    private final ImportOpeningBalancesService service = new ImportOpeningBalancesService(managerAccess, members, listCharges, saveCharge, listLedger, saveLedger, monthGuard);

    @BeforeEach
    void setUp() {
        when(members.findAllOf(group)).thenReturn(List.of(billable(memberA), billable(memberB)));
    }

    private static BillableMember billable(UUID id) {
        return new BillableMember(id, LocalDate.of(2020, 1, 1), false, BillableMemberStatus.ACTIVE);
    }

    private static byte[] csv(String... lines) {
        return String.join("\n", lines).getBytes(StandardCharsets.UTF_8);
    }

    private static String sha(byte[] content) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
    }

    private ImportOpeningBalancesCommand command(byte[] content, boolean confirm, String expectedSha) {
        return new ImportOpeningBalancesCommand(group, CUTOFF, content, confirm, expectedSha, MANAGER);
    }

    private byte[] validFile() {
        return csv(HEADER,
                memberA + ";Fulano;DIVIDA;150,50;",
                memberB + ";Beltrano;CREDITO;80,00;adiantamento",
                ";;;;");
    }

    private static void assertCode(Throwable thrown, String code) {
        assertThat(thrown).isInstanceOfSatisfying(BusinessRuleException.class,
                exception -> assertThat(exception.code()).isEqualTo(code));
    }

    @Test
    void previewValidatesAndSummarizesWithoutWriting() throws Exception {
        byte[] file = validFile();

        ImportOpeningBalancesResult result = service.execute(command(file, false, null));

        assertThat(result.valid()).isTrue();
        assertThat(result.confirmed()).isFalse();
        assertThat(result.rows()).isEqualTo(2);
        assertThat(result.skipped()).isEqualTo(1);
        assertThat(result.debtCount()).isEqualTo(1);
        assertThat(result.creditCount()).isEqualTo(1);
        assertThat(result.totalDebt()).isEqualByComparingTo("150.50");
        assertThat(result.totalCredit()).isEqualByComparingTo("80.00");
        assertThat(result.fileSha256()).isEqualTo(sha(file));
        verifyNoInteractions(saveCharge, saveLedger);
    }

    @Test
    @SuppressWarnings("unchecked")
    void confirmWritesEverythingWhenTheFileMatchesThePreview() throws Exception {
        byte[] file = validFile();

        ImportOpeningBalancesResult result = service.execute(command(file, true, sha(file)));

        assertThat(result.confirmed()).isTrue();
        ArgumentCaptor<List<Charge>> charges = ArgumentCaptor.forClass(List.class);
        verify(saveCharge).saveAll(charges.capture());
        assertThat(charges.getValue()).singleElement().satisfies(charge -> {
            assertThat(charge.isOpeningBalance()).isTrue();
            assertThat(charge.memberId()).isEqualTo(memberA);
            assertThat(charge.month()).isEqualTo(YearMonth.of(2026, 12));
            assertThat(charge.dueDate()).isEqualTo(CUTOFF);
            assertThat(charge.total()).isEqualByComparingTo("150.50");
        });
        ArgumentCaptor<List<LedgerEntry>> entries = ArgumentCaptor.forClass(List.class);
        verify(saveLedger).saveAll(entries.capture());
        assertThat(entries.getValue()).singleElement().satisfies(entry -> {
            assertThat(entry.kind()).isEqualTo(LedgerEntryKind.OPENING_CREDIT);
            assertThat(entry.memberId()).isEqualTo(memberB);
            assertThat(entry.occurredOn()).isEqualTo(CUTOFF);
            assertThat(entry.note()).isEqualTo("adiantamento");
            assertThat(entry.recordedBy()).isEqualTo(MANAGER);
        });
    }

    @Test
    void confirmWithADifferentOrMissingHashIsRejected() throws Exception {
        byte[] file = validFile();

        assertThatThrownBy(() -> service.execute(command(file, true, sha(csv(HEADER)))))
                .satisfies(thrown -> assertCode(thrown, "IMPORT_FILE_CHANGED"));
        assertThatThrownBy(() -> service.execute(command(file, true, null)))
                .satisfies(thrown -> assertCode(thrown, "IMPORT_FILE_CHANGED"));
        verifyNoInteractions(saveCharge, saveLedger);
    }

    @Test
    void anyBadRowMakesTheWholeFileInvalidAndNothingIsWritten() throws Exception {
        byte[] file = csv(HEADER,
                memberA + ";Fulano;DIVIDA;150,50;",
                memberB + ";Beltrano;XYZ;80,00;",
                UUID.randomUUID() + ";Intruso;CREDITO;10,00;",
                memberA + ";Fulano de novo;CREDITO;5,00;");

        ImportOpeningBalancesResult result = service.execute(command(file, true, sha(file)));

        assertThat(result.valid()).isFalse();
        assertThat(result.confirmed()).isFalse();
        assertThat(result.errors()).extracting(ImportRowErrorResult::line, ImportRowErrorResult::code)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(3, "CSV_INVALID_TYPE"),
                        org.assertj.core.groups.Tuple.tuple(4, "MEMBER_NOT_IN_GROUP"),
                        org.assertj.core.groups.Tuple.tuple(5, "IMPORT_DUPLICATE_MEMBER"));
        verifyNoInteractions(saveCharge, saveLedger);
    }

    @Test
    void membersThatAlreadyHaveAnOpeningBalanceAreReported() throws Exception {
        Charge existing = Charge.openingBalance(group, memberA, YearMonth.of(2026, 12), CUTOFF, "Saldo inicial",
                new java.math.BigDecimal("10.00"));
        when(listCharges.findByGroupAndMember(group, memberA)).thenReturn(List.of(existing));
        byte[] file = csv(HEADER, memberA + ";Fulano;CREDITO;5,00;");

        ImportOpeningBalancesResult result = service.execute(command(file, false, null));

        assertThat(result.valid()).isFalse();
        assertThat(result.errors()).singleElement().satisfies(error -> {
            assertThat(error.code()).isEqualTo("OPENING_BALANCE_ALREADY_SET");
            assertThat(error.line()).isEqualTo(2);
        });
    }

    @Test
    void aDebtIsRejectedWhenThePreviousMonthIsAlreadyBilled() throws Exception {
        Charge regular = Charge.issue(group, memberA, YearMonth.of(2026, 12), LocalDate.of(2026, 12, 10),
                List.of(com.futgestorapi.billing.domain.model.ChargeLine.monthlyFee("Mensalidade",
                        new java.math.BigDecimal("60.00"))));
        when(listCharges.findByGroupAndMember(group, memberA)).thenReturn(List.of(regular));
        byte[] file = csv(HEADER, memberA + ";Fulano;DIVIDA;5,00;");

        ImportOpeningBalancesResult result = service.execute(command(file, false, null));

        assertThat(result.errors()).singleElement()
                .satisfies(error -> assertThat(error.code()).isEqualTo("OPENING_MONTH_ALREADY_BILLED"));
    }

    @Test
    void aFileWithOnlyTheHeaderHasNoRows() throws Exception {
        ImportOpeningBalancesResult result = service.execute(command(csv(HEADER), false, null));

        assertThat(result.valid()).isFalse();
        assertThat(result.errors()).singleElement().satisfies(error -> {
            assertThat(error.code()).isEqualTo("IMPORT_NO_ROWS");
            assertThat(error.line()).isZero();
        });
    }

    @Test
    void windows1252FilesAreDecoded() throws Exception {
        byte[] file = String.join("\n", HEADER, memberA + ";José;DÍVIDA;10,00;Ação de saldo")
                .getBytes(Charset.forName("windows-1252"));

        ImportOpeningBalancesResult result = service.execute(command(file, false, null));

        assertThat(result.valid()).isTrue();
        assertThat(result.rows()).isEqualTo(1);
    }

    @Test
    void emptyOversizedAndMisdatedFilesAreRejected() {
        assertThatThrownBy(() -> service.execute(command(new byte[0], false, null)))
                .satisfies(thrown -> assertCode(thrown, "IMPORT_FILE_EMPTY"));
        assertThatThrownBy(() -> service.execute(command(new byte[513 * 1024], false, null)))
                .satisfies(thrown -> assertCode(thrown, "IMPORT_FILE_TOO_LARGE"));
        assertThatThrownBy(() -> service.execute(new ImportOpeningBalancesCommand(
                group, LocalDate.of(2027, 1, 15), csv(HEADER), false, null, MANAGER)))
                .satisfies(thrown -> assertCode(thrown, "OPENING_CUTOFF_NOT_MONTH_START"));
        verifyNoInteractions(saveCharge, saveLedger);
    }

    @Test
    void nonManagerIsBlockedBeforeAnythingIsRead() {
        doThrow(new IllegalStateException("sem acesso")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> service.execute(command(validFile(), false, null)))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(listCharges, listLedger, saveCharge, saveLedger);
    }
}
