CREATE TABLE "timeDeposits" (
    id BIGSERIAL PRIMARY KEY,
    "planType" VARCHAR(255) NOT NULL,
    "openedDate" DATE NOT NULL,
    "lastInterestAppliedDate" DATE,
    balance DECIMAL(14, 2) NOT NULL
);

CREATE TABLE withdrawals (
    id BIGSERIAL PRIMARY KEY,
    "timeDepositId" BIGINT NOT NULL,
    amount DECIMAL(19, 2) NOT NULL,
    date DATE NOT NULL,
    CONSTRAINT fk_withdrawals_time_deposit
        FOREIGN KEY ("timeDepositId") REFERENCES "timeDeposits" (id)
);

CREATE INDEX idx_withdrawals_time_deposit_id ON withdrawals ("timeDepositId");
