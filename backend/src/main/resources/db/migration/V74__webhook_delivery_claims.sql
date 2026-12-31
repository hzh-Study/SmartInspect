ALTER TABLE webhook_delivery ADD COLUMN claim_token UUID;
ALTER TABLE webhook_delivery ADD COLUMN claim_expires_at TIMESTAMPTZ;
CREATE INDEX webhook_delivery_claim_idx ON webhook_delivery(claim_expires_at,id) WHERE status='PENDING';
