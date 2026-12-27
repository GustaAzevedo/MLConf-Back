package com.mlconf.core.application.usecase;

import com.mlconf.core.application.dto.ImportRequestDTO;
import com.mlconf.core.application.usecase.impl.ImportConferenceListUseCaseImpl;
import com.mlconf.core.application.error.NotFoundException;
import com.mlconf.core.domain.conference.model.ConferenceSession;
import com.mlconf.core.domain.conference.model.ExpectedPackage;
import com.mlconf.core.domain.conference.model.enums.ItemState;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ImportConferenceListUseCaseImplTest {

    @Test
    void importsConferenceListAndReturnsSnapshot() {
        var sessionId = UUID.fromString("00000000-0000-0000-0000-000000000020");
        var session = new ConferenceSession(sessionId, ConferenceSession.Status.OPEN, Instant.parse("2026-01-18T22:10:00Z"), null);
        var sessionRepository = new InMemoryRepositories.Sessions(session);
        var itemRepository = new InMemoryRepositories.Items();

        var useCase = new ImportConferenceListUseCaseImpl(sessionRepository, itemRepository);

        var snapshot = useCase.execute(sessionId, new ImportRequestDTO(List.of(ExpectedPackage.of("PKG-1"), ExpectedPackage.of("PKG-2"))));

        assertThat(snapshot.sessionId()).isEqualTo(sessionId);
        assertThat(snapshot.items()).hasSize(2);
        assertThat(snapshot.items().get(0).state()).isEqualTo(ItemState.PENDING);
        assertThat(itemRepository.findAllBySessionId(sessionId)).hasSize(2);
    }

    @Test
    void rejectsWhenSessionNotFound() {
        var sessionRepository = new InMemoryRepositories.Sessions();
        var itemRepository = new InMemoryRepositories.Items();
        var useCase = new ImportConferenceListUseCaseImpl(sessionRepository, itemRepository);

        assertThatThrownBy(() -> useCase.execute(UUID.randomUUID(), new ImportRequestDTO(List.of(ExpectedPackage.of("PKG-1")))))
            .isInstanceOf(NotFoundException.class);
    }
}
