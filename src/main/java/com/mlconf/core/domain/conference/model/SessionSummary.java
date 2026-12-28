package com.mlconf.core.domain.conference.model;

import java.time.Instant;
import java.util.UUID;

/** A check as it appears in the list, without its packages. */
public record SessionSummary(UUID id, ConferenceSession.Status status, Instant createdAt, Instant finalizedAt,
                             SessionTotals totals) {
}
