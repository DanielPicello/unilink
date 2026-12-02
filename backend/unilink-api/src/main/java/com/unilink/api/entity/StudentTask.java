package com.unilink.api.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "student_tasks")
public class StudentTask {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private StudentProfile student;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "task_type", nullable = false, length = 20)
    private StudentTaskType taskType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StudentTaskStatus status = StudentTaskStatus.TODO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StudentTaskPriority priority = StudentTaskPriority.MEDIUM;

    @Column(name = "subject_name", length = 120)
    private String subjectName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "linked_teacher_id")
    private TeacherProfile linkedTeacher;

    @Column(name = "external_teacher_name", length = 150)
    private String externalTeacherName;

    @Column(name = "due_at")
    private Instant dueAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected StudentTask() {
    }

    public StudentTask(
            StudentProfile student,
            String title,
            String description,
            StudentTaskType taskType,
            StudentTaskPriority priority,
            String subjectName,
            TeacherProfile linkedTeacher,
            String externalTeacherName,
            Instant dueAt
    ) {
        this.student = student;
        this.title = title;
        this.description = description;
        this.taskType = taskType;
        this.priority = priority == null
                ? StudentTaskPriority.MEDIUM
                : priority;
        this.subjectName = subjectName;
        this.linkedTeacher = linkedTeacher;
        this.externalTeacherName = externalTeacherName;
        this.dueAt = dueAt;
        this.status = StudentTaskStatus.TODO;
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

    public void updateDetails(
            String title,
            String description,
            StudentTaskType taskType,
            StudentTaskPriority priority,
            String subjectName,
            TeacherProfile linkedTeacher,
            String externalTeacherName,
            Instant dueAt
    ) {
        this.title = title;
        this.description = description;
        this.taskType = taskType;
        this.priority = priority == null
                ? StudentTaskPriority.MEDIUM
                : priority;
        this.subjectName = subjectName;
        this.linkedTeacher = linkedTeacher;
        this.externalTeacherName = externalTeacherName;
        this.dueAt = dueAt;
    }

    public void changeStatus(StudentTaskStatus newStatus) {
        if (newStatus == null) {
            throw new IllegalArgumentException(
                    "O status da tarefa é obrigatório."
            );
        }

        if (newStatus == StudentTaskStatus.DONE) {
            if (this.status != StudentTaskStatus.DONE) {
                this.completedAt = Instant.now();
            }
        } else {
            this.completedAt = null;
        }

        this.status = newStatus;
    }

    public UUID getId() {
        return id;
    }

    public StudentProfile getStudent() {
        return student;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public StudentTaskType getTaskType() {
        return taskType;
    }

    public StudentTaskStatus getStatus() {
        return status;
    }

    public StudentTaskPriority getPriority() {
        return priority;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public TeacherProfile getLinkedTeacher() {
        return linkedTeacher;
    }

    public String getExternalTeacherName() {
        return externalTeacherName;
    }

    public Instant getDueAt() {
        return dueAt;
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
}
