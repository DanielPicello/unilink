package com.unilink.api.controller.task;

import com.unilink.api.dto.task.request.CreateStudentTaskRequest;
import com.unilink.api.dto.task.request.StudentTaskFilter;
import com.unilink.api.dto.task.request.UpdateStudentTaskRequest;
import com.unilink.api.dto.task.request.UpdateStudentTaskStatusRequest;
import com.unilink.api.dto.task.response.StudentTaskResponse;
import com.unilink.api.dto.task.response.StudentTaskSummaryResponse;
import com.unilink.api.entity.StudentTaskPriority;
import com.unilink.api.entity.StudentTaskStatus;
import com.unilink.api.entity.StudentTaskType;
import com.unilink.api.security.SessionUserResolver;
import com.unilink.api.service.task.StudentTaskService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PagedModel;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/student/tasks")
public class StudentTaskController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "createdAt",
            "updatedAt",
            "dueAt",
            "title"
    );

    private final StudentTaskService studentTaskService;

    public StudentTaskController(
            StudentTaskService studentTaskService
    ) {
        this.studentTaskService = studentTaskService;
    }

    @PostMapping
    public ResponseEntity<Map<String, UUID>> createTask(
            @Valid @RequestBody CreateStudentTaskRequest request,
            HttpServletRequest httpRequest
    ) {

        UUID studentId = SessionUserResolver.requireUserId(
                httpRequest
        );

        UUID taskId = studentTaskService.createTask(
                studentId,
                request
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(Map.of("id", taskId));
    }

    @GetMapping
    public ResponseEntity<PagedModel<StudentTaskResponse>> listTasks(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") Sort.Direction direction,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) StudentTaskType taskType,
            @RequestParam(required = false) StudentTaskStatus status,
            @RequestParam(required = false) StudentTaskPriority priority,
            @RequestParam(required = false) String subject,
            @RequestParam(required = false) UUID linkedTeacherId,
            @RequestParam(required = false) String externalTeacherName,
            @RequestParam(required = false) Boolean overdue,
            @RequestParam(required = false) Boolean withoutDeadline,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant dueFrom,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            Instant dueTo,
            HttpServletRequest httpRequest
    ) {

        if (page < 0 || size < 1 || size > 50) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Os parâmetros de paginação são inválidos."
            );
        }

        if (!ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O campo de ordenação é inválido."
            );
        }

        UUID studentId = SessionUserResolver.requireUserId(
                httpRequest
        );

        StudentTaskFilter filter = new StudentTaskFilter(
                search,
                taskType,
                status,
                priority,
                subject,
                linkedTeacherId,
                externalTeacherName,
                overdue,
                withoutDeadline,
                dueFrom,
                dueTo
        );

        PageRequest pageable = PageRequest.of(
                page,
                size,
                Sort.by(direction, sortBy)
        );

        Page<StudentTaskResponse> tasks =
                studentTaskService.listTasks(
                        studentId,
                        filter,
                        pageable
                );

        return ResponseEntity.ok(
                new PagedModel<>(tasks)
        );
    }

    @GetMapping("/summary")
    public ResponseEntity<StudentTaskSummaryResponse> getSummary(
            HttpServletRequest httpRequest
    ) {

        UUID studentId = SessionUserResolver.requireUserId(
                httpRequest
        );

        StudentTaskSummaryResponse response =
                studentTaskService.getSummary(studentId);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<StudentTaskResponse> getTask(
            @PathVariable UUID id,
            HttpServletRequest httpRequest
    ) {

        UUID studentId = SessionUserResolver.requireUserId(
                httpRequest
        );

        StudentTaskResponse response = studentTaskService.getTask(
                studentId,
                id
        );

        return ResponseEntity.ok(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> updateTask(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateStudentTaskRequest request,
            HttpServletRequest httpRequest
    ) {

        UUID studentId = SessionUserResolver.requireUserId(
                httpRequest
        );

        studentTaskService.updateTask(
                studentId,
                id,
                request
        );

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Void> updateTaskStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateStudentTaskStatusRequest request,
            HttpServletRequest httpRequest
    ) {

        UUID studentId = SessionUserResolver.requireUserId(
                httpRequest
        );

        studentTaskService.updateTaskStatus(
                studentId,
                id,
                request.status()
        );

        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTask(
            @PathVariable UUID id,
            HttpServletRequest httpRequest
    ) {

        UUID studentId = SessionUserResolver.requireUserId(
                httpRequest
        );

        studentTaskService.deleteTask(
                studentId,
                id
        );

        return ResponseEntity.noContent().build();
    }
}
