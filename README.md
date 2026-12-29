# Housemate Solution

A web app for people who share a house. Create a house, invite housemates with a join code, take turns on chores, and split
expenses so everyone sees who owes who. Open pages reload by themselves when a housemate changes something.

## Tech stack

| Part | Technology |
|---|---|
| Backend | Java 21, Spring Boot 4.1, Spring Data JPA |
| Frontend | React 19, Vite 8, Oxlint |
| Database | PostgreSQL 17 |
| Hosting | Docker Compose on your own machine |

The Docker image builds the frontend and puts it inside the Spring Boot app, so the website and the API are served together on one port.

## Project structure

```
Backend/                Spring Boot app, Dockerfile, docker-compose.yml
  src/main/java/.../
    Business/           domain models, services, repository interfaces
    Persistence/        JPA entities and repository implementations
    Presentation/       REST controllers
Frontend/               React app (Vite), component tests next to the components (*.test.jsx)
e2e/                    Playwright end-to-end tests
.github/workflows/      CI pipeline
```

## Running the app

You need Docker. From the `Backend` folder:

```sh
docker compose up -d --build   # database + app, open http://localhost:8080
docker compose down            # stop (data is kept in the "db-data" volume)
```

## Environments (DTAP)

| Stage | Where | Database |
|---|---|---|
| Development | `docker compose up -d` in `Backend`, app on port 8080 | `housemate` volume, port 5432 |
| Testing | `./gradlew integrationTest` | a new PostgreSQL per run (Testcontainers), thrown away afterwards |
| Acceptance | the acceptance stack below, app on port 8081 | its own `housemate-acc` volume, port 5433 |
| Production | not set up yet | none |

The acceptance stack runs next to the dev stack, so the e2e tests never write into your dev data. From `Backend`:

```sh
docker compose -f docker-compose.yml -f docker-compose.acceptance.yml up -d --build   # open http://localhost:8081
docker compose -p housemate-acc down       # stop (add -v to also wipe its data)
```

## Developing

1. Start only the database: `docker compose up -d database` (in `Backend`).
2. Run the backend from IntelliJ, or with `./gradlew bootRun` (in `Backend`). It runs on port 8080.
3. Run the frontend with `npm install` and then `npm run dev` (in `Frontend`). Vite forwards API calls to the backend, so there's no CORS setup.

The database connection defaults to `localhost:5432` with user and password `housemate`. You can override it with `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME` and `DB_PASSWORD`.

## Tests

The tests follow the testing strategy: many fast unit and component tests, some integration tests on a real
PostgreSQL, and one end-to-end test per main user flow. Tests are named `method_condition_expectedResult`
and written as Arrange, Act, Assert (separated by blank lines).

| Level | Where | What | Command | Runs in CI |
|---|---|---|---|---|
| Unit | `Backend/src/test/java/.../unit/` | services and domain logic, repositories mocked (JUnit, Mockito, AssertJ) | `./gradlew test` | every push |
| Component | `Backend/src/test/java/.../component/` | controllers with `@WebMvcTest`: status codes, JSON, validation; services mocked | `./gradlew test` | every push |
| Component | `Frontend/src/**/*.test.jsx` | forms and pages (Vitest, Testing Library, MSW as fake backend) | `npm test` | every push |
| Integration | `Backend/src/test/java/.../integration/` | repositories and household access on PostgreSQL in Docker (Testcontainers) | `./gradlew integrationTest` | pull requests to main |
| End-to-end | `e2e/tests/` | main user flows through the browser (Playwright, Chromium + phone viewport) | `npm test` in `e2e` | pull requests to main |

Run `./gradlew test` (in `Backend`) and `npm test` (in `Frontend`) before pushing. Neither needs Docker.

```sh
cd Backend
./gradlew test                 # unit + component tests, coverage report in build/reports/jacoco/test/html
./gradlew check                # the same, and fails when service layer line coverage is below 80%
./gradlew integrationTest      # needs Docker: Testcontainers starts its own PostgreSQL
./gradlew pitest               # mutation testing, before sprint reviews; fails below 70%
                               # report in build/reports/pitest/index.html

cd Frontend
npm test                       # component tests
npm run test:watch             # re-run on every save
npm run test:coverage          # coverage report in coverage/index.html

cd e2e                         # start the backend first (see "Environments" or "Developing")
npm install && npx playwright install chromium
npm test                                     # against the Vite dev server (started automatically)
npm run test:acc                             # against the acceptance stack on 8081, like CI
BASE_URL=http://localhost:8080 npm test      # against the dev Docker Compose stack
npm run test:all-browsers                    # also Firefox and WebKit, before final delivery
```

`unit/Business/domain/rotation/RotationScenarioReport` is not a test: run its `main` to print the rotation
comparison table for the research document.

## CI

`.github/workflows/ci.yml` runs on every push and on pull requests to `main`.

- Every push: backend unit and component tests with the 80% service-layer coverage gate, frontend lint,
  component tests and build, and a Docker image build.
- Pull requests to `main`: also the backend integration tests, then the acceptance stack with the
  Playwright tests. Failed runs upload the Playwright report and traces.
- On `main`, SonarQube Cloud also analyzes the code against a Quality Gate (see `sonar-project.properties`).

Coverage reports are uploaded as artifacts of every run.
