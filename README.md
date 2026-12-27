# MLConf Backend

Backend for checking packages in a logistics operation: import the expected list, register each scan, and close the session with a clear record of what was confirmed and what is missing.

> **Status: in progress.** The domain, use cases and persistence are implemented and tested. The REST layer comes next, so there are no endpoints yet.

## Architecture

Modular monolith using Clean Architecture with ports and adapters.

```
com.mlconf
├── core
│   ├── domain          # Entities, rules and repository ports
│   └── application     # Use cases, DTOs and application errors
└── adapters
    └── out/persistence # JPA entities, repositories and mappers
```

- **The core has no Spring or JPA imports.** Business rules run and are tested without a container or a database.
- **The database is a detail.** The core defines the repository interfaces, and the persistence adapters implement them.
- **Schema changes are versioned** with Flyway. Hibernate never generates the schema.

## Domain rules

- A session is either open or finalized. A finalized session rejects new imports and scans.
- The expected list can be imported once per session, with no blank or duplicate package IDs.
- A scan confirms a package on the list. An unknown package is rejected.
- Finalizing marks every pending package as missing. Finalizing again changes nothing.

## Stack

Java 17, Spring Boot 3.3, Spring Data JPA, PostgreSQL 16, Flyway, Maven, JUnit

## Run locally

Requires JDK 17, Maven 3.9+ and Docker.

```bash
docker compose up -d
mvn spring-boot:run
```

The connection can be overridden with `MLCONF_DB_URL`, `MLCONF_DB_USER` and `MLCONF_DB_PASSWORD`. The defaults are for local development only.

## Tests

```bash
mvn test
```

Tests cover the domain rules, the use cases and the persistence adapters. They run on in-memory H2, so Docker isn't needed.

## Next steps

- REST controllers and OpenAPI documentation
- Integration with the [Angular frontend](https://github.com/GustaAzevedo/ml-conferencia)
