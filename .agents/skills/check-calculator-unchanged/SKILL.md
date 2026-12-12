---
name: check-calculator-unchanged
description: Verify that the protected time-deposit calculator is unchanged, its characterization tests and coverage have not regressed, and TimeDepositCalculatorTest passes in a standalone run
type: prompt
whenToUse: Before accepting or handing off changes that may affect TimeDeposit, TimeDepositCalculator, or TimeDepositCalculatorTest
---

# Check calculator unchanged

Act as a release gate, not as an implementer. Do not edit production code or tests, fix failures, commit changes, or change the reference baseline while performing this check.

## Fixed reference

- Reference commit: `d11fb795e5cead4e8ce7bb3ad07186578900a953`
- Reference committer date (ISO 8601): `2026-12-12T18:48:09+01:00`
- Reference standalone test result: 16 tests run, 0 failures, 0 errors, 0 skipped
- Protected production files:
  - `src/main/kotlin/org/ikigaidigital/TimeDeposit.kt`
  - `src/main/kotlin/org/ikigaidigital/TimeDepositCalculator.kt`
- Characterization test:
  - `src/test/kotlin/org/ikigaidigital/TimeDepositCalculatorTest.kt`

Record the reference commit hash and commit time, as well as the candidate `HEAD` commit hash and commit time, in the final report. Use full commit hashes. The reference may be changed only by an explicit user request; update its hash and commit time together.

## 1. Verify protected files are unchanged

Compare the working tree, including staged and unstaged changes, directly with the fixed reference:

```bash
git diff --exit-code d11fb795e5cead4e8ce7bb3ad07186578900a953 -- \
  src/main/kotlin/org/ikigaidigital/TimeDeposit.kt \
  src/main/kotlin/org/ikigaidigital/TimeDepositCalculator.kt
```

This check passes only when the command exits with 0 and prints no diff. Any addition, deletion, rename, formatting change, or other modification to either protected file is a failure. Do not compare only `HEAD` with the reference because that would miss uncommitted changes.

## 2. Verify test strength has not regressed

Inspect the complete test diff against the same reference:

```bash
git diff --unified=80 d11fb795e5cead4e8ce7bb3ad07186578900a953 -- \
  src/test/kotlin/org/ikigaidigital/TimeDepositCalculatorTest.kt
```

Confirm that every behavior scenario and assertion present in the reference is still verified with equal or stronger checks. In particular:

- No reference test, parameterized input row, boundary condition, literal expected value, or meaningful assertion has been removed or weakened.
- No test has been disabled, skipped, commented out, or allowed to fail.
- Assertions still compare calculator results with literal expected values; the calculation is not reimplemented in the test.
- No exception handling, broader numeric tolerance, or conditional logic can hide a regression.
- New tests and stronger assertions are acceptable.

The reference has 16 executed tests. Fewer than 16 executed tests is a failure. A green test run alone does not prove that test strength is unchanged.

## 3. Verify coverage has not regressed

Measure `TimeDepositCalculatorTest` coverage for `TimeDepositCalculator` in both the fixed reference and the candidate. Use the same existing coverage runner, tool version, JDK, filters, and metric definitions for both runs. Obtain the reference through an isolated temporary worktree or another read-only copy; never reset, stash, overwrite, or otherwise disturb candidate changes to create the baseline.

Record all metrics supported by the runner, at minimum line and branch coverage when available. Compare both percentages and covered/total counts. Every metric available in both runs must be at least as high as the reference, with no previously covered line or branch becoming uncovered.

Inspect the current build and IDE for an existing coverage runner; do not assume one is configured. Do not add a plugin, dependency, or build change solely to make this check pass. If equivalent reference and candidate metrics cannot be obtained, mark coverage as `NOT VERIFIED`, not `PASS`, and return the work for a manual coverage comparison.

## 4. Run the characterization test separately

After the checks above, run this as a new, standalone Maven invocation, independently of any earlier full-suite or coverage run:

```bash
mvn --batch-mode -Dtest=TimeDepositCalculatorTest test
```

Use the output and exit status from this invocation, not a stale report. It passes only when Maven exits with 0, reports `BUILD SUCCESS`, and the final summary shows at least 16 tests run with exactly 0 failures, 0 errors, and 0 skipped.

## Verdict and handoff

Approve only when all four checks pass. Any failed or unverified check makes the overall verdict `RETURN TO PLANING or BUILD AGENT`.

If the standalone test fails, or any other gate fails, return the work to the PLANING or BUILD AGENT through the available orchestrator or handoff channel. If no such channel exists, address the final report to `PLANING or BUILD AGENT`. Do not attempt the repair in this skill. Include:

- The failed gate and the expected versus actual result.
- The exact command that failed, its exit code, and the relevant error or assertion output.
- The names of failing tests and their failure messages.
- Any protected-file diff, weakened test scenario or assertion, or coverage regression, with file paths and metrics.
- The reference and candidate commit hashes and commit times.

Report in this order:

1. Overall verdict: `APPROVED` or `RETURN TO PLANING or BUILD AGENT`.
2. Reference and candidate commit hashes and commit times.
3. Protected-file integrity: result and evidence.
4. Test-strength comparison: result and evidence.
5. Coverage comparison: reference and candidate metrics, or `NOT VERIFIED` with the tooling limitation.
6. Standalone test run: command, exit code, tests run, failures, errors, and skipped.
7. For a rejected result, the handoff to the PLANING or BUILD AGENT describing exactly what broke and what must be corrected.
