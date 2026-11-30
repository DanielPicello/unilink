package com.unilink.api.controller.lesson;

import com.unilink.api.dto.lesson.request.CreateLessonRescheduleRequest;
import com.unilink.api.security.SessionUserResolver;
import com.unilink.api.service.lesson.LessonRescheduleService;
import com.unilink.api.dto.lesson.response.LessonRescheduleResponse;
import com.unilink.api.service.lesson.LessonQueryService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class LessonRescheduleController {

    private final LessonRescheduleService lessonRescheduleService;
    private final LessonQueryService lessonQueryService;

    public LessonRescheduleController(
            LessonRescheduleService lessonRescheduleService,
            LessonQueryService lessonQueryService
    ) {
        this.lessonRescheduleService = lessonRescheduleService;
        this.lessonQueryService = lessonQueryService;
    }

    @PostMapping("/lessons/{lessonId}/reschedules")
    public ResponseEntity<Map<String, UUID>> requestReschedule(
            @PathVariable UUID lessonId,
            @Valid @RequestBody CreateLessonRescheduleRequest request,
            HttpServletRequest httpRequest
    ) {

        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        UUID requestId = lessonRescheduleService.requestReschedule(
                actorId,
                lessonId,
                request.proposedStartsAt(),
                request.proposedDurationMinutes()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(Map.of("id", requestId));
    }

    @GetMapping("/lessons/{lessonId}/reschedules")
    public ResponseEntity<Page<LessonRescheduleResponse>> listReschedules(
            @PathVariable UUID lessonId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpServletRequest httpRequest
    ) {

        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        Page<LessonRescheduleResponse> response =
                lessonQueryService.listLessonReschedules(
                        actorId,
                        lessonId,
                        page,
                        size
                );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/lesson-reschedules/{requestId}/accept")
    public ResponseEntity<Void> acceptReschedule(
            @PathVariable UUID requestId,
            HttpServletRequest httpRequest
    ) {

        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        lessonRescheduleService.acceptReschedule(
                actorId,
                requestId
        );

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/lesson-reschedules/{requestId}/reject")
    public ResponseEntity<Void> rejectReschedule(
            @PathVariable UUID requestId,
            HttpServletRequest httpRequest
    ) {

        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        lessonRescheduleService.rejectReschedule(
                actorId,
                requestId
        );

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/lesson-reschedules/{requestId}/cancel")
    public ResponseEntity<Void> cancelReschedule(
            @PathVariable UUID requestId,
            HttpServletRequest httpRequest
    ) {

        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        lessonRescheduleService.cancelReschedule(
                actorId,
                requestId
        );

        return ResponseEntity.noContent().build();
    }
}
