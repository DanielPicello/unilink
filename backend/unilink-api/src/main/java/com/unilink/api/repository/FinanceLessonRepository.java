package com.unilink.api.repository;

import com.unilink.api.entity.Lesson;
import com.unilink.api.entity.LessonStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface FinanceLessonRepository
        extends JpaRepository<Lesson, UUID> {

    interface StatusAggregate {
        LessonStatus getStatus();

        BigDecimal getAmount();

        Long getLessonCount();
    }

    interface EntryProjection {
        UUID getLessonId();

        UUID getCounterpartId();

        String getCounterpartName();

        String getSubjectName();

        String getTeachingMode();

        Instant getStartsAt();

        Integer getDurationMinutes();

        BigDecimal getHourlyRate();

        BigDecimal getTotalPrice();

        LessonStatus getStatus();
    }

    @Query("""
            SELECT
                l.status AS status,
                SUM(l.totalPrice) AS amount,
                COUNT(l.id) AS lessonCount
            FROM Lesson l
            WHERE l.student.id = :actorId
              AND l.status IN :statuses
              AND (
                  :allTime = true
                  OR (
                      l.startsAt >= :fromTime
                      AND l.startsAt < :toTime
                  )
              )
            GROUP BY l.status
            """)
    List<StatusAggregate> aggregateStudent(
            @Param("actorId") UUID actorId,
            @Param("statuses") Collection<LessonStatus> statuses,
            @Param("allTime") boolean allTime,
            @Param("fromTime") Instant fromTime,
            @Param("toTime") Instant toTime
    );

    @Query("""
            SELECT
                l.status AS status,
                SUM(l.totalPrice) AS amount,
                COUNT(l.id) AS lessonCount
            FROM Lesson l
            WHERE l.teacher.id = :actorId
              AND l.status IN :statuses
              AND (
                  :allTime = true
                  OR (
                      l.startsAt >= :fromTime
                      AND l.startsAt < :toTime
                  )
              )
            GROUP BY l.status
            """)
    List<StatusAggregate> aggregateTeacher(
            @Param("actorId") UUID actorId,
            @Param("statuses") Collection<LessonStatus> statuses,
            @Param("allTime") boolean allTime,
            @Param("fromTime") Instant fromTime,
            @Param("toTime") Instant toTime
    );

    @Query(
            value = """
                    SELECT
                        l.id AS lessonId,
                        l.teacher.id AS counterpartId,
                        profile.fullName AS counterpartName,
                        l.subjectName AS subjectName,
                        l.teachingMode AS teachingMode,
                        l.startsAt AS startsAt,
                        l.durationMinutes AS durationMinutes,
                        l.hourlyRate AS hourlyRate,
                        l.totalPrice AS totalPrice,
                        l.status AS status
                    FROM Lesson l
                    JOIN PersonalProfile profile
                        ON profile.id = l.teacher.id
                    WHERE l.student.id = :actorId
                      AND l.status IN :statuses
                      AND (
                          :allTime = true
                          OR (
                              l.startsAt >= :fromTime
                              AND l.startsAt < :toTime
                          )
                      )
                    ORDER BY l.startsAt DESC, l.id DESC
                    """,
            countQuery = """
                    SELECT COUNT(l.id)
                    FROM Lesson l
                    WHERE l.student.id = :actorId
                      AND l.status IN :statuses
                      AND (
                          :allTime = true
                          OR (
                              l.startsAt >= :fromTime
                              AND l.startsAt < :toTime
                          )
                      )
                    """
    )
    Page<EntryProjection> findStudentEntries(
            @Param("actorId") UUID actorId,
            @Param("statuses") Collection<LessonStatus> statuses,
            @Param("allTime") boolean allTime,
            @Param("fromTime") Instant fromTime,
            @Param("toTime") Instant toTime,
            Pageable pageable
    );

    @Query(
            value = """
                    SELECT
                        l.id AS lessonId,
                        l.student.id AS counterpartId,
                        profile.fullName AS counterpartName,
                        l.subjectName AS subjectName,
                        l.teachingMode AS teachingMode,
                        l.startsAt AS startsAt,
                        l.durationMinutes AS durationMinutes,
                        l.hourlyRate AS hourlyRate,
                        l.totalPrice AS totalPrice,
                        l.status AS status
                    FROM Lesson l
                    JOIN PersonalProfile profile
                        ON profile.id = l.student.id
                    WHERE l.teacher.id = :actorId
                      AND l.status IN :statuses
                      AND (
                          :allTime = true
                          OR (
                              l.startsAt >= :fromTime
                              AND l.startsAt < :toTime
                          )
                      )
                    ORDER BY l.startsAt DESC, l.id DESC
                    """,
            countQuery = """
                    SELECT COUNT(l.id)
                    FROM Lesson l
                    WHERE l.teacher.id = :actorId
                      AND l.status IN :statuses
                      AND (
                          :allTime = true
                          OR (
                              l.startsAt >= :fromTime
                              AND l.startsAt < :toTime
                          )
                      )
                    """
    )
    Page<EntryProjection> findTeacherEntries(
            @Param("actorId") UUID actorId,
            @Param("statuses") Collection<LessonStatus> statuses,
            @Param("allTime") boolean allTime,
            @Param("fromTime") Instant fromTime,
            @Param("toTime") Instant toTime,
            Pageable pageable
    );
}
