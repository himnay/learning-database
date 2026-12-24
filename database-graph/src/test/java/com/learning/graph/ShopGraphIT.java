package com.learning.graph;

import com.learning.graph.service.ShopGraphService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/** The heterogeneous "myshop" graph: several vertex and edge types, shared labels, edge properties. */
@SpringBootTest
@Testcontainers
class ShopGraphIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:19beta3");

    @Autowired
    ShopGraphService shop;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void sharedPersonLabelReturnsCustomersAndEmployees() {
        assertThat(shop.allPersons()).containsExactly("Alice", "Bob", "Carol", "Dave", "Erin");
    }

    @Test
    void recommendationsFollowTwoWeightedHops() {
        assertThat(shop.recommendations("Wireless Headphones", 0.5))
                .extracting("rec_name").containsExactly("Laptop Stand", "Mechanical Keyboard");
        assertThat(shop.recommendations("Wireless Headphones", 0.8))
                .extracting("rec_name").containsExactly("Laptop Stand");
    }

    @Test
    @Transactional   // rolled back after the test
    void spendIsPerCustomerNotPerName() {
        jdbc.update("INSERT INTO graph.customers VALUES (4, 'Alice', 'Madrid')");   // a second Alice, no orders

        assertThat(shop.topCustomersBySpend()).extracting("name", "total_spend").containsExactly(
                tuple("Alice", new BigDecimal("219.60")),
                tuple("Carol", new BigDecimal("168.90")),
                tuple("Bob", new BigDecimal("49.90")),
                tuple("Alice", new BigDecimal("0")));
    }
}
