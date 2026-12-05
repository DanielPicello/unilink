package com.unilink.api.service.finance;

import com.unilink.api.dto.finance.response.*;
import com.unilink.api.entity.FinanceCategory;
import com.unilink.api.entity.LessonStatus;
import com.unilink.api.entity.Role;
import com.unilink.api.entity.User;
import com.unilink.api.entity.UserStatus;
import com.unilink.api.repository.FinanceLessonRepository;
import com.unilink.api.repository.StudentProfileRepository;
import com.unilink.api.repository.TeacherProfileRepository;
import com.unilink.api.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class FinanceService {

    private static final ZoneId ZONE =
            ZoneId.of("America/Sao_Paulo");

    private static final BigDecimal ZERO_MONEY =
            new BigDecimal("0.00");

    private static final Set<LessonStatus> FINANCIAL_STATUSES =
            Set.of(
                    LessonStatus.CONFIRMED,
                    LessonStatus.COMPLETION_PENDING,
                    LessonStatus.COMPLETED,
                    LessonStatus.DISPUTED
            );

    private final FinanceLessonRepository financeLessonRepository;
    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final TeacherProfileRepository teacherProfileRepository;

    public FinanceService(
            FinanceLessonRepository financeLessonRepository,
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            TeacherProfileRepository teacherProfileRepository
    ) {
        this.financeLessonRepository = financeLessonRepository;
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.teacherProfileRepository = teacherProfileRepository;
    }

    @Transactional(readOnly = true)
    public FinanceSummaryResponse getStudentSummary(
            UUID actorId,
            YearMonth month
    ) {
        requireActiveRole(actorId, Role.STUDENT);

        return buildSummary(actorId, month, true);
    }

    @Transactional(readOnly = true)
    public FinanceSummaryResponse getTeacherSummary(
            UUID actorId,
            YearMonth month
    ) {
        requireActiveRole(actorId, Role.TEACHER);

        return buildSummary(actorId, month, false);
    }

    @Transactional(readOnly = true)
    public Page<FinanceEntryResponse> getStudentEntries(
            UUID actorId,
            YearMonth month,
            LessonStatus status,
            int page,
            int size
    ) {
        requireActiveRole(actorId, Role.STUDENT);

        return listEntries(
                actorId,
                month,
                status,
                page,
                size,
                true
        );
    }

    @Transactional(readOnly = true)
    public Page<FinanceEntryResponse> getTeacherEntries(
            UUID actorId,
            YearMonth month,
            LessonStatus status,
            int page,
            int size
    ) {
        requireActiveRole(actorId, Role.TEACHER);

        return listEntries(
                actorId,
                month,
                status,
                page,
                size,
                false
        );
    }

    private FinanceSummaryResponse buildSummary(
            UUID actorId,
            YearMonth month,
            boolean studentView
    ) {
        YearMonth referenceMonth = month == null
                ? YearMonth.now(ZONE)
                : month;

        FinanceTotalsResponse selectedMonth = getTotals(
                actorId,
                studentView,
                referenceMonth
        );

        FinanceTotalsResponse allTime = getTotals(
                actorId,
                studentView,
                null
        );

        List<FinanceMonthlyResponse> lastSixMonths =
                new ArrayList<>();

        for (int offset = 5; offset >= 0; offset--) {
            YearMonth currentMonth =
                    referenceMonth.minusMonths(offset);

            FinanceTotalsResponse monthlyTotals = getTotals(
                    actorId,
                    studentView,
                    currentMonth
            );

            lastSixMonths.add(
                    new FinanceMonthlyResponse(
                            currentMonth.toString(),
                            monthlyTotals.expectedAmount(),
                            monthlyTotals.completedAmount(),
                            monthlyTotals.disputedAmount(),
                            monthlyTotals.trackedAmount()
                    )
            );
        }

        return new FinanceSummaryResponse(
                "BRL",
                referenceMonth.toString(),
                selectedMonth,
                allTime,
                List.copyOf(lastSixMonths)
        );
    }

    private FinanceTotalsResponse getTotals(
            UUID actorId,
            boolean studentView,
            YearMonth month
    ) {
        boolean allTime = month == null;

        Instant fromTime = allTime
                ? Instant.EPOCH
                : monthStart(month);

        Instant toTime = allTime
                ? Instant.EPOCH
                : monthStart(month.plusMonths(1));

        List<FinanceLessonRepository.StatusAggregate> aggregates =
                studentView
                        ? financeLessonRepository.aggregateStudent(
                        actorId,
                        FINANCIAL_STATUSES,
                        allTime,
                        fromTime,
                        toTime
                )
                        : financeLessonRepository.aggregateTeacher(
                        actorId,
                        FINANCIAL_STATUSES,
                        allTime,
                        fromTime,
                        toTime
                );

        BigDecimal expectedAmount = ZERO_MONEY;
        BigDecimal completedAmount = ZERO_MONEY;
        BigDecimal disputedAmount = ZERO_MONEY;

        long expectedLessons = 0;
        long completedLessons = 0;
        long disputedLessons = 0;

        for (FinanceLessonRepository.StatusAggregate aggregate
                : aggregates) {

            BigDecimal amount = aggregate.getAmount() == null
                    ? ZERO_MONEY
                    : aggregate.getAmount();

            long count = aggregate.getLessonCount() == null
                    ? 0L
                    : aggregate.getLessonCount();

            if (aggregate.getStatus() == null) {
                continue;
            }

            switch (aggregate.getStatus()) {
                case CONFIRMED, COMPLETION_PENDING -> {
                    expectedAmount = expectedAmount.add(amount);
                    expectedLessons += count;
                }

                case COMPLETED -> {
                    completedAmount = completedAmount.add(amount);
                    completedLessons += count;
                }

                case DISPUTED -> {
                    disputedAmount = disputedAmount.add(amount);
                    disputedLessons += count;
                }

                default -> {
                }
            }
        }

        BigDecimal trackedAmount = expectedAmount
                .add(completedAmount)
                .add(disputedAmount);

        return new FinanceTotalsResponse(
                expectedAmount,
                completedAmount,
                disputedAmount,
                trackedAmount,
                expectedLessons,
                completedLessons,
                disputedLessons
        );
    }

    private Page<FinanceEntryResponse> listEntries(
            UUID actorId,
            YearMonth month,
            LessonStatus status,
            int page,
            int size,
            boolean studentView
    ) {
        if (page < 0 || size < 1 || size > 50) {
            throw badRequest(
                    "A página deve ser positiva ou zero, e o tamanho deve estar entre 1 e 50."
            );
        }

        if (status != null
                && !FINANCIAL_STATUSES.contains(status)) {
            throw badRequest(
                    "O status informado não participa dos indicadores financeiros."
            );
        }

        Set<LessonStatus> statuses = status == null
                ? FINANCIAL_STATUSES
                : Set.of(status);

        boolean allTime = month == null;

        Instant fromTime = allTime
                ? Instant.EPOCH
                : monthStart(month);

        Instant toTime = allTime
                ? Instant.EPOCH
                : monthStart(month.plusMonths(1));

        Page<FinanceLessonRepository.EntryProjection> entries =
                studentView
                        ? financeLessonRepository.findStudentEntries(
                        actorId,
                        statuses,
                        allTime,
                        fromTime,
                        toTime,
                        PageRequest.of(page, size)
                )
                        : financeLessonRepository.findTeacherEntries(
                        actorId,
                        statuses,
                        allTime,
                        fromTime,
                        toTime,
                        PageRequest.of(page, size)
                );

        return entries.map(entry -> new FinanceEntryResponse(
                entry.getLessonId(),
                entry.getCounterpartId(),
                entry.getCounterpartName(),
                entry.getSubjectName(),
                entry.getTeachingMode(),
                entry.getStartsAt(),
                entry.getDurationMinutes(),
                entry.getHourlyRate(),
                entry.getTotalPrice(),
                entry.getStatus(),
                getCategory(entry.getStatus())
        ));
    }

    private FinanceCategory getCategory(
            LessonStatus status
    ) {
        return switch (status) {
            case CONFIRMED, COMPLETION_PENDING -> FinanceCategory.EXPECTED;

            case COMPLETED -> FinanceCategory.COMPLETED;

            case DISPUTED -> FinanceCategory.DISPUTED;

            default -> throw new IllegalStateException(
                    "Status financeiro inesperado: " + status
            );
        };
    }

    private Instant monthStart(
            YearMonth month
    ) {
        return month
                .atDay(1)
                .atStartOfDay(ZONE)
                .toInstant();
    }

    private void requireActiveRole(
            UUID actorId,
            Role requiredRole
    ) {
        if (actorId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuário não autenticado."
            );
        }

        User user = userRepository.findById(actorId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuário não autenticado."
                ));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Sua conta está suspensa."
            );
        }

        if (user.getRole() != requiredRole
                && user.getRole() != Role.STUDENT_TEACHER) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Sua conta não possui o perfil necessário."
            );
        }

        if (requiredRole == Role.STUDENT
                && !studentProfileRepository.existsById(actorId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Perfil de estudante não encontrado."
            );
        }

        if (requiredRole == Role.TEACHER
                && !teacherProfileRepository.existsById(actorId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Perfil de professor não encontrado."
            );
        }
    }

    private ResponseStatusException badRequest(
            String message
    ) {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }
}
