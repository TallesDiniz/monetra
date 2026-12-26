ALTER TABLE card_purchases DROP CONSTRAINT ck_card_purchases_total_positive;
ALTER TABLE card_purchases ADD CONSTRAINT ck_card_purchases_total_nonzero CHECK (total_amount_cents <> 0);

ALTER TABLE installments DROP CONSTRAINT ck_installments_amount_positive;
ALTER TABLE installments ADD CONSTRAINT ck_installments_amount_nonzero CHECK (amount_cents <> 0);
