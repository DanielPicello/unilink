package com.unilink.api.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "lesson_events")
public class LessonEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_id", nullable = false)
    private Lesson lesson;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id")
    private User actor;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 40)
    private LessonEventType eventType;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 30)
    private LessonStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", length = 30)
    private LessonStatus newStatus;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(
            name = "event_data",
            nullable = false,
            columnDefinition = "jsonb"
    )
    private Map<String, Object> eventData = new LinkedHashMap<>();

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;

    protected LessonEvent() {
    }

    public LessonEvent(
            Lesson lesson,
            User actor,
            LessonEventType eventType,
            LessonStatus previousStatus,
            LessonStatus newStatus,
            Map<String, Object> eventData
    ) {
        this.lesson = Objects.requireNonNull(lesson);
        this.actor = actor;
        this.eventType = Objects.requireNonNull(eventType);
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;

        this.eventData = eventData == null
                ? new LinkedHashMap<>()
                : new LinkedHashMap<>(eventData);
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public Lesson getLesson() {
        return lesson;
    }

    public User getActor() {
        return actor;
    }

    public LessonEventType getEventType() {
        return eventType;
    }

    public LessonStatus getPreviousStatus() {
        return previousStatus;
    }

    public LessonStatus getNewStatus() {
        return newStatus;
    }

    public Map<String, Object> getEventData() {
        return Collections.unmodifiableMap(eventData);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
