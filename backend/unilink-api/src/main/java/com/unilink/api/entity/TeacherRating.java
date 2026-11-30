package com.unilink.api.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "teacher_ratings")
public class TeacherRating {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false, updatable = false)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "lesson_id",
            nullable = false,
            unique = true
    )
    private Lesson lesson;

    @Column(
            name = "rating",
            nullable = false,
            precision = 2,
            scale = 1
    )
    private BigDecimal rating;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;

    protected TeacherRating() {
    }

    public TeacherRating(
            Lesson lesson,
            BigDecimal rating
    ) {
        this.lesson = Objects.requireNonNull(lesson);
        this.rating = Objects.requireNonNull(rating);
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Lesson getLesson() {
        return lesson;
    }

    public BigDecimal getRating() {
        return rating;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}