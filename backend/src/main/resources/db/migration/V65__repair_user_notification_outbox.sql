CREATE FUNCTION notify_repair_status_change() RETURNS trigger
LANGUAGE plpgsql SECURITY DEFINER SET search_path=pg_catalog AS $$
DECLARE
    old_system TEXT := current_setting('smartinspect.system',true);
    event_code TEXT;
    recipient TEXT;
    description TEXT;
BEGIN
    IF TG_OP='UPDATE' AND OLD.status=NEW.status THEN RETURN NEW; END IF;
    event_code := CASE NEW.status
        WHEN 'ASSIGNED' THEN 'REPAIR_ASSIGNED'
        WHEN 'PENDING_ACCEPTANCE' THEN 'REPAIR_ACCEPTANCE'
        WHEN 'NEW' THEN 'REPAIR_UPDATED'
        WHEN 'IN_PROGRESS' THEN 'REPAIR_UPDATED'
        WHEN 'COMPLETED' THEN 'REPAIR_UPDATED'
        WHEN 'CLOSED' THEN 'REPAIR_UPDATED'
        ELSE NULL END;
    IF event_code IS NULL THEN RETURN NEW; END IF;
    description := CASE NEW.status
        WHEN 'ASSIGNED' THEN '维修工单已派发'
        WHEN 'PENDING_ACCEPTANCE' THEN '维修工单等待验收'
        WHEN 'NEW' THEN '新报修已受理'
        WHEN 'IN_PROGRESS' THEN '维修工单开始处理'
        WHEN 'COMPLETED' THEN '维修工单已提交完成'
        WHEN 'CLOSED' THEN '维修工单已关闭'
        ELSE '维修工单状态已更新' END;
    PERFORM set_config('smartinspect.system','true',true);
    FOR recipient IN SELECT DISTINCT employee_no FROM (VALUES (NEW.reporter_employee_no),(NEW.technician_employee_no)) AS people(employee_no) WHERE employee_no IS NOT NULL AND employee_no<>'' LOOP
        EXECUTE format('INSERT INTO %I.notification_outbox(enterprise_code,employee_no,event_type,ticket_no,message) VALUES ($1,$2,$3,$4,$5)',TG_TABLE_SCHEMA)
            USING COALESCE(NULLIF(current_setting('smartinspect.enterprise_code',true),''),'default'),recipient,event_code,NEW.ticket_no,description||'：'||NEW.ticket_no;
    END LOOP;
    PERFORM set_config('smartinspect.system',COALESCE(old_system,''),true);
    RETURN NEW;
EXCEPTION WHEN OTHERS THEN
    PERFORM set_config('smartinspect.system',COALESCE(old_system,''),true);
    RAISE;
END $$;
CREATE TRIGGER repair_notification_outbox AFTER INSERT OR UPDATE OF status ON repair_order
FOR EACH ROW EXECUTE FUNCTION notify_repair_status_change();
