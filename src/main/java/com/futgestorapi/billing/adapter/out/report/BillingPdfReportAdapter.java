package com.futgestorapi.billing.adapter.out.report;

import com.futgestorapi.billing.application.port.out.RenderMemberStatementPdfPort;
import com.futgestorapi.billing.application.port.out.RenderMonthChargesPdfPort;
import com.futgestorapi.billing.application.result.*;
import com.futgestorapi.billing.domain.model.PtBrFormat;
import com.futgestorapi.billing.domain.model.StatementLabels;
import org.openpdf.text.*;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Gera os PDFs de cobrança (extrato do membro e cobranças do mês) com OpenPDF: A4, fonte Helvetica padrão.
 */
@Component
class BillingPdfReportAdapter implements RenderMemberStatementPdfPort, RenderMonthChargesPdfPort {

    private static final Font TITLE = FontFactory.getFont(FontFactory.HELVETICA, 16, Font.BOLD);
    private static final Font HEADING = FontFactory.getFont(FontFactory.HELVETICA, 12, Font.BOLD);
    private static final Font HEADER = FontFactory.getFont(FontFactory.HELVETICA, 9, Font.BOLD);
    private static final Font BODY = FontFactory.getFont(FontFactory.HELVETICA, 9, Font.NORMAL);
    private static final Set<String> NUMERIC_HEADERS =
            Set.of("Total", "Pago", "Em aberto", "Valor", "Quantidade");

    private interface Body {
        void write(Document document) throws DocumentException;
    }

    @Override
    public byte[] render(String memberName, MemberStatementResult statement, LocalDate issuedOn) {
        Map<UUID, String> monthByCharge = statement.charges().stream()
                .collect(Collectors.toMap(StatementChargeResult::id, charge -> PtBrFormat.month(charge.month())));
        return build(document -> {
            document.add(new Paragraph("Extrato do membro", TITLE));
            document.add(new Paragraph(memberName, HEADING));
            document.add(new Paragraph("Emitido em " + PtBrFormat.date(issuedOn), BODY));

            PdfPTable summary = new PdfPTable(new float[]{3f, 2f});
            summary.setWidthPercentage(60);
            summary.setHorizontalAlignment(Element.ALIGN_LEFT);
            summary.setSpacingBefore(10);
            summaryRow(summary, "Total cobrado", PtBrFormat.currency(statement.totalCharged()));
            summaryRow(summary, "Total pago", PtBrFormat.currency(statement.totalPaid()));
            summaryRow(summary, "Em aberto", PtBrFormat.currency(statement.totalOutstanding()));
            summaryRow(summary, "Crédito a favor", PtBrFormat.currency(statement.creditBalance()));
            document.add(summary);

            section(document, "Cobranças");
            if (statement.charges().isEmpty()) {
                document.add(new Paragraph("Nenhuma cobrança.", BODY));
            } else {
                PdfPTable charges = headerTable(new float[]{1.1f, 1.4f, 1.5f, 1.5f, 1.5f, 2.2f},
                        "Mês", "Vencimento", "Total", "Pago", "Em aberto", "Situação");
                for (StatementChargeResult charge : statement.charges()) {
                    text(charges, PtBrFormat.month(charge.month()));
                    text(charges, PtBrFormat.date(charge.dueDate()));
                    number(charges, PtBrFormat.currency(charge.total()));
                    number(charges, PtBrFormat.currency(charge.paidAmount()));
                    number(charges, PtBrFormat.currency(charge.outstanding()));
                    text(charges, charge.status().name() + (charge.adjustment() ? " (ajuste)" : ""));
                }
                document.add(charges);
            }

            section(document, "Lançamentos");
            if (statement.entries().isEmpty()) {
                document.add(new Paragraph("Nenhum lançamento.", BODY));
            } else {
                PdfPTable entries = headerTable(new float[]{1.4f, 2f, 1.6f, 1.6f, 1.2f, 3f},
                        "Data", "Tipo", "Valor", "Forma", "Cobrança", "Observação");
                for (StatementEntryResult entry : statement.entries()) {
                    text(entries, PtBrFormat.date(entry.occurredOn()));
                    text(entries, StatementLabels.kind(entry.kind()));
                    number(entries, PtBrFormat.currency(entry.signedAmount()));
                    text(entries, StatementLabels.method(entry.method()));
                    text(entries, entry.chargeId() == null ? "" : monthByCharge.getOrDefault(entry.chargeId(), ""));
                    text(entries, entry.note() == null ? "" : entry.note());
                }
                document.add(entries);
            }
        });
    }

