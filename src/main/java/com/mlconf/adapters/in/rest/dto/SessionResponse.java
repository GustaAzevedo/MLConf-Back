package com.mlconf.adapters.in.rest.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SessionResponse(
        UUID sessionId,
        String status,
        Instant createdAt,
        Instant finalizedAt,
        List<ItemResponse> items,
        List<String> extras
) {

    public record ItemResponse(String packageId, String state, String issueCategory) {
    }
}
