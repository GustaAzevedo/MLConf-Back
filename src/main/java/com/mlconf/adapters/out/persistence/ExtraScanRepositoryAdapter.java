package com.mlconf.adapters.out.persistence;

import com.mlconf.adapters.out.persistence.jpa.ExtraScanJpaEntity;
import com.mlconf.adapters.out.persistence.jpa.ExtraScanJpaRepository;
import com.mlconf.core.domain.conference.repository.ExtraScanRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public class ExtraScanRepositoryAdapter implements ExtraScanRepository {

    private final ExtraScanJpaRepository repository;

    public ExtraScanRepositoryAdapter(ExtraScanJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<String> findAllBySessionId(UUID sessionId) {
        return repository.findAllBySessionIdOrderById(sessionId).stream()
                .map(ExtraScanJpaEntity::getPackageId)
                .toList();
    }

    @Override
    public long countBySessionId(UUID sessionId) {
        return repository.countBySessionId(sessionId);
    }

    @Override
    public void save(UUID sessionId, String packageId) {
        if (!repository.existsBySessionIdAndPackageId(sessionId, packageId)) {
            repository.save(new ExtraScanJpaEntity(sessionId, packageId));
        }
    }
}
