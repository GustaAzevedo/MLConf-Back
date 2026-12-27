package com.mlconf.core.application.usecase;

import com.mlconf.core.application.usecase.impl.CreateSessionUseCaseImpl;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class CreateSessionUseCaseImplTest {

    @Test
    void createsSessionAndReturnsSnapshot() {
        var clock = Clock.fixed(Instant.parse("2026-01-18T22:00:00Z"), ZoneOffset.UTC);
        var sessionRepository = new InMemoryRepositories.Sessions();

        var useCase = new CreateSessionUseCaseImpl(sessionRepository, clock);

        var snapshot = useCase.execute();

        assertThat(snapshot.sessionId()).isNotNull();
        assertThat(snapshot.status()).isEqualTo("OPEN");
        assertThat(snapshot.createdAt()).isEqualTo(Instant.parse("2026-01-18T22:00:00Z"));
        assertThat(snapshot.finalizedAt()).isNull();
        assertThat(snapshot.items()).isEmpty();
        assertThat(sessionRepository.saved).hasSize(1);
    }
}
