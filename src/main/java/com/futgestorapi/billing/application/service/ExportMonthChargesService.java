package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.ExportMonthChargesCommand;
import com.futgestorapi.billing.application.port.in.ExportMonthChargesUseCase;
import com.futgestorapi.billing.application.port.in.ListMonthChargesUseCase;
import com.futgestorapi.billing.application.port.out.RenderMonthChargesPdfPort;
import com.futgestorapi.billing.application.result.ChargeResult;
import com.futgestorapi.billing.application.result.ChargeStatusTotalResult;
import com.futgestorapi.billing.application.result.ExportFileResult;
import com.futgestorapi.billing.domain.model.CsvWriter;
import com.futgestorapi.billing.domain.model.ExportFormat;
import com.futgestorapi.billing.domain.model.PtBrFormat;
import com.futgestorapi.shared.domain.model.MemberName;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberDirectoryLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.Collator;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Exporta as cobranças de um mês, por membro e com totais por situação, em CSV ou PDF. Só para gestor.
 */
@Service
@Transactional(readOnly = true)
public class ExportMonthChargesService implements ExportMonthChargesUseCase {

    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private static final String BYTE_ORDER_MARK = "\uFEFF";

    private final ManagerAccess managerAccess;
    private final ListMonthChargesUseCase listMonthCharges;
    private final MemberDirectoryLookup memberDirectory;
    private final RenderMonthChargesPdfPort pdfRenderer;

    public ExportMonthChargesService(
            ManagerAccess managerAccess, ListMonthChargesUseCase listMonthCharges,
            MemberDirectoryLookup memberDirectory, RenderMonthChargesPdfPort pdfRenderer) {
        this.managerAccess = managerAccess;
        this.listMonthCharges = listMonthCharges;
        this.memberDirectory = memberDirectory;
        this.pdfRenderer = pdfRenderer;
    }

    @Override
    public ExportFileResult execute(ExportMonthChargesCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());
        YearMonth month = command.month();

        Map<UUID, String> names = memberDirectory.findAllOf(command.groupId()).stream()
                .collect(Collectors.toMap(MemberName::memberId, MemberName::fullName, (first, second) -> first));
        Collator collator = Collator.getInstance(Locale.of("pt", "BR"));
        List<ChargeResult> charges = listMonthCharges.execute(command.groupId(), month).stream()
                .sorted(Comparator.comparing((ChargeResult charge) -> nameOf(names, charge), collator)
                        .thenComparing(ChargeResult::dueDate))
                .toList();
        List<ChargeStatusTotalResult> totals = totalsByStatus(charges);
        String baseName = "cobrancas-" + month;

        // NOVO: if em vez de switch sobre enum (o switch gera a classe sintética ...Service$1, barrada pelo ArchUnit)
        if (command.format() == ExportFormat.PDF) { // NOVO
            return new ExportFileResult(baseName + ".pdf", ExportFormat.PDF.contentType(), // NOVO
                    pdfRenderer.render(month, charges, names, totals, LocalDate.now(ZONE))); // NOVO
        } // NOVO
        return new ExportFileResult(baseName + ".csv", ExportFormat.CSV.contentType(), // NOVO
                (BYTE_ORDER_MARK + csv(month, charges, names, totals)).getBytes(StandardCharsets.UTF_8)); // NOVO
    }

    private static String nameOf(Map<UUID, String> names, ChargeResult charge) {
        return names.getOrDefault(charge.memberId(), charge.memberId().toString());
    }

    private static List<ChargeStatusTotalResult> totalsByStatus(List<ChargeResult> charges) {
        Map<String, List<ChargeResult>> byStatus = charges.stream()
                .collect(Collectors.groupingBy(charge -> charge.status().name(), TreeMap::new, Collectors.toList()));
        return byStatus.entrySet().stream()
                .map(entry -> new ChargeStatusTotalResult(
                        entry.getKey(), entry.getValue().size(),
                        sum(entry.getValue(), ChargeResult::total),
                        sum(entry.getValue(), ChargeResult::paidAmount),
                        sum(entry.getValue(), ChargeResult::outstanding)))
                .toList();
    }

    private static BigDecimal sum(List<ChargeResult> charges, Function<ChargeResult, BigDecimal> value) {
        return charges.stream().map(value).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static String csv(
            YearMonth month, List<ChargeResult> charges, Map<UUID, String> names,
            List<ChargeStatusTotalResult> totals) {
        List<List<String>> rows = new ArrayList<>();
        rows.add(List.of("Cobranças do mês", PtBrFormat.month(month)));
        rows.add(List.of());
        rows.add(List.of("Membro", "Vencimento", "Total", "Pago", "Em aberto", "Situação", "Ajuste"));
        for (ChargeResult charge : charges) {
            rows.add(List.of(
                    CsvWriter.safeText(nameOf(names, charge)), PtBrFormat.date(charge.dueDate()),
                    PtBrFormat.plain(charge.total()), PtBrFormat.plain(charge.paidAmount()),
                    PtBrFormat.plain(charge.outstanding()), charge.status().name(),
                    charge.adjustsChargeId() != null ? "Sim" : "Não"));
        }
        rows.add(List.of());
        rows.add(List.of("Totais por situação"));
        rows.add(List.of("Situação", "Quantidade", "Total", "Pago", "Em aberto"));
        for (ChargeStatusTotalResult total : totals) {
            rows.add(List.of(
                    total.status(), String.valueOf(total.count()), PtBrFormat.plain(total.total()),
                    PtBrFormat.plain(total.paid()), PtBrFormat.plain(total.outstanding())));
        }
        return CsvWriter.write(rows);
    }
}
