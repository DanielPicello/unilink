package com.unilink.api.repository;

import com.unilink.api.entity.StudentTask;
import com.unilink.api.entity.StudentTaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface StudentTaskRepository
        extends JpaRepository<StudentTask, UUID>,
        JpaSpecificationExecutor<StudentTask> {

    Optional<StudentTask> findByIdAndStudent_Id(
            UUID taskId,
            UUID studentId
    );

    long countByStudent_Id(
            UUID studentId
    );

    long countByStudent_IdAndStatus(
            UUID studentId,
            StudentTaskStatus status
    );

    long countByStudent_IdAndDueAtBeforeAndStatusNot(
            UUID studentId,
            Instant now,
            StudentTaskStatus status
    );

    @Query("""
            SELECT COUNT(task)
            FROM StudentTask task
            WHERE task.student.id = :studentId
              AND COALESCE(task.dueAt, task.createdAt) >= :start
              AND COALESCE(task.dueAt, task.createdAt) < :end
            """)
    long countTasksInPeriod(
            @Param("studentId") UUID studentId,
            @Param("start") Instant start,
            @Param("end") Instant end
    );

    @Query("""
            SELECT COUNT(task)
            FROM StudentTask task
            WHERE task.student.id = :studentId
              AND task.status = :status
              AND COALESCE(task.dueAt, task.createdAt) >= :start
              AND COALESCE(task.dueAt, task.createdAt) < :end
            """)
    long countTasksByStatusInPeriod(
            @Param("studentId") UUID studentId,
            @Param("status") StudentTaskStatus status,
            @Param("start") Instant start,
            @Param("end") Instant end
    );
}
