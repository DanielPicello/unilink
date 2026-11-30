package com.unilink.api.service.lesson;

import com.unilink.api.dto.lesson.response.StudentLessonMetricsResponse;
import com.unilink.api.dto.lesson.response.TeacherLessonMetricsResponse;
import com.unilink.api.entity.LessonStatus;
import com.unilink.api.entity.Role;
import com.unilink.api.entity.User;
import com.unilink.api.entity.UserStatus;
import com.unilink.api.repository.LessonRepository;
import com.unilink.api.repository.StudentProfileRepository;
import com.unilink.api.repository.TeacherProfileRepository;
import com.unilink.api.repository.TeacherRatingRepository;
import com.unilink.api.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Set;
import java.util.UUID;

@Service
public class LessonMetricsService {

    private static final ZoneId ZONE =
            ZoneId.of("America/Sao_Paulo");

    private static final Set<LessonStatus> MONTHLY_STATUSES =
            Set.of(
                    LessonStatus.CONFIRMED,
                    LessonStatus.COMPLETION_PENDING,
                    LessonStatus.COMPLETED,
                    LessonStatus.DISPUTED
            );

    private final LessonRepository lessonRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final TeacherProfileRepository teacherProfileRepository;
    private final TeacherRatingRepository teacherRatingRepository;
    private final UserRepository userRepository;

    public LessonMetricsService(
            LessonRepository lessonRepository,
            StudentProfileRepository studentProfileRepository,
            TeacherProfileRepository teacherProfileRepository,
            TeacherRatingRepository teacherRatingRepository,
            UserRepository userRepository
    ) {
        this.lessonRepository = lessonRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.teacherProfileRepository = teacherProfileRepository;
        this.teacherRatingRepository = teacherRatingRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public StudentLessonMetricsResponse getStudentMetrics(
            UUID studentId
    ) {

        requireActiveRole(studentId, Role.STUDENT);

        Instant now = Instant.now();

        YearMonth currentMonth =
                YearMonth.from(now.atZone(ZONE));

        Instant monthStart = currentMonth
                .atDay(1)
                .atStartOfDay(ZONE)
                .toInstant();

        Instant monthEnd = currentMonth
                .plusMonths(1)
                .atDay(1)
                .atStartOfDay(ZONE)
                .toInstant();

        long lessonsThisMonth =
                lessonRepository.countStudentLessonsInMonth(
                        studentId,
                        MONTHLY_STATUSES,
                        monthStart,
                        monthEnd
                );

        Long completedMinutes =
                lessonRepository.sumStudentCompletedMinutes(
                        studentId,
                        LessonStatus.COMPLETED
                );

        if (completedMinutes == null) {
            completedMinutes = 0L;
        }

        BigDecimal completedHours =
                BigDecimal.valueOf(completedMinutes)
                        .divide(
                                BigDecimal.valueOf(60),
                                2,
                                RoundingMode.HALF_UP
                        );

        long upcomingLessons =
                lessonRepository.countStudentUpcomingLessons(
                        studentId,
                        LessonStatus.CONFIRMED,
                        now
                );

        BigDecimal completedValue =
                lessonRepository.sumStudentCompletedValue(
                        studentId,
                        LessonStatus.COMPLETED
                );

        if (completedValue == null) {
            completedValue = BigDecimal.ZERO;
        }

        return new StudentLessonMetricsResponse(
                lessonsThisMonth,
                completedHours,
                upcomingLessons,
                completedValue
        );
    }

    @Transactional(readOnly = true)
    public TeacherLessonMetricsResponse getTeacherMetrics(
            UUID teacherId
    ) {

        requireActiveRole(teacherId, Role.TEACHER);

        Instant now = Instant.now();

        YearMonth currentMonth =
                YearMonth.from(now.atZone(ZONE));

        Instant monthStart = currentMonth
                .atDay(1)
                .atStartOfDay(ZONE)
                .toInstant();

        Instant monthEnd = currentMonth
                .plusMonths(1)
                .atDay(1)
                .atStartOfDay(ZONE)
                .toInstant();

        long lessonsThisMonth =
                lessonRepository.countTeacherLessonsInMonth(
                        teacherId,
                        MONTHLY_STATUSES,
                        monthStart,
                        monthEnd
                );

        Long completedMinutes =
                lessonRepository.sumTeacherCompletedMinutes(
                        teacherId,
                        LessonStatus.COMPLETED
                );

        if (completedMinutes == null) {
            completedMinutes = 0L;
        }

        BigDecimal completedHours =
                BigDecimal.valueOf(completedMinutes)
                        .divide(
                                BigDecimal.valueOf(60),
                                2,
                                RoundingMode.HALF_UP
                        );

        long totalStudents =
                lessonRepository.countTeacherDistinctCompletedStudents(
                        teacherId,
                        LessonStatus.COMPLETED
                );

        long returningStudents =
                lessonRepository.countTeacherReturningStudents(
                        teacherId
                );

        BigDecimal returningPercentage = BigDecimal.ZERO;

        if (totalStudents > 0) {
            returningPercentage =
                    BigDecimal.valueOf(returningStudents)
                            .multiply(BigDecimal.valueOf(100))
                            .divide(
                                    BigDecimal.valueOf(totalStudents),
                                    2,
                                    RoundingMode.HALF_UP
                            );
        }

        long totalRatings =
                teacherRatingRepository.countByLesson_Teacher_Id(
                        teacherId
                );

        BigDecimal averageRating = null;

        if (totalRatings > 0) {

            BigDecimal sumRatings =
                    teacherRatingRepository.sumRatingsByTeacherId(
                            teacherId
                    );

            if (sumRatings != null) {
                averageRating = sumRatings.divide(
                        BigDecimal.valueOf(totalRatings),
                        2,
                        RoundingMode.HALF_UP
                );
            }
        }

        return new TeacherLessonMetricsResponse(
                lessonsThisMonth,
                averageRating,
                returningPercentage,
                completedHours
        );
    }

    private void requireActiveRole(
            UUID userId,
            Role requiredRole
    ) {

        if (userId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuário não autenticado."
            );
        }

        User user = userRepository.findById(userId)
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
                && !studentProfileRepository.existsById(userId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Perfil de estudante não encontrado."
            );
        }

        if (requiredRole == Role.TEACHER
                && !teacherProfileRepository.existsById(userId)) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Perfil de professor não encontrado."
            );
        }
    }
}
