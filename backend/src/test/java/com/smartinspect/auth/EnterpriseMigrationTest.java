package com.smartinspect.auth;

import java.sql.Connection;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class EnterpriseMigrationTest {
    @Autowired DataSource dataSource;

    @Test
    void legacyEquipmentAndAccountsRetainRelationshipsInDefaultEnterprise() throws Exception {
        String schema = "migration_" + UUID.randomUUID().toString().replace("-", "");
        try {
            Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).target("25").load().migrate();
            try (Connection c = dataSource.getConnection(); var s = c.createStatement()) {
                c.setSchema(schema);
                s.execute("INSERT INTO app_user(employee_no,name,password_hash) VALUES ('legacy','旧员工','hash')");
                s.execute("INSERT INTO facility_location(id,name) VALUES (101,'旧位置')");
                s.execute("INSERT INTO device_category(id,name) VALUES (101,'旧分类')");
                s.execute("INSERT INTO equipment(id,code,name,category_id,location_id,owner_employee_no) VALUES (101,'OLD-1','旧设备',101,101,'legacy')");
                s.execute("INSERT INTO inspection_plan(id,name,frequency,weekdays,valid_from,window_start,window_end,assignee_employee_no) VALUES (101,'旧计划','DAILY','1,2,3,4,5,6,7','2026-01-01','08:00','17:00','legacy')");
                s.execute("INSERT INTO inspection_task(id,plan_id,equipment_id,execute_date,window_start,window_end,assignee_employee_no) VALUES (101,101,101,'2026-01-01','08:00','17:00','legacy')");
                s.execute("INSERT INTO repair_order(id,ticket_no,equipment_id,reporter_employee_no,description,created_at) VALUES (101,'OLD-WO-1',101,'legacy','旧故障',CURRENT_TIMESTAMP)");
            }
            Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).load().migrate();
            try (Connection c = dataSource.getConnection(); var s = c.createStatement()) {
                c.setSchema(schema);
                c.setAutoCommit(false);
                s.execute("SELECT set_config('smartinspect.system','true',true)");
                try (var rs = s.executeQuery("SELECT u.enterprise_code, e.enterprise_code, l.enterprise_code, c.enterprise_code, e.owner_employee_no FROM app_user u JOIN equipment e ON e.owner_employee_no = u.employee_no JOIN facility_location l ON l.id = e.location_id JOIN device_category c ON c.id = e.category_id WHERE u.employee_no = 'legacy'")) {
                    assertTrue(rs.next());
                    for (int column = 1; column <= 4; column++) assertEquals("default", rs.getString(column));
                    assertEquals("legacy", rs.getString(5));
                }
                try (var rs = s.executeQuery("SELECT p.enterprise_code,t.enterprise_code,r.enterprise_code FROM inspection_task t JOIN inspection_plan p ON p.id=t.plan_id JOIN equipment e ON e.id=t.equipment_id JOIN repair_order r ON r.equipment_id=e.id WHERE e.code='OLD-1'")) {
                    assertTrue(rs.next());
                    for (int column = 1; column <= 3; column++) assertEquals("default", rs.getString(column));
                }
                c.commit();
            }
        } finally {
            try (Connection c = dataSource.getConnection(); var s = c.createStatement()) { s.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE"); }
        }
    }
}
