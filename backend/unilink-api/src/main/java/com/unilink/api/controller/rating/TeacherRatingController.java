package com.unilink.api.controller.rating;

import com.unilink.api.dto.rating.request.CreateTeacherRatingRequest;
import com.unilink.api.dto.rating.response.TeacherRatingResponse;
import com.unilink.api.dto.rating.response.TeacherRatingSummaryResponse;
import com.unilink.api.security.SessionUserResolver;
import com.unilink.api.service.rating.TeacherRatingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class TeacherRatingController {

    private final TeacherRatingService teacherRatingService;

    public TeacherRatingController(
            TeacherRatingService teacherRatingService
    ) {
        this.teacherRatingService = teacherRatingService;
    }


    @PostMapping("/lessons/{id}/rating")
    public ResponseEntity<Map<String, UUID>> createRating(
            @PathVariable UUID id,
            @Valid @RequestBody CreateTeacherRatingRequest request,
            HttpServletRequest httpRequest
    ) {

        UUID studentId = SessionUserResolver.requireUserId(
                httpRequest
        );

        UUID ratingId = teacherRatingService.createRating(
                studentId,
                id,
                request.rating()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(Map.of("id", ratingId));
    }

    @GetMapping("/lessons/{id}/rating")
    public ResponseEntity<TeacherRatingResponse> getRatingByLesson(
            @PathVariable UUID id,
            HttpServletRequest httpRequest
    ) {

        UUID actorId = SessionUserResolver.requireUserId(
                httpRequest
        );

        TeacherRatingResponse response =
                teacherRatingService.getRatingByLesson(
                        actorId,
                        id
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/teachers/{teacherId}/rating-summary")
    public ResponseEntity<TeacherRatingSummaryResponse>
    getTeacherRatingSummary(
            @PathVariable UUID teacherId
    ) {

        TeacherRatingSummaryResponse response =
                teacherRatingService.getTeacherRatingSummary(
                        teacherId
                );

        return ResponseEntity.ok(response);
    }
}
