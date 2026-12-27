package com.mlconf.core.application.usecase;

import com.mlconf.core.application.error.NotFoundException;
import com.mlconf.core.application.usecase.impl.FinalizeSessionUseCaseImpl;
import com.mlconf.core.domain.conference.model.ConferenceItem;
import com.mlconf.core.domain.conference.model.ConferenceSession;
import com.mlconf.core.domain.conference.model.enums.ItemState;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FinalizeSessionUseCaseImplTest {

    @Test
    void finalizesSessionAndReturnsSnapshot() {
        var sessionId = UUID.fromString("00000000-0000-0000-0000-000000000040");
        var session = new ConferenceSession(sessionId, ConferenceSession.Status.OPEN, Instant.parse("2026-01-18T22:30:00Z"), null);
        var sessionRepository = new InMemoryRepositories.Sessions(session);
        var itemRepository = new InMemoryRepositories.Items(
                new ConferenceItem("PKG-1", ItemState.PENDING, null),
                new ConferenceItem("PKG-2", ItemState.CONFIRMED, null)
        );
        var clock = Clock.fixed(Instant.parse("2026-01-18T22:40:00Z"), ZoneOffset.UTC);

        var useCase = new FinalizeSessionUseCaseImpl(sessionRepository, itemRepository, new InMemoryRepositories.Extras(), clock);

        var snapshot = useCase.execute(sessionId);

        assertThat(snapshot.sessionId()).isEqualTo(sessionId);
        assertThat(snapshot.finalizedAt()).isEqualTo(Instant.parse("2026-01-18T22:40:00Z"));
        assertThat(snapshot.items().stream().filter(i -> i.packageId().equals("PKG-1")).findFirst().orElseThrow().state())
                .isEqualTo(ItemState.MISSING);
    }

    @Test
    void rejectsWhenSessionNotFound() {
        var sessionRepository = new InMemoryRepositories.Sessions();
        var itemRepository = new InMemoryRepositories.Items();
        var clock = Clock.systemUTC();
        var useCase = new FinalizeSessionUseCaseImpl(sessionRepository, itemRepository, new InMemoryRepositories.Extras(), clock);

        assertThatThrownBy(() -> useCase.execute(UUID.randomUUID()))
                .isInstanceOf(NotFoundException.class);
    }
}
