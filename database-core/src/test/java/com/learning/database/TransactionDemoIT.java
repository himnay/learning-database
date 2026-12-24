package com.learning.database;

import com.learning.database.employee.repository.EmployeeRepository;
import com.learning.database.transaction.service.TransactionDemoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.NestedTransactionNotSupportedException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** What the propagation and isolation levels really do with Hibernate on PostgreSQL. */
@SpringBootTest
@Testcontainers
class TransactionDemoIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:19beta3");

    @Autowired
    TransactionDemoService demo;

    @Autowired
    EmployeeRepository employees;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PlatformTransactionManager transactionManager;

    @Test
    void mandatoryNeedsACallerWithATransaction() {
        assertThatThrownBy(demo::mandatoryExample).isInstanceOf(IllegalTransactionStateException.class);
        transaction(TransactionDefinition.ISOLATION_DEFAULT).executeWithoutResult(tx -> demo.mandatoryExample());
    }

    @Test
    void nestedIsNotSupportedByTheJpaTransactionManager() {
        demo.nestedExample();   // no outer transaction: NESTED simply starts one

        assertThatThrownBy(() -> transaction(TransactionDefinition.ISOLATION_DEFAULT)
                .executeWithoutResult(tx -> demo.nestedExample()))
                .isInstanceOf(NestedTransactionNotSupportedException.class);
    }

    @Test
    void readCommittedSeesARowAnotherTransactionInserted() {
        assertThat(rowsThatAppearDuringATransaction(TransactionDefinition.ISOLATION_READ_COMMITTED)).isEqualTo(1);
    }

    @Test
    void repeatableReadHasNoPhantomsOnPostgres() {
        assertThat(rowsThatAppearDuringATransaction(TransactionDefinition.ISOLATION_REPEATABLE_READ)).isZero();
    }

    /** Counts twice in one transaction; another transaction inserts a row and commits in between. */
    private long rowsThatAppearDuringATransaction(int isolation) {
        return transaction(isolation).execute(tx -> {
            long first = employees.count();
            TransactionTemplate other = new TransactionTemplate(transactionManager);
            other.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
            other.executeWithoutResult(inner -> jdbc.update(
                    "INSERT INTO employees (first_name, last_name, salary) VALUES ('New', 'Hire', 1000)"));
            return employees.count() - first;
        });
    }

    private TransactionTemplate transaction(int isolation) {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setIsolationLevel(isolation);
        return template;
    }
}
