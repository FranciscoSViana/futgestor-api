package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.ExportMemberStatementCommand;
import com.futgestorapi.billing.application.command.GetMemberStatementCommand;
import com.futgestorapi.billing.application.port.in.ExportMemberStatementUseCase;
import com.futgestorapi.billing.application.port.in.GetMemberStatementUseCase;
import com.futgestorapi.billing.application.port.out.RenderMemberStatementPdfPort;
import com.futgestorapi.billing.application.result.ExportFileResult;
import com.futgestorapi.billing.application.result.MemberStatementResult;
import com.futgestorapi.billing.application.result.StatementChargeResult;
import com.futgestorapi.billing.application.result.StatementEntryResult;
import com.futgestorapi.billing.domain.model.*;
import com.futgestorapi.shared.domain.model.MemberName;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberDirectoryLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Exporta o extrato de um membro em CSV ou PDF. Só para gestor.
 */
@Service
@Transactional(readOnly = true)
public class ExportMemberStatementService implements ExportMemberStatementUseCase {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final String BYTE_ORDER_MARK = "\uFEFF";

    private final ManagerAccess managerAccess;
    private final GetMemberStatementUseCase getMemberStatement;
    private final MemberDirectoryLookup memberDirectory;
    private final RenderMemberStatementPdfPort pdfRenderer;

    public ExportMemberStatementService(
            ManagerAccess managerAccess, GetMemberStatementUseCase getMemberStatement,
            MemberDirectoryLookup memberDirectory, RenderMemberStatementPdfPort pdfRenderer) {
        this.managerAccess = managerAccess;
        this.getMemberStatement = getMemberStatement;
        this.memberDirectory = memberDirectory;
        this.pdfRenderer = pdfRenderer;
    }

    @Override
    public ExportFileResult execute(ExportMemberStatementCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        MemberStatementResult statement = getMemberStatement.execute(
                new GetMemberStatementCommand(command.groupId(), command.memberId(), command.requestedBy()));
        String memberName = memberDirectory.findAllOf(command.groupId()).stream()
                .filter(member -> member.memberId().equals(command.memberId()))
                .map(MemberName::fullName)
                .findFirst()
                .orElse(command.memberId().toString());
        String baseName = "extrato-" + ExportFileNames.slug(memberName);

        // NOVO: if em vez de switch sobre enum (o switch gera a classe sintética ...Service$1, barrada pelo ArchUnit)
        if (command.format() == ExportFormat.PDF) { // NOVO
            return new ExportFileResult(baseName + ".pdf", ExportFormat.PDF.contentType(), // NOVO
                    pdfRenderer.render(memberName, statement, LocalDate.now(ZONE))); // NOVO
        } // NOVO
        return new ExportFileResult(baseName + ".csv", ExportFormat.CSV.contentType(), // NOVO
                (BYTE_ORDER_MARK + csv(memberName, statement)).getBytes(StandardCharsets.UTF_8)); // NOVO
    }

    private static String csv(String memberName, MemberStatementResult statement) {
        Map<UUID, String> monthByCharge = statement.charges().stream()
                .collect(Collectors.toMap(StatementChargeResult::id, charge -> PtBrFormat.month(charge.month())));

        List<List<String>> rows = new ArrayList<>();
        rows.add(List.of("Extrato do membro", CsvWriter.safeText(memberName)));
        rows.add(List.of("Total cobrado", PtBrFormat.plain(statement.totalCharged())));
        rows.add(List.of("Total pago", PtBrFormat.plain(statement.totalPaid())));
        rows.add(List.of("Em aberto", PtBrFormat.plain(statement.totalOutstanding())));
        rows.add(List.of("Crédito a favor", PtBrFormat.plain(statement.creditBalance())));
        rows.add(List.of());
        rows.add(List.of("Cobranças"));
        rows.add(List.of("Mês", "Vencimento", "Total", "Pago", "Em aberto", "Situação", "Ajuste"));
        for (StatementChargeResult charge : statement.charges()) {
            rows.add(List.of(
                    PtBrFormat.month(charge.month()), PtBrFormat.date(charge.dueDate()),
                    PtBrFormat.plain(charge.total()), PtBrFormat.plain(charge.paidAmount()),
                    PtBrFormat.plain(charge.outstanding()), charge.status().name(),
                    charge.adjustment() ? "Sim" : "Não"));
        }
        rows.add(List.of());
        rows.add(List.of("Lançamentos"));
        rows.add(List.of("Data", "Tipo", "Valor", "Forma", "Cobrança", "Observação"));
        for (StatementEntryResult entry : statement.entries()) {
            String chargeMonth = entry.chargeId() == null ? "" : monthByCharge.getOrDefault(entry.chargeId(), "");
            rows.add(List.of(
                    PtBrFormat.date(entry.occurredOn()), StatementLabels.kind(entry.kind()),
                    PtBrFormat.plain(entry.signedAmount()), StatementLabels.method(entry.method()),
                    chargeMonth, CsvWriter.safeText(entry.note())));
        }
        return CsvWriter.write(rows);
    }
}
