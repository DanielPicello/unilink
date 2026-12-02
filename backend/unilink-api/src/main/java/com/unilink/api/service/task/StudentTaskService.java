package com.unilink.api.service.task;

import com.unilink.api.dto.task.request.CreateStudentTaskRequest;
import com.unilink.api.dto.task.request.StudentTaskFilter;
import com.unilink.api.dto.task.request.UpdateStudentTaskRequest;
import com.unilink.api.dto.task.response.StudentTaskResponse;
import com.unilink.api.dto.task.response.StudentTaskSummaryResponse;
import com.unilink.api.entity.*;
import com.unilink.api.repository.*;
import com.unilink.api.service.teacher.TeacherPublicService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import jakarta.persistence.criteria.Predicate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class StudentTaskService {

    private static final ZoneId ZONE =
            ZoneId.of("America/Sao_Paulo");

    private final StudentTaskRepository studentTaskRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final TeacherProfileRepository teacherProfileRepository;
    private final PersonalProfileRepository personalProfileRepository;
    private final UserRepository userRepository;
    private final TeacherPublicService teacherPublicService;

    public StudentTaskService(
            StudentTaskRepository studentTaskRepository,
            StudentProfileRepository studentProfileRepository,
            TeacherProfileRepository teacherProfileRepository,
            PersonalProfileRepository personalProfileRepository,
            UserRepository userRepository,
            TeacherPublicService teacherPublicService
    ) {
        this.studentTaskRepository = studentTaskRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.teacherProfileRepository = teacherProfileRepository;
        this.personalProfileRepository = personalProfileRepository;
        this.userRepository = userRepository;
        this.teacherPublicService = teacherPublicService;
    }

    @Transactional
    public UUID createTask(
            UUID studentId,
            CreateStudentTaskRequest request
    ) {

        StudentProfile student = requireStudent(studentId);

        String title = normalizeRequiredTitle(request.title());
        String description = normalizeOptional(request.description());
        String subjectName = normalizeOptional(request.subjectName());
        String externalTeacherName = normalizeOptional(
                request.externalTeacherName()
        );

        validateTaskData(
                request.taskType(),
                subjectName,
                request.linkedTeacherId(),
                externalTeacherName
        );

        TeacherProfile linkedTeacher = resolveTeacher(
                request.linkedTeacherId()
        );

        StudentTask task = new StudentTask(
                student,
                title,
                description,
                request.taskType(),
                request.priority(),
                subjectName,
                linkedTeacher,
                externalTeacherName,
                request.dueAt()
        );

        StudentTask savedTask = studentTaskRepository.save(task);

        return savedTask.getId();
    }

    @Transactional(readOnly = true)
    public Page<StudentTaskResponse> listTasks(
            UUID studentId,
            StudentTaskFilter filter,
            Pageable pageable
    ) {

        requireStudent(studentId);
        validateFilter(filter);

        Specification<StudentTask> specification =
                buildSpecification(studentId, filter);

        Page<StudentTask> tasks = studentTaskRepository.findAll(
                specification,
                pageable
        );

        if (tasks.isEmpty()) {
            return tasks.map(task -> toResponse(task, Map.of()));
        }

        List<UUID> teacherIds = tasks.getContent()
                .stream()
                .map(StudentTask::getLinkedTeacher)
                .filter(Objects::nonNull)
                .map(TeacherProfile::getId)
                .distinct()
                .toList();

        Map<UUID, String> teacherNames = loadTeacherNames(
                teacherIds
        );

        return tasks.map(
                task -> toResponse(task, teacherNames)
        );
    }

    @Transactional(readOnly = true)
    public StudentTaskResponse getTask(
            UUID studentId,
            UUID taskId
    ) {

        requireStudent(studentId);

        StudentTask task = requireOwnedTask(studentId, taskId);

        List<UUID> teacherIds = task.getLinkedTeacher() == null
                ? List.of()
                : List.of(task.getLinkedTeacher().getId());

        Map<UUID, String> teacherNames = loadTeacherNames(
                teacherIds
        );

        return toResponse(task, teacherNames);
    }

    @Transactional
    public void updateTask(
            UUID studentId,
            UUID taskId,
            UpdateStudentTaskRequest request
    ) {

        requireStudent(studentId);

        StudentTask task = requireOwnedTask(studentId, taskId);

        String title = normalizeRequiredTitle(request.title());
        String description = normalizeOptional(request.description());
        String subjectName = normalizeOptional(request.subjectName());
        String externalTeacherName = normalizeOptional(
                request.externalTeacherName()
        );

        validateTaskData(
                request.taskType(),
                subjectName,
                request.linkedTeacherId(),
                externalTeacherName
        );

        TeacherProfile linkedTeacher = resolveTeacher(
                request.linkedTeacherId()
        );

        task.updateDetails(
                title,
                description,
                request.taskType(),
                request.priority(),
                subjectName,
                linkedTeacher,
                externalTeacherName,
                request.dueAt()
        );
    }

    @Transactional
    public void updateTaskStatus(
            UUID studentId,
            UUID taskId,
            StudentTaskStatus status
    ) {

        requireStudent(studentId);

        if (status == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe o status da tarefa."
            );
        }

        StudentTask task = requireOwnedTask(studentId, taskId);

        task.changeStatus(status);
    }

    @Transactional
    public void deleteTask(
            UUID studentId,
            UUID taskId
    ) {

        requireStudent(studentId);

        StudentTask task = requireOwnedTask(studentId, taskId);

        studentTaskRepository.delete(task);
    }

    @Transactional(readOnly = true)
    public StudentTaskSummaryResponse getSummary(
            UUID studentId
    ) {

        requireStudent(studentId);

        long totalTasks = studentTaskRepository.countByStudent_Id(
                studentId
        );

        long todoTasks = studentTaskRepository
                .countByStudent_IdAndStatus(
                        studentId,
                        StudentTaskStatus.TODO
                );

        long inProgressTasks = studentTaskRepository
                .countByStudent_IdAndStatus(
                        studentId,
                        StudentTaskStatus.IN_PROGRESS
                );

        long completedTasks = studentTaskRepository
                .countByStudent_IdAndStatus(
                        studentId,
                        StudentTaskStatus.DONE
                );

        long overdueTasks = studentTaskRepository
                .countByStudent_IdAndDueAtBeforeAndStatusNot(
                        studentId,
                        Instant.now(),
                        StudentTaskStatus.DONE
                );

        LocalDate today = LocalDate.now(ZONE);

        LocalDate weekStart = today.with(
                TemporalAdjusters.previousOrSame(
                        DayOfWeek.MONDAY
                )
        );

        Instant weeklyStart = weekStart
                .atStartOfDay(ZONE)
                .toInstant();

        Instant weeklyEnd = weekStart
                .plusWeeks(1)
                .atStartOfDay(ZONE)
                .toInstant();

        YearMonth currentMonth = YearMonth.from(today);

        Instant monthlyStart = currentMonth
                .atDay(1)
                .atStartOfDay(ZONE)
                .toInstant();

        Instant monthlyEnd = currentMonth
                .plusMonths(1)
                .atDay(1)
                .atStartOfDay(ZONE)
                .toInstant();

        StudentTaskSummaryResponse.PeriodProgress weekly =
                calculatePeriodProgress(
                        studentId,
                        weeklyStart,
                        weeklyEnd
                );

        StudentTaskSummaryResponse.PeriodProgress monthly =
                calculatePeriodProgress(
                        studentId,
                        monthlyStart,
                        monthlyEnd
                );

        return new StudentTaskSummaryResponse(
                totalTasks,
                todoTasks,
                inProgressTasks,
                completedTasks,
                overdueTasks,
                weekly,
                monthly
        );
    }

    private StudentTaskSummaryResponse.PeriodProgress
    calculatePeriodProgress(
            UUID studentId,
            Instant start,
            Instant end
    ) {

        long total = studentTaskRepository.countTasksInPeriod(
                studentId,
                start,
                end
        );

        long completed = studentTaskRepository
                .countTasksByStatusInPeriod(
                        studentId,
                        StudentTaskStatus.DONE,
                        start,
                        end
                );

        BigDecimal percentage = BigDecimal.ZERO;

        if (total > 0) {
            percentage = BigDecimal.valueOf(completed)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(
                            BigDecimal.valueOf(total),
                            2,
                            RoundingMode.HALF_UP
                    );
        }

        return new StudentTaskSummaryResponse.PeriodProgress(
                total,
                completed,
                percentage
        );
    }

    private Specification<StudentTask> buildSpecification(
            UUID studentId,
            StudentTaskFilter filter
    ) {

        Instant now = Instant.now();

        return (root, query, cb) -> {

            List<Predicate> predicates = new ArrayList<>();

            predicates.add(
                    cb.equal(
                            root.get("student").get("id"),
                            studentId
                    )
            );

            if (filter.taskType() != null) {
                predicates.add(
                        cb.equal(
                                root.get("taskType"),
                                filter.taskType()
                        )
                );
            }

            if (filter.status() != null) {
                predicates.add(
                        cb.equal(
                                root.get("status"),
                                filter.status()
                        )
                );
            }

            if (filter.priority() != null) {
                predicates.add(
                        cb.equal(
                                root.get("priority"),
                                filter.priority()
                        )
                );
            }

            String search = normalizeOptional(filter.search());

            if (search != null) {
                String pattern = "%" + search.toLowerCase(
                        Locale.ROOT
                ) + "%";

                predicates.add(
                        cb.or(
                                cb.like(
                                        cb.lower(root.get("title")),
                                        pattern
                                ),
                                cb.like(
                                        cb.lower(root.get("description")),
                                        pattern
                                ),
                                cb.like(
                                        cb.lower(root.get("subjectName")),
                                        pattern
                                ),
                                cb.like(
                                        cb.lower(root.get("externalTeacherName")),
                                        pattern
                                )
                        )
                );
            }

            String subject = normalizeOptional(filter.subject());

            if (subject != null) {
                predicates.add(
                        cb.like(
                                cb.lower(root.get("subjectName")),
                                "%" + subject.toLowerCase(Locale.ROOT) + "%"
                        )
                );
            }

            if (filter.linkedTeacherId() != null) {
                predicates.add(
                        cb.equal(
                                root.get("linkedTeacher").get("id"),
                                filter.linkedTeacherId()
                        )
                );
            }

            String externalTeacherName = normalizeOptional(
                    filter.externalTeacherName()
            );

            if (externalTeacherName != null) {
                predicates.add(
                        cb.like(
                                cb.lower(root.get("externalTeacherName")),
                                "%" + externalTeacherName.toLowerCase(
                                        Locale.ROOT
                                ) + "%"
                        )
                );
            }

            if (Boolean.TRUE.equals(filter.overdue())) {
                predicates.add(
                        cb.and(
                                cb.lessThan(
                                        root.get("dueAt"),
                                        now
                                ),
                                cb.notEqual(
                                        root.get("status"),
                                        StudentTaskStatus.DONE
                                )
                        )
                );
            }

            if (Boolean.FALSE.equals(filter.overdue())) {
                predicates.add(
                        cb.or(
                                cb.isNull(root.get("dueAt")),
                                cb.greaterThanOrEqualTo(
                                        root.get("dueAt"),
                                        now
                                ),
                                cb.equal(
                                        root.get("status"),
                                        StudentTaskStatus.DONE
                                )
                        )
                );
            }

            if (Boolean.TRUE.equals(filter.withoutDeadline())) {
                predicates.add(
                        cb.isNull(root.get("dueAt"))
                );
            }

            if (Boolean.FALSE.equals(filter.withoutDeadline())) {
                predicates.add(
                        cb.isNotNull(root.get("dueAt"))
                );
            }

            if (filter.dueFrom() != null) {
                predicates.add(
                        cb.greaterThanOrEqualTo(
                                root.get("dueAt"),
                                filter.dueFrom()
                        )
                );
            }

            if (filter.dueTo() != null) {
                predicates.add(
                        cb.lessThanOrEqualTo(
                                root.get("dueAt"),
                                filter.dueTo()
                        )
                );
            }

            return cb.and(
                    predicates.toArray(new Predicate[0])
            );
        };
    }

    private void validateFilter(
            StudentTaskFilter filter
    ) {

        if (filter.dueFrom() != null
                && filter.dueTo() != null
                && filter.dueFrom().isAfter(filter.dueTo())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A data inicial não pode ser posterior à data final."
            );
        }

        if (Boolean.TRUE.equals(filter.withoutDeadline())
                && (filter.dueFrom() != null
                || filter.dueTo() != null)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Não é possível filtrar tarefas sem prazo por intervalo de vencimento."
            );
        }
    }

    private void validateTaskData(
            StudentTaskType taskType,
            String subjectName,
            UUID linkedTeacherId,
            String externalTeacherName
    ) {

        if (taskType == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selecione o tipo da tarefa."
            );
        }

        if (linkedTeacherId != null
                && externalTeacherName != null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selecione um professor do UniLink ou informe um professor externo."
            );
        }

        if (taskType == StudentTaskType.PERSONAL
                && (subjectName != null
                || linkedTeacherId != null
                || externalTeacherName != null)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Tarefas pessoais não podem possuir matéria ou professor."
            );
        }
    }

    private TeacherProfile resolveTeacher(
            UUID teacherId
    ) {

        if (teacherId == null) {
            return null;
        }

        teacherPublicService.getPublicTeacher(teacherId);

        return teacherProfileRepository.findById(teacherId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Professor não encontrado."
                ));
    }

    private StudentTask requireOwnedTask(
            UUID studentId,
            UUID taskId
    ) {

        return studentTaskRepository
                .findByIdAndStudent_Id(taskId, studentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Tarefa não encontrada."
                ));
    }

    private StudentProfile requireStudent(
            UUID studentId
    ) {

        if (studentId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuário não autenticado."
            );
        }

        User user = userRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuário não autenticado."
                ));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Sua conta está suspensa."
            );
        }

        if (user.getRole() != Role.STUDENT
                && user.getRole() != Role.STUDENT_TEACHER) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Esta funcionalidade é exclusiva para estudantes."
            );
        }

        return studentProfileRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Perfil de estudante não encontrado."
                ));
    }

    private Map<UUID, String> loadTeacherNames(
            List<UUID> teacherIds
    ) {

        if (teacherIds.isEmpty()) {
            return Map.of();
        }

        return personalProfileRepository.findAllById(teacherIds)
                .stream()
                .collect(
                        Collectors.toMap(
                                PersonalProfile::getId,
                                PersonalProfile::getFullName
                        )
                );
    }

    private StudentTaskResponse toResponse(
            StudentTask task,
            Map<UUID, String> teacherNames
    ) {

        UUID linkedTeacherId = task.getLinkedTeacher() == null
                ? null
                : task.getLinkedTeacher().getId();

        String linkedTeacherName = linkedTeacherId == null
                ? null
                : teacherNames.get(linkedTeacherId);

        return new StudentTaskResponse(
                task.getId(),
                task.getTitle(),
                task.getDescription(),
                task.getTaskType(),
                task.getStatus(),
                task.getPriority(),
                task.getSubjectName(),
                linkedTeacherId,
                linkedTeacherName,
                task.getExternalTeacherName(),
                task.getDueAt(),
                task.getCompletedAt(),
                task.getCreatedAt(),
                task.getUpdatedAt()
        );
    }

    private String normalizeRequiredTitle(
            String value
    ) {

        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe o título da tarefa."
            );
        }

        String normalized = value.trim();

        if (normalized.length() > 180) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O título deve ter no máximo 180 caracteres."
            );
        }

        return normalized;
    }

    private String normalizeOptional(
            String value
    ) {

        if (value == null) {
            return null;
        }

        String normalized = value.trim();

        return normalized.isEmpty() ? null : normalized;
    }
}