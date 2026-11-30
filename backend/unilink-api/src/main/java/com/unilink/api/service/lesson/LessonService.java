package com.unilink.api.service.lesson;

import com.unilink.api.entity.*;
import com.unilink.api.repository.*;
import com.unilink.api.service.teacher.TeacherPublicService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import java.util.Set;


@Service
public class LessonService {

    private static final ZoneId ZONE =
            ZoneId.of("America/Sao_Paulo");

    private static final Set<LessonStatus> BLOCKING_STATUSES = Set.of(
            LessonStatus.CONFIRMED,
            LessonStatus.COMPLETION_PENDING,
            LessonStatus.COMPLETED,
            LessonStatus.DISPUTED
    );

    private final LessonRepository lessonRepository;
    private final LessonEventRepository lessonEventRepository;
    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final TeacherProfileRepository teacherProfileRepository;
    private final TeacherSubjectRepository teacherSubjectRepository;
    private final TeacherPublicService teacherPublicService;
    private final LessonRescheduleRequestRepository rescheduleRepository;


    public LessonService(
            LessonRepository lessonRepository,
            LessonEventRepository lessonEventRepository,
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            TeacherProfileRepository teacherProfileRepository,
            TeacherSubjectRepository teacherSubjectRepository,
            TeacherPublicService teacherPublicService,
            LessonRescheduleRequestRepository rescheduleRepository
    ) {
        this.lessonRepository = lessonRepository;
        this.lessonEventRepository = lessonEventRepository;
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.teacherProfileRepository = teacherProfileRepository;
        this.teacherSubjectRepository = teacherSubjectRepository;
        this.teacherPublicService = teacherPublicService;
        this.rescheduleRepository = rescheduleRepository;
    }

    @Transactional
    public UUID requestLesson(
            UUID studentId,
            UUID teacherId,
            UUID teacherSubjectId,
            TeachingMode teachingMode,
            Instant startsAt,
            int durationMinutes
    ) {

        User student = requireStudent(studentId);

        if (studentId.equals(teacherId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Você não pode contratar seu próprio perfil."
            );
        }

        teacherPublicService.getPublicTeacher(teacherId);

        TeacherProfile teacherProfile = teacherProfileRepository
                .findById(teacherId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Professor não encontrado."
                ));

        User teacher = teacherProfile.getUser();

