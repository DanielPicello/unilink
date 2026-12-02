package com.unilink.api.repository;

import com.unilink.api.dto.material.response.MaterialShareResponse;
import com.unilink.api.entity.MaterialShare;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MaterialShareRepository
        extends JpaRepository<MaterialShare, UUID> {

    @Query(
            value = """
                    SELECT new com.unilink.api.dto.material.response.MaterialShareResponse(
                        s.id,
                        file.id,
                        file.originalFilename,
                        file.contentType,
                        file.sizeBytes,
                        s.teacher.id,
                        teacherPersonal.fullName,
                        s.student.id,
                        studentPersonal.fullName,
                        subject.id,
                        s.subjectName,
                        s.sentBy.id,
                        s.note,
                        parent.id,
                        s.createdAt
                    )
                    FROM MaterialShare s
                    JOIN s.file file
                    LEFT JOIN s.teacherSubject subject
                    LEFT JOIN s.replyTo parent
                    LEFT JOIN PersonalProfile teacherPersonal
                        ON teacherPersonal.id = s.teacher.id
                    LEFT JOIN PersonalProfile studentPersonal
                        ON studentPersonal.id = s.student.id
                    WHERE (
                        s.teacher.id = :actorId
                        OR s.student.id = :actorId
                    )
                    AND (
                        :teacherId IS NULL
                        OR s.teacher.id = :teacherId
                    )
                    AND (
                        :studentId IS NULL
                        OR s.student.id = :studentId
                    )
                    AND (
                        :teacherSubjectId IS NULL
                        OR subject.id = :teacherSubjectId
                    )
                    AND (
                        :subjectName IS NULL
                        OR LOWER(s.subjectName) = LOWER(:subjectName)
                    )
                    AND (
                        :filenamePattern IS NULL
                        OR LOWER(file.originalFilename) LIKE :filenamePattern
                    )
                    AND (
                        :sentByMe IS NULL
                        OR (
                            :sentByMe = TRUE
                            AND s.sentBy.id = :actorId
                        )
                        OR (
                            :sentByMe = FALSE
                            AND s.sentBy.id <> :actorId
                        )
                    )
                    AND (
                        :fromTime IS NULL
                        OR s.createdAt >= :fromTime
                    )
                    AND (
                        :toTime IS NULL
                        OR s.createdAt <= :toTime
                    )
                    ORDER BY s.createdAt DESC, s.id DESC
                    """,
            countQuery = """
                    SELECT COUNT(s)
                    FROM MaterialShare s
                    JOIN s.file file
                    LEFT JOIN s.teacherSubject subject
                    WHERE (
                        s.teacher.id = :actorId
                        OR s.student.id = :actorId
                    )
                    AND (
                        :teacherId IS NULL
                        OR s.teacher.id = :teacherId
                    )
                    AND (
                        :studentId IS NULL
                        OR s.student.id = :studentId
                    )
                    AND (
                        :teacherSubjectId IS NULL
                        OR subject.id = :teacherSubjectId
                    )
                    AND (
                        :subjectName IS NULL
                        OR LOWER(s.subjectName) = LOWER(:subjectName)
                    )
                    AND (
                        :filenamePattern IS NULL
                        OR LOWER(file.originalFilename) LIKE :filenamePattern
                    )
                    AND (
                        :sentByMe IS NULL
                        OR (
                            :sentByMe = TRUE
                            AND s.sentBy.id = :actorId
                        )
                        OR (
                            :sentByMe = FALSE
                            AND s.sentBy.id <> :actorId
                        )
                    )
                    AND (
                        :fromTime IS NULL
                        OR s.createdAt >= :fromTime
                    )
                    AND (
                        :toTime IS NULL
                        OR s.createdAt <= :toTime
                    )
                    """
    )
    Page<MaterialShareResponse> searchAccessibleShares(
            @Param("actorId") UUID actorId,
            @Param("teacherId") UUID teacherId,
            @Param("studentId") UUID studentId,
            @Param("teacherSubjectId") UUID teacherSubjectId,
            @Param("subjectName") String subjectName,
            @Param("filenamePattern") String filenamePattern,
            @Param("sentByMe") Boolean sentByMe,
            @Param("fromTime") Instant fromTime,
            @Param("toTime") Instant toTime,
            Pageable pageable
    );

    @Query("""
            SELECT new com.unilink.api.dto.material.response.MaterialShareResponse(
                s.id,
                file.id,
                file.originalFilename,
                file.contentType,
                file.sizeBytes,
                s.teacher.id,
                teacherPersonal.fullName,
                s.student.id,
                studentPersonal.fullName,
                subject.id,
                s.subjectName,
                s.sentBy.id,
                s.note,
                parent.id,
                s.createdAt
            )
            FROM MaterialShare s
            JOIN s.file file
            LEFT JOIN s.teacherSubject subject
            LEFT JOIN s.replyTo parent
            LEFT JOIN PersonalProfile teacherPersonal
                ON teacherPersonal.id = s.teacher.id
            LEFT JOIN PersonalProfile studentPersonal
                ON studentPersonal.id = s.student.id
            WHERE s.id = :shareId
              AND (
                  s.teacher.id = :actorId
                  OR s.student.id = :actorId
              )
            """)
    Optional<MaterialShareResponse> findAccessibleSummary(
            @Param("shareId") UUID shareId,
            @Param("actorId") UUID actorId
    );

    @Query("""
            SELECT s
            FROM MaterialShare s
            WHERE s.id = :shareId
              AND (
                  s.teacher.id = :actorId
                  OR s.student.id = :actorId
              )
            """)
    Optional<MaterialShare> findAccessibleEntity(
            @Param("shareId") UUID shareId,
            @Param("actorId") UUID actorId
    );

    @Query("""
            SELECT COUNT(s) > 0
            FROM MaterialShare s
            WHERE s.file.id = :fileId
              AND (
                  s.teacher.id = :actorId
                  OR s.student.id = :actorId
              )
            """)
    boolean hasFileAccess(
            @Param("fileId") UUID fileId,
            @Param("actorId") UUID actorId
    );

    List<MaterialShare> findAllByFile_Id(
            UUID fileId
    );

    long countByFile_Id(
            UUID fileId
    );
}
