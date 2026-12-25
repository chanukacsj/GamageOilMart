-- Apply once before deploying the loan collection integration.
-- All new columns are nullable so existing loan_payment rows remain unchanged.
ALTER TABLE loan_payment
    ADD COLUMN orderId VARCHAR(50) NULL,
    ADD COLUMN customerName VARCHAR(100) NULL,
    ADD COLUMN customerPhone VARCHAR(20) NULL,
    ADD COLUMN paymentMethod VARCHAR(20) NULL;
