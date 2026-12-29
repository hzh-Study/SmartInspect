package com.smartinspect.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/org")
class OrganizationController {
    private final DepartmentRepository departments;
    private final JdbcTemplate jdbc;
    private final AppUserRepository users;
    private final org.springframework.security.crypto.password.PasswordEncoder encoder;
    private static final Set<String> PERMISSIONS = Set.of("EQUIPMENT_READ", "EQUIPMENT_WRITE", "INSPECTION_READ", "INSPECTION_WRITE", "REPAIR_READ", "REPAIR_WRITE", "REPORT_READ", "ACCOUNT_MANAGE");
    OrganizationController(DepartmentRepository departments, JdbcTemplate jdbc, AppUserRepository users, org.springframework.security.crypto.password.PasswordEncoder encoder) { this.departments = departments; this.jdbc=jdbc; this.users=users; this.encoder=encoder; }

    @GetMapping("/departments")
    List<DepartmentView> departments(Authentication actor) {
        return departments.findAllByEnterpriseCodeOrderById((String) actor.getDetails()).stream().map(DepartmentView::from).toList();
    }

    @PostMapping("/departments") @ResponseStatus(HttpStatus.CREATED)
    DepartmentView create(@Valid @RequestBody CreateDepartment input, Authentication actor) {
        String enterprise = (String) actor.getDetails();
        if (input.parentId() != null && departments.findByEnterpriseCodeAndId(enterprise, input.parentId()).isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "上级部门不存在");
        return DepartmentView.from(departments.save(new Department(enterprise, input.name().trim(), input.parentId())));
    }

