package com.futgestorapi.billing.application.port.out;

import com.futgestorapi.billing.application.result.MemberStatementResult;

import java.time.LocalDate;

public interface RenderMemberStatementPdfPort {

    byte[] render(String memberName, MemberStatementResult statement, LocalDate issuedOn);
}
