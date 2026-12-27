package com.mlconf.adapters.in.rest;

import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** Runs the same contract on real PostgreSQL. Skipped when Docker isn't available. */
@Testcontainers(disabledWithoutDocker = true)
class ConferenceApiPostgresTest extends ConferenceApiContract {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");
}
