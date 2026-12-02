package com.unilink.api.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "material_shares")
public class MaterialShare {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "file_id", nullable = false)
    private MaterialFile file;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id", nullable = false)
    private TeacherProfile teacher;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private StudentProfile student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_subject_id")
    private TeacherSubject teacherSubject;

    @Column(name = "subject_name", nullable = false, length = 100)
    private String subjectName;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sent_by_user_id", nullable = false)
    private User sentBy;

    @Column(name = "note", length = 1000)
    private String note;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reply_to_id")
    private MaterialShare replyTo;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;

    protected MaterialShare() {
    }

    public MaterialShare(
            MaterialFile file,
            TeacherProfile teacher,
            StudentProfile student,
            TeacherSubject teacherSubject,
            String subjectName,
            User sentBy,
            String note,
            MaterialShare replyTo
    ) {
        this.file = Objects.requireNonNull(file);
        this.teacher = Objects.requireNonNull(teacher);
        this.student = Objects.requireNonNull(student);
        this.teacherSubject = teacherSubject;
        this.subjectName = Objects.requireNonNull(subjectName);
        this.sentBy = Objects.requireNonNull(sentBy);
        this.note = note;
        this.replyTo = replyTo;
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

    public MaterialFile getFile() {
        return file;
    }

    public TeacherProfile getTeacher() {
        return teacher;
    }

    public StudentProfile getStudent() {
        return student;
    }

    public TeacherSubject getTeacherSubject() {
        return teacherSubject;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public User getSentBy() {
        return sentBy;
    }

    public String getNote() {
        return note;
    }

    public MaterialShare getReplyTo() {
        return replyTo;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
