# Assumptions

- The assignment does not prescribe URLs or HTTP verbs, so retrieval uses `GET /api/time-deposits` and balance updates use `PUT /api/time-deposits/balances`.
- The update operation accepts `asOfDate=YYYY-MM-DD`; when omitted, the effective date is today in the application's default time zone.
- Both operations currently return hardcoded DTO data without querying the database or invoking the calculator. The update's effective date is logged but does not change the static response in this increment.
- Nested withdrawals include `id`, `timeDepositId`, `amount`, and `date`, mirroring the withdrawal table contract.
