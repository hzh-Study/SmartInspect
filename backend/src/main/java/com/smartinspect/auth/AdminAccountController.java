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

    AdminAccountController(AppUserRepository users, PasswordEncoder encoder,com.smartinspect.planning.InspectionPlanRepository plans,com.smartinspect.planning.InspectionTaskRepository tasks,com.smartinspect.repairs.RepairOrderRepository repairs,AccountAuditRepository audit,AdministratorGuardRepository guard,com.smartinspect.repairs.RepairHandoverService repairHandover,com.smartinspect.catalog.EquipmentRepository equipment) {
        this.users = users;
        this.encoder = encoder;
        this.plans=plans;this.tasks=tasks;this.repairs=repairs;this.audit=audit;this.guard=guard;this.repairHandover=repairHandover;this.equipment=equipment;
    }

    @GetMapping
    List<AccountView> list() {
        return users.findAll().stream().map(AccountView::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CreatedAccount create(@Valid @RequestBody CreateAccount input) {
        if (users.existsByEmployeeNo(input.employeeNo())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "工号已存在");
        }
        if (input.roles().contains(Role.ADMIN)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "管理员账号需由系统初始化");
        }
        java.util.Set<Role> roles = new java.util.LinkedHashSet<>(input.roles());
        roles.add(Role.EMPLOYEE);
        String initialPassword = randomPassword();
        AppUser user = users.save(new AppUser(input.employeeNo(), input.name(), encoder.encode(initialPassword), roles));
        return new CreatedAccount(AccountView.from(user), initialPassword);
    }

    @PostMapping("/{employeeNo}/reset-password")
    ResetPasswordResult resetPassword(@PathVariable String employeeNo) {
        AppUser user = users.findByEmployeeNo(employeeNo)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "账号不存在"));
        String temporaryPassword = randomPassword();
        user.resetPassword(encoder.encode(temporaryPassword));
        users.save(user);
        return new ResetPasswordResult(temporaryPassword, true);
    }
    record DisableRequest(@NotBlank @Size(max=1000) String reason){}
    record RolesRequest(@NotEmpty Set<Role> roles,@NotBlank @Size(max=1000) String reason){}
    record HandoverRequest(String inspector,String technician,String owner,@NotBlank @Size(max=1000) String reason){}
    record HandoverView(int plans,int tasks,int repairs,int equipment){}
    private void requireReplacement(String oldEmployee,String replacement,Role role){if(replacement==null||replacement.equals(oldEmployee))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"请选择其他接手人");users.findByEmployeeNo(replacement).filter(u->u.isEnabled()&&(role==Role.EMPLOYEE||u.hasRole(role))).orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"接手人角色或状态无效"));}
    @PostMapping("/{employeeNo}/handover") @Transactional HandoverView handover(@PathVariable String employeeNo,@Valid @RequestBody HandoverRequest input,java.security.Principal actor){guard.lockGuard();users.findByEmployeeNo(employeeNo).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));var ownedPlans=plans.findByAssigneeEmployeeNoAndActiveTrue(employeeNo);var ownedTasks=tasks.findByAssigneeEmployeeNoAndStatusIn(employeeNo,List.of("PENDING","SYSTEM_DELAY"));var ownedEquipment=equipment.findByOwnerEmployeeNo(employeeNo);boolean hasRepairs=repairs.existsByTechnicianEmployeeNoAndStatusIn(employeeNo,List.of("ASSIGNED","IN_PROGRESS"));if(!ownedPlans.isEmpty()||!ownedTasks.isEmpty())requireReplacement(employeeNo,input.inspector(),Role.INSPECTOR);if(hasRepairs)requireReplacement(employeeNo,input.technician(),Role.TECHNICIAN);if(!ownedEquipment.isEmpty())requireReplacement(employeeNo,input.owner(),Role.EMPLOYEE);ownedPlans.forEach(p->p.handover(input.inspector()));ownedTasks.forEach(t->t.handover(input.inspector()));ownedEquipment.forEach(e->e.setOwnerEmployeeNo(input.owner()));int moved=hasRepairs?repairHandover.handover(employeeNo,input.technician(),actor.getName(),input.reason().trim()):0;audit.save(new AccountAudit(employeeNo,actor.getName(),"HANDOVER",input.reason().trim()));return new HandoverView(ownedPlans.size(),ownedTasks.size(),moved,ownedEquipment.size());}
    @PostMapping("/{employeeNo}/disable") @Transactional AccountView disable(@PathVariable String employeeNo,@Valid @RequestBody DisableRequest request,java.security.Principal actor){guard.lockGuard();AppUser user=users.findByEmployeeNo(employeeNo).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));if(user.hasRole(Role.ADMIN)&&users.findAll().stream().filter(u->u.isEnabled()&&u.hasRole(Role.ADMIN)).count()<=1)throw new ResponseStatusException(HttpStatus.CONFLICT,"不能禁用最后一位管理员");if(equipment.existsByOwnerEmployeeNo(employeeNo)||plans.existsByAssigneeEmployeeNoAndActiveTrue(employeeNo)||tasks.existsByAssigneeEmployeeNoAndStatusIn(employeeNo,List.of("PENDING","SYSTEM_DELAY"))||repairs.existsByTechnicianEmployeeNoAndStatusIn(employeeNo,List.of("ASSIGNED","IN_PROGRESS")))throw new ResponseStatusException(HttpStatus.CONFLICT,"请先交接在办工作");user.disable();audit.save(new AccountAudit(employeeNo,actor.getName(),"DISABLE",request.reason().trim()));return AccountView.from(user);}
    @PostMapping("/{employeeNo}/roles") @Transactional AccountView updateRoles(@PathVariable String employeeNo,@Valid @RequestBody RolesRequest request,java.security.Principal actor) {
        guard.lockGuard();
        AppUser user=users.findByEmployeeNo(employeeNo).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        Set<Role> roles=new java.util.LinkedHashSet<>(request.roles());
        roles.add(Role.EMPLOYEE);
        boolean changesRoles=!user.getRoles().equals(roles);
        if(user.isEnabled()&&user.hasRole(Role.ADMIN)&&!request.roles().contains(Role.ADMIN)&&users.findAll().stream().filter(u->u.isEnabled()&&u.hasRole(Role.ADMIN)).count()<=1) {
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
        return AccountView.from(user);
    }

    private String randomPassword() {
        byte[] bytes = new byte[24];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    record CreateAccount(@NotBlank @Size(max = 64) String employeeNo,
            @NotBlank @Size(max = 120) String name, @NotEmpty Set<Role> roles) {}
    record AccountView(String employeeNo, String name, Set<Role> roles, boolean enabled, boolean mustChangePassword) {
        static AccountView from(AppUser user) {
            return new AccountView(user.getEmployeeNo(), user.getName(), user.getRoles(), user.isEnabled(), user.isMustChangePassword());
        }
    }
    record CreatedAccount(AccountView account, String temporaryPassword) {}
    record ResetPasswordResult(String temporaryPassword, boolean mustChangePassword) {}
}

