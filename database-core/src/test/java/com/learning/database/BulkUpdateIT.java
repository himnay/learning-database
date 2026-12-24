package com.learning.database;

import com.learning.database.employee.entity.EmployeeEntity;
import com.learning.database.employee.repository.EmployeeRepository;
import com.learning.database.jdbc.dto.EmployeeRow;
import com.learning.database.jdbc.service.JdbcDemoService;
import com.learning.database.product.entity.ProductEntity;
import com.learning.database.product.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Bulk statements skip the persistence context, so version checks and pending changes need extra care. */
@SpringBootTest
@Testcontainers
class BulkUpdateIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:19beta3");

    @Autowired
    ProductRepository products;

    @Autowired
    EmployeeRepository employees;

    @Autowired
    JdbcDemoService jdbcDemo;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    PlatformTransactionManager transactionManager;

    @Test
    void staleCopyCannotOverwriteABulkPriceChange() {
        ProductEntity stale = products.findById(1L).orElseThrow();          // read at 45.00
        products.adjustPriceByCategory("Book", new BigDecimal("2"));        // now 90.00

        stale.setName("Spring Boot in Action, 2nd edition");
        assertThatThrownBy(() -> products.save(stale))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
        assertThat(products.findById(1L).orElseThrow().getPrice()).isEqualByComparingTo("90.00");
    }

    @Test
    void everyWayOfWritingAnEmployeeBumpsTheVersion() {
        long before = employees.findById(5).orElseThrow().getVersion();

        employees.updateSalaryByDepartment(2, new BigDecimal("1.1"));       // JPQL
        employees.updateEmail(5, "clara@example.com");                      // JPQL
        jdbcDemo.updateEmailById(5, "clara.jones@example.com");             // plain JDBC
        jdbcDemo.batchUpdateSalaries(Map.of(5, new BigDecimal("61000")));   // JDBC batch
        jdbcDemo.batchUpdateFromBeans(List.of(new EmployeeRow(5, "Clara", "Jones", new BigDecimal("62000"))));

        EmployeeEntity after = employees.findById(5).orElseThrow();
        assertThat(after.getVersion()).isEqualTo(before + 5);
        assertThat(after.getSalary()).isEqualByComparingTo("62000");
    }

    @Test
    void pendingEntityChangesAreFlushedBeforeTheContextIsCleared() {
        new TransactionTemplate(transactionManager).executeWithoutResult(tx -> {
            products.findById(4L).orElseThrow().setCategory("Database book");
            employees.updateEmail(1, "alice@example.com");                  // clears the persistence context
        });

        assertThat(jdbc.queryForObject("SELECT category FROM product WHERE id = 4", String.class))
                .isEqualTo("Database book");
    }

    @Test
    void categoryDeleteCountsOnlyProductsThatWereStillActive() {
        // both seeded Electronics products are already soft-deleted
        assertThat(products.softDeleteByCategory("Electronics")).isZero();
    }
}
