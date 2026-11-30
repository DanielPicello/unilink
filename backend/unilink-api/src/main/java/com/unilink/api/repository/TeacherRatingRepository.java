package com.unilink.api.repository;

import com.unilink.api.entity.TeacherRating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TeacherRatingRepository
        extends JpaRepository<TeacherRating, UUID> {

    Optional<TeacherRating> findByLesson_Id(UUID lessonId);

    boolean existsByLesson_Id(UUID lessonId);

    long countByLesson_Teacher_Id(UUID teacherId);

    @Query("""
            SELECT SUM(r.rating)
            FROM TeacherRating r
            WHERE r.lesson.teacher.id = :teacherId
            """)
    BigDecimal sumRatingsByTeacherId(
            @Param("teacherId") UUID teacherId
    );

    @Query("""
            SELECT
                r.lesson.teacher.id AS teacherId,
                COUNT(r.id) AS totalRatings,
                SUM(r.rating) AS sumRatings
            FROM TeacherRating r
            WHERE r.lesson.teacher.id IN :teacherIds
            GROUP BY r.lesson.teacher.id
            """)
    List<RatingAggregate> findRatingAggregatesByTeacherIds(
            @Param("teacherIds") List<UUID> teacherIds
    );

    interface RatingAggregate {

        UUID getTeacherId();

        long getTotalRatings();

        BigDecimal getSumRatings();
    }
}
