package com.unilink.api.repository;

import com.unilink.api.entity.LessonEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface LessonEventRepository
        extends JpaRepository<LessonEvent, UUID> {

    Page<LessonEvent> findByLesson_IdOrderByCreatedAtDescIdDesc(
            UUID lessonId,
            Pageable pageable
    );
}
