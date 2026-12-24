package com.learning.database;

import com.learning.database.employee.entity.EmployeeEntity;
import com.learning.database.employee.repository.EmployeeRepository;
import com.learning.database.employee.service.EmployeeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.NoSuchElementException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The row-locking demos against real PostgreSQL. */
@SpringBootTest
@Testcontainers
class EmployeeLockingIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:19beta3");

    @Autowired
    EmployeeService employees;

    @Autowired
    EmployeeRepository repository;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PlatformTransactionManager transactionManager;

    @Test
    void sharedLockReadRunsInAWritableTransaction() {
        // PESSIMISTIC_READ = SELECT ... FOR SHARE, which PostgreSQL rejects inside a read-only transaction
        assertThat(employees.readWithSharedLock(1).getFirstName()).isEqualTo("Alice");
    }

    @Test
    void pessimisticWriteLockUpdatesSalaryAndBumpsTheVersion() {
        EmployeeEntity updated = employees.updateSalaryWithPessimisticLock(2, new BigDecimal("76000.00"));
        assertThat(updated.getSalary()).isEqualByComparingTo("76000.00");
        assertThat(updated.getVersion()).isEqualTo(1L);   // seeded at 0 by V14, +1 by the flushed UPDATE
    }

    @Test
    void optimisticLockReadNeedsTheVersionColumn() {
        // @Lock(OPTIMISTIC) on an entity without @Version fails with
        // "has no version and may not be locked at level OPTIMISTIC" (fixed by V14)
        assertThat(employees.findByEmailOptimistic("alice.murphy@example.com"))
                .hasValueSatisfying(e -> assertThat(e.getVersion()).isNotNull());
    }

    @Test
    void lockingAMissingEmployeeIsNotFound() {
        // NoSuchElementException -> 404 via ApiExceptionHandler (was a 500)
        assertThatThrownBy(() -> employees.readWithSharedLock(9_999))
                .isInstanceOf(NoSuchElementException.class)
                .hasMessage("Employee not found: 9999");
    }

    @Test
    void lockQueryNeedsATransaction() {
        assertThatThrownBy(() -> repository.findByIdForUpdate(1))
                .isInstanceOf(InvalidDataAccessApiUsageException.class)
                .hasMessageContaining("No active transaction");
    }

    @Test
    void writeLockBlocksOtherWritersButNotForeignKeyChecks() {
        new TransactionTemplate(transactionManager).executeWithoutResult(tx -> {
            repository.findByIdForUpdate(3);

            assertThatThrownBy(() -> lockFromAnotherTransaction(3, "FOR SHARE"))
                    .hasMessageContaining("could not obtain lock on row");
            lockFromAnotherTransaction(3, "FOR KEY SHARE");   // the lock a foreign-key check takes
        });
    }

    /** NOWAIT: fail at once where a real caller would wait for the lock. */
    private void lockFromAnotherTransaction(int empId, String lock) {
        TransactionTemplate other = new TransactionTemplate(transactionManager);
        other.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        other.executeWithoutResult(tx -> jdbc.queryForList(
                "SELECT emp_id FROM employees WHERE emp_id = ? " + lock + " NOWAIT", empId));
    }
}
