CREATE FUNCTION record_repair_device_status() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path = pg_catalog, public AS $$
DECLARE
    previous_system TEXT := current_setting('smartinspect.system', true);
    actor TEXT := COALESCE(NULLIF(current_setting('smartinspect.employee_no', true), ''), 'system');
    device_status TEXT;
    prior_order_status TEXT;
    other_repairing BOOLEAN;
    other_fault BOOLEAN;
    before_status TEXT;
    after_status TEXT;
BEGIN
    PERFORM set_config('smartinspect.system', 'true', true);
    SELECT status INTO device_status FROM equipment WHERE id = NEW.equipment_id FOR UPDATE;
    IF device_status <> 'ENABLED' THEN
        PERFORM set_config('smartinspect.system', COALESCE(previous_system, ''), true);
        RETURN NEW;
    END IF;
    IF TG_OP = 'UPDATE' THEN prior_order_status := OLD.status; END IF;
    SELECT COALESCE(bool_or(status IN ('IN_PROGRESS','PENDING_ACCEPTANCE')),false),
           COALESCE(bool_or(status IN ('NEW','ASSIGNED')),false)
      INTO other_repairing,other_fault FROM repair_order
     WHERE equipment_id = NEW.equipment_id AND id <> NEW.id;
    before_status := CASE WHEN other_repairing OR COALESCE(prior_order_status IN ('IN_PROGRESS','PENDING_ACCEPTANCE'),false) THEN 'REPAIRING'
                          WHEN other_fault OR COALESCE(prior_order_status IN ('NEW','ASSIGNED'),false) THEN 'FAULT' ELSE 'NORMAL' END;
    after_status := CASE WHEN other_repairing OR NEW.status IN ('IN_PROGRESS','PENDING_ACCEPTANCE') THEN 'REPAIRING'
                         WHEN other_fault OR NEW.status IN ('NEW','ASSIGNED') THEN 'FAULT' ELSE 'NORMAL' END;
    IF before_status <> after_status THEN
        INSERT INTO equipment_status_event(equipment_id,previous_status,new_status,actor_employee_no,reason)
        VALUES (NEW.equipment_id,before_status,after_status,actor,'工单 ' || NEW.ticket_no || ' 状态变更');
    END IF;
    PERFORM set_config('smartinspect.system', COALESCE(previous_system, ''), true);
    RETURN NEW;
EXCEPTION WHEN OTHERS THEN
    PERFORM set_config('smartinspect.system', COALESCE(previous_system, ''), true);
    RAISE;
END $$;

CREATE TRIGGER repair_device_status_history AFTER INSERT OR UPDATE OF status ON repair_order
FOR EACH ROW EXECUTE FUNCTION record_repair_device_status();
