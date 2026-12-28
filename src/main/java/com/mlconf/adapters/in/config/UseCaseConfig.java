package com.mlconf.adapters.in.config;

import com.mlconf.core.application.usecase.CreateSessionUseCase;
import com.mlconf.core.application.usecase.ExportSessionResultUseCase;
import com.mlconf.core.application.usecase.FinalizeSessionUseCase;
import com.mlconf.core.application.usecase.ImportConferenceListUseCase;
import com.mlconf.core.application.usecase.ListSessionsUseCase;
import com.mlconf.core.application.team.Team;
import com.mlconf.core.domain.team.PasswordHasher;
import com.mlconf.core.domain.team.TeamRepository;
import com.mlconf.core.application.usecase.RegisterScanUseCase;
import com.mlconf.core.application.usecase.impl.CreateSessionUseCaseImpl;
import com.mlconf.core.application.usecase.impl.ExportSessionResultUseCaseImpl;
import com.mlconf.core.application.usecase.impl.FinalizeSessionUseCaseImpl;
import com.mlconf.core.application.usecase.impl.ImportConferenceListUseCaseImpl;
import com.mlconf.core.application.usecase.impl.RegisterScanUseCaseImpl;
import com.mlconf.core.domain.conference.repository.ConferenceItemRepository;
import com.mlconf.core.domain.conference.repository.ConferenceSessionRepository;
import com.mlconf.core.domain.conference.repository.ExtraScanRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionOperations;

import java.time.Clock;

/**
 * Wires the use cases and runs each one in a single transaction.
 * The transaction lives here so the core stays free of Spring.
 */
@Configuration
public class UseCaseConfig {

    @Bean
    public Clock systemClock() {
        return Clock.systemUTC();
    }

    @Bean
    public CreateSessionUseCase createSessionUseCase(ConferenceSessionRepository sessions,
                                                     Clock clock,
                                                     TransactionOperations transaction) {
        var useCase = new CreateSessionUseCaseImpl(sessions, clock);
        return () -> transaction.execute(status -> useCase.execute());
    }

    @Bean
    public ListSessionsUseCase listSessionsUseCase(ConferenceSessionRepository sessions) {
        return () -> sessions.findRecent(50);
    }

    @Bean
    public Team team(TeamRepository members, PasswordHasher passwords, Clock clock) {
        return new Team(members, passwords, clock);
    }

    @Bean
    public ImportConferenceListUseCase importConferenceListUseCase(ConferenceSessionRepository sessions,
                                                                   ConferenceItemRepository items,
                                                                   TransactionOperations transaction) {
        var useCase = new ImportConferenceListUseCaseImpl(sessions, items);
        return (sessionId, request) -> transaction.execute(status -> useCase.execute(sessionId, request));
    }

    @Bean
    public RegisterScanUseCase registerScanUseCase(ConferenceSessionRepository sessions,
                                                   ConferenceItemRepository items,
                                                   ExtraScanRepository extras,
                                                   TransactionOperations transaction) {
        var useCase = new RegisterScanUseCaseImpl(sessions, items, extras);
        return (sessionId, request) -> transaction.execute(status -> useCase.execute(sessionId, request));
    }

    @Bean
    public FinalizeSessionUseCase finalizeSessionUseCase(ConferenceSessionRepository sessions,
                                                         ConferenceItemRepository items,
                                                         ExtraScanRepository extras,
                                                         Clock clock,
                                                         TransactionOperations transaction) {
        var useCase = new FinalizeSessionUseCaseImpl(sessions, items, extras, clock);
        return sessionId -> transaction.execute(status -> useCase.execute(sessionId));
    }

    @Bean
    public ExportSessionResultUseCase exportSessionResultUseCase(ConferenceSessionRepository sessions,
                                                                 ConferenceItemRepository items,
                                                                 ExtraScanRepository extras,
                                                                 TransactionOperations transaction) {
        var useCase = new ExportSessionResultUseCaseImpl(sessions, items, extras);
        return sessionId -> transaction.execute(status -> useCase.execute(sessionId));
    }
}
