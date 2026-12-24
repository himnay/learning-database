package com.learning.database;

import com.learning.database.product.converter.Priority;
import com.learning.database.product.entity.ProductEntity;
import com.learning.database.product.repository.ProductRepository;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

/** The Flyway migrations and the entity mappings must describe the same tables. */
@SpringBootTest
@Testcontainers
class SchemaIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:19beta3");

    @Autowired
    EntityManagerFactory entityManagerFactory;

    @Autowired
    ProductRepository products;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void everyEntityMatchesItsTable() throws Exception {
        // ddl-auto is none, so nothing else compares the mappings with the migrated schema
        entityManagerFactory.getSchemaManager().validate();
    }

    @Test
    @Transactional
    void priorityDefaultIsTheSpellingTheConverterSearchesFor() {
        // V10 made 'NORMAL' the column default, while PriorityConverter queries for 'normal' (fixed in V15)
        jdbc.update("INSERT INTO product (name, price) VALUES ('Raw SQL product', 1)");

        assertThat(products.findByPriority(Priority.NORMAL)).extracting(ProductEntity::getName)
                .contains("Raw SQL product");
    }

    @Test
    void interviewQuestion10HasExactlyOneAnswer() {
        assertThat(jdbc.queryForList("""
                SELECT restaurant FROM deliveries
                GROUP BY restaurant
                HAVING COUNT(*) >= 4 AND MIN(rating) >= 4
                """, String.class)).containsExactly("Sushi Star");
    }
}
