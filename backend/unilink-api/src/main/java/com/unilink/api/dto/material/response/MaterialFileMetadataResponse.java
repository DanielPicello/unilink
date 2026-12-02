package com.unilink.api.dto.material.response;

import java.time.Instant;
import java.util.UUID;

public record MaterialFileMetadataResponse(
        UUID id,
        UUID uploadedByUserId,
        String originalFilename,
        String contentType,
        long sizeBytes,
        Instant createdAt
) {
}
