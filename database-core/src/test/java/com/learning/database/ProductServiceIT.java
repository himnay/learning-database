package com.learning.database;

import com.learning.database.employee.controller.EmployeeController;
import com.learning.database.employee.entity.EmployeeEntity;
import com.learning.database.product.entity.ProductEntity;
import com.learning.database.product.repository.ProductRepository;
import com.learning.database.product.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.ScrollPosition;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Searching, paging and soft delete. Every test runs in a transaction that is rolled back. */
@SpringBootTest
@Testcontainers
@Transactional
class ProductServiceIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:19beta3");

    @Autowired
    ProductService products;

    @Autowired
    ProductRepository productRepository;

    @Autowired
    EmployeeController employees;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    WebApplicationContext webApplicationContext;

    @Test
    void filterSwitchesBetweenActiveAndDeletedRows() {
        assertThat(products.findActiveProducts()).extracting(ProductEntity::getName)
                .containsExactlyInAnyOrder("Spring Boot in Action", "Effective Java", "PostgreSQL Guide");
        assertThat(products.findDeletedProducts()).extracting(ProductEntity::getName)
                .containsExactlyInAnyOrder("Discontinued Widget", "Old Keyboard");
    }

    @Test
    void categorySliceHidesDeletedProducts() {
        assertThat(products.getProductsByCategory("Electronics", 0, 10)).isEmpty();
        assertThat(products.getProductsByCategory("Book", 0, 10)).hasSize(3);
    }

    @Test
    void searchTreatsLikeWildcardsAsPlainText() {
        jdbc.update("INSERT INTO product (name, price) VALUES ('Sale 50% off', 5)");

        assertThat(products.searchProducts(null, null, null, "%")).extracting(ProductEntity::getName)
                .containsExactly("Sale 50% off");
        assertThat(products.searchProducts(null, null, null, "_")).isEmpty();
        assertThat(products.searchProducts("Book", new BigDecimal("41"), null, "SPRING")).hasSize(1);
    }

    @Test
    void upsertBringsADeletedProductBack() throws Exception {
        productRepository.upsertProduct("Old Keyboard", new BigDecimal("30.00"), "Electronics");
        MockMvcBuilders.webAppContextSetup(webApplicationContext).build()
                .perform(post("/api/jdbc/products/batch-upsert").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                [{"name": "Discontinued Widget", "price": 12.50, "category": "Electronics"}]"""))
                .andExpect(status().isOk());

        assertThat(products.findActiveProducts()).extracting(ProductEntity::getName)
                .contains("Old Keyboard", "Discontinued Widget");
    }

    @Test
    void pagesNeverRepeatARowWhenTheSortValueIsTheSame() {
        jdbc.update("INSERT INTO product (name, price) SELECT 'Same price ' || g, 7 FROM generate_series(1, 200) g");
        jdbc.update("""
                INSERT INTO employees (first_name, last_name, salary)
                SELECT 'Same', 'Salary ' || g, 1000 FROM generate_series(1, 200) g""");

        assertThat(IntStream.range(0, 29).boxed()
                .flatMap(page -> products.getActiveProductsPage(page, 7).stream()).map(ProductEntity::getId))
                .hasSize(203).doesNotHaveDuplicates();
        assertThat(IntStream.range(0, 21).boxed()
                .flatMap(window -> products.getProductsWindowOffset(window == 0
                        ? ScrollPosition.offset() : ScrollPosition.offset(window * 10L - 1)).stream())
                .map(ProductEntity::getId))
                .hasSize(203).doesNotHaveDuplicates();
        assertThat(IntStream.range(0, 30).boxed()
                .flatMap(page -> employees.page(page, 7).stream()).map(EmployeeEntity::getEmpId))
                .hasSize(210).doesNotHaveDuplicates();
    }
}
