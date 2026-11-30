package com.unilink.api.service.lesson;

import com.unilink.api.entity.User;
import com.unilink.api.entity.UserStatus;
import com.unilink.api.entity.Role;
import com.unilink.api.repository.UserRepository;
import com.unilink.api.dto.lesson.response.LessonSummaryResponse;
import com.unilink.api.dto.lesson.response.LessonEventResponse;
import com.unilink.api.dto.lesson.response.LessonDetailResponse;
import com.unilink.api.dto.lesson.response.LessonRescheduleResponse;
import com.unilink.api.entity.Lesson;
import com.unilink.api.entity.LessonStatus;
import com.unilink.api.entity.LessonEvent;
import com.unilink.api.entity.PersonalProfile;
import com.unilink.api.repository.LessonRescheduleRequestRepository;
import com.unilink.api.repository.LessonRepository;
import com.unilink.api.repository.LessonEventRepository;
import com.unilink.api.repository.PersonalProfileRepository;
import com.unilink.api.entity.LessonRescheduleRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class LessonQueryService {

    private final LessonRepository lessonRepository;
    private final PersonalProfileRepository personalProfileRepository;
    private final LessonEventRepository lessonEventRepository;
    private final LessonRescheduleRequestRepository rescheduleRepository;
    private final UserRepository userRepository;


    public LessonQueryService(
            LessonRepository lessonRepository,
            PersonalProfileRepository personalProfileRepository,
            LessonEventRepository lessonEventRepository,
            LessonRescheduleRequestRepository rescheduleRepository,
            UserRepository userRepository
    ) {
        this.lessonRepository = lessonRepository;
        this.personalProfileRepository = personalProfileRepository;
        this.lessonEventRepository = lessonEventRepository;
        this.rescheduleRepository = rescheduleRepository;
        this.userRepository = userRepository;
    }


    @Transactional(readOnly = true)
    public Page<LessonSummaryResponse> listStudentLessons(
            UUID studentId,
            LessonStatus status,
            int page,
            int size
    ) {

        if (studentId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuário não autenticado."
            );
        }

        requireActiveRole(studentId, Role.STUDENT);

        Pageable pageable = createPageable(
                status,
                page,
                size
        );

        Page<Lesson> lessons;

        if (status == null) {
            lessons = lessonRepository.findByStudent_Id(
                    studentId,
                    pageable
            );
        } else {
            lessons = lessonRepository.findByStudent_IdAndStatus(
                    studentId,
                    status,
                    pageable
            );
        }

        return lessons.map(lesson -> LessonSummaryResponse.from(
                lesson,
                getPersonalFullName(lesson.getStudent().getId()),
                getPersonalFullName(lesson.getTeacher().getId())
        ));
    }

    @Transactional(readOnly = true)
    public LessonDetailResponse getLessonDetails(
            UUID actorId,
            UUID lessonId
    ) {

        if (actorId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuário não autenticado."
            );
        }

        if (lessonId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe a aula."
            );
        }

        requireActiveUser(actorId);

        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Aula não encontrada."
                ));

        UUID studentId = lesson.getStudent().getId();
        UUID teacherId = lesson.getTeacher().getId();

        boolean isStudent = actorId.equals(studentId);
        boolean isTeacher = actorId.equals(teacherId);

        if (!isStudent && !isTeacher) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Você não tem permissão para visualizar esta aula."
            );
        }

        String studentName = getPersonalFullName(studentId);
        String teacherName = getPersonalFullName(teacherId);

        UUID teacherSubjectId = lesson.getTeacherSubject() == null
                ? null
                : lesson.getTeacherSubject().getId();

        UUID completionRequestedBy =
                lesson.getCompletionRequestedBy() == null
                        ? null
                        : lesson.getCompletionRequestedBy().getId();

        UUID cancelledBy = lesson.getCancelledBy() == null
                ? null
                : lesson.getCancelledBy().getId();

        return new LessonDetailResponse(
                lesson.getId(),

                studentId,
                studentName,

                teacherId,
                teacherName,

                teacherSubjectId,
                lesson.getSubjectName(),

                lesson.getTeachingMode(),

                lesson.getStartsAt(),
                lesson.getEndsAt(),
                lesson.getDurationMinutes(),

                lesson.getHourlyRate(),
                lesson.getTotalPrice(),

                lesson.getStatus(),

                lesson.getExpiresAt(),

                lesson.getConfirmedAt(),
                lesson.getRejectedAt(),
                lesson.getCancelledAt(),

                lesson.getCompletedAt(),

                completionRequestedBy,
                cancelledBy,

                lesson.getCreatedAt(),
                lesson.getUpdatedAt()
        );
    }

    @Transactional(readOnly = true)
    public Page<LessonEventResponse> getLessonHistory(
            UUID actorId,
            UUID lessonId,
            int page,
            int size
    ) {

        if (actorId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuário não autenticado."
            );
        }

        if (lessonId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe a aula."
            );
        }

        if (page < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A página não pode ser negativa."
            );
        }

        if (size < 1 || size > 50) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O limite deve ser entre 1 e 50 eventos por página."
            );
        }

        requireActiveUser(actorId);

        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Aula não encontrada."
                ));

        boolean isStudent =
                actorId.equals(lesson.getStudent().getId());

        boolean isTeacher =
                actorId.equals(lesson.getTeacher().getId());

        if (!isStudent && !isTeacher) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Você não tem permissão para visualizar este histórico."
            );
        }

        Page<LessonEvent> events = lessonEventRepository
                .findByLesson_IdOrderByCreatedAtDescIdDesc(
                        lessonId,
                        PageRequest.of(page, size)
                );

        return events.map(LessonEventResponse::from);
    }


    @Transactional(readOnly = true)
    public Page<LessonSummaryResponse> listTeacherLessons(
            UUID teacherId,
            LessonStatus status,
            int page,
            int size
    ) {

        if (teacherId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuário não autenticado."
            );
        }

        requireActiveRole(teacherId, Role.TEACHER);

        Pageable pageable = createPageable(
                status,
                page,
                size
        );

        Page<Lesson> lessons;

        if (status == null) {
            lessons = lessonRepository.findByTeacher_Id(
                    teacherId,
                    pageable
            );
        } else {
            lessons = lessonRepository.findByTeacher_IdAndStatus(
                    teacherId,
                    status,
                    pageable
            );
        }

        return lessons.map(lesson -> LessonSummaryResponse.from(
                lesson,
                getPersonalFullName(lesson.getStudent().getId()),
                getPersonalFullName(lesson.getTeacher().getId())
        ));
    }

    @Transactional(readOnly = true)
    public Page<LessonRescheduleResponse> listLessonReschedules(
            UUID actorId,
            UUID lessonId,
            int page,
            int size
    ) {

        if (actorId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuário não autenticado."
            );
        }

        if (lessonId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe a aula."
            );
        }

        if (page < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A página não pode ser negativa."
            );
        }

        if (size < 1 || size > 50) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O limite deve ser entre 1 e 50 propostas por página."
            );
        }

        requireActiveUser(actorId);

        Lesson lesson = lessonRepository.findById(lessonId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Aula não encontrada."
                ));

        boolean isStudent =
                actorId.equals(lesson.getStudent().getId());

        boolean isTeacher =
                actorId.equals(lesson.getTeacher().getId());

        if (!isStudent && !isTeacher) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Você não tem permissão para visualizar os reagendamentos desta aula."
            );
        }

        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(Sort.Direction.DESC, "createdAt")
                        .and(Sort.by(Sort.Direction.DESC, "id"))
        );

        Page<LessonRescheduleRequest> requests =
                rescheduleRepository.findByLesson_Id(
                        lessonId,
                        pageable
                );

        return requests.map(request -> new LessonRescheduleResponse(
                request.getId(),
                request.getLesson().getId(),
                request.getRequestedBy().getId(),
                request.getProposedStartsAt(),
                request.getProposedEndsAt(),
                request.getProposedDurationMinutes(),
                request.getStatus(),
                request.getExpiresAt(),
                request.getCreatedAt()
        ));
    }

    private Pageable createPageable(
            LessonStatus status,
            int page,
            int size
    ) {

        if (page < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A página não pode ser negativa."
            );
        }

        if (size < 1 || size > 50) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O limite deve ser entre 1 e 50 aulas por página."
            );
        }

        Sort.Direction direction =
                status == LessonStatus.PENDING
                        || status == LessonStatus.CONFIRMED
                        ? Sort.Direction.ASC
                        : Sort.Direction.DESC;

        return PageRequest.of(
                page,
                size,
                Sort.by(direction, "startsAt")
                        .and(Sort.by("id"))
        );
    }

    private String getPersonalFullName(UUID userId) {

        PersonalProfile profile = personalProfileRepository
                .findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Perfil pessoal não encontrado."
                ));

        return profile.getFullName();
    }

    private User requireActiveUser(UUID userId) {

        if (userId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuário não autenticado."
            );
        }

        User user = userRepository.findById(userId)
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

        return user;
    }

    private void requireActiveRole(
            UUID userId,
            Role requiredRole
    ) {

        User user = requireActiveUser(userId);

        if (user.getRole() != requiredRole
                && user.getRole() != Role.STUDENT_TEACHER) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Sua conta não possui o perfil necessário."
            );
        }
    }
}
