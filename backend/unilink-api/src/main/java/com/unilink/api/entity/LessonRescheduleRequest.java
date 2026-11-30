package com.unilink.api.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "lesson_reschedule_requests")
public class LessonRescheduleRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_id", nullable = false)
    private Lesson lesson;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requested_by", nullable = false)
    private User requestedBy;

    @Column(name = "proposed_starts_at", nullable = false)
    private Instant proposedStartsAt;

    @Column(name = "proposed_ends_at", nullable = false)
    private Instant proposedEndsAt;

    @Column(name = "proposed_duration_minutes", nullable = false)
    private Integer proposedDurationMinutes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LessonRescheduleStatus status;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "responded_by")
    private User respondedBy;

    @Column(name = "responded_at")
    private Instant respondedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected LessonRescheduleRequest() {
    }

    public LessonRescheduleRequest(
            Lesson lesson,
            User requestedBy,
            Instant proposedStartsAt,
            int proposedDurationMinutes,
            Instant expiresAt
    ) {
        this.lesson = Objects.requireNonNull(lesson);
        this.requestedBy = Objects.requireNonNull(requestedBy);
        this.proposedStartsAt = Objects.requireNonNull(proposedStartsAt);
        this.expiresAt = Objects.requireNonNull(expiresAt);

        if (proposedDurationMinutes < 60
                || proposedDurationMinutes > 240
                || proposedDurationMinutes % 30 != 0) {
            throw new IllegalArgumentException(
                    "A duração deve ser entre 60 e 240 minutos, em intervalos de 30."
            );
        }

        this.proposedDurationMinutes = proposedDurationMinutes;

        this.proposedEndsAt = proposedStartsAt.plus(
                proposedDurationMinutes,
                ChronoUnit.MINUTES
        );

        this.status = LessonRescheduleStatus.PENDING;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();

        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Lesson getLesson() {
        return lesson;
    }

    public User getRequestedBy() {
        return requestedBy;
    }

    public Instant getProposedStartsAt() {
        return proposedStartsAt;
    }

    public Instant getProposedEndsAt() {
        return proposedEndsAt;
    }

    public Integer getProposedDurationMinutes() {
        return proposedDurationMinutes;
    }

    public LessonRescheduleStatus getStatus() {
        return status;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public User getRespondedBy() {
        return respondedBy;
    }

    public Instant getRespondedAt() {
        return respondedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void accept(User responder) {
        respond(LessonRescheduleStatus.ACCEPTED, responder);
    }

    public void reject(User responder) {
        respond(LessonRescheduleStatus.REJECTED, responder);
    }

    public void cancel() {
        requirePending();
        this.status = LessonRescheduleStatus.CANCELLED;
    }

    public void expire() {
        requirePending();
        this.status = LessonRescheduleStatus.EXPIRED;
    }

    private void respond(
            LessonRescheduleStatus newStatus,
            User responder
    ) {
        requirePending();

        Objects.requireNonNull(responder);

        if (requestedBy.getId().equals(responder.getId())) {
            throw new IllegalArgumentException(
                    "O solicitante não pode responder à própria proposta."
            );
        }

        this.status = newStatus;
        this.respondedBy = responder;
        this.respondedAt = Instant.now();
    }

    private void requirePending() {
        if (this.status != LessonRescheduleStatus.PENDING) {
            throw new IllegalStateException(
                    "A proposta de reagendamento não está pendente."
            );
        }
    }
}
