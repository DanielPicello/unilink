package com.unilink.api.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "lessons")
public class Lesson {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id", nullable = false)
    private User teacher;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_subject_id")
    private TeacherSubject teacherSubject;

    @Column(name = "subject_name", nullable = false, length = 100)
    private String subjectName;

    @Column(name = "teaching_mode", nullable = false, length = 20)
    private String teachingMode;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    @Column(name = "duration_minutes", nullable = false)
    private Integer durationMinutes;

    @Column(name = "hourly_rate", nullable = false, precision = 10, scale = 2)
    private BigDecimal hourlyRate;

    @Column(name = "total_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalPrice;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private LessonStatus status;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    @Column(name = "rejected_at")
    private Instant rejectedAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cancelled_by")
    private User cancelledBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "completion_requested_by")
    private User completionRequestedBy;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Lesson() {
    }

    public Lesson(
            User student,
            User teacher,
            TeacherSubject teacherSubject,
            String subjectName,
            String teachingMode,
            Instant startsAt,
            int durationMinutes,
            BigDecimal hourlyRate,
            Instant expiresAt
    ) {
        this.student = Objects.requireNonNull(student);
        this.teacher = Objects.requireNonNull(teacher);
        this.teacherSubject = Objects.requireNonNull(teacherSubject);
        this.subjectName = Objects.requireNonNull(subjectName);
        this.teachingMode = Objects.requireNonNull(teachingMode);
        this.startsAt = Objects.requireNonNull(startsAt);
        this.hourlyRate = Objects.requireNonNull(hourlyRate);
        this.expiresAt = Objects.requireNonNull(expiresAt);

        this.durationMinutes = durationMinutes;
        this.endsAt = startsAt.plus(
                durationMinutes,
                ChronoUnit.MINUTES
        );

        this.totalPrice = calculateTotalPrice(
                hourlyRate,
                durationMinutes
        );

        this.status = LessonStatus.PENDING;
    }

    private static BigDecimal calculateTotalPrice(
            BigDecimal hourlyRate,
            int durationMinutes
    ) {
        return hourlyRate
                .multiply(BigDecimal.valueOf(durationMinutes))
                .divide(
                        BigDecimal.valueOf(60),
                        2,
                        RoundingMode.HALF_UP
                );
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

    public User getStudent() {
        return student;
    }

    public User getTeacher() {
        return teacher;
    }

    public TeacherSubject getTeacherSubject() {
        return teacherSubject;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public String getTeachingMode() {
        return teachingMode;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public BigDecimal getHourlyRate() {
        return hourlyRate;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public LessonStatus getStatus() {
        return status;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getConfirmedAt() {
        return confirmedAt;
    }

    public Instant getRejectedAt() {
        return rejectedAt;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }

    public User getCancelledBy() {
        return cancelledBy;
    }

    public User getCompletionRequestedBy() {
        return completionRequestedBy;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setStatus(LessonStatus status) {
        this.status = Objects.requireNonNull(status);
    }

    public void setConfirmedAt(Instant confirmedAt) {
        this.confirmedAt = confirmedAt;
    }

    public void setRejectedAt(Instant rejectedAt) {
        this.rejectedAt = rejectedAt;
    }

    public void setCancelledAt(Instant cancelledAt) {
        this.cancelledAt = cancelledAt;
    }

    public void setCancelledBy(User cancelledBy) {
        this.cancelledBy = cancelledBy;
    }

    public void setCompletionRequestedBy(User completionRequestedBy) {
        this.completionRequestedBy = completionRequestedBy;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }

    public void reschedule(
            Instant newStartsAt,
            int newDurationMinutes
    ) {
        this.startsAt = Objects.requireNonNull(newStartsAt);
        this.durationMinutes = newDurationMinutes;

        this.endsAt = newStartsAt.plus(
                newDurationMinutes,
                ChronoUnit.MINUTES
        );

        this.totalPrice = calculateTotalPrice(
                this.hourlyRate,
                newDurationMinutes
        );
    }
}
