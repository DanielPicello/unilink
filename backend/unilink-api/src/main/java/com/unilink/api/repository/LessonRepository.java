package com.unilink.api.repository;

import com.unilink.api.entity.Lesson;
import com.unilink.api.entity.LessonStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import java.util.List;
import java.math.BigDecimal;

public interface LessonRepository extends JpaRepository<Lesson, UUID> {

    Page<Lesson> findByStudent_Id(
            UUID studentId,
            Pageable pageable
    );

    Page<Lesson> findByTeacher_Id(
            UUID teacherId,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT lesson
            FROM Lesson lesson
            WHERE lesson.id = :lessonId
            """)
    Optional<Lesson> findByIdForUpdate(
            @Param("lessonId") UUID lessonId
    );

    @Query("""
            SELECT COUNT(lesson) > 0
            FROM Lesson lesson
            WHERE lesson.teacher.id = :teacherId
              AND lesson.id <> :excludedLessonId
              AND lesson.status IN :statuses
              AND lesson.startsAt < :endsAt
              AND lesson.endsAt > :startsAt
            """)
    boolean hasTeacherScheduleConflict(
            @Param("teacherId") UUID teacherId,
            @Param("excludedLessonId") UUID excludedLessonId,
            @Param("startsAt") Instant startsAt,
            @Param("endsAt") Instant endsAt,
            @Param("statuses") Collection<LessonStatus> statuses
    );

    @Query("""
            SELECT lesson.id
            FROM Lesson lesson
            WHERE lesson.status = :status
              AND lesson.expiresAt <= :now
            ORDER BY lesson.expiresAt ASC, lesson.id ASC
            """)
    List<UUID> findExpiredPendingIds(
            @Param("status") LessonStatus status,
            @Param("now") Instant now,
            Pageable pageable
    );

    @Query("""
            SELECT COUNT(l)
            FROM Lesson l
            WHERE l.student.id = :studentId
              AND l.status IN :statuses
              AND l.startsAt >= :monthStart
              AND l.startsAt < :monthEnd
            """)
    long countStudentLessonsInMonth(
            @Param("studentId") UUID studentId,
            @Param("statuses") Collection<LessonStatus> statuses,
            @Param("monthStart") Instant monthStart,
            @Param("monthEnd") Instant monthEnd
    );

    @Query("""
            SELECT SUM(l.durationMinutes)
            FROM Lesson l
            WHERE l.student.id = :studentId
              AND l.status = :status
            """)
    Long sumStudentCompletedMinutes(
            @Param("studentId") UUID studentId,
            @Param("status") LessonStatus status
    );

    @Query("""
            SELECT COUNT(l)
            FROM Lesson l
            WHERE l.student.id = :studentId
              AND l.status = :status
              AND l.startsAt > :now
            """)
    long countStudentUpcomingLessons(
            @Param("studentId") UUID studentId,
            @Param("status") LessonStatus status,
            @Param("now") Instant now
    );

    @Query("""
            SELECT SUM(l.totalPrice)
            FROM Lesson l
            WHERE l.student.id = :studentId
              AND l.status = :status
            """)
    BigDecimal sumStudentCompletedValue(
            @Param("studentId") UUID studentId,
            @Param("status") LessonStatus status
    );

    @Query("""
            SELECT COUNT(l)
            FROM Lesson l
            WHERE l.teacher.id = :teacherId
              AND l.status IN :statuses
              AND l.startsAt >= :monthStart
              AND l.startsAt < :monthEnd
            """)
    long countTeacherLessonsInMonth(
            @Param("teacherId") UUID teacherId,
            @Param("statuses") Collection<LessonStatus> statuses,
            @Param("monthStart") Instant monthStart,
            @Param("monthEnd") Instant monthEnd
    );

    @Query("""
            SELECT SUM(l.durationMinutes)
            FROM Lesson l
            WHERE l.teacher.id = :teacherId
              AND l.status = :status
            """)
    Long sumTeacherCompletedMinutes(
            @Param("teacherId") UUID teacherId,
            @Param("status") LessonStatus status
    );

    @Query("""
            SELECT COUNT(DISTINCT l.student.id)
            FROM Lesson l
            WHERE l.teacher.id = :teacherId
              AND l.status = :status
            """)
    long countTeacherDistinctCompletedStudents(
            @Param("teacherId") UUID teacherId,
            @Param("status") LessonStatus status
    );

    @Query(value = """
            SELECT COUNT(*)
            FROM (
                SELECT student_id
                FROM lessons
                WHERE teacher_id = :teacherId
                  AND status = 'COMPLETED'
                GROUP BY student_id
                HAVING COUNT(*) >= 2
            ) returning_students
            """, nativeQuery = true)
    long countTeacherReturningStudents(
            @Param("teacherId") UUID teacherId
    );

    @Query("""
            SELECT COUNT(lesson) > 0
            FROM Lesson lesson
            WHERE lesson.student.id = :studentId
              AND lesson.id <> :excludedLessonId
              AND lesson.status IN :statuses
              AND lesson.startsAt < :endsAt
              AND lesson.endsAt > :startsAt
            """)
    boolean hasStudentScheduleConflict(
            @Param("studentId") UUID studentId,
            @Param("excludedLessonId") UUID excludedLessonId,
            @Param("startsAt") Instant startsAt,
            @Param("endsAt") Instant endsAt,
            @Param("statuses") Collection<LessonStatus> statuses
    );

    Page<Lesson> findByStatusAndExpiresAtLessThanEqual(
            LessonStatus status,
            Instant now,
            Pageable pageable
    );

    Page<Lesson> findByStudent_IdAndStatus(
            UUID studentId,
            LessonStatus status,
            Pageable pageable
    );

    Page<Lesson> findByTeacher_IdAndStatus(
            UUID teacherId,
            LessonStatus status,
            Pageable pageable
    );
}
