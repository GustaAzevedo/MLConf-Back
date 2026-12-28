package com.mlconf.adapters.out.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ExtraScanJpaRepository extends JpaRepository<ExtraScanJpaEntity, Long> {

    boolean existsBySessionIdAndPackageId(UUID sessionId, String packageId);

    long countBySessionId(UUID sessionId);

    List<ExtraScanJpaEntity> findAllBySessionIdOrderById(UUID sessionId);
}
