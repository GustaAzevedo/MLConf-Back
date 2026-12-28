package com.mlconf.core.application.usecase;

import com.mlconf.core.domain.conference.model.ConferenceItem;
import com.mlconf.core.domain.conference.model.ConferenceSession;
import com.mlconf.core.domain.conference.model.SessionSummary;
import com.mlconf.core.domain.conference.model.enums.ItemState;
import com.mlconf.core.domain.conference.repository.ConferenceItemRepository;
import com.mlconf.core.domain.conference.repository.ConferenceSessionRepository;
import com.mlconf.core.domain.conference.repository.ExtraScanRepository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Repositories for a single session, kept in memory. */
final class InMemoryRepositories {

    private InMemoryRepositories() {
    }

    static final class Sessions implements ConferenceSessionRepository {
        final Map<UUID, ConferenceSession> saved = new LinkedHashMap<>();

        Sessions(ConferenceSession... sessions) {
            for (var session : sessions) {
                save(session);
            }
        }

        @Override
        public Optional<ConferenceSession> findById(UUID sessionId) {
            return Optional.ofNullable(saved.get(sessionId));
        }

        @Override
        public Optional<ConferenceSession> findByIdForUpdate(UUID sessionId) {
            return findById(sessionId);
        }

        @Override
        public List<SessionSummary> findRecent(int limit) {
            throw new UnsupportedOperationException("proved in the API tests");
        }

        @Override
        public ConferenceSession save(ConferenceSession session) {
            saved.put(session.getId(), session);
            return session;
        }
    }

    static final class Items implements ConferenceItemRepository {
        private final Map<String, ConferenceItem> saved = new LinkedHashMap<>();

        Items(ConferenceItem... items) {
            saveAll(null, List.of(items));
        }

        @Override
        public Optional<ConferenceItem> findBySessionIdAndPackageId(UUID sessionId, String packageId) {
            return Optional.ofNullable(saved.get(packageId));
        }

        @Override
        public List<ConferenceItem> findAllBySessionId(UUID sessionId) {
            return List.copyOf(saved.values());
        }

        @Override
        public long countBySessionId(UUID sessionId) {
            return saved.size();
        }

        @Override
        public long countConfirmedBySessionId(UUID sessionId) {
            return saved.values().stream().filter(item -> item.getState() == ItemState.CONFIRMED).count();
        }

        @Override
        public void save(UUID sessionId, ConferenceItem item) {
            saved.put(item.getPackageId(), item);
        }

        @Override
        public void saveAll(UUID sessionId, Collection<ConferenceItem> items) {
            items.forEach(item -> save(sessionId, item));
        }
    }

    static final class Extras implements ExtraScanRepository {
        private final List<String> saved = new ArrayList<>();

        @Override
        public List<String> findAllBySessionId(UUID sessionId) {
            return List.copyOf(saved);
        }

        @Override
        public long countBySessionId(UUID sessionId) {
            return saved.size();
        }

        @Override
        public void save(UUID sessionId, String packageId) {
            if (!saved.contains(packageId)) {
                saved.add(packageId);
            }
        }
    }
}
