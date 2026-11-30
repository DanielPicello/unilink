package com.unilink.api.controller.lesson;

import com.unilink.api.dto.lesson.response.StudentLessonMetricsResponse;
import com.unilink.api.dto.lesson.response.TeacherLessonMetricsResponse;
import com.unilink.api.security.SessionUserResolver;
import com.unilink.api.service.lesson.LessonMetricsService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/lessons")
public class LessonMetricsController {

    private final LessonMetricsService lessonMetricsService;

    public LessonMetricsController(
            LessonMetricsService lessonMetricsService
    ) {
        this.lessonMetricsService = lessonMetricsService;
    }

    @GetMapping("/student/metrics")
    public ResponseEntity<StudentLessonMetricsResponse> getStudentMetrics(
            HttpServletRequest httpRequest
    ) {

        UUID studentId = SessionUserResolver.requireUserId(
                httpRequest
        );

        StudentLessonMetricsResponse response =
                lessonMetricsService.getStudentMetrics(
                        studentId
                );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/teacher/metrics")
    public ResponseEntity<TeacherLessonMetricsResponse> getTeacherMetrics(
            HttpServletRequest httpRequest
    ) {

        UUID teacherId = SessionUserResolver.requireUserId(
                httpRequest
        );

        TeacherLessonMetricsResponse response =
                lessonMetricsService.getTeacherMetrics(
                        teacherId
                );

        return ResponseEntity.ok(response);
    }
}
