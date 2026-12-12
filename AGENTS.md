# Project guide

## Project overview

This repository contains the Kotlin implementation of the Time Deposit kata. The existing calculator behavior is the source of truth and must remain unchanged. The assignment, domain rules, API and persistence requirements, and submission constraints are documented in `README.md`.

The project uses JDK 17, Kotlin, Maven, JUnit Jupiter, and AssertJ.

## Layout

- `src/main/kotlin/org/ikigaidigital/TimeDeposit.kt`: deposit data model; protected against changes.
- `src/main/kotlin/org/ikigaidigital/TimeDepositCalculator.kt`: interest calculation; protected against changes.
- `src/test/kotlin/org/ikigaidigital/TimeDepositCalculatorTest.kt`: characterization tests for the existing calculator behavior.
- `pom.xml`: Kotlin and Maven build configuration.
- `.agents/skills/`: model-independent project Agent Skills.

Characterization tests must assert literal expected calculator results and must not reimplement the interest calculation. The protected-file reference and integrity procedure are defined in `.agents/skills/check-calculator-unchanged/SKILL.md`.

## Build and test

Run the full test suite with:

```bash
mvn test
```

Run the calculator characterization test separately with:

```bash
mvn --batch-mode -Dtest=TimeDepositCalculatorTest test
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
