# MLConf Backend

API for checking packages in a logistics operation: import the expected list, register each scan, and close the session with a clear record of what was confirmed, what is missing and what is extra.

![Recording of a package check: the sample list is imported, four codes are scanned and the totals change to three matched, two missing and one extra](images/check.gif)

In the recording, a list with five packages is imported and four codes are scanned. Three match, two are missing, and `1099` is saved as extra because it isn't on the list. The screens are in Portuguese.

It works with the [Angular frontend](https://github.com/GustaAzevedo/ml-conferencia). This repository starts both.

## Run the whole system

1. **Install [Docker Desktop](https://www.docker.com/products/docker-desktop/)** and open it. It is the only thing you need.
2. **[Download the project](https://github.com/GustaAzevedo/MLConf-Back/archive/refs/heads/main.zip)** and extract the ZIP file, or clone the repository.
3. **Start it.** On Windows, open `start.bat`. On Mac or Linux, run `sh start.sh` in the project folder.

The first start downloads everything and takes a few minutes. After that, your browser opens by itself.

| Open | To see |
|---|---|
| <http://localhost:8088> | The app |
| <http://localhost:8088/api/swagger-ui/index.html> | The interactive API documentation |

**Try this:**

1. In *Importação* (import), click *Baixar exemplo* to download the sample list. Choose that file and click *Importar lista*.
2. In *Scanner*, type `1001`, `1002` and `1099`, pressing Enter after each one.
3. Click *Finalizar conferência* to close the check. You get two matched, three missing and one extra.

To stop, use `stop.bat` or `sh stop.sh`. Your data stays. Guide in Portuguese: [COMO-RODAR.md](COMO-RODAR.md).

### If something goes wrong

The start script prints its messages in Portuguese.

| What you see | What to do |
|---|---|
| `Falta o Docker Desktop` (Docker is missing) | Install Docker Desktop, open it and start again |
| `O Docker Desktop esta fechado` (Docker is closed) | Open Docker Desktop, wait until it says it is running and start again |
| `port is already allocated` | In `.env`, change `MLCONF_PORT=8088` to a free number, such as `8095`, and start again |
| Windows warns that the file came from the internet | `start.bat` and `scripts/start.ps1` are short text files. Open them in Notepad to see what they do |

## Architecture

Modular monolith using Clean Architecture with ports and adapters.

```
com.mlconf
├── core
│   ├── domain          # Entities, rules and repository ports
│   └── application     # Use cases, DTOs and application errors
└── adapters
    ├── in/rest         # Controller, request validation and error responses
    ├── in/config       # Wires the use cases, one transaction each
    └── out/persistence # JPA entities, repositories and mappers
```

- **The core has no Spring or JPA imports.** Business rules run and are tested without a container or a database.
- **The database is a detail.** The core defines the repository interfaces, and the persistence adapters implement them.
- **Writes to a session are serialized** with a row lock, so a scan can't slip in while the session is being finalized.
- **Schema changes are versioned** with Flyway. Hibernate never generates the schema.

## Domain rules

- A session is either open or finalized. A finalized session rejects new imports and scans.
- The expected list can be imported once per session, with no blank or duplicate package IDs.
- A scan confirms a package on the list. A package outside the list is recorded as extra. Scanning again changes nothing.
- Finalizing marks every pending package as missing. Finalizing again changes nothing.

## API

| Method | Path | Purpose |
|---|---|---|
| POST | `/sessions` | Open a session |
| POST | `/sessions/{id}/import` | Import the expected list |
| POST | `/sessions/{id}/scans` | Register a scan |
| POST | `/sessions/{id}/finalize` | Close the session |
| GET | `/sessions/{id}` | Read the current result |

```json
POST /sessions/{id}/import
{ "packages": [{ "packageId": "1001", "issueCategory": "DAMAGED_PRODUCT" }, { "packageId": "1002" }] }
```

Errors return `code`, `message` and `timestamp`: 400 for invalid input, 404 for an unknown session, 409 for a broken rule.

## Security of the local setup

- Only the app has a published port, bound to `127.0.0.1`. The API and the database are reachable only between containers.
- The start script creates a random database password in `.env`, which Git ignores.
- The API and app containers run without root, with a read-only file system and no Linux capabilities.
- **There is no login.** Add authentication and HTTPS before exposing it to a network.

## Develop

Requires JDK 17, Maven 3.9+ and Docker.

```bash
docker compose -f docker-compose.dev.yml up -d
mvn spring-boot:run
```

If port 5432 is taken, set `MLCONF_DEV_DB_PORT` and point `MLCONF_DB_URL` to it. To run the whole system with a local copy of the frontend, set `MLCONF_FRONTEND=../ml-conferencia` in `.env`.

```bash
mvn test
```

Tests cover the domain rules, the use cases, persistence and the API. The API tests run on in-memory H2 and again on real PostgreSQL with Testcontainers. Without Docker, the PostgreSQL ones are skipped.

## Stack

Java 17, Spring Boot 3.5, Spring Data JPA, PostgreSQL 16, Flyway, Maven, JUnit, Testcontainers, Docker

## Next steps

- Login and user permissions
- Session history

## License

[MIT](LICENSE)
