# MLConf

Package checking for a logistics operation. The expected list comes from a spreadsheet, each box is scanned, and the screen answers in letters large enough to read from across the room.

*[Leia em português](README.pt-BR.md)*

![Recording of a check. Codes are scanned one after the other, and the screen turns red when a package is not on the list](images/check.gif)

| On the list | Already scanned | Not on the list |
|---|---|---|
| <img src="images/match.webp" width="270" alt="Yellow screen: package 40918978 is on the list"> | <img src="images/repeat.webp" width="270" alt="Black screen: package 40918978 was already scanned"> | <img src="images/extra.webp" width="270" alt="Red screen: package 77120999 is not on the list"> |

The screens are in English and Portuguese, and work on a phone. This repository has the API and starts the whole system. The screens live in [ml-conferencia](https://github.com/GustaAzevedo/ml-conferencia).

## The problem

Checking packages against a printed list is slow, and the mistakes show up late. The person has a scanner in one hand and a box in the other.

| What the floor needs | What the system does |
|---|---|
| An answer without walking to the screen | One word takes most of the screen. Yellow goes on, black was already read, red goes aside. Each answer has a sound |
| Scanning faster than the network | Codes wait in line and are sent one at a time. One that fails can be sent again |
| A result nobody changes later | A finished check is closed for good, with what matched, what is missing and what is extra |
| Different people, different powers | Operators scan. Only managers import lists, finish checks and manage the team |

## Run it

1. **Install [Docker Desktop](https://www.docker.com/products/docker-desktop/)** and open it. It is the only thing you need.
2. **[Download the project](https://github.com/GustaAzevedo/MLConf-Back/archive/refs/heads/main.zip)** and extract the ZIP file, or clone the repository.
3. **Start it.** On Windows, open `start.bat`. On Mac or Linux, run `sh start.sh` in the project folder.

The first start downloads everything and takes a few minutes. After that, your browser opens by itself.

| Open | To see |
|---|---|
| <http://localhost:8088> | The app |
| <http://localhost:8088/api/swagger-ui/index.html> | The interactive API documentation |

**To sign in,** use the name `manager`. For the password, open the `.env` file in the project folder with a text editor and copy what comes after `MLCONF_MANAGER_PASSWORD=`.

**Try this:**

1. Choose *New check* and *Download a sample*. Then choose that file and start.
2. Type `1001`, `1002` and `1099`, pressing Enter after each one.
3. Choose *Finish*. You get two matched, three missing and one extra.

To stop, use `stop.bat` or `sh stop.sh`. Your data stays.

<details>
<summary>If something goes wrong</summary>

| What you see | What to do |
|---|---|
| Docker is missing | Install Docker Desktop, open it and start again |
| Docker is closed or still starting | Open Docker Desktop, wait until it says it is running and start again |
| `port is already allocated` | In `.env`, change `MLCONF_PORT=8088` to a free number, such as `8095`, and start again |
| Windows warns that the file came from the internet | `start.bat` and `scripts/start.ps1` are short text files. Open them in Notepad to see what they do |

</details>

## How it is built

```text
browser ── app (nginx + Angular) ── api (Spring Boot) ── db (PostgreSQL)
           the only open door        internal            internal, no internet
```

Hexagonal architecture: the rules are in the center and know nothing about the web or the database.

```text
com.mlconf
├── core
│   ├── domain          entities, rules and the ports to what is outside
│   └── application     use cases
└── adapters
    ├── in/rest         routes, input checks and error answers
    ├── in/web          who can do what, and the request limits
    └── out/persistence the ports, on top of JPA
```

[`ArchitectureTest`](src/test/java/com/mlconf/ArchitectureTest.java) fails the build when the rules start to depend on Spring, JPA or an adapter.

### Rules

- A check is open or finished. A finished one refuses new lists and scans.
- The list is imported once, without blank or repeated codes, with up to 10,000 packages.
- A code outside the list is recorded as extra. Scanning again changes nothing.
- Finishing marks what is left as missing. The database refuses a state that doesn't exist.

### Decisions and what they cost

| Decision | Why | Cost |
|---|---|---|
| One scan at a time in each check, with a lock on its row | A scan can't slip in while the check is being finished | Two people on the same check wait for each other, for a few milliseconds |
| The screen only shows what the API saved | Nothing on the screen can disagree with the database | Working without a connection is not possible yet |
| Access is asked of the database on every request | Whoever is removed loses access at once, even with an open session | One more small query per request |
| Session in an HttpOnly cookie, no token in the browser storage | A malicious script can't read the session | Needs CSRF protection. Restarting the API ends the sessions |

## API

| Method | Path | Who | Purpose |
|---|---|---|---|
| POST | `/login`, `/logout` | Anyone, team | Start and end a session |
| GET | `/me` | Team | Who is signed in |
| GET | `/sessions` | Team | The latest checks, with their totals |
| GET | `/sessions/{id}` | Team | One check, with every package |
| POST | `/sessions/{id}/scans` | Team | Register a scan |
| POST | `/sessions` | Manager | Open a check |
| POST | `/sessions/{id}/import` | Manager | Import the expected list |
| POST | `/sessions/{id}/finalize` | Manager | Finish the check |
| GET, POST, DELETE | `/team`, `/team/{id}` | Manager | Manage the accounts |

```json
POST /sessions/{id}/import
{ "packages": [{ "packageId": "1001", "issueCategory": "DAMAGED_PRODUCT" }, { "packageId": "1002" }] }
```

Errors return `code`, `message` and `timestamp`. The screens translate the `code`.

## Security

| Attack | Defense | Proof |
|---|---|---|
| SQL injection | Every value goes as a parameter | [`SecurityTest`](src/test/java/com/mlconf/SecurityTest.java) sends attacks and checks that they stay plain text |
| A forgotten route left open | Everything is denied unless listed with a role | The test reads the routes from the running application and tries each one without signing in |
| An operator acting as a manager | The role is checked in the API, not only on the screen | [`ConferenceApiContract`](src/test/java/com/mlconf/adapters/in/rest/ConferenceApiContract.java) |
| Password guessing | 5 failures per visitor and account, 50 per account, then a 15-minute wait | `SecurityTest` |
| Floods and scanners | Limits in nginx and by route in the API. Insisting blocks the address | `SecurityTest` |
| Requests from another site | CSRF token and a `SameSite=Strict` cookie | `SecurityTest` |
| Damage after breaking into the API | Its database user owns only its own data. The container has no root, no Linux capabilities and a read-only disk | [`app-role.sql`](database/app-role.sql) and [`docker-compose.yml`](docker-compose.yml) |
| Vulnerable libraries and leaked secrets | OSV-Scanner and Gitleaks on every change, and weekly updates from Dependabot | [`ci.yml`](.github/workflows/ci.yml) |

Only this computer can open the local setup. **On the internet**, follow the [production checklist](docs/production.md). The request counters live in memory, which suits one instance.

## Tests

```bash
mvn verify
```

Requires JDK 17, Maven 3.9+ and Docker. There are 61 tests here, for the rules, the architecture, the database and the API on real PostgreSQL. The [screens](https://github.com/GustaAzevedo/ml-conferencia#tests) have theirs, including whole flows in a real browser.

To develop, copy `.env.example` to `.env` and fill in the passwords, or use the one the start script created. Start only the database with `docker compose -f docker-compose.dev.yml up -d` and run `mvn spring-boot:run`. If port 5432 is taken, set `MLCONF_DEV_DB_PORT` and point `MLCONF_DB_URL` to it. To run everything with a local copy of the screens, set `MLCONF_FRONTEND=../ml-conferencia` in `.env`.

No password lives in the code. On your computer, the start script creates random ones in `.env`, which Git ignores. In the pipeline, they come from secrets of the screens repository, which runs the whole system: `MLCONF_DB_PASSWORD`, `MLCONF_APP_DB_PASSWORD` and `MLCONF_MANAGER_PASSWORD`. Without a secret, the start script creates a random value for that run.

## Limits of this version

It needs a connection to work. It doesn't record who scanned each package, and a scan can't be undone.

## Stack

Java 17, Spring Boot 4.2, Spring Security, Spring Data JPA, PostgreSQL 16, Flyway, JUnit, Testcontainers, ArchUnit, Docker, nginx, GitHub Actions

## License

[MIT](LICENSE)
