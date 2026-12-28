package com.mlconf.core.application.dto;

import com.mlconf.core.domain.conference.model.SessionTotals;
import com.mlconf.core.domain.conference.model.enums.IssueCategory;

/** What the operator needs to know right after a scan. */
public record ScanOutcomeDTO(String packageId, Result result, IssueCategory issueCategory, SessionTotals totals) {

    public enum Result {
        CONFIRMED,
        REPEATED,
        EXTRA
    }
}
