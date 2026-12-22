package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.GetDelinquencyReportCommand;
import com.futgestorapi.billing.application.port.in.ExportDelinquencyReportUseCase;
import com.futgestorapi.billing.application.port.in.GetDelinquencyReportUseCase;
import com.futgestorapi.billing.application.result.DelinquencyReportResult;
import com.futgestorapi.billing.application.result.DelinquentMemberResult;
import com.futgestorapi.billing.application.result.ExportFileResult;
import com.futgestorapi.billing.domain.model.CsvWriter;
import com.futgestorapi.billing.domain.model.ExportFormat;
import com.futgestorapi.billing.domain.model.PtBrFormat;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Inadimplência em CSV (Excel pt-BR). A permissão de gestor é conferida pelo relatório que ele usa.
 */
@Service
@Transactional(readOnly = true)
public class ExportDelinquencyReportService implements ExportDelinquencyReportUseCase {

    private static final String BYTE_ORDER_MARK = "\uFEFF";

    private final GetDelinquencyReportUseCase getReport;

    public ExportDelinquencyReportService(GetDelinquencyReportUseCase getReport) {
        this.getReport = getReport;
    }

    @Override
    public ExportFileResult execute(GetDelinquencyReportCommand command) {
        DelinquencyReportResult report = getReport.execute(command);
        return new ExportFileResult(
                "inadimplencia-" + report.asOf() + ".csv",
                ExportFormat.CSV.contentType(),
                (BYTE_ORDER_MARK + csv(report)).getBytes(StandardCharsets.UTF_8));
    }

    private static String csv(DelinquencyReportResult report) {
        List<List<String>> rows = new ArrayList<>();
        rows.add(List.of("Inadimplência", "Posição em " + PtBrFormat.date(report.asOf())));
        rows.add(List.of());
        rows.add(List.of("Membro", "Cobranças vencidas", "Em aberto", "Vencimento mais antigo", "Dias de atraso"));
        for (DelinquentMemberResult member : report.members()) {
            rows.add(List.of(
                    CsvWriter.safeText(member.memberName()), String.valueOf(member.overdueCharges()),
                    PtBrFormat.plain(member.outstanding()), PtBrFormat.date(member.oldestDueDate()),
                    String.valueOf(member.daysLate())));
        }
        rows.add(List.of());
        rows.add(List.of("Total em aberto", "", PtBrFormat.plain(report.totalOutstanding())));
        return CsvWriter.write(rows);
    }
}
