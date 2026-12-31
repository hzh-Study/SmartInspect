CREATE OR REPLACE FUNCTION enqueue_repair_webhook_delivery() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    INSERT INTO webhook_delivery(enterprise_code,subscription_id,event_type,payload)
    SELECT s.enterprise_code,s.id,NEW.event_type,
        jsonb_build_object('eventId',NEW.id,'eventType',NEW.event_type,'ticketNo',r.ticket_no,'equipmentCode',e.code,'employeeNo',NEW.employee_no,'detail',NEW.detail,'occurredAt',NEW.created_at)
    FROM webhook_subscription s JOIN repair_order r ON r.id=NEW.repair_id JOIN equipment e ON e.id=r.equipment_id
    WHERE s.active AND (NEW.event_type=ANY(s.event_types) OR '*'=ANY(s.event_types));
    RETURN NEW;
END $$;
