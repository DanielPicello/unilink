package com.unilink.api.service.lesson;

import com.unilink.api.entity.*;
import com.unilink.api.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import java.util.Set;

@Service
public class LessonRescheduleService {

    private static final ZoneId ZONE =
            ZoneId.of("America/Sao_Paulo");

    private static final Set<LessonStatus> BLOCKING_STATUSES = Set.of(
            LessonStatus.CONFIRMED,
            LessonStatus.COMPLETION_PENDING,
            LessonStatus.COMPLETED,
            LessonStatus.DISPUTED
    );

    private final LessonRepository lessonRepository;
    private final LessonRescheduleRequestRepository rescheduleRepository;
    private final LessonEventRepository lessonEventRepository;

    public LessonRescheduleService(
            LessonRepository lessonRepository,
            LessonRescheduleRequestRepository rescheduleRepository,
            LessonEventRepository lessonEventRepository
    ) {
        this.lessonRepository = lessonRepository;
        this.rescheduleRepository = rescheduleRepository;
        this.lessonEventRepository = lessonEventRepository;
    }

    @Transactional
    public UUID requestReschedule(
            UUID actorId,
            UUID lessonId,
            Instant proposedStartsAt,
            int proposedDurationMinutes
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

        Lesson lesson = lessonRepository
                .findByIdForUpdate(lessonId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Aula não encontrada."
                ));

        User actor;

