package com.smartinspect.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/accounts")
class AdminAccountController {
    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final com.smartinspect.planning.InspectionPlanRepository plans; private final com.smartinspect.planning.InspectionTaskRepository tasks; private final com.smartinspect.repairs.RepairOrderRepository repairs; private final AccountAuditRepository audit; private final AdministratorGuardRepository guard; private final com.smartinspect.repairs.RepairHandoverService repairHandover; private final com.smartinspect.catalog.EquipmentRepository equipment;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;
    private final com.smartinspect.PlanQuotaService quota;

    AdminAccountController(AppUserRepository users, PasswordEncoder encoder,com.smartinspect.planning.InspectionPlanRepository plans,com.smartinspect.planning.InspectionTaskRepository tasks,com.smartinspect.repairs.RepairOrderRepository repairs,AccountAuditRepository audit,AdministratorGuardRepository guard,com.smartinspect.repairs.RepairHandoverService repairHandover,com.smartinspect.catalog.EquipmentRepository equipment,org.springframework.jdbc.core.JdbcTemplate jdbc,com.smartinspect.PlanQuotaService quota) {
        this.users = users;
        this.encoder = encoder;
        this.plans=plans;this.tasks=tasks;this.repairs=repairs;this.audit=audit;this.guard=guard;this.repairHandover=repairHandover;this.equipment=equipment;
        this.jdbc=jdbc;
        this.quota=quota;
    }

