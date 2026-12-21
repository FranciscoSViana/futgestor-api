package com.futgestorapi.billing.adapter.in.web.controller;

import com.futgestorapi.billing.adapter.in.web.dto.response.GenerateMonthForAllGroupsResponse;
import com.futgestorapi.billing.application.command.GenerateMonthForAllGroupsCommand;
import com.futgestorapi.billing.application.port.in.GenerateMonthForAllGroupsUseCase;
import com.futgestorapi.billing.application.result.GenerateMonthForAllGroupsResult;
import com.futgestorapi.shared.adapter.in.web.mapper.YearMonthWebMapper;
import com.futgestorapi.shared.config.SchedulerSecretVerifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;
import java.time.ZoneId;

@RestController
@RequestMapping("/api/v1/internal/billing")
public class InternalBillingController {

    static final String SECRET_HEADER = "X-Scheduler-Secret";
    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    private final SchedulerSecretVerifier secretVerifier;
    private final GenerateMonthForAllGroupsUseCase generateForAllGroups;

    public InternalBillingController(
            SchedulerSecretVerifier secretVerifier, GenerateMonthForAllGroupsUseCase generateForAllGroups) {
        this.secretVerifier = secretVerifier;
        this.generateForAllGroups = generateForAllGroups;
    }

    @PostMapping("/generate-month")
    public ResponseEntity<GenerateMonthForAllGroupsResponse> generateMonth(
            @RequestHeader(value = SECRET_HEADER, required = false) String secret,
            @RequestParam(value = "month", required = false) String month) {
        if (!secretVerifier.isValid(secret)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        YearMonth target = month == null || month.isBlank() ? YearMonth.now(ZONE) : YearMonthWebMapper.parse(month);
        GenerateMonthForAllGroupsResult result =
                generateForAllGroups.execute(new GenerateMonthForAllGroupsCommand(target));
        return ResponseEntity.ok(new GenerateMonthForAllGroupsResponse(
                YearMonthWebMapper.format(result.month()), result.groups(), result.failedGroups(),
                result.chargesCreated()));
    }
}
