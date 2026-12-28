package com.mlconf.adapters.in.rest.dto;

import com.mlconf.core.domain.conference.model.SessionSummary;
import com.mlconf.core.domain.conference.model.SessionTotals;

import java.time.Instant;
import java.util.UUID;

public record SummaryResponse(UUID sessionId, String status, Instant createdAt, Instant finalizedAt, SessionTotals totals) {

    public static SummaryResponse of(SessionSummary summary) {
        return new SummaryResponse(summary.id(), summary.status().name(), summary.createdAt(), summary.finalizedAt(), summary.totals());
    }
}
