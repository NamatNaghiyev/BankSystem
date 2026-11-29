BEGIN;
CREATE SCHEMA IF NOT EXISTS bank;
CREATE TABLE IF NOT EXISTS bank.accounts (
    account_number text PRIMARY KEY CHECK (btrim(account_number) <> ''),
    owner_name text NOT NULL CHECK (btrim(owner_name) <> ''),
    balance_in_qepik bigint NOT NULL DEFAULT 0 CHECK (balance_in_qepik >= 0)
);
CREATE TABLE IF NOT EXISTS bank.transactions (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    kind text NOT NULL,
    sender text REFERENCES bank.accounts(account_number),
    receiver text REFERENCES bank.accounts(account_number),
    amount_in_qepik bigint NOT NULL CHECK (amount_in_qepik > 0),
    CHECK (
        (kind = 'DEPOSIT' AND sender IS NULL AND receiver IS NOT NULL) OR
        (kind = 'WITHDRAW' AND sender IS NOT NULL AND receiver IS NULL) OR
        (kind = 'TRANSFER' AND sender IS NOT NULL AND receiver IS NOT NULL AND sender <> receiver)
    )
);
CREATE INDEX IF NOT EXISTS bank_transactions_sender_idx ON bank.transactions(sender, id DESC);
CREATE INDEX IF NOT EXISTS bank_transactions_receiver_idx ON bank.transactions(receiver, id DESC);
COMMIT;
