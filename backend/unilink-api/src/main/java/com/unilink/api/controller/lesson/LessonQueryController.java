package com.unilink.api.controller.lesson;

import com.unilink.api.dto.lesson.response.LessonEventResponse;
import com.unilink.api.dto.lesson.response.LessonSummaryResponse;
import com.unilink.api.dto.lesson.response.LessonDetailResponse;
import com.unilink.api.entity.LessonStatus;
import com.unilink.api.security.SessionUserResolver;
import com.unilink.api.service.lesson.LessonQueryService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/lessons")
public class LessonQueryController {

    private final LessonQueryService lessonQueryService;

    public LessonQueryController(
            LessonQueryService lessonQueryService
    ) {
        this.lessonQueryService = lessonQueryService;
    }

    @GetMapping("/student")
    public ResponseEntity<Page<LessonSummaryResponse>> listStudentLessons(
            @RequestParam(required = false) LessonStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpServletRequest httpRequest
    ) {

        UUID studentId = SessionUserResolver.requireUserId(
                httpRequest
        );

        Page<LessonSummaryResponse> response =
                lessonQueryService.listStudentLessons(
                        studentId,
                        status,
                        page,
                        size
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/teacher")
    public ResponseEntity<Page<LessonSummaryResponse>> listTeacherLessons(
            @RequestParam(required = false) LessonStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpServletRequest httpRequest
    ) {

        UUID teacherId = SessionUserResolver.requireUserId(
                httpRequest
        );

        Page<LessonSummaryResponse> response =
                lessonQueryService.listTeacherLessons(
                        teacherId,
                        status,
                        page,
                        size
                );

        return ResponseEntity.ok(response);
    }


    @GetMapping("/{id}")
    public ResponseEntity<LessonDetailResponse> getLessonDetails(
            @PathVariable UUID id,
            HttpServletRequest httpRequest
    ) {

        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        LessonDetailResponse response =
                lessonQueryService.getLessonDetails(
                        actorId,
                        id
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}/events")
    public ResponseEntity<Page<LessonEventResponse>> getLessonHistory(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest httpRequest
    ) {

        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        Page<LessonEventResponse> response =
                lessonQueryService.getLessonHistory(
                        actorId,
                        id,
                        page,
                        size
                );

        return ResponseEntity.ok(response);
    }
}
