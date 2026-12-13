# Assumptions

- The assignment does not prescribe URLs or HTTP verbs, so retrieval uses `GET /api/time-deposits` and balance updates use `PUT /api/time-deposits/balances`.
- The update operation accepts `asOfDate=YYYY-MM-DD`; when omitted, the effective date is today in the application's default time zone.
- API responses and all integration-test fixtures are loaded from PostgreSQL and seeded by one atomic DO block in `V2__seed_time_deposit_data.sql` at application startup. IDs are obtained from the database through `nextval` and reused for withdrawal links; no sequence is reset. The maximum-balance fixture is future-dated so normal updates skip it, while dedicated rollback scenarios invoke it explicitly.
- Withdrawals are read-only historical child records returned inside their deposits. They are not inputs to interest calculation and have no separate management endpoints. Seeded withdrawals for interest-bearing plans are dated before the first interest application; the non-interest `vip` plan is exempt because it never receives such a date.
- Deposits are selected for update only when `lastInterestAppliedDate` is null or at least one whole calendar month has elapsed. For null dates, monthly history starts at `openedDate`; non-null dates start at `lastInterestAppliedDate`.
- `ChronoUnit.MONTHS` determines the number of calculator invocations. Each invocation uses the requested `asOfDate`, and months greater than zero are compounded before deposits are batch-saved. Zero or negative elapsed months are skipped.
- Balance updates use PostgreSQL row locks on the due rows inside one transaction so concurrent retries cannot calculate from the same initial balance and apply interest twice.
- The protected calculator model uses `Double`, so `"timeDeposits".balance` is constrained to `DECIMAL(14,2)`. PostgreSQL rejects values outside the supported absolute maximum `999999999999.99` instead of allowing silent precision loss.
