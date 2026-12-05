package com.unilink.api.controller.finance;

import com.unilink.api.dto.finance.response.FinanceEntryResponse;
import com.unilink.api.dto.finance.response.FinanceSummaryResponse;
import com.unilink.api.entity.LessonStatus;
import com.unilink.api.security.SessionUserResolver;
import com.unilink.api.service.finance.FinanceService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/finance")
public class FinanceController {

    private final FinanceService financeService;

    public FinanceController(
            FinanceService financeService
    ) {
        this.financeService = financeService;
    }

    @GetMapping("/student/summary")
    public ResponseEntity<FinanceSummaryResponse> getStudentSummary(
            @RequestParam(required = false) String month,
            HttpServletRequest httpRequest
    ) {
        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        FinanceSummaryResponse response =
                financeService.getStudentSummary(
                        actorId,
                        parseMonth(month)
                );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    @GetMapping("/student/entries")
    public ResponseEntity<Page<FinanceEntryResponse>> getStudentEntries(
            @RequestParam(required = false) String month,
            @RequestParam(required = false) LessonStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest httpRequest
    ) {
        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        Page<FinanceEntryResponse> response =
                financeService.getStudentEntries(
                        actorId,
                        parseMonth(month),
                        status,
                        page,
                        size
                );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    @GetMapping("/teacher/summary")
    public ResponseEntity<FinanceSummaryResponse> getTeacherSummary(
            @RequestParam(required = false) String month,
            HttpServletRequest httpRequest
    ) {
        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        FinanceSummaryResponse response =
                financeService.getTeacherSummary(
                        actorId,
                        parseMonth(month)
                );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    @GetMapping("/teacher/entries")
    public ResponseEntity<Page<FinanceEntryResponse>> getTeacherEntries(
            @RequestParam(required = false) String month,
            @RequestParam(required = false) LessonStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest httpRequest
    ) {
        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        Page<FinanceEntryResponse> response =
                financeService.getTeacherEntries(
                        actorId,
                        parseMonth(month),
                        status,
                        page,
                        size
                );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }

    private YearMonth parseMonth(String month) {
        if (month == null || month.isBlank()) {
            return null;
        }

        try {
            return YearMonth.parse(month);
        } catch (DateTimeParseException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O mês deve estar no formato AAAA-MM."
            );
        }
    }
}
