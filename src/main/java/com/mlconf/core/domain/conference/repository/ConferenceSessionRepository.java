package com.mlconf.core.domain.conference.repository;

import com.mlconf.core.domain.conference.model.ConferenceSession;

import java.util.Optional;
import java.util.UUID;

public interface ConferenceSessionRepository {

    Optional<ConferenceSession> findById(UUID sessionId);

    /**
     * Loads a session that is about to change and blocks other writers until the current unit of work ends,
     * so a scan can't slip in while the session is being finalized.
     */
    Optional<ConferenceSession> findByIdForUpdate(UUID sessionId);

    ConferenceSession save(ConferenceSession session);
}
