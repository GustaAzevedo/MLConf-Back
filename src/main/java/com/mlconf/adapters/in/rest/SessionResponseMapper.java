package com.mlconf.adapters.in.rest;

import com.mlconf.adapters.in.rest.dto.SessionResponse;
import com.mlconf.core.application.dto.SessionSnapshotDTO;

public final class SessionResponseMapper {

    private SessionResponseMapper() {
    }

    public static SessionResponse fromSnapshot(SessionSnapshotDTO snapshot) {
        var items = snapshot.items().stream()
                .map(item -> new SessionResponse.ItemResponse(
                        item.packageId(),
                        item.state().name(),
                        item.issueCategory() == null ? null : item.issueCategory().name()
                ))
                .toList();

        return new SessionResponse(
                snapshot.sessionId(),
                snapshot.status(),
                snapshot.createdAt(),
                snapshot.finalizedAt(),
                items,
                snapshot.extras()
        );
    }
}
