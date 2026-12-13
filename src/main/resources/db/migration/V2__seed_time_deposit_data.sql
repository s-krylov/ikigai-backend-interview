DO $$
DECLARE
    depositId INTEGER;
BEGIN
    SELECT nextval(pg_get_serial_sequence('"timeDeposits"', 'id')) INTO depositId;
    INSERT INTO "timeDeposits" (id, "planType", "openedDate", "lastInterestAppliedDate", balance)
    VALUES (depositId, 'basic', DATE '2024-01-01', DATE '2024-02-01', 1000.83);
    INSERT INTO withdrawals ("timeDepositId", amount, date)
    VALUES (depositId, 50.00, DATE '2024-01-15');

    SELECT nextval(pg_get_serial_sequence('"timeDeposits"', 'id')) INTO depositId;
    INSERT INTO "timeDeposits" (id, "planType", "openedDate", "lastInterestAppliedDate", balance)
    VALUES (depositId, 'premium', DATE '2024-01-15', NULL, 2500.00);

    SELECT nextval(pg_get_serial_sequence('"timeDeposits"', 'id')) INTO depositId;
    INSERT INTO "timeDeposits" (id, "planType", "openedDate", "lastInterestAppliedDate", balance)
    VALUES (depositId, 'student', DATE '2024-01-01', DATE '2024-02-01', 1000.00);
    INSERT INTO withdrawals ("timeDepositId", amount, date)
    VALUES (depositId, 25.00, DATE '2024-01-20');

    SELECT nextval(pg_get_serial_sequence('"timeDeposits"', 'id')) INTO depositId;
    INSERT INTO "timeDeposits" (id, "planType", "openedDate", "lastInterestAppliedDate", balance)
    VALUES (depositId, 'student', DATE '2023-01-01', DATE '2023-12-01', 1200.00);
    INSERT INTO withdrawals ("timeDepositId", amount, date)
    VALUES (depositId, 40.00, DATE '2023-01-20');

    SELECT nextval(pg_get_serial_sequence('"timeDeposits"', 'id')) INTO depositId;
    INSERT INTO "timeDeposits" (id, "planType", "openedDate", "lastInterestAppliedDate", balance)
    VALUES (depositId, 'premium', DATE '2024-02-20', NULL, 2000.00);
    INSERT INTO withdrawals ("timeDepositId", amount, date)
    VALUES (depositId, 60.00, DATE '2024-03-01');

    SELECT nextval(pg_get_serial_sequence('"timeDeposits"', 'id')) INTO depositId;
    INSERT INTO "timeDeposits" (id, "planType", "openedDate", "lastInterestAppliedDate", balance)
    VALUES (depositId, 'basic', DATE '2024-01-01', DATE '2024-03-01', 500.00);
    INSERT INTO withdrawals ("timeDepositId", amount, date)
    VALUES (depositId, 10.00, DATE '2024-01-25');

    SELECT nextval(pg_get_serial_sequence('"timeDeposits"', 'id')) INTO depositId;
    INSERT INTO "timeDeposits" (id, "planType", "openedDate", "lastInterestAppliedDate", balance)
    VALUES (depositId, 'vip', DATE '2024-01-10', NULL, 800.00);
    INSERT INTO withdrawals ("timeDepositId", amount, date)
    VALUES (depositId, 30.00, DATE '2024-01-20');

    SELECT nextval(pg_get_serial_sequence('"timeDeposits"', 'id')) INTO depositId;
    INSERT INTO "timeDeposits" (id, "planType", "openedDate", "lastInterestAppliedDate", balance)
    VALUES (depositId, 'basic', DATE '2024-01-01', NULL, 0.01);
    INSERT INTO withdrawals ("timeDepositId", amount, date)
    VALUES (depositId, 0.01, DATE '2024-01-10');

    SELECT nextval(pg_get_serial_sequence('"timeDeposits"', 'id')) INTO depositId;
    INSERT INTO "timeDeposits" (id, "planType", "openedDate", "lastInterestAppliedDate", balance)
    VALUES (depositId, 'basic', DATE '2024-01-01', NULL, 0.00);

    SELECT nextval(pg_get_serial_sequence('"timeDeposits"', 'id')) INTO depositId;
    INSERT INTO "timeDeposits" (id, "planType", "openedDate", "lastInterestAppliedDate", balance)
    VALUES (depositId, 'student', DATE '2024-01-30', DATE '2024-03-01', 1000.00);
    INSERT INTO withdrawals ("timeDepositId", amount, date)
    VALUES (depositId, 20.00, DATE '2024-02-15');

    SELECT nextval(pg_get_serial_sequence('"timeDeposits"', 'id')) INTO depositId;
    INSERT INTO "timeDeposits" (id, "planType", "openedDate", "lastInterestAppliedDate", balance)
    VALUES (depositId, 'basic', DATE '2024-01-01', DATE '2100-01-01', 999999999999.99);
END;
$$;
