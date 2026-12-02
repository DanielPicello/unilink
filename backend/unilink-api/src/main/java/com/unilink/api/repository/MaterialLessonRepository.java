package com.unilink.api.repository;

import com.unilink.api.dto.material.response.MaterialEligibleStudentResponse;
import com.unilink.api.dto.material.response.MaterialEligibleTeacherResponse;
import com.unilink.api.entity.Lesson;
import com.unilink.api.entity.LessonStatus;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface MaterialLessonRepository
        extends Repository<Lesson, UUID> {

    @Query("""
            SELECT DISTINCT new com.unilink.api.dto.material.response.MaterialEligibleStudentResponse(
                l.student.id,
                personal.fullName,
                subject.id,
                l.subjectName
            )
            FROM Lesson l
            JOIN l.teacherSubject subject
            JOIN PersonalProfile personal
                ON personal.id = l.student.id
            WHERE l.teacher.id = :teacherId
              AND l.status IN :statuses
              AND (
                  :teacherSubjectId IS NULL
                  OR subject.id = :teacherSubjectId
              )
            ORDER BY personal.fullName ASC
            """)
    List<MaterialEligibleStudentResponse> findEligibleStudents(
            @Param("teacherId") UUID teacherId,
            @Param("teacherSubjectId") UUID teacherSubjectId,
            @Param("statuses") Collection<LessonStatus> statuses
    );

    @Query("""
            SELECT DISTINCT new com.unilink.api.dto.material.response.MaterialEligibleTeacherResponse(
                l.teacher.id,
                personal.fullName,
                subject.id,
                l.subjectName
            )
            FROM Lesson l
            JOIN l.teacherSubject subject
            JOIN PersonalProfile personal
                ON personal.id = l.teacher.id
            WHERE l.student.id = :studentId
              AND l.status IN :statuses
            ORDER BY personal.fullName ASC
            """)
    List<MaterialEligibleTeacherResponse> findEligibleTeachers(
            @Param("studentId") UUID studentId,
            @Param("statuses") Collection<LessonStatus> statuses
    );

    @Query("""
            SELECT COUNT(l) > 0
            FROM Lesson l
            WHERE l.teacher.id = :teacherId
              AND l.student.id = :studentId
              AND l.teacherSubject.id = :teacherSubjectId
              AND l.status IN :statuses
            """)
    boolean hasEligibleRelationship(
            @Param("teacherId") UUID teacherId,
            @Param("studentId") UUID studentId,
            @Param("teacherSubjectId") UUID teacherSubjectId,
            @Param("statuses") Collection<LessonStatus> statuses
    );

    @Query("""
            SELECT DISTINCT l.student.id
            FROM Lesson l
            WHERE l.teacher.id = :teacherId
              AND l.teacherSubject.id = :teacherSubjectId
              AND l.student.id IN :studentIds
              AND l.status IN :statuses
            """)
    List<UUID> findEligibleRecipientIds(
            @Param("teacherId") UUID teacherId,
            @Param("teacherSubjectId") UUID teacherSubjectId,
            @Param("studentIds") Collection<UUID> studentIds,
            @Param("statuses") Collection<LessonStatus> statuses
    );
}