        if (actorId.equals(lesson.getStudent().getId())) {
            actor = lesson.getStudent();

        } else if (actorId.equals(lesson.getTeacher().getId())) {
            actor = lesson.getTeacher();

        } else {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Você não participa desta aula."
            );
        }

        if (actor.getStatus() != UserStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Sua conta está suspensa."
            );
        }

        if (lesson.getStatus() != LessonStatus.CONFIRMED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Somente aulas confirmadas podem ser reagendadas."
            );
        }

        Instant now = Instant.now();

        if (!now.isBefore(lesson.getStartsAt())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Não é possível reagendar uma aula que já começou."
            );
        }

        if (proposedDurationMinutes < 60
                || proposedDurationMinutes > 240
                || proposedDurationMinutes % 30 != 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A duração deve ser entre 60 e 240 minutos, em intervalos de 30."
            );
        }

        if (proposedStartsAt == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe o novo horário."
            );
        }

        if (proposedStartsAt.isBefore(
                now.plus(2, ChronoUnit.HOURS))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O novo horário deve ter pelo menos 2 horas de antecedência."
            );
        }

        if (proposedStartsAt.isAfter(
                now.plus(60, ChronoUnit.DAYS))) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O novo horário não pode ultrapassar 60 dias."
            );
        }

        ZonedDateTime localTime =
                proposedStartsAt.atZone(ZONE);

        if ((localTime.getMinute() != 0
                && localTime.getMinute() != 30)
                || localTime.getSecond() != 0
                || localTime.getNano() != 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O horário deve começar em intervalos de 30 minutos."
            );
        }

        if (proposedStartsAt.equals(lesson.getStartsAt())
                && proposedDurationMinutes
                == lesson.getDurationMinutes()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "O novo agendamento deve ser diferente do atual."
            );
        }

        if (rescheduleRepository.existsByLesson_IdAndStatus(
                lessonId,
                LessonRescheduleStatus.PENDING
        )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe uma proposta de reagendamento pendente."
            );
        }

        Instant expiresAt = now.plus(
                48,
                ChronoUnit.HOURS
        );

        if (expiresAt.isAfter(lesson.getStartsAt())) {
            expiresAt = lesson.getStartsAt();
        }

        if (expiresAt.isAfter(proposedStartsAt)) {
            expiresAt = proposedStartsAt;
        }

        LessonRescheduleRequest request =
                new LessonRescheduleRequest(
                        lesson,
                        actor,
                        proposedStartsAt,
                        proposedDurationMinutes,
                        expiresAt
                );

        LessonRescheduleRequest savedRequest =
                rescheduleRepository.save(request);

        LessonEvent event = new LessonEvent(
                lesson,
                actor,
                LessonEventType.RESCHEDULE_REQUESTED,
                LessonStatus.CONFIRMED,
                LessonStatus.CONFIRMED,
                Map.of(
                        "rescheduleRequestId",
                        savedRequest.getId().toString(),
                        "previousStartsAt",
                        lesson.getStartsAt().toString(),
                        "proposedStartsAt",
                        proposedStartsAt.toString(),
                        "proposedDurationMinutes",
                        proposedDurationMinutes
                )
        );

        lessonEventRepository.save(event);

        return savedRequest.getId();
    }


    @Transactional
    public void acceptReschedule(UUID actorId, UUID requestId) {

        if (actorId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuário não autenticado."
            );
        }

        if (requestId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe a proposta de reagendamento."
            );
        }

        UUID lessonId = rescheduleRepository
                .findLessonIdByRequestId(requestId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Proposta de reagendamento não encontrada."
                ));

        Lesson lesson = lessonRepository
                .findByIdForUpdate(lessonId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Aula não encontrada."
                ));

        LessonRescheduleRequest request = rescheduleRepository
                .findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Proposta de reagendamento não encontrada."
                ));

        User responder;

        if (actorId.equals(lesson.getStudent().getId())) {
            responder = lesson.getStudent();

        } else if (actorId.equals(lesson.getTeacher().getId())) {
            responder = lesson.getTeacher();

        } else {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Você não participa desta aula."
            );
        }

        if (responder.getStatus() != UserStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Sua conta está suspensa."
            );
        }

        if (request.getRequestedBy().getId().equals(actorId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Você não pode aceitar sua própria proposta."
            );
        }

        if (lesson.getStatus() != LessonStatus.CONFIRMED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta aula não permite reagendamento."
            );
        }

        if (request.getStatus() != LessonRescheduleStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta proposta não está pendente."
            );
        }

        Instant now = Instant.now();

        if (!now.isBefore(request.getExpiresAt())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O prazo desta proposta terminou."
            );
        }

        if (!now.isBefore(lesson.getStartsAt())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A aula original já começou."
            );
        }

        if (!now.isBefore(request.getProposedStartsAt())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O novo horário já passou."
            );
        }

        boolean teacherConflict =
                lessonRepository.hasTeacherScheduleConflict(
                        lesson.getTeacher().getId(),
                        lessonId,
                        request.getProposedStartsAt(),
                        request.getProposedEndsAt(),
                        BLOCKING_STATUSES
                );

        if (teacherConflict) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O professor já possui uma aula nesse horário."
            );
        }

        boolean studentConflict =
                lessonRepository.hasStudentScheduleConflict(
                        lesson.getStudent().getId(),
                        lessonId,
                        request.getProposedStartsAt(),
                        request.getProposedEndsAt(),
                        BLOCKING_STATUSES
                );

        if (studentConflict) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O estudante já possui uma aula nesse horário."
            );
        }

        Instant previousStartsAt = lesson.getStartsAt();
        Instant previousEndsAt = lesson.getEndsAt();
        int previousDuration = lesson.getDurationMinutes();

        lesson.reschedule(
                request.getProposedStartsAt(),
                request.getProposedDurationMinutes()
        );

        request.accept(responder);

        lessonRepository.save(lesson);
        rescheduleRepository.save(request);

        LessonEvent event = new LessonEvent(
                lesson,
                responder,
                LessonEventType.RESCHEDULE_ACCEPTED,
                LessonStatus.CONFIRMED,
                LessonStatus.CONFIRMED,
                Map.of(
                        "rescheduleRequestId", requestId.toString(),
                        "previousStartsAt", previousStartsAt.toString(),
                        "previousEndsAt", previousEndsAt.toString(),
                        "previousDurationMinutes", previousDuration,
                        "newStartsAt", lesson.getStartsAt().toString(),
                        "newEndsAt", lesson.getEndsAt().toString(),
                        "newDurationMinutes", lesson.getDurationMinutes()
                )
        );

        lessonEventRepository.save(event);
    }

    @Transactional
    public void rejectReschedule(UUID actorId, UUID requestId) {

        if (actorId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuário não autenticado."
            );
        }

        if (requestId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe a proposta de reagendamento."
            );
        }

        UUID lessonId = rescheduleRepository
                .findLessonIdByRequestId(requestId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Proposta de reagendamento não encontrada."
                ));

        Lesson lesson = lessonRepository
                .findByIdForUpdate(lessonId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Aula não encontrada."
                ));

        LessonRescheduleRequest request = rescheduleRepository
                .findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Proposta de reagendamento não encontrada."
                ));

        User responder;

        if (actorId.equals(lesson.getStudent().getId())) {
            responder = lesson.getStudent();

        } else if (actorId.equals(lesson.getTeacher().getId())) {
            responder = lesson.getTeacher();

        } else {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Você não participa desta aula."
            );
        }

        if (responder.getStatus() != UserStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Sua conta está suspensa."
            );
        }

        if (request.getRequestedBy().getId().equals(actorId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Você não pode recusar sua própria proposta."
            );
        }

        if (lesson.getStatus() != LessonStatus.CONFIRMED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta aula não permite reagendamento."
            );
        }

        if (request.getStatus() != LessonRescheduleStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta proposta não está pendente."
            );
        }

        Instant now = Instant.now();

        if (!now.isBefore(request.getExpiresAt())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O prazo desta proposta terminou."
            );
        }

        if (!now.isBefore(lesson.getStartsAt())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A aula original já começou."
            );
        }

        request.reject(responder);

        rescheduleRepository.save(request);

        LessonEvent event = new LessonEvent(
                lesson,
                responder,
                LessonEventType.RESCHEDULE_REJECTED,
                LessonStatus.CONFIRMED,
                LessonStatus.CONFIRMED,
                Map.of(
                        "rescheduleRequestId",
                        requestId.toString()
                )
        );

        lessonEventRepository.save(event);
    }


    @Transactional
    public void cancelReschedule(UUID actorId, UUID requestId) {
        if (actorId == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuário não autenticado."
            );
        }

        if (requestId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Informe a proposta de reagendamento."
            );
        }

        UUID lessonId = rescheduleRepository
                .findLessonIdByRequestId(requestId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Proposta de reagendamento não encontrada."
                ));

        Lesson lesson = lessonRepository
                .findByIdForUpdate(lessonId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Aula não encontrada."
                ));

        LessonRescheduleRequest request = rescheduleRepository
                .findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Proposta de reagendamento não encontrada."
                ));

        if (!request.getLesson().getId().equals(lessonId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A proposta não pertence à aula informada."
            );
        }

        User actor;

        if (actorId.equals(lesson.getStudent().getId())) {
            actor = lesson.getStudent();

        } else if (actorId.equals(lesson.getTeacher().getId())) {
            actor = lesson.getTeacher();

        } else {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Você não participa desta aula."
            );
        }

        if (actor.getStatus() != UserStatus.ACTIVE) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Sua conta está suspensa."
            );
        }

        if (!request.getRequestedBy().getId().equals(actorId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Somente quem solicitou pode cancelar a proposta."
            );
        }

        if (lesson.getStatus() != LessonStatus.CONFIRMED) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta aula não permite alterações de reagendamento."
            );
        }

        if (request.getStatus() != LessonRescheduleStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta proposta não está pendente."
            );
        }

        Instant now = Instant.now();

        if (!now.isBefore(request.getExpiresAt())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O prazo desta proposta terminou."
            );
        }

        if (!now.isBefore(lesson.getStartsAt())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A aula original já começou."
            );
        }

        request.cancel();

        rescheduleRepository.save(request);

        LessonEvent event = new LessonEvent(
                lesson,
                actor,
                LessonEventType.RESCHEDULE_CANCELLED,
                LessonStatus.CONFIRMED,
                LessonStatus.CONFIRMED,
                Map.of(
                        "rescheduleRequestId",
                        requestId.toString()
                )
        );

        lessonEventRepository.save(event);
    }
}
