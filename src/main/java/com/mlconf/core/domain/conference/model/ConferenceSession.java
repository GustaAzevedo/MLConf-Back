package com.mlconf.core.domain.conference.model;

import com.mlconf.core.domain.common.DomainException;
import com.mlconf.core.domain.common.ErrorCode;

import com.mlconf.core.domain.conference.model.enums.ItemState;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class ConferenceSession {

    public enum Status {
        OPEN,
        FINALIZED
    }

    private static final int MAX_EXTRAS = 10_000;

    private final UUID id;
    private final Status status;
    private final Instant createdAt;
    private final Instant finalizedAt;

    public ConferenceSession(UUID id, Status status, Instant createdAt, Instant finalizedAt) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");

        if (status == Status.OPEN && finalizedAt != null) {
            throw new DomainException("finalizedAt must be null when status is OPEN");
        }
        if (status == Status.FINALIZED && finalizedAt == null) {
            throw new DomainException("finalizedAt must not be null when status is FINALIZED");
        }
        this.finalizedAt = finalizedAt;
    }

    public UUID getId() {
        return id;
    }

    public Status getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getFinalizedAt() {
        return finalizedAt;
    }

    public boolean isFinalized() {
        return status == Status.FINALIZED;
    }

    public boolean isOpen() {
        return status == Status.OPEN;
    }

    public List<ConferenceItem> importConferenceList(List<ConferenceItem> existingItems, List<ExpectedPackage> packages) {
        requireOpen();
        Objects.requireNonNull(existingItems, "existingItems must not be null");
        Objects.requireNonNull(packages, "packages must not be null");

        if (!existingItems.isEmpty()) {
            throw new DomainException(ErrorCode.LIST_ALREADY_IMPORTED, "conference list already imported for this session");
        }
        if (packages.isEmpty()) {
            throw new DomainException("packages must not be empty");
        }

        var dedup = new HashSet<String>();
        var items = new ArrayList<ConferenceItem>(packages.size());

        for (var expected : packages) {
            var raw = expected.packageId();
            if (raw == null || raw.isBlank()) {
                throw new DomainException("packageId must not be blank");
            }
            var packageId = raw.trim();
            if (!dedup.add(packageId)) {
                throw new DomainException(ErrorCode.DUPLICATE_PACKAGE, "packages must not contain duplicates: " + packageId);
            }
            items.add(new ConferenceItem(packageId, ItemState.PENDING, expected.issueCategory()));
        }

        return List.copyOf(items);
    }

    /** Receives only the line of the list with this package, if there is one, so a scan costs the same for any list size. */
    public ScanResult registerScan(SessionTotals totals, Optional<ConferenceItem> expected, String packageId) {
        requireOpen();
        if (packageId == null || packageId.isBlank()) {
            throw new DomainException("packageId must not be blank");
        }
        if (totals.expected() == 0) {
            throw new DomainException(ErrorCode.LIST_NOT_IMPORTED, "conference list must be imported before scanning");
        }
        if (expected.isPresent()) {
            var item = expected.get();
            return new ScanResult.Confirmed(item.confirm(), item.getState() == ItemState.CONFIRMED);
        }
        if (totals.extras() >= MAX_EXTRAS) {
            throw new DomainException(ErrorCode.TOO_MANY_EXTRAS, "a session keeps up to " + MAX_EXTRAS + " extra packages");
        }
        return new ScanResult.Extra(packageId.trim());
    }

    public FinalizeResult finalizeSession(List<ConferenceItem> currentItems, Instant now) {
        Objects.requireNonNull(currentItems, "currentItems must not be null");
        Objects.requireNonNull(now, "now must not be null");

        if (isFinalized()) {
            return new FinalizeResult(this, List.copyOf(currentItems));
        }

        var finalizedSession = finalizeAt(now);
        var updated = new ArrayList<ConferenceItem>(currentItems.size());

        for (var item : currentItems) {
            updated.add(item.markMissingIfPending());
        }

        return new FinalizeResult(finalizedSession, List.copyOf(updated));
    }

    public ConferenceSession finalizeAt(Instant finalizeAt) {
        Objects.requireNonNull(finalizeAt, "finalizeAt must not be null");

        if (isFinalized()) {
            return this;
        }

        return new ConferenceSession(this.id, Status.FINALIZED, this.createdAt, finalizeAt);
    }

    public record FinalizeResult(ConferenceSession session, List<ConferenceItem> items) {
        public FinalizeResult {
            Objects.requireNonNull(session, "session must not be null");
            Objects.requireNonNull(items, "items must not be null");
        }
    }

    private void requireOpen() {
        if (isFinalized()) {
            throw new DomainException(ErrorCode.SESSION_FINALIZED, "session is finalized");
        }
    }
}
