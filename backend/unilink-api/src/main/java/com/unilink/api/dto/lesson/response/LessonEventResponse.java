package com.unilink.api.dto.lesson.response;

import com.unilink.api.entity.LessonEvent;
import com.unilink.api.entity.LessonEventType;
import com.unilink.api.entity.LessonStatus;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record LessonEventResponse(
        UUID id,
        UUID lessonId,
        UUID actorId,
        LessonEventType eventType,
        LessonStatus previousStatus,
        LessonStatus newStatus,
        Map<String, Object> eventData,
        Instant createdAt
) {

    public static LessonEventResponse from(LessonEvent event) {

        UUID actorId = event.getActor() == null
                ? null
                : event.getActor().getId();

        return new LessonEventResponse(
                event.getId(),
                event.getLesson().getId(),
                actorId,
                event.getEventType(),
                event.getPreviousStatus(),
                event.getNewStatus(),
                event.getEventData(),
                event.getCreatedAt()
        );
    }
}
