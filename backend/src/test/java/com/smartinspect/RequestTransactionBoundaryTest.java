package com.smartinspect;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@SpringBootTest
class RequestTransactionBoundaryTest {
    @Autowired PlatformTransactionManager transactionManager;
    @Autowired JdbcTemplate jdbc;
    @Autowired RequestTransactionBoundary boundary;

    @Test
    void releasesDatabaseTransactionForExternalCallAndRestoresTenantContext() {
        var status = transactionManager.getTransaction(new DefaultTransactionDefinition(TransactionDefinition.PROPAGATION_REQUIRED));
        try {
            jdbc.queryForObject("select set_config('smartinspect.enterprise_code', ?, true)", String.class, "boundary-test");
            boundary.bind(status, true, "boundary-test", "operator", "REPAIR_READ", "false");

            String result = boundary.withoutRequestTransaction(() -> {
                assertFalse(TransactionSynchronizationManager.isActualTransactionActive());
                return "model-result";
            });

            assertTrue(TransactionSynchronizationManager.isActualTransactionActive());
            assertTrue("model-result".equals(result));
            org.junit.jupiter.api.Assertions.assertEquals("boundary-test", jdbc.queryForObject(
                    "select current_setting('smartinspect.enterprise_code', true)", String.class));
            org.junit.jupiter.api.Assertions.assertEquals("operator", jdbc.queryForObject(
                    "select current_setting('smartinspect.employee_no', true)", String.class));
            boundary.finish(true);
        } finally {
            boundary.clear();
            if (!status.isCompleted()) transactionManager.rollback(status);
        }
    }
}
