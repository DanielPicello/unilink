package com.unilink.api.repository;

import com.unilink.api.dto.material.response.MaterialShareResponse;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
public class MaterialShareSearchRepository {

    private final EntityManager entityManager;

    public MaterialShareSearchRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public Page<MaterialShareResponse> searchAccessibleShares(
            UUID actorId,
            UUID teacherId,
            UUID studentId,
            UUID teacherSubjectId,
            String subjectName,
            String filenamePattern,
            Boolean sentByMe,
            Instant fromTime,
            Instant toTime,
            Pageable pageable
    ) {
        String from = """
                FROM MaterialShare s
                JOIN s.file f
                LEFT JOIN s.teacherSubject subject
                """;

        StringBuilder where = new StringBuilder("""
                WHERE (
                    s.teacher.id = :actorId
                    OR s.student.id = :actorId
                )
                """);

        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("actorId", actorId);

        if (teacherId != null) {
            where.append(" AND s.teacher.id = :teacherId");
            parameters.put("teacherId", teacherId);
        }

        if (studentId != null) {
            where.append(" AND s.student.id = :studentId");
            parameters.put("studentId", studentId);
        }

        if (teacherSubjectId != null) {
            where.append(" AND subject.id = :teacherSubjectId");
            parameters.put("teacherSubjectId", teacherSubjectId);
        }

        if (subjectName != null) {
            where.append(
                    " AND LOWER(s.subjectName) = LOWER(:subjectName)"
            );
            parameters.put("subjectName", subjectName);
        }

        if (filenamePattern != null) {
            where.append(
                    " AND LOWER(f.originalFilename) LIKE :filenamePattern"
            );
            parameters.put("filenamePattern", filenamePattern);
        }

        if (sentByMe != null) {
            if (sentByMe) {
                where.append(" AND s.sentBy.id = :actorId");
            } else {
                where.append(" AND s.sentBy.id <> :actorId");
            }
        }

        if (fromTime != null) {
            where.append(" AND s.createdAt >= :fromTime");
            parameters.put("fromTime", fromTime);
        }

        if (toTime != null) {
            where.append(" AND s.createdAt <= :toTime");
            parameters.put("toTime", toTime);
        }

        String select = """
                SELECT new com.unilink.api.dto.material.response.MaterialShareResponse(
                    s.id,
                    f.id,
                    f.originalFilename,
                    f.contentType,
                    f.sizeBytes,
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
                """;

        String detailJoins = """
                LEFT JOIN s.replyTo parent
                LEFT JOIN PersonalProfile teacherPersonal
                    ON teacherPersonal.id = s.teacher.id
                LEFT JOIN PersonalProfile studentPersonal
                    ON studentPersonal.id = s.student.id
                """;

        String contentQuery = select
                + from
                + detailJoins
                + where
                + " ORDER BY s.createdAt DESC, s.id DESC";

        String countQuery = "SELECT COUNT(s) "
                + from
                + where;

        TypedQuery<MaterialShareResponse> query =
                entityManager.createQuery(
                        contentQuery,
                        MaterialShareResponse.class
                );

        TypedQuery<Long> count =
                entityManager.createQuery(
                        countQuery,
                        Long.class
                );

        for (Map.Entry<String, Object> parameter : parameters.entrySet()) {
            query.setParameter(
                    parameter.getKey(),
                    parameter.getValue()
            );

            count.setParameter(
                    parameter.getKey(),
                    parameter.getValue()
            );
        }

        List<MaterialShareResponse> content = query
                .setFirstResult(
                        Math.toIntExact(pageable.getOffset())
                )
                .setMaxResults(pageable.getPageSize())
                .getResultList();

        long total = count.getSingleResult();

        return new PageImpl<>(
                content,
                pageable,
                total
        );
    }
}
