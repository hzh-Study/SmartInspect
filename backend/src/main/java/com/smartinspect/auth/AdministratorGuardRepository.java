package com.smartinspect.auth;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
interface AdministratorGuardRepository extends JpaRepository<AdministratorGuard,Integer>{
 @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE) @Query("select g from AdministratorGuard g where g.id=1") AdministratorGuard lockGuard();
}
