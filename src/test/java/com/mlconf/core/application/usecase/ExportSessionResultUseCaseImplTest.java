package com.mlconf.core.application.usecase;

import com.mlconf.core.application.error.NotFoundException;
import com.mlconf.core.application.usecase.impl.ExportSessionResultUseCaseImpl;
import com.mlconf.core.domain.conference.model.ConferenceItem;
import com.mlconf.core.domain.conference.model.ConferenceSession;
import com.mlconf.core.domain.conference.model.enums.ItemState;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExportSessionResultUseCaseImplTest {

    @Test
    void exportsSessionSnapshot() {
        var sessionId = UUID.fromString("00000000-0000-0000-0000-000000000050");
        var session = new ConferenceSession(sessionId, ConferenceSession.Status.OPEN, Instant.parse("2026-01-18T22:50:00Z"), null);
        var sessionRepository = new InMemoryRepositories.Sessions(session);
        var itemRepository = new InMemoryRepositories.Items(
                new ConferenceItem("PKG-1", ItemState.CONFIRMED, null)
        );

        var useCase = new ExportSessionResultUseCaseImpl(sessionRepository, itemRepository, new InMemoryRepositories.Extras());

        var snapshot = useCase.execute(sessionId);

        assertThat(snapshot.sessionId()).isEqualTo(sessionId);
        assertThat(snapshot.items()).hasSize(1);
        assertThat(snapshot.items().get(0).state()).isEqualTo(ItemState.CONFIRMED);
    }

    @Test
    void rejectsWhenSessionNotFound() {
        var sessionRepository = new InMemoryRepositories.Sessions();
        var itemRepository = new InMemoryRepositories.Items();
        var useCase = new ExportSessionResultUseCaseImpl(sessionRepository, itemRepository, new InMemoryRepositories.Extras());

        assertThatThrownBy(() -> useCase.execute(UUID.randomUUID()))
                .isInstanceOf(NotFoundException.class);
    }
}
