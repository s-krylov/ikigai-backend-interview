# Project guide

## Project overview

This repository contains the Kotlin implementation of the Time Deposit kata. The existing calculator behavior is the source of truth and must remain unchanged. The assignment, domain rules, API and persistence requirements, and submission constraints are documented in `README.md`. Project-specific decisions required by the assignment are recorded in `ASSUMPTIONS.md`.

The project uses JDK 17, Kotlin, Maven, Spring Boot, Spring MVC, Spring JDBC, PostgreSQL, Flyway, springdoc OpenAPI, JUnit Jupiter, AssertJ, and Testcontainers. Flyway applies schema and seed migrations automatically during application startup.

The API uses PostgreSQL-backed responses and exposes exactly two business operations:

- `GET /api/time-deposits`: retrieve all deposits and their read-only withdrawal history.
- `PUT /api/time-deposits/balances`: apply interest using an optional ISO `asOfDate` query parameter, defaulting to today, and return the persisted deposits.

Balance updates are transactional and idempotent per deposit/month. SQL selects only null or month-due `lastInterestAppliedDate` rows for locking. The service groups deposits by whole elapsed calendar months, using `openedDate` when no interest was previously applied, invokes the calculator once per month with the requested `asOfDate`, skips zero/negative-month groups, and batch-saves each group. PostgreSQL row locks serialize concurrent updates so retries cannot repeat monthly applications.

Because the protected calculator model uses `Double`, PostgreSQL enforces the supported absolute balance range through `DECIMAL(14,2)`. Out-of-range inserts and updates, including interest-driven overflow, are rejected by the database and roll back the surrounding transaction.

OpenAPI JSON is available at `/v3/api-docs`; Swagger UI is available at `/swagger-ui.html`. These documentation routes do not count toward the two-business-endpoint limit.

API failures use concise RFC 9457 `ProblemDetail` responses with an additional stable `code` property. The balance-update operation documents 400 for invalid `asOfDate` values; both operations document 500. Every `DataAccessException` returns 500/`INTERNAL_ERROR` without `detail`; unexpected failures also return 500. Responses never expose SQL, internal exception messages, or stack traces. Request failures are logged at `warn`, while database and unexpected failures are logged with their causes at `error`.

## Code style

Read and follow [CODE_STYLE.md](CODE_STYLE.md) for Kotlin, imports, Spring structure, SQL declarations, tests, and verification. In particular, keep every SQL statement in a named constant and import classes/functions rather than using fully qualified names in executable code. Apply the guide to new code and project-wide cleanups without changing protected calculator behavior.

## Layout

- `src/main/kotlin/org/ikigaidigital/TimeDeposit.kt`: deposit data model; protected against changes.
- `src/main/kotlin/org/ikigaidigital/TimeDepositCalculator.kt`: interest calculation; protected against changes.
- `src/main/kotlin/org/ikigaidigital/TimeDepositApplication.kt`: Spring Boot application entry point.
- `src/main/kotlin/org/ikigaidigital/api/TimeDepositController.kt`: two business REST operations backed by the application service.
- `src/main/kotlin/org/ikigaidigital/api/ApiExceptionHandler.kt`: concise problem responses, HTTP status mapping, and server-side error logging.
- `src/main/kotlin/org/ikigaidigital/api/TimeDepositResponse.kt`: API response DTOs and persistence-to-response mapping.
- `src/main/kotlin/org/ikigaidigital/service/TimeDepositService.kt`: application-service contract and deposit/withdrawal details.
- `src/main/kotlin/org/ikigaidigital/service/TimeDepositServiceImpl.kt`: transactional monthly calculation with an injected calculator.
- `src/main/kotlin/org/ikigaidigital/configuration/TimeDepositConfiguration.kt`: calculator bean configuration.
- `src/main/kotlin/org/ikigaidigital/persistence/TimeDepositRepository.kt`: deposit repository contract.
- `src/main/kotlin/org/ikigaidigital/persistence/JdbcTimeDepositRepository.kt`: JdbcTemplate reads, due-row filtering/locking, and batch balance updates.
- `src/main/kotlin/org/ikigaidigital/persistence/WithdrawalRepository.kt`: read-only withdrawal repository contract.
- `src/main/kotlin/org/ikigaidigital/persistence/JdbcWithdrawalRepository.kt`: JdbcTemplate read-only withdrawal queries.
- `src/main/kotlin/org/ikigaidigital/persistence/Withdrawal.kt`: withdrawal persistence/domain model.
- `src/main/resources/application.yml`: datasource, Flyway, and server configuration with environment-variable overrides.
- `src/main/resources/db/migration/V1__create_time_deposit_tables.sql`: initial PostgreSQL schema with `BIGSERIAL` IDs and `DECIMAL(14,2)` balance precision.
- `src/main/resources/db/migration/V2__seed_time_deposit_data.sql`: one atomic DO block reusing a single `depositId` variable with fresh `nextval` per deposit and arbitrary withdrawals, without sequence resets.
- `src/test/kotlin/org/ikigaidigital/TimeDepositCalculatorTest.kt`: characterization tests for the existing calculator behavior.
- `src/test/kotlin/org/ikigaidigital/TimeDepositApplicationTest.kt`: application-context and successful Flyway migration verification backed by a PostgreSQL Testcontainer.
- `src/test/kotlin/org/ikigaidigital/api/TimeDepositApiE2ETest.kt`: real-server monthly calculation, persistence, sequential retry, problem responses, OpenAPI, and Swagger verification using only migrated fixtures.
- `src/test/kotlin/org/ikigaidigital/api/TimeDepositControllerTest.kt`: lightweight MockMvc success/error contract and logging tests with a mocked service and no PostgreSQL requirement.
- `src/test/kotlin/org/ikigaidigital/persistence/TimeDepositRepositoryTest.kt`: unit tests for row mapping, SQL parameters, and batch updates with mocked JDBC.
- `src/test/kotlin/org/ikigaidigital/persistence/TimeDepositRepositoryIntegrationTest.kt`: real PostgreSQL precision and rejection tests.
- `src/test/kotlin/org/ikigaidigital/service/TimeDepositServiceTest.kt`: unit tests for deposit assembly and monthly service logic with mocked repositories and calculator.
- `src/test/kotlin/org/ikigaidigital/service/TimeDepositServiceIntegrationTest.kt`: transactional rollback verification using the seeded future-dated precision-overflow fixture and repository snapshots, without JDBC or test-side mutation.
- `compose.yaml`: local PostgreSQL service and persistent volume.
- `pom.xml`: Kotlin, Spring Boot, springdoc, and Maven build configuration.
- `CODE_STYLE.md`: Kotlin, import, SQL, Spring, test, and verification conventions.
- `ASSUMPTIONS.md`: API, persistence, withdrawal, and idempotency assumptions required by the assignment.
- `.agents/skills/`: model-independent project Agent Skills.

Characterization tests must assert literal expected calculator results and must not reimplement the interest calculation. The protected-file reference and integrity procedure are defined in `.agents/skills/check-calculator-unchanged/SKILL.md`.

## Build and test

Run the full test suite with a running Docker daemon:

```bash
mvn test
```

The integration tests start their own PostgreSQL containers; they do not require the Compose service to be running. The controller slice tests do not require Docker.

Run the calculator characterization test separately with:

```bash
mvn --batch-mode -Dtest=TimeDepositCalculatorTest test
```

Start the local database and application with:

```bash
docker compose up -d --wait postgres
mvn spring-boot:run
```

Stop the Compose database when it is no longer needed:

```bash
docker compose down
```

Use the project's existing build and test conventions. Do not add dependencies or tooling without confirming that they are necessary and compatible with the project.

## Mandatory post-change verification

Classify the final net change set before choosing the workflow:

- **Local change:** one package or area of responsibility and at most 200 changed lines.
- **Large change:** more than 200 changed lines or several packages, but not a repo-wide change.
- **Repo-wide change:** a cross-cutting refactor across at least three packages, more than 500 changed lines, or an explicitly designated whole-repository change.

Use the broadest applicable category for mixed changes. Whenever the final net change set includes any file under `src/test/**`, run the full test suite with `mvn test`.

`enhanced-review` is required only for large and repo-wide changes. The current agent performs it for large changes; a subagent is used only for repo-wide changes and is explicitly authorized for that case. When a subagent is required, use a smaller, lower-cost model than the main agent, for example `kimi-2.8`, when model selection is available. If a suitable smaller model is unavailable, report that limitation and do not claim that one was used.

`check-calculator-unchanged` is always executed by the current agent, never by a subagent.

| Final net change set | Required workflow |
| --- | --- |
| Local production-code change under `src/main/**` | Run relevant tests, then execute `check-calculator-unchanged` in the current agent. Do not run `enhanced-review` and do not invoke a subagent. |
| Local test-only change under `src/test/**` | Run all tests with `mvn test`. Do not run `enhanced-review` and do not invoke a subagent. |
| Large production-code change under `src/main/**` | Run all tests with `mvn test`, execute `enhanced-review` in the current agent, then execute `check-calculator-unchanged` in the current agent. Do not invoke a subagent. |
| Large test-only change under `src/test/**` | Run all tests with `mvn test`, then execute `enhanced-review` in the current agent. Do not invoke a subagent. |
| Repo-wide production-code or test change | Run all tests with `mvn test`, invoke the `enhanced-review` subagent, then, when production code changed, execute `check-calculator-unchanged` in the current agent. |
| Changes only to documentation, skills, or other files outside `src/main/**` and `src/test/**` | Perform only the checks appropriate to those files. Do not invoke an additional review subagent. |

For production-code changes, preserve the stated order: `enhanced-review`, when applicable, must complete before `check-calculator-unchanged` starts. Follow each skill's scoring, evidence, verdict, and handoff requirements. If either gate rejects the work, send the findings to the agent named by that skill and do not mark the work complete until the required gates pass.

## Keeping this guide current

Update this `AGENTS.md` in the same change whenever the project structure, architecture, build or test commands, protected files, required workflows, or other guidance described here changes. Remove stale instructions and paths rather than accumulating contradictory guidance. Every agent must leave this file accurate for the current repository state.
