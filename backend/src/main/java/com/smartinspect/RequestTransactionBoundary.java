package com.smartinspect;

import java.util.function.Supplier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;

/** Releases the request transaction while an external, potentially slow call runs. */
@Component
public final class RequestTransactionBoundary {
    private final PlatformTransactionManager transactionManager;
    private final JdbcTemplate jdbc;
    private final ThreadLocal<RequestContext> current = new ThreadLocal<>();

    public RequestTransactionBoundary(PlatformTransactionManager transactionManager, JdbcTemplate jdbc) {
        this.transactionManager = transactionManager;
        this.jdbc = jdbc;
    }

    public void bind(TransactionStatus status, boolean ownsTransaction, String enterprise, String employee,
            String permission, String system) {
        current.set(new RequestContext(status, ownsTransaction, enterprise, employee, permission, system));
    }

    public <T> T withoutRequestTransaction(Supplier<T> operation) {
        RequestContext context = current.get();
        if (context == null || !context.ownsTransaction || context.status == null || context.status.isCompleted()) {
            return operation.get();
        }

        transactionManager.commit(context.status);
        context.status = null;
        try {
            return operation.get();
        } finally {
            context.status = transactionManager.getTransaction(new DefaultTransactionDefinition(TransactionDefinition.PROPAGATION_REQUIRED));
            jdbc.queryForObject("select set_config('smartinspect.enterprise_code', ?, true)", String.class, context.enterprise);
            jdbc.queryForObject("select set_config('smartinspect.employee_no', ?, true)", String.class, context.employee);
            jdbc.queryForObject("select set_config('smartinspect.permission', ?, true)", String.class, context.permission);
            jdbc.queryForObject("select set_config('smartinspect.system', ?, true)", String.class, context.system);
        }
    }

    public void finish(boolean commit) {
        RequestContext context = current.get();
        if (context == null || !context.ownsTransaction || context.status == null || context.status.isCompleted()) return;
        if (commit) transactionManager.commit(context.status);
        else transactionManager.rollback(context.status);
        context.status = null;
    }

    public void clear() {
        current.remove();
    }

    private static final class RequestContext {
        private TransactionStatus status;
        private final boolean ownsTransaction;
        private final String enterprise;
        private final String employee;
        private final String permission;
        private final String system;

        private RequestContext(TransactionStatus status, boolean ownsTransaction, String enterprise, String employee,
                String permission, String system) {
            this.status = status;
            this.ownsTransaction = ownsTransaction;
            this.enterprise = enterprise == null ? "" : enterprise;
            this.employee = employee == null ? "" : employee;
            this.permission = permission == null ? "" : permission;
            this.system = system == null ? "" : system;
        }
    }
}
