# Project code style

These conventions apply to Kotlin production code, tests, SQL access, and supporting configuration. Follow the existing protected-file constraints and the workflows in `AGENTS.md` when applying them.

## General Kotlin style

- Follow the official Kotlin style: 4-space indentation, spaces around operators and braces, trailing commas only where useful, and a newline at end of file.
- Keep lines at 120 characters or fewer where practical. Wrap long argument lists, query declarations, and assertion chains consistently.
- Use `val` by default; use `var` only for intentional mutable state.
- Prefer expression-body functions for simple single-expression operations and block bodies for multi-step workflows.
- Use meaningful domain names instead of abbreviations. Classes use `PascalCase`, functions and properties `camelCase`, constants `UPPER_SNAKE_CASE`, and packages lowercase.
- Keep files focused on one responsibility. Small related DTOs may share a file; repositories, services, and controllers belong in their own packages.
- Use Kotlin collection operations and named arguments when they improve readability. Avoid unnecessary intermediate variables and duplicate logic.
- Do not leave unused imports, variables, functions, or commented-out code. Add comments only for non-obvious rationale that the code cannot express.

## Imports and class references

- Always import classes, annotations, functions, and matchers instead of using fully qualified names in executable code.
- Do not use wildcard imports. Order imports alphabetically and remove unused imports.
- A fully qualified name is allowed only when two required classes share the same simple name. Prefer an import alias over the full name in that case:

```kotlin
import org.example.first.TimeDeposit as FirstTimeDeposit
```

- Import frequently used assertion and Mockito functions directly, such as `assertThat`, `assertThatThrownBy`, `verify`, `when`, and `mockingDetails`.
- Import Java time and numeric types such as `LocalDate` and `BigDecimal` instead of writing their packages in method calls.

## Spring and application structure

- Use constructor injection. Avoid field injection in production code.
- Controllers handle HTTP and DTO mapping; services own transactional workflows; repositories own persistence and SQL.
- Define interfaces for repositories and application services. Name implementations `Jdbc…Repository` or `…ServiceImpl`, inject dependencies through constructors, and provide calculator objects as beans through a dedicated `@Configuration` class.
- Keep transaction boundaries on the service method that performs the complete read/calculate/write operation.
- Keep protected calculator code unchanged. Do not move its plan rules into controllers, SQL, or repositories.
- Prefer existing project libraries and idioms rather than introducing another framework for the same capability.

## SQL conventions

- Every SQL statement in a repository or test must be assigned to a named constant, including `SELECT`, `INSERT`, `UPDATE`, `DELETE`, DDL, trigger creation, and trigger cleanup statements.
- Declare SQL constants in the nearest `companion object` as `private const val` with `UPPER_SNAKE_CASE` names describing the operation, for example `FIND_DUE_FOR_UPDATE`, `UPDATE_BALANCES`, and `DELETE_ADDITIONAL_DEPOSIT`.
- Do not build complete SQL statements inline in repository or test method calls. Compose statements only from fixed, reviewed fragments when genuinely necessary; dynamic identifiers or values must never come from request input.
- Use query parameters for every dynamic value. Never interpolate user-provided values into SQL.
- Use multiline raw strings for multiline SQL and ordinary string literals for short single-line SQL. Do not call `trimIndent()` in `const val` initializers: function calls are not allowed there, and leading whitespace is valid SQL.
- Keep SQL filtering, ordering, and locking in a named query instead of filtering database results in application memory.
- Reuse a shared row mapper when several queries return the same model, but each complete SQL statement still has its own named constant.

Example:

```kotlin
private const val FIND_ALL = """
    SELECT id, "planType", balance, "openedDate", "lastInterestAppliedDate"
    FROM "timeDeposits"
    ORDER BY id
"""

fun findAll(): List<TimeDeposit> = jdbcTemplate.query(FIND_ALL, rowMapper)
```

## Tests

- Use descriptive backtick test names that state the behavior and relevant boundary.
- Use `@ParameterizedTest` with `@ValueSource`, `@CsvSource`, or `@MethodSource` whenever scenarios share setup and assertions. Do not duplicate test methods or loop over inputs when the framework can report each case separately.
- Assert literal expected values and complete contracts where practical. Do not reimplement production calculations to generate expectations.
- Cover values immediately below, at, and above boundaries, nulls, empty collections, retries, rollback, and concurrent updates when applicable.
- Keep test state independent. Reset database state through named SQL constants and execute cleanup in a deterministic order.
- Keep unit tests free of Spring contexts and Docker: mock `JdbcTemplate`, repository interfaces, and the calculator when testing mapping, SQL arguments, and service logic. Reserve Testcontainers for schema, migration, locking, and transaction integration behavior.
- Use existing test tools: JUnit Jupiter, AssertJ, MockMvc, TestRestTemplate, and Testcontainers. Use lightweight slices for controller behavior and real-server tests for end-to-end contracts.
- Do not use fully qualified assertion or matcher calls. Import the required symbols, including when matching framework methods return nullable values.
- Avoid real-time and ordering dependence where possible; otherwise accept explicit before/after bounds and keep tests deterministic.

## Build and verification

- Run the relevant tests after every code-style cleanup. Style changes must not alter behavior, SQL semantics, protected files, or test strength.
- Run `mvn --batch-mode clean package` for project-wide cleanups and `git diff --check` before completion.
- Follow the required review and calculator-verification workflows in `AGENTS.md`; formatting alone is not evidence of correctness.
