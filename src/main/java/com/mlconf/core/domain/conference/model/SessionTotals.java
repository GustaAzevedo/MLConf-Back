package com.mlconf.core.domain.conference.model;

/** How a check is going. What is neither confirmed nor extra is still missing. */
public record SessionTotals(long expected, long confirmed, long extras) {
}
