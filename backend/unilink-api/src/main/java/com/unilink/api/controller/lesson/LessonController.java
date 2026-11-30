package com.unilink.api.controller.lesson;

import com.unilink.api.dto.lesson.request.CreateLessonRequest;
import com.unilink.api.security.SessionUserResolver;
import com.unilink.api.service.lesson.LessonService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/lessons")
public class LessonController {

    private final LessonService lessonService;

    public LessonController(LessonService lessonService) {
        this.lessonService = lessonService;
    }

    @PostMapping
    public ResponseEntity<Map<String, UUID>> requestLesson(
            @Valid @RequestBody CreateLessonRequest request,
            HttpServletRequest httpRequest
    ) {

        UUID studentId = SessionUserResolver.requireUserId(
                httpRequest
        );

        UUID lessonId = lessonService.requestLesson(
                studentId,
                request.teacherId(),
                request.teacherSubjectId(),
                request.teachingMode(),
                request.startsAt(),
                request.durationMinutes()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(Map.of("id", lessonId));
    }


    @PostMapping("/{id}/confirm")
    public ResponseEntity<Void> confirmLesson(
            @PathVariable UUID id,
            HttpServletRequest httpRequest
    ) {

        UUID teacherId = SessionUserResolver.requireUserId(
                httpRequest
        );

        lessonService.confirmLesson(
                teacherId,
                id
        );

        return ResponseEntity.noContent().build();
    }


    @PostMapping("/{id}/reject")
    public ResponseEntity<Void> rejectLesson(
            @PathVariable UUID id,
            HttpServletRequest httpRequest
    ) {

        UUID teacherId = SessionUserResolver.requireUserId(
                httpRequest
        );

        lessonService.rejectLesson(
                teacherId,
                id
        );

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<Void> cancelLesson(
            @PathVariable UUID id,
            HttpServletRequest httpRequest
    ) {

        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        lessonService.cancelLesson(
                actorId,
                id
        );

        return ResponseEntity.noContent().build();
    }
}