    @GetMapping
    List<AccountView> list(org.springframework.security.core.Authentication actor) {
        String enterprise=(String)actor.getDetails();
        return users.findAllByEnterpriseCode(enterprise).stream().filter(user->canManage(enterprise,user,actor)).map(this::view).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CreatedAccount create(@Valid @RequestBody CreateAccount input,org.springframework.security.core.Authentication actor) {
        String enterprise=(String)actor.getDetails();
        quota.requireUserCapacity(enterprise);
        if (users.existsByEnterpriseCodeAndEmployeeNo(enterprise,input.employeeNo())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "工号已存在");
        }
        if (input.roles().contains(Role.ADMIN)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "管理员账号需由系统初始化");
        }
        if(!isAdministrator(actor)&&input.roles().stream().anyMatch(role->role!=Role.EMPLOYEE))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"部门账号管理员不能分配系统角色");
        java.util.Set<Role> roles = new java.util.LinkedHashSet<>(input.roles());
        roles.add(Role.EMPLOYEE);
        String initialPassword = randomPassword();
        if(!isAdministrator(actor)&&(input.departmentId()==null||!departmentScopeAllows(enterprise,input.departmentId(),actor.getName())))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"只能在获授部门范围内创建员工");
        AppUser user = users.save(new AppUser(enterprise,input.employeeNo(),input.name(),encoder.encode(initialPassword),roles));
        if(input.departmentId()!=null)jdbc.update("UPDATE app_user SET department_id=? WHERE id=? AND enterprise_code=?",input.departmentId(),user.getId(),enterprise);
        return new CreatedAccount(view(user), initialPassword);
    }

    @PostMapping("/{employeeNo}/reset-password")
    ResetPasswordResult resetPassword(@PathVariable String employeeNo,org.springframework.security.core.Authentication actor) {
        String enterprise=(String)actor.getDetails();setContext(enterprise,actor);
        AppUser user = requireManagedUser(enterprise,employeeNo,actor);
        String temporaryPassword = randomPassword();
        user.resetPassword(encoder.encode(temporaryPassword));
        users.save(user);
        return new ResetPasswordResult(temporaryPassword, true);
    }
    record DisableRequest(@NotBlank @Size(max=1000) String reason){}
    record RolesRequest(@NotEmpty Set<Role> roles,@NotBlank @Size(max=1000) String reason){}
    record HandoverRequest(String inspector,String technician,String owner,@NotBlank @Size(max=1000) String reason){}
    record HandoverView(int plans,int tasks,int repairs,int equipment){}
    private void requireReplacement(String enterprise,String oldEmployee,String replacement,Role role,org.springframework.security.core.Authentication actor){if(replacement==null||replacement.equals(oldEmployee))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"请选择其他接手人");AppUser candidate=users.findByEnterpriseCodeAndEmployeeNo(enterprise,replacement).filter(u->u.isEnabled()&&(role==Role.EMPLOYEE||u.hasRole(role))).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"接手人角色或状态无效"));if(!canManage(enterprise,candidate,actor))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"接手人不在获授部门范围");}
    @PostMapping("/{employeeNo}/handover") @Transactional HandoverView handover(@PathVariable String employeeNo,@Valid @RequestBody HandoverRequest input,org.springframework.security.core.Authentication actor){guard.lockGuard();String enterprise=(String)actor.getDetails();setContext(enterprise,actor);requireManagedUser(enterprise,employeeNo,actor);var ownedPlans=plans.findByAssigneeEmployeeNoAndActiveTrue(employeeNo);var ownedTasks=tasks.findByAssigneeEmployeeNoAndStatusIn(employeeNo,List.of("PENDING","SYSTEM_DELAY"));var ownedEquipment=equipment.findByOwnerEmployeeNo(employeeNo);boolean hasRepairs=repairs.existsByTechnicianEmployeeNoAndStatusIn(employeeNo,List.of("ASSIGNED","IN_PROGRESS"));if(!ownedPlans.isEmpty()||!ownedTasks.isEmpty())requireReplacement(enterprise,employeeNo,input.inspector(),Role.INSPECTOR,actor);if(hasRepairs)requireReplacement(enterprise,employeeNo,input.technician(),Role.TECHNICIAN,actor);if(!ownedEquipment.isEmpty())requireReplacement(enterprise,employeeNo,input.owner(),Role.EMPLOYEE,actor);ownedPlans.forEach(p->p.handover(input.inspector()));ownedTasks.forEach(t->t.handover(input.inspector()));ownedEquipment.forEach(e->e.setOwnerEmployeeNo(input.owner()));int moved=hasRepairs?repairHandover.handover(employeeNo,input.technician(),actor.getName(),input.reason().trim()):0;audit.save(new AccountAudit(employeeNo,actor.getName(),"HANDOVER",input.reason().trim()));plans.flush();tasks.flush();equipment.flush();return new HandoverView(ownedPlans.size(),ownedTasks.size(),moved,ownedEquipment.size());}
    @PostMapping("/{employeeNo}/disable") @Transactional AccountView disable(@PathVariable String employeeNo,@Valid @RequestBody DisableRequest request,org.springframework.security.core.Authentication actor){guard.lockGuard();String enterprise=(String)actor.getDetails();setContext(enterprise,actor);AppUser user=requireManagedUser(enterprise,employeeNo,actor);if(user.hasRole(Role.ADMIN)&&users.findAllByEnterpriseCode(enterprise).stream().filter(u->u.isEnabled()&&u.hasRole(Role.ADMIN)).count()<=1)throw new ResponseStatusException(HttpStatus.CONFLICT,"不能禁用最后一位管理员");if(equipment.existsByOwnerEmployeeNo(employeeNo)||plans.existsByAssigneeEmployeeNoAndActiveTrue(employeeNo)||tasks.existsByAssigneeEmployeeNoAndStatusIn(employeeNo,List.of("PENDING","SYSTEM_DELAY"))||repairs.existsByTechnicianEmployeeNoAndStatusIn(employeeNo,List.of("ASSIGNED","IN_PROGRESS")))throw new ResponseStatusException(HttpStatus.CONFLICT,"请先交接在办工作");user.disable();audit.save(new AccountAudit(employeeNo,actor.getName(),"DISABLE",request.reason().trim()));return view(user);}
    @PostMapping("/{employeeNo}/roles") @Transactional AccountView updateRoles(@PathVariable String employeeNo,@Valid @RequestBody RolesRequest request,org.springframework.security.core.Authentication actor) {
        guard.lockGuard();
        String enterprise=(String)actor.getDetails();
        setContext(enterprise,actor);
        AppUser user=requireManagedUser(enterprise,employeeNo,actor);
        Set<Role> roles=new java.util.LinkedHashSet<>(request.roles());
        if(!isAdministrator(actor)&&roles.stream().anyMatch(role->role!=Role.EMPLOYEE))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"部门账号管理员不能分配系统角色");
        roles.add(Role.EMPLOYEE);
        boolean changesRoles=!user.getRoles().equals(roles);
        if(user.isEnabled()&&user.hasRole(Role.ADMIN)&&!request.roles().contains(Role.ADMIN)&&users.findAllByEnterpriseCode(enterprise).stream().filter(u->u.isEnabled()&&u.hasRole(Role.ADMIN)).count()<=1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"不能移除最后一位管理员");
        }
        if(changesRoles&&equipment.existsByOwnerEmployeeNo(employeeNo)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"请先交接设备");
        }
        if(user.hasRole(Role.INSPECTOR)&&!request.roles().contains(Role.INSPECTOR)&&(plans.existsByAssigneeEmployeeNoAndActiveTrue(employeeNo)||tasks.existsByAssigneeEmployeeNoAndStatusIn(employeeNo,List.of("PENDING","SYSTEM_DELAY")))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"请先交接巡检工作");
        }
        if(user.hasRole(Role.TECHNICIAN)&&!request.roles().contains(Role.TECHNICIAN)&&repairs.existsByTechnicianEmployeeNoAndStatusIn(employeeNo,List.of("ASSIGNED","IN_PROGRESS"))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,"请先交接维修工作");
        }
        user.setRoles(roles);
        audit.save(new AccountAudit(employeeNo,actor.getName(),"ROLES",request.reason().trim()+" -> "+roles));
        return view(user);
    }

    private String randomPassword() {
        byte[] bytes = new byte[24];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
    private void setContext(String enterprise,org.springframework.security.core.Authentication actor){jdbc.queryForObject("select set_config('smartinspect.enterprise_code', ?, true)",String.class,enterprise);jdbc.queryForObject("select set_config('smartinspect.employee_no', ?, true)",String.class,actor.getName());jdbc.queryForObject("select set_config('smartinspect.permission', 'ACCOUNT_MANAGE', true)",String.class);jdbc.queryForObject("select set_config('smartinspect.system', ?, true)",String.class,isAdministrator(actor)?"true":"false");}

    private AppUser requireManagedUser(String enterprise,String employeeNo,org.springframework.security.core.Authentication actor){
        AppUser user=users.findByEnterpriseCodeAndEmployeeNo(enterprise,employeeNo).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"账号不存在"));
        if(!canManage(enterprise,user,actor))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"账号不存在");
        return user;
    }
    private boolean canManage(String enterprise,AppUser user,org.springframework.security.core.Authentication actor){return isAdministrator(actor)||departmentScopeAllows(enterprise,departmentId(enterprise,user.getEmployeeNo()),actor.getName());}
    private boolean departmentScopeAllows(String enterprise,Long departmentId,String employeeNo){
        if(departmentId==null)return false;
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS (SELECT 1 FROM app_user actor JOIN app_user_custom_role ur ON ur.user_id=actor.id JOIN custom_role r ON r.id=ur.role_id AND r.enterprise_code=? JOIN custom_role_permission p ON p.role_id=r.id AND p.permission='ACCOUNT_MANAGE' JOIN custom_role_department rd ON rd.role_id=r.id WHERE actor.enterprise_code=? AND actor.employee_no=? AND department_contains(?,rd.department_id,?))",Boolean.class,enterprise,enterprise,employeeNo,enterprise,departmentId));
    }
    private Long departmentId(String enterprise,String employeeNo){return jdbc.query("SELECT department_id FROM app_user WHERE enterprise_code=? AND employee_no=?",rs->rs.next()?rs.getObject(1,Long.class):null,enterprise,employeeNo);}
    private boolean isAdministrator(org.springframework.security.core.Authentication actor){return actor.getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_ADMIN"));}
    private AccountView view(AppUser user){return new AccountView(user.getEmployeeNo(),user.getName(),user.getRoles(),user.isEnabled(),user.isMustChangePassword(),departmentId(user.getEnterpriseCode(),user.getEmployeeNo()));}

    record CreateAccount(@NotBlank @Size(max = 64) String employeeNo,
            @NotBlank @Size(max = 120) String name, @NotEmpty Set<Role> roles,Long departmentId) {}
    record AccountView(String employeeNo, String name, Set<Role> roles, boolean enabled, boolean mustChangePassword,Long departmentId) {}
    record CreatedAccount(AccountView account, String temporaryPassword) {}
    record ResetPasswordResult(String temporaryPassword, boolean mustChangePassword) {}
}

