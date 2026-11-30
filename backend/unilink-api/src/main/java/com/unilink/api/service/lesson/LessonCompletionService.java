package com.unilink.api.service.lesson;

import com.unilink.api.entity.*;
import com.unilink.api.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.time.Clock;

@Service
public class LessonCompletionService {

    @Value("${unilink.demo.enabled:false}")
    private boolean demoEnabled;

    private final Clock clock;
    private final LessonRepository lessonRepository;
    private final LessonEventRepository lessonEventRepository;

    @Autowired
    public LessonCompletionService(
            LessonRepository lessonRepository,
            LessonEventRepository lessonEventRepository
    ) {
        this(
                lessonRepository,
                lessonEventRepository,
                Clock.systemUTC()
        );
    }

    LessonCompletionService(
            LessonRepository lessonRepository,
            LessonEventRepository lessonEventRepository,
            Clock clock
    ) {
        this.lessonRepository = lessonRepository;
        this.lessonEventRepository = lessonEventRepository;
        this.clock = clock;
    }

    @Transactional
    public void requestCompletion(UUID actorId, UUID lessonId) {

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
                    "Esta aula não permite solicitar conclusão."
            );
        }

        Instant now = clock.instant();

        if (!demoEnabled && now.isBefore(lesson.getEndsAt())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A conclusão só pode ser solicitada após o término da aula."
            );
        }

        lesson.setStatus(LessonStatus.COMPLETION_PENDING);

        lesson.setCompletionRequestedBy(actor);

        lessonRepository.save(lesson);

        LessonEvent event = new LessonEvent(
                lesson,
                actor,
                LessonEventType.COMPLETION_REQUESTED,
                LessonStatus.CONFIRMED,
                LessonStatus.COMPLETION_PENDING,
                Map.of()
        );

        lessonEventRepository.save(event);
    }

    @Transactional
    public void confirmCompletion(UUID actorId, UUID lessonId) {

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

        if (lesson.getStatus()
                != LessonStatus.COMPLETION_PENDING) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta aula não está aguardando confirmação de conclusão."
            );
        }

        User requestedBy = lesson.getCompletionRequestedBy();

        if (requestedBy == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta aula não possui uma solicitação de conclusão válida."
            );
        }

        if (requestedBy.getId().equals(actorId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Você não pode confirmar sua própria solicitação."
            );
        }

        Instant now = clock.instant();

        if (!demoEnabled && now.isBefore(lesson.getEndsAt())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A conclusão só pode ser confirmada após o término da aula."
            );
        }

        lesson.setStatus(LessonStatus.COMPLETED);
        lesson.setCompletedAt(now);

        lessonRepository.save(lesson);

        LessonEvent event = new LessonEvent(
                lesson,
                actor,
                LessonEventType.LESSON_COMPLETED,
                LessonStatus.COMPLETION_PENDING,
                LessonStatus.COMPLETED,
                Map.of()
        );

        lessonEventRepository.save(event);
    }

    @Transactional
    public void disputeCompletion(UUID actorId, UUID lessonId) {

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

        if (lesson.getStatus() != LessonStatus.COMPLETION_PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta aula não está aguardando confirmação de conclusão."
            );
        }

        User requestedBy = lesson.getCompletionRequestedBy();

        if (requestedBy == null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta aula não possui uma solicitação de conclusão válida."
            );
        }

        if (requestedBy.getId().equals(actorId)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Você não pode contestar sua própria solicitação."
            );
        }

        Instant now = clock.instant();

        if (!demoEnabled && now.isBefore(lesson.getEndsAt())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A conclusão só pode ser contestada após o término da aula."
            );
        }

        lesson.setStatus(LessonStatus.DISPUTED);

        lessonRepository.save(lesson);

        LessonEvent event = new LessonEvent(
                lesson,
                actor,
                LessonEventType.LESSON_DISPUTED,
                LessonStatus.COMPLETION_PENDING,
                LessonStatus.DISPUTED,
                Map.of()
        );

        lessonEventRepository.save(event);
    }
}