        if (teacherSubjectId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Selecione uma matéria."
            );
        }

        TeacherSubject subject = teacherSubjectRepository
                .findById(teacherSubjectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Matéria não encontrada."
                ));

        if (!subject.getTeacherProfile().getId().equals(teacherId)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A matéria não pertence ao professor selecionado."
            );
        }

        if (teachingMode == null
                || !subject.getTeachingModes().contains(teachingMode)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Modalidade indisponível para esta matéria."
            );
        }

        validateSchedule(startsAt, durationMinutes);

        BigDecimal hourlyRate = teacherProfile.getHourlyRate();

        if (hourlyRate == null
                || hourlyRate.signum() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O professor não possui um valor por hora válido."
            );
        }

        Instant now = Instant.now();

        Instant expiresAt = now.plus(
                48,
                ChronoUnit.HOURS
        );

        if (expiresAt.isAfter(startsAt)) {
            expiresAt = startsAt;
        }

        Lesson lesson = new Lesson(
                student,
                teacher,
                subject,
                subject.getSubject(),
                teachingMode.name(),
                startsAt,
                durationMinutes,
                hourlyRate,
                expiresAt
        );

        Lesson savedLesson = lessonRepository.save(lesson);

        LessonEvent event = new LessonEvent(
                savedLesson,
                student,
                LessonEventType.LESSON_REQUESTED,
                null,
                LessonStatus.PENDING,
                Map.of()
        );

        lessonEventRepository.save(event);

        return savedLesson.getId();
    }


    @Transactional
    public void confirmLesson(UUID teacherId, UUID lessonId) {
        Lesson lesson = requirePendingLessonForTeacher(
                teacherId,
                lessonId
        );

        Instant now = Instant.now();
        validatePendingDeadline(lesson, now);

        boolean teacherConflict =
                lessonRepository.hasTeacherScheduleConflict(
                        teacherId,
                        lessonId,
                        lesson.getStartsAt(),
                        lesson.getEndsAt(),
                        BLOCKING_STATUSES
                );

        if (teacherConflict) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O professor já possui uma aula confirmada nesse horário."
            );
        }

        boolean studentConflict =
                lessonRepository.hasStudentScheduleConflict(
                        lesson.getStudent().getId(),
                        lessonId,
                        lesson.getStartsAt(),
                        lesson.getEndsAt(),
                        BLOCKING_STATUSES
                );

        if (studentConflict) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O estudante já possui uma aula confirmada nesse horário."
            );
        }

        lesson.setStatus(LessonStatus.CONFIRMED);
        lesson.setConfirmedAt(now);

        lessonRepository.save(lesson);

        LessonEvent event = new LessonEvent(
                lesson,
                lesson.getTeacher(),
                LessonEventType.LESSON_CONFIRMED,
                LessonStatus.PENDING,
                LessonStatus.CONFIRMED,
                Map.of()
        );

        lessonEventRepository.save(event);
    }


    private Lesson requirePendingLessonForTeacher(
            UUID teacherId,
            UUID lessonId
    ) {

        if (teacherId == null) {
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

        Lesson lesson = lessonRepository.findByIdForUpdate(lessonId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Aula não encontrada."
                ));

        if (!lesson.getTeacher().getId().equals(teacherId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Você não tem permissão para gerenciar esta aula."
            );
        }

        if (lesson.getTeacher().getStatus() != UserStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "A conta do professor está suspensa."
            );
        }

        if (lesson.getStatus() != LessonStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta solicitação não está pendente."
            );
        }

        return lesson;
    }


    private void validatePendingDeadline(
            Lesson lesson,
            Instant now
    ) {

        if (!now.isBefore(lesson.getExpiresAt())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O prazo para responder esta solicitação terminou."
            );
        }

        if (!now.isBefore(lesson.getStartsAt())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Não é possível responder após o início previsto da aula."
            );
        }
    }


    @Transactional
    public void rejectLesson(UUID teacherId, UUID lessonId) {
        Lesson lesson = requirePendingLessonForTeacher(
                teacherId,
                lessonId
        );

        Instant now = Instant.now();
        validatePendingDeadline(lesson, now);

        lesson.setStatus(LessonStatus.REJECTED);
        lesson.setRejectedAt(now);

        lessonRepository.save(lesson);

        LessonEvent event = new LessonEvent(
                lesson,
                lesson.getTeacher(),
                LessonEventType.LESSON_REJECTED,
                LessonStatus.PENDING,
                LessonStatus.REJECTED,
                Map.of()
        );

        lessonEventRepository.save(event);
    }


    @Transactional
    public void cancelLesson(UUID actorId, UUID lessonId) {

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

        Lesson lesson = lessonRepository.findByIdForUpdate(lessonId)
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
                    "Você não tem permissão para cancelar esta aula."
            );
        }

        User actor = isStudent
                ? lesson.getStudent()
                : lesson.getTeacher();

        if (actor.getStatus() != UserStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Sua conta está suspensa."
            );
        }

        LessonStatus previousStatus = lesson.getStatus();

        if (previousStatus != LessonStatus.PENDING
                && previousStatus != LessonStatus.CONFIRMED) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta aula não pode mais ser cancelada."
            );
        }

        Instant now = Instant.now();

        if (!now.isBefore(lesson.getStartsAt())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Não é possível cancelar uma aula após seu início."
            );
        }

        if (previousStatus == LessonStatus.PENDING
                && !now.isBefore(lesson.getExpiresAt())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta solicitação já expirou."
            );
        }

        rescheduleRepository.findByLesson_IdAndStatus(
                lessonId,
                LessonRescheduleStatus.PENDING
        ).ifPresent(request -> {

            request.cancel();

            rescheduleRepository.save(request);

            LessonEvent rescheduleEvent = new LessonEvent(
                    lesson,
                    actor,
                    LessonEventType.RESCHEDULE_CANCELLED,
                    previousStatus,
                    previousStatus,
                    Map.of(
                            "rescheduleRequestId",
                            request.getId().toString()
                    )
            );

            lessonEventRepository.save(rescheduleEvent);
        });

        lesson.setStatus(LessonStatus.CANCELLED);
        lesson.setCancelledAt(now);
        lesson.setCancelledBy(actor);

        lessonRepository.save(lesson);

        LessonEvent event = new LessonEvent(
                lesson,
                actor,
                LessonEventType.LESSON_CANCELLED,
                previousStatus,
                LessonStatus.CANCELLED,
                Map.of()
        );

        lessonEventRepository.save(event);
    }


    private User requireStudent(UUID studentId) {

        if (studentId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuário não autenticado."
            );
        }

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuário não autenticado."
                ));

        if (student.getStatus() != UserStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "A conta do estudante está suspensa."
            );
        }

        if (student.getRole() != Role.STUDENT
                && student.getRole() != Role.STUDENT_TEACHER) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Apenas estudantes podem solicitar aulas."
            );
        }

        if (!studentProfileRepository.existsById(studentId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Perfil de estudante não encontrado."
            );
        }

        return student;
    }

    private void validateSchedule(
            Instant startsAt,
            int durationMinutes
    ) {

        if (startsAt == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe a data e o horário da aula."
            );
        }

        if (durationMinutes < 60
                || durationMinutes > 240
                || durationMinutes % 30 != 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A duração deve ser de 60 a 240 minutos, em intervalos de 30."
            );
        }

        Instant now = Instant.now();

        if (startsAt.isBefore(now.plus(2, ChronoUnit.HOURS))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A aula deve ser solicitada com pelo menos 2 horas de antecedência."
            );
        }

        if (startsAt.isAfter(now.plus(60, ChronoUnit.DAYS))) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A aula não pode ser agendada com mais de 60 dias de antecedência."
            );
        }

        ZonedDateTime localDateTime = startsAt.atZone(ZONE);

        int minute = localDateTime.getMinute();

        if ((minute != 0 && minute != 30)
                || localDateTime.getSecond() != 0
                || localDateTime.getNano() != 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O horário deve começar em intervalos de 30 minutos."
            );
        }
    }
}