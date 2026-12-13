# Project guide

## Project overview

This repository contains the Kotlin implementation of the Time Deposit kata. The existing calculator behavior is the source of truth and must remain unchanged. The assignment, domain rules, API and persistence requirements, and submission constraints are documented in `README.md`. Project-specific decisions required by the assignment are recorded in `ASSUMPTIONS.md`.

The project uses JDK 17, Kotlin, Maven, Spring Boot, Spring MVC, Spring JDBC, PostgreSQL, Flyway, springdoc OpenAPI, JUnit Jupiter, AssertJ, and Testcontainers. Flyway applies the initial schema migration automatically during application startup.

The API currently returns hardcoded DTO data and does not query the database. It exposes exactly two business operations:

- `GET /api/time-deposits`: retrieve all hardcoded deposits.
- `PUT /api/time-deposits/balances`: accept an optional ISO `asOfDate` query parameter, defaulting to today, and return the static update response.

OpenAPI JSON is available at `/v3/api-docs`; Swagger UI is available at `/swagger-ui.html`. These documentation routes do not count toward the two-business-endpoint limit.

## Layout

- `src/main/kotlin/org/ikigaidigital/TimeDeposit.kt`: deposit data model; protected against changes.
- `src/main/kotlin/org/ikigaidigital/TimeDepositCalculator.kt`: interest calculation; protected against changes.
- `src/main/kotlin/org/ikigaidigital/TimeDepositApplication.kt`: Spring Boot application entry point.
- `src/main/kotlin/org/ikigaidigital/api/TimeDepositController.kt`: two business REST operations with hardcoded responses.
- `src/main/kotlin/org/ikigaidigital/api/TimeDepositResponse.kt`: API response DTOs, including nested withdrawals.
- `src/main/resources/application.yml`: datasource, Flyway, and server configuration with environment-variable overrides.
- `src/main/resources/db/migration/V1__create_time_deposit_tables.sql`: initial PostgreSQL schema migration.
- `src/test/kotlin/org/ikigaidigital/TimeDepositCalculatorTest.kt`: characterization tests for the existing calculator behavior.
- `src/test/kotlin/org/ikigaidigital/TimeDepositApplicationTest.kt`: application-context and Flyway startup test backed by a PostgreSQL Testcontainer.
- `src/test/kotlin/org/ikigaidigital/api/TimeDepositApiE2ETest.kt`: full endpoint, OpenAPI, and Swagger verification through a real HTTP server and PostgreSQL Testcontainer.
- `src/test/kotlin/org/ikigaidigital/api/TimeDepositControllerTest.kt`: lightweight MockMvc contract tests that do not require PostgreSQL.
- `compose.yaml`: local PostgreSQL service and persistent volume.
- `pom.xml`: Kotlin, Spring Boot, springdoc, and Maven build configuration.
- `ASSUMPTIONS.md`: API and implementation assumptions required by the assignment.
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

Classify the final net change set before choosing the workflow. Run the relevant tests before invoking review subagents. These subagents are explicitly authorized and required by the applicable rows below; use separate subagents for each review step.

Run these additional review subagents on smaller, lower-cost models than the main agent, for example `kimi-2.8`, when model selection is available. Do not select a more capable or more expensive model for these routine gates unless the user explicitly requests it. If a suitable smaller model is unavailable, report that limitation and do not claim that one was used.

| Final net change set | Required workflow |
| --- | --- |
| Any production-code change under `src/main/**` | Run relevant tests, then invoke a subagent using `enhanced-review`, then invoke a separate subagent using `check-calculator-unchanged`. |
| Changes only under `src/test/**` | Run all tests with `mvn test`, then invoke a subagent using `enhanced-review`. Do not invoke `check-calculator-unchanged` as an additional step. |
| Changes only to documentation, skills, or any other files outside `src/main/**` and `src/test/**` | Perform only the checks appropriate to those files. Do not invoke either additional review subagent. |

For a mixed change set, the broadest applicable workflow wins: any production-code change selects the production-code workflow; otherwise, any test change selects the test-only workflow. Whenever the final net change set includes any file under `src/test/**`, run the full test suite with `mvn test`, including for mixed change sets.

For production-code changes, preserve the stated order: `enhanced-review` must complete before `check-calculator-unchanged` starts. Follow each skill's scoring, evidence, verdict, and handoff requirements. If either gate rejects the work, send the findings to the agent named by that skill and do not mark the work complete until the required gates pass.

## Keeping this guide current

Update this `AGENTS.md` in the same change whenever the project structure, architecture, build or test commands, protected files, required workflows, or other guidance described here changes. Remove stale instructions and paths rather than accumulating contradictory guidance. Every agent must leave this file accurate for the current repository state.
