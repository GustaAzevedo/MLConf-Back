package com.mlconf.core.domain.team;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TeamRepository {

    Optional<TeamMember> findById(UUID id);

    Optional<TeamMember> findByUsername(String username);

    /** Everyone who still has access, in the order they joined. */
    List<TeamMember> findActive();

    boolean isEmpty();

    void save(TeamMember member);
}
