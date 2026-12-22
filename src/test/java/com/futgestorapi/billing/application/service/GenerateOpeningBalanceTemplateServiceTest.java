package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.GenerateOpeningBalanceTemplateCommand;
import com.futgestorapi.billing.application.result.OpeningBalanceTemplateResult;
import com.futgestorapi.billing.domain.model.OpeningBalanceCsvContent;
import com.futgestorapi.billing.domain.model.OpeningBalanceCsvParser;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.MemberName;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberDirectoryLookup;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class GenerateOpeningBalanceTemplateServiceTest {

    private static final String MANAGER = "gestor@web.test";

    private final GroupId group = new GroupId(UUID.randomUUID());
    private final ManagerAccess managerAccess = mock(ManagerAccess.class);
    private final MemberDirectoryLookup directory = mock(MemberDirectoryLookup.class);
    private final GenerateOpeningBalanceTemplateService service =
            new GenerateOpeningBalanceTemplateService(managerAccess, directory);

    private static String decode(OpeningBalanceTemplateResult result) {
        return new String(result.content(), StandardCharsets.UTF_8);
    }

    @Test
    void listsMembersInPortugueseAlphabeticalOrderIgnoringAccentsAndCase() {
        when(directory.findAllOf(group)).thenReturn(List.of(
                new MemberName(UUID.randomUUID(), "zé Pereira"),
                new MemberName(UUID.randomUUID(), "Bruno Lima"),
                new MemberName(UUID.randomUUID(), "Álvaro Souza")));

        OpeningBalanceTemplateResult result = service.execute(new GenerateOpeningBalanceTemplateCommand(group, MANAGER));

        String csv = decode(result);
        assertThat(result.memberCount()).isEqualTo(3);
        assertThat(csv.indexOf("Álvaro")).isLessThan(csv.indexOf("Bruno"));
        assertThat(csv.indexOf("Bruno")).isLessThan(csv.indexOf("zé Pereira"));
    }

    @Test
    void theFileIsUtf8WithByteOrderMarkAndNamedForDownload() {
        when(directory.findAllOf(group)).thenReturn(List.of(new MemberName(UUID.randomUUID(), "José")));

        OpeningBalanceTemplateResult result = service.execute(new GenerateOpeningBalanceTemplateCommand(group, MANAGER));

        assertThat(result.fileName()).isEqualTo("saldo-inicial-modelo.csv");
        assertThat(result.content()[0]).isEqualTo((byte) 0xEF);
        assertThat(result.content()[1]).isEqualTo((byte) 0xBB);
        assertThat(result.content()[2]).isEqualTo((byte) 0xBF);
        assertThat(decode(result)).startsWith("\uFEFFid;nome;tipo;valor;observacao").contains("José");
    }

    @Test
    void theGeneratedFileIsAcceptedByTheImportParser() {
        when(directory.findAllOf(group)).thenReturn(List.of(
                new MemberName(UUID.randomUUID(), "Ana"), new MemberName(UUID.randomUUID(), "Bia")));

        String csv = decode(service.execute(new GenerateOpeningBalanceTemplateCommand(group, MANAGER)))
                .substring(1);
        OpeningBalanceCsvContent content = OpeningBalanceCsvParser.parse(csv);

        assertThat(content.errors()).isEmpty();
        assertThat(content.skipped()).isEqualTo(2);
    }

    @Test
    void nonManagerIsBlockedBeforeAnythingIsRead() {
        doThrow(new IllegalStateException("sem acesso")).when(managerAccess).requireManager(any(), any());

        assertThatThrownBy(() -> service.execute(new GenerateOpeningBalanceTemplateCommand(group, "intruso")))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(directory);
    }
}