    @PutMapping("/departments/{id}") @Transactional
    DepartmentView updateDepartment(@PathVariable Long id, @Valid @RequestBody CreateDepartment input, Authentication actor) {
        String enterprise = (String) actor.getDetails();
        jdbc.queryForObject("SELECT code FROM enterprise WHERE code=? FOR UPDATE", String.class, enterprise);
        Department department = departments.findByEnterpriseCodeAndId(enterprise, id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        Long cursor = input.parentId();
        var visited = new java.util.HashSet<Long>();
        while (cursor != null) {
            if (cursor.equals(id) || !visited.add(cursor)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "部门层级不能循环");
            Department parent = departments.findByEnterpriseCodeAndId(enterprise, cursor).orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "上级部门不存在"));
            cursor = parent.getParentId();
        }
        department.update(input.name().trim(), input.parentId());
        return DepartmentView.from(departments.save(department));
    }

    @GetMapping("/permissions")
    List<String> permissions() { return PERMISSIONS.stream().sorted().toList(); }

    @GetMapping("/roles")
    List<RoleView> roles(Authentication actor) {
        var summaries = jdbc.query("SELECT id,name FROM custom_role WHERE enterprise_code=? ORDER BY id",
            (row, i) -> new RoleSummary(row.getLong("id"), row.getString("name")), actor.getDetails());
        return summaries.stream().map(r -> new RoleView(r.id(), r.name(),
            jdbc.queryForList("SELECT permission FROM custom_role_permission WHERE role_id=? ORDER BY permission", String.class, r.id()),
            jdbc.queryForList("SELECT department_id FROM custom_role_department WHERE role_id=? ORDER BY department_id", Long.class, r.id()),
            jdbc.queryForList("SELECT location_id FROM custom_role_location WHERE role_id=? ORDER BY location_id", Long.class, r.id()))).toList();
    }

    @GetMapping("/locations")
    List<LocationSummary> locations(Authentication actor) {
        return jdbc.query("SELECT id,name,parent_id FROM facility_location WHERE enterprise_code=? ORDER BY id",
            (row, i) -> new LocationSummary(row.getLong("id"), row.getString("name"), (Long) row.getObject("parent_id")), actor.getDetails());
    }

    @PostMapping("/locations") @ResponseStatus(HttpStatus.CREATED) @Transactional
    LocationSummary createLocation(@Valid @RequestBody CreateDepartment input, Authentication actor) {
        String enterprise = (String) actor.getDetails();
        if (input.parentId() != null) {
            Integer count = jdbc.queryForObject("SELECT count(*) FROM facility_location WHERE enterprise_code=? AND id=?", Integer.class, enterprise, input.parentId());
            if (count == null || count == 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "上级区域不存在");
        }
        Long id = jdbc.queryForObject("INSERT INTO facility_location(enterprise_code,name,parent_id) VALUES (?,?,?) RETURNING id", Long.class, enterprise, input.name().trim(), input.parentId());
        return new LocationSummary(id, input.name().trim(), input.parentId());
    }

    @PutMapping("/locations/{id}") @Transactional
    LocationSummary updateLocation(@PathVariable Long id, @Valid @RequestBody CreateDepartment input, Authentication actor) {
        String enterprise = (String) actor.getDetails();
        Integer exists = jdbc.queryForObject("SELECT count(*) FROM facility_location WHERE enterprise_code=? AND id=?", Integer.class, enterprise, id);
        if (exists == null || exists == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        Long cursor = input.parentId();
        var visited = new java.util.HashSet<Long>();
        while (cursor != null) {
            if (cursor.equals(id) || !visited.add(cursor)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "区域层级不能循环");
            var parent = jdbc.query("SELECT parent_id FROM facility_location WHERE enterprise_code=? AND id=?", (row, i) -> (Long) row.getObject("parent_id"), enterprise, cursor);
            if (parent.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "上级区域不存在");
            cursor = parent.getFirst();
        }
        jdbc.update("UPDATE facility_location SET name=?,parent_id=? WHERE enterprise_code=? AND id=?", input.name().trim(), input.parentId(), enterprise, id);
        return new LocationSummary(id, input.name().trim(), input.parentId());
    }

    @GetMapping("/accounts")
    List<OrganizationAccount> accounts(Authentication actor) {
        return jdbc.query("SELECT employee_no,name,department_id FROM app_user WHERE enterprise_code=? ORDER BY id",
            (row, i) -> new OrganizationAccount(row.getString("employee_no"), row.getString("name"), row.getLong("department_id")), actor.getDetails());
    }

    @PostMapping("/accounts") @ResponseStatus(HttpStatus.CREATED) @Transactional
    NewOrganizationAccount createAccount(@Valid @RequestBody NewAccount input, Authentication actor) {
        String enterprise = (String) actor.getDetails();
        if (input.departmentId() == null || departments.findByEnterpriseCodeAndId(enterprise, input.departmentId()).isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "部门不存在");
        if (users.existsByEnterpriseCodeAndEmployeeNo(enterprise, input.employeeNo()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "工号已存在");
        byte[] bytes = new byte[24]; new java.security.SecureRandom().nextBytes(bytes);
        String password = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        AppUser user = users.save(new AppUser(enterprise, input.employeeNo(), input.name().trim(), encoder.encode(password), Set.of(Role.EMPLOYEE)));
        jdbc.update("UPDATE app_user SET department_id=? WHERE id=? AND enterprise_code=?", input.departmentId(), user.getId(), enterprise);
        return new NewOrganizationAccount(user.getEmployeeNo(), password, input.departmentId());
    }

    @PostMapping("/roles") @ResponseStatus(HttpStatus.CREATED) @Transactional
    RoleView createRole(@Valid @RequestBody CreateRole input, Authentication actor) {
        String enterprise = (String) actor.getDetails();
        validateRole(input, enterprise);
        Long id = jdbc.queryForObject("INSERT INTO custom_role(enterprise_code,name) VALUES (?,?) RETURNING id", Long.class, enterprise, input.name().trim());
        writeRoleGrants(id, input);
        return new RoleView(id, input.name().trim(), input.permissions(), input.departmentIds(), input.locationIds());
    }

    @PutMapping("/roles/{id}") @Transactional
    RoleView updateRole(@PathVariable Long id, @Valid @RequestBody CreateRole input, Authentication actor) {
        String enterprise = (String) actor.getDetails();
        Integer count = jdbc.queryForObject("SELECT count(*) FROM custom_role WHERE enterprise_code=? AND id=?", Integer.class, enterprise, id);
        if (count == null || count == 0) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        validateRole(input, enterprise);
        jdbc.update("UPDATE custom_role SET name=? WHERE enterprise_code=? AND id=?", input.name().trim(), enterprise, id);
        jdbc.update("DELETE FROM custom_role_permission WHERE role_id=?", id);
        jdbc.update("DELETE FROM custom_role_department WHERE role_id=?", id);
        jdbc.update("DELETE FROM custom_role_location WHERE role_id=?", id);
        writeRoleGrants(id, input);
        return new RoleView(id, input.name().trim(), input.permissions(), input.departmentIds(), input.locationIds());
    }

    private void validateRole(CreateRole input, String enterprise) {
        if (input.permissions() == null || input.departmentIds() == null || input.locationIds() == null || !PERMISSIONS.containsAll(input.permissions()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "权限或范围无效");
        for (Long id : input.departmentIds())
            if (departments.findByEnterpriseCodeAndId(enterprise, id).isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "部门不存在");
        for (Long id : input.locationIds()) {
            Integer count = jdbc.queryForObject("SELECT count(*) FROM facility_location WHERE enterprise_code=? AND id=?", Integer.class, enterprise, id);
            if (count == null || count == 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "区域不存在");
        }
    }

    private void writeRoleGrants(Long id, CreateRole input) {
        for (String permission : Set.copyOf(input.permissions())) jdbc.update("INSERT INTO custom_role_permission(role_id,permission) VALUES (?,?)", id, permission);
        for (Long department : Set.copyOf(input.departmentIds())) jdbc.update("INSERT INTO custom_role_department(role_id,department_id) VALUES (?,?)", id, department);
        for (Long location : Set.copyOf(input.locationIds())) jdbc.update("INSERT INTO custom_role_location(role_id,location_id) VALUES (?,?)", id, location);
    }

    @PostMapping("/accounts/{employeeNo}/roles") @Transactional
    void assignRoles(@PathVariable String employeeNo, @Valid @RequestBody AssignRoles input, Authentication actor) {
        String enterprise = (String) actor.getDetails();
        AppUser user = users.findByEnterpriseCodeAndEmployeeNo(enterprise, employeeNo).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (input.roleIds() == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        for (Long id : input.roleIds()) {
            Integer count = jdbc.queryForObject("SELECT count(*) FROM custom_role WHERE enterprise_code=? AND id=?", Integer.class, enterprise, id);
            if (count == null || count == 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "角色不存在");
        }
        jdbc.update("DELETE FROM app_user_custom_role WHERE user_id=?", user.getId());
        for (Long id : Set.copyOf(input.roleIds())) jdbc.update("INSERT INTO app_user_custom_role(user_id,role_id) VALUES (?,?)", user.getId(), id);
    }

    @GetMapping("/accounts/{employeeNo}/roles")
    List<RoleSummary> assignedRoles(@PathVariable String employeeNo, Authentication actor) {
        String enterprise = (String) actor.getDetails();
        AppUser user = users.findByEnterpriseCodeAndEmployeeNo(enterprise, employeeNo).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return jdbc.query("SELECT r.id,r.name FROM custom_role r JOIN app_user_custom_role ur ON ur.role_id=r.id WHERE r.enterprise_code=? AND ur.user_id=? ORDER BY r.id",
            (row, i) -> new RoleSummary(row.getLong("id"), row.getString("name")), enterprise, user.getId());
    }

    @PostMapping("/accounts/{employeeNo}/department") @Transactional
    DepartmentAssignment assignDepartment(@PathVariable String employeeNo, @Valid @RequestBody AssignDepartment input, Authentication actor) {
        String enterprise = (String) actor.getDetails();
        AppUser user = users.findByEnterpriseCodeAndEmployeeNo(enterprise, employeeNo).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (input.departmentId() == null || departments.findByEnterpriseCodeAndId(enterprise, input.departmentId()).isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "部门不存在");
        jdbc.update("UPDATE app_user SET department_id=? WHERE id=? AND enterprise_code=?", input.departmentId(), user.getId(), enterprise);
        return new DepartmentAssignment(input.departmentId());
    }

    record CreateDepartment(@NotBlank @Size(max=120) String name, Long parentId) {}
    record CreateRole(@NotBlank @Size(max=120) String name, List<String> permissions, List<Long> departmentIds, List<Long> locationIds) {}
    record AssignRoles(List<Long> roleIds) {}
    record AssignDepartment(Long departmentId) {}
    record DepartmentAssignment(Long departmentId) {}
    record OrganizationAccount(String employeeNo, String name, Long departmentId) {}
    record NewAccount(@NotBlank @Size(max=64) String employeeNo, @NotBlank @Size(max=120) String name, Long departmentId) {}
    record NewOrganizationAccount(String employeeNo, String temporaryPassword, Long departmentId) {}
    record RoleView(Long id, String name, List<String> permissions, List<Long> departmentIds, List<Long> locationIds) {}
    record RoleSummary(Long id, String name) {}
    record LocationSummary(Long id, String name, Long parentId) {}
    record DepartmentView(Long id, String name, Long parentId) {
        static DepartmentView from(Department d) { return new DepartmentView(d.getId(), d.getName(), d.getParentId()); }
    }
}
