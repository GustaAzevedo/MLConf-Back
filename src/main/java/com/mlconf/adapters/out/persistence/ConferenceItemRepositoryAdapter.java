package com.mlconf.adapters.out.persistence;

import com.mlconf.adapters.out.persistence.jpa.ConferenceItemJpaEntity;
import com.mlconf.adapters.out.persistence.jpa.ConferenceItemJpaRepository;
import com.mlconf.adapters.out.persistence.mapper.ConferenceMapper;
import com.mlconf.core.domain.conference.model.ConferenceItem;
import com.mlconf.core.domain.conference.model.enums.ItemState;
import com.mlconf.core.domain.conference.repository.ConferenceItemRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
public class ConferenceItemRepositoryAdapter implements ConferenceItemRepository {

    private final ConferenceItemJpaRepository repository;

    public ConferenceItemRepositoryAdapter(ConferenceItemJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<ConferenceItem> findBySessionIdAndPackageId(UUID sessionId, String packageId) {
        return repository.findBySessionIdAndPackageId(sessionId, packageId).map(ConferenceMapper::toDomain);
    }

    @Override
    public List<ConferenceItem> findAllBySessionId(UUID sessionId) {
        return ConferenceMapper.toDomainItems(repository.findAllBySessionIdOrderById(sessionId));
    }

    @Override
    public long countBySessionId(UUID sessionId) {
        return repository.countBySessionId(sessionId);
    }

    @Override
    public long countConfirmedBySessionId(UUID sessionId) {
        return repository.countBySessionIdAndState(sessionId, ItemState.CONFIRMED.name());
    }

    @Override
    public void save(UUID sessionId, ConferenceItem item) {
        var entity = repository.findBySessionIdAndPackageId(sessionId, item.getPackageId())
                .map(existing -> merge(existing, item))
                .orElseGet(() -> ConferenceMapper.toEntity(sessionId, item));
        repository.save(entity);
    }

    @Override
    public void saveAll(UUID sessionId, Collection<ConferenceItem> items) {
        Map<String, ConferenceItemJpaEntity> existing = repository.findAllBySessionIdOrderById(sessionId).stream()
                .collect(Collectors.toMap(ConferenceItemJpaEntity::getPackageId, Function.identity()));

        var entities = items.stream()
                .map(item -> {
                    var current = existing.get(item.getPackageId());
                    return current == null ? ConferenceMapper.toEntity(sessionId, item) : merge(current, item);
                })
                .toList();
        repository.saveAll(entities);
    }

    private static ConferenceItemJpaEntity merge(ConferenceItemJpaEntity entity, ConferenceItem item) {
        entity.update(item.getState().name(), item.getIssueCategory() == null ? null : item.getIssueCategory().name());
        return entity;
    }
}
