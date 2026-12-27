package com.mlconf.core.application.usecase;

import com.mlconf.core.application.dto.ScanRequestDTO;
import com.mlconf.core.application.usecase.impl.RegisterScanUseCaseImpl;
import com.mlconf.core.application.error.NotFoundException;
import com.mlconf.core.domain.conference.model.ConferenceItem;
import com.mlconf.core.domain.conference.model.ConferenceSession;
import com.mlconf.core.domain.conference.model.enums.ItemState;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegisterScanUseCaseImplTest {

    @Test
    void registersScanAndReturnsSnapshot() {
        var sessionId = UUID.fromString("00000000-0000-0000-0000-000000000030");
        var session = new ConferenceSession(sessionId, ConferenceSession.Status.OPEN, Instant.parse("2026-01-18T22:20:00Z"), null);
        var sessionRepository = new InMemoryRepositories.Sessions(session);
        var itemRepository = new InMemoryRepositories.Items(
                new ConferenceItem("PKG-1", ItemState.PENDING, null),
                new ConferenceItem("PKG-2", ItemState.PENDING, null)
        );

        var useCase = new RegisterScanUseCaseImpl(sessionRepository, itemRepository, new InMemoryRepositories.Extras());

        var snapshot = useCase.execute(sessionId, new ScanRequestDTO("PKG-2"));

        assertThat(snapshot.items()).hasSize(2);
        assertThat(snapshot.items().stream().filter(i -> i.packageId().equals("PKG-2")).findFirst().orElseThrow().state())
                .isEqualTo(ItemState.CONFIRMED);
    }

    @Test
    void rejectsWhenSessionNotFound() {
        var sessionRepository = new InMemoryRepositories.Sessions();
        var itemRepository = new InMemoryRepositories.Items();
        var useCase = new RegisterScanUseCaseImpl(sessionRepository, itemRepository, new InMemoryRepositories.Extras());

        assertThatThrownBy(() -> useCase.execute(UUID.randomUUID(), new ScanRequestDTO("PKG-1")))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void recordsPackageOutsideTheListAsExtraOnlyOnce() {
        var sessionId = UUID.fromString("00000000-0000-0000-0000-000000000031");
        var session = new ConferenceSession(sessionId, ConferenceSession.Status.OPEN, Instant.parse("2026-01-18T22:20:00Z"), null);
        var useCase = new RegisterScanUseCaseImpl(
                new InMemoryRepositories.Sessions(session),
                new InMemoryRepositories.Items(new ConferenceItem("PKG-1", ItemState.PENDING, null)),
                new InMemoryRepositories.Extras());

        useCase.execute(sessionId, new ScanRequestDTO("PKG-404"));
        var snapshot = useCase.execute(sessionId, new ScanRequestDTO("PKG-404"));

        assertThat(snapshot.extras()).containsExactly("PKG-404");
        assertThat(snapshot.items()).extracting(i -> i.state()).containsExactly(ItemState.PENDING);
    }
}
