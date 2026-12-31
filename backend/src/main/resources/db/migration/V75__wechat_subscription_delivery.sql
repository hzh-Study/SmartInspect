ALTER TABLE app_user ADD COLUMN wechat_openid VARCHAR(128);
CREATE UNIQUE INDEX app_user_wechat_openid_idx
    ON app_user(enterprise_code, wechat_openid)
    WHERE wechat_openid IS NOT NULL;

ALTER TABLE notification_outbox ALTER COLUMN delivery_state SET DEFAULT 'PENDING';
ALTER TABLE notification_outbox ADD COLUMN attempts INTEGER NOT NULL DEFAULT 0;
ALTER TABLE notification_outbox ADD COLUMN next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP;
ALTER TABLE notification_outbox ADD COLUMN last_attempt_at TIMESTAMPTZ;
ALTER TABLE notification_outbox ADD COLUMN last_error VARCHAR(500);
ALTER TABLE notification_outbox ADD COLUMN delivered_at TIMESTAMPTZ;
ALTER TABLE notification_outbox ADD COLUMN claim_token UUID;
ALTER TABLE notification_outbox ADD COLUMN claim_until TIMESTAMPTZ;
CREATE INDEX notification_outbox_delivery_idx
    ON notification_outbox(enterprise_code, delivery_state, next_attempt_at, id);

DROP POLICY message_subscription_owner_scope ON message_subscription;
CREATE POLICY message_subscription_owner_scope ON message_subscription
    USING (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code',true),''),'default')
        AND (employee_no=current_setting('smartinspect.employee_no',true) OR current_setting('smartinspect.system',true)='true'))
    WITH CHECK (enterprise_code=COALESCE(NULLIF(current_setting('smartinspect.enterprise_code',true),''),'default')
        AND (employee_no=current_setting('smartinspect.employee_no',true) OR current_setting('smartinspect.system',true)='true'));
