package com.unilink.api.service.lesson;

import com.unilink.api.entity.Lesson;
import com.unilink.api.entity.LessonEvent;
import com.unilink.api.entity.LessonEventType;
import com.unilink.api.entity.LessonStatus;
import com.unilink.api.entity.LessonRescheduleRequest;
import com.unilink.api.entity.LessonRescheduleStatus;
import com.unilink.api.repository.LessonRescheduleRequestRepository;
import com.unilink.api.repository.LessonEventRepository;
import com.unilink.api.repository.LessonRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class LessonExpirationService {

    private static final int BATCH_SIZE = 100;

    private final LessonRepository lessonRepository;
    private final LessonEventRepository lessonEventRepository;
    private final LessonRescheduleRequestRepository rescheduleRepository;

    public LessonExpirationService(
            LessonRepository lessonRepository,
            LessonEventRepository lessonEventRepository,
            LessonRescheduleRequestRepository rescheduleRepository
    ) {
        this.lessonRepository = lessonRepository;
        this.lessonEventRepository = lessonEventRepository;
        this.rescheduleRepository = rescheduleRepository;
    }

    @Scheduled(
            fixedDelay = 60_000,
            initialDelay = 10_000
    )
    @Transactional
    public void expirePendingLessons() {
        Instant now = Instant.now();

        List<UUID> lessonIds = lessonRepository.findExpiredPendingIds(
                LessonStatus.PENDING,
                now,
                PageRequest.of(0, BATCH_SIZE)
        );

        for (UUID lessonId : lessonIds) {

            Lesson lesson = lessonRepository
                    .findByIdForUpdate(lessonId)
                    .orElse(null);

            if (lesson == null) {
                continue;
            }

            if (lesson.getStatus() != LessonStatus.PENDING) {
                continue;
            }

            if (Instant.now().isBefore(lesson.getExpiresAt())) {
                continue;
            }

            lesson.setStatus(LessonStatus.EXPIRED);

            lessonRepository.save(lesson);

            LessonEvent event = new LessonEvent(
                    lesson,
                    null,
                    LessonEventType.LESSON_EXPIRED,
                    LessonStatus.PENDING,
                    LessonStatus.EXPIRED,
                    Map.of()
            );

            lessonEventRepository.save(event);
        }
    }


    @Scheduled(
            fixedDelay = 60_000,
            initialDelay = 10_000
    )
    @Transactional
    public void expirePendingReschedules() {
        Instant now = Instant.now();

        List<UUID> lessonIds =
                rescheduleRepository.findExpiredPendingLessonIds(
                        LessonRescheduleStatus.PENDING,
                        now,
                        PageRequest.of(0, BATCH_SIZE)
                );

        for (UUID lessonId : lessonIds) {

            Lesson lesson = lessonRepository
                    .findByIdForUpdate(lessonId)
                    .orElse(null);

            if (lesson == null) {
                continue;
            }

            LessonRescheduleRequest request =
                    rescheduleRepository.findByLesson_IdAndStatus(
                            lessonId,
                            LessonRescheduleStatus.PENDING
                    ).orElse(null);

            if (request == null) {
                continue;
            }

            if (Instant.now().isBefore(request.getExpiresAt())) {
                continue;
            }

            request.expire();

            rescheduleRepository.save(request);

            LessonEvent event = new LessonEvent(
                    lesson,
                    null,
                    LessonEventType.RESCHEDULE_EXPIRED,
                    lesson.getStatus(),
                    lesson.getStatus(),
                    Map.of(
                            "rescheduleRequestId",
                            request.getId().toString()
                    )
            );

            lessonEventRepository.save(event);
        }
    }

}