    @Override
    public byte[] render(
            YearMonth month, List<ChargeResult> charges, Map<UUID, String> memberNames,
            List<ChargeStatusTotalResult> totals, LocalDate issuedOn) {
        return build(document -> {
            document.add(new Paragraph("Cobranças de " + PtBrFormat.month(month), TITLE));
            document.add(new Paragraph("Emitido em " + PtBrFormat.date(issuedOn), BODY));

            section(document, "Cobranças");
            if (charges.isEmpty()) {
                document.add(new Paragraph("Nenhuma cobrança neste mês.", BODY));
            } else {
                PdfPTable table = headerTable(new float[]{3f, 1.4f, 1.5f, 1.5f, 1.5f, 2f},
                        "Membro", "Vencimento", "Total", "Pago", "Em aberto", "Situação");
                for (ChargeResult charge : charges) {
                    text(table, memberNames.getOrDefault(charge.memberId(), charge.memberId().toString()));
                    text(table, PtBrFormat.date(charge.dueDate()));
                    number(table, PtBrFormat.currency(charge.total()));
                    number(table, PtBrFormat.currency(charge.paidAmount()));
                    number(table, PtBrFormat.currency(charge.outstanding()));
                    text(table, charge.status().name() + (charge.adjustsChargeId() != null ? " (ajuste)" : ""));
                }
                document.add(table);
            }

            section(document, "Totais por situação");
            if (totals.isEmpty()) {
                document.add(new Paragraph("Sem totais.", BODY));
            } else {
                PdfPTable table = headerTable(new float[]{2.5f, 1.2f, 1.8f, 1.8f, 1.8f},
                        "Situação", "Quantidade", "Total", "Pago", "Em aberto");
                for (ChargeStatusTotalResult total : totals) {
                    text(table, total.status());
                    number(table, String.valueOf(total.count()));
                    number(table, PtBrFormat.currency(total.total()));
                    number(table, PtBrFormat.currency(total.paid()));
                    number(table, PtBrFormat.currency(total.outstanding()));
                }
                document.add(table);
            }
        });
    }

    private static byte[] build(Body body) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 36, 36, 36, 36);
        try {
            PdfWriter.getInstance(document, out);
            document.open();
            body.write(document);
            document.close();
        } catch (DocumentException e) {
            throw new IllegalStateException("Falha ao gerar o PDF", e);
        }
        return out.toByteArray();
    }

    private static void section(Document document, String title) throws DocumentException {
        Paragraph paragraph = new Paragraph(title, HEADING);
        paragraph.setSpacingBefore(14);
        paragraph.setSpacingAfter(4);
        document.add(paragraph);
    }

    private static PdfPTable headerTable(float[] widths, String... headers) {
        PdfPTable table = new PdfPTable(widths);
        table.setWidthPercentage(100);
        for (String header : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(header, HEADER));
            cell.setPadding(4);
            cell.setHorizontalAlignment(NUMERIC_HEADERS.contains(header) ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
            table.addCell(cell);
        }
        table.setHeaderRows(1);
        return table;
    }

    private static void summaryRow(PdfPTable table, String label, String value) {
        text(table, label);
        number(table, value);
    }

    private static void text(PdfPTable table, String value) {
        table.addCell(cell(value, Element.ALIGN_LEFT));
    }

    private static void number(PdfPTable table, String value) {
        table.addCell(cell(value, Element.ALIGN_RIGHT));
    }

    private static PdfPCell cell(String value, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(value, BODY));
        cell.setPadding(4);
        cell.setHorizontalAlignment(alignment);
        return cell;
    }
}
