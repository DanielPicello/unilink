package com.unilink.api.controller.lesson;

import com.unilink.api.security.SessionUserResolver;
import com.unilink.api.service.lesson.LessonCompletionService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/lessons")
public class LessonCompletionController {

    private final LessonCompletionService lessonCompletionService;

    public LessonCompletionController(
            LessonCompletionService lessonCompletionService
    ) {
        this.lessonCompletionService = lessonCompletionService;
    }

    @PostMapping("/{id}/completion/request")
    public ResponseEntity<Void> requestCompletion(
            @PathVariable UUID id,
            HttpServletRequest httpRequest
    ) {

        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        lessonCompletionService.requestCompletion(
                actorId,
                id
        );

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/completion/confirm")
    public ResponseEntity<Void> confirmCompletion(
            @PathVariable UUID id,
            HttpServletRequest httpRequest
    ) {

        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        lessonCompletionService.confirmCompletion(
                actorId,
                id
        );

        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/completion/dispute")
    public ResponseEntity<Void> disputeCompletion(
            @PathVariable UUID id,
            HttpServletRequest httpRequest
    ) {

        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        lessonCompletionService.disputeCompletion(
                actorId,
                id
        );

        return ResponseEntity.noContent().build();
    }
}
