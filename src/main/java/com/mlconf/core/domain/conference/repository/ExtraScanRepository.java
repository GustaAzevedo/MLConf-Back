package com.mlconf.core.domain.conference.repository;

import java.util.List;
import java.util.UUID;

/** Packages that were scanned but are not on the expected list. */
public interface ExtraScanRepository {

    List<String> findAllBySessionId(UUID sessionId);

    long countBySessionId(UUID sessionId);

    /** Records the scan. Recording the same package again changes nothing. */
    void save(UUID sessionId, String packageId);
}
