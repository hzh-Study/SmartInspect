package com.smartinspect.auth;
import org.springframework.data.jpa.repository.JpaRepository;
interface AccountAuditRepository extends JpaRepository<AccountAudit,Long>{}
