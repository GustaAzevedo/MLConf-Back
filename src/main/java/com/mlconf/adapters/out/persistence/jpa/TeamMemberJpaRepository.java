package com.mlconf.adapters.out.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TeamMemberJpaRepository extends JpaRepository<TeamMemberJpaEntity, UUID> {

    Optional<TeamMemberJpaEntity> findByUsername(String username);

    List<TeamMemberJpaEntity> findAllByActiveTrueOrderByCreatedAt();
}
