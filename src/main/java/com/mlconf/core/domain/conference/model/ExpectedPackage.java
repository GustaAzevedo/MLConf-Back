package com.mlconf.core.domain.conference.model;

import com.mlconf.core.domain.conference.model.enums.IssueCategory;

/** A line of the expected list, as it arrives from the import. */
public record ExpectedPackage(String packageId, IssueCategory issueCategory) {

    public static ExpectedPackage of(String packageId) {
        return new ExpectedPackage(packageId, null);
    }
}
