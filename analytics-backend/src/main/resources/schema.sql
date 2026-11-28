CREATE TABLE IF NOT EXISTS transactions (
    id          BIGSERIAL PRIMARY KEY,
    customer_id VARCHAR(64)    NOT NULL,
    amount      NUMERIC(12, 2) NOT NULL,
    category    VARCHAR(64)    NOT NULL,
    status      VARCHAR(16)    NOT NULL DEFAULT 'COMPLETED',
    created_at  TIMESTAMP      NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_transactions_created_at ON transactions (created_at);
