package com.unilink.api.repository;

import com.unilink.api.entity.LessonRescheduleRequest;
import com.unilink.api.entity.LessonRescheduleStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.List;

public interface LessonRescheduleRequestRepository
        extends JpaRepository<LessonRescheduleRequest, UUID> {

    Optional<LessonRescheduleRequest> findByLesson_IdAndStatus(
            UUID lessonId,
            LessonRescheduleStatus status
    );

    boolean existsByLesson_IdAndStatus(
            UUID lessonId,
            LessonRescheduleStatus status
    );

    Page<LessonRescheduleRequest> findByLesson_Id(
            UUID lessonId,
            Pageable pageable
    );

    @Query("""
            SELECT request.lesson.id
            FROM LessonRescheduleRequest request
            WHERE request.status = :status
              AND request.expiresAt <= :now
            ORDER BY request.expiresAt ASC, request.id ASC
            """)
    List<UUID> findExpiredPendingLessonIds(
            @Param("status") LessonRescheduleStatus status,
            @Param("now") Instant now,
            Pageable pageable
    );

    @Query("""
            SELECT request.lesson.id
            FROM LessonRescheduleRequest request
            WHERE request.id = :requestId
            """)
    Optional<UUID> findLessonIdByRequestId(
            @Param("requestId") UUID requestId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT request
            FROM LessonRescheduleRequest request
            WHERE request.id = :requestId
            """)
    Optional<LessonRescheduleRequest> findByIdForUpdate(
            @Param("requestId") UUID requestId
    );

    Page<LessonRescheduleRequest> findByStatusAndExpiresAtLessThanEqual(
            LessonRescheduleStatus status,
            Instant now,
            Pageable pageable
    );
}
