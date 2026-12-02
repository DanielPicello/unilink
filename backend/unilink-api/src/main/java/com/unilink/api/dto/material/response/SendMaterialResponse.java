package com.unilink.api.dto.material.response;

import java.util.List;
import java.util.UUID;

public record SendMaterialResponse(
        UUID fileId,
        List<UUID> shareIds,
        int recipientCount
) {
}
