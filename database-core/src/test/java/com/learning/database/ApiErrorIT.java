package com.learning.database;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Client errors reach the caller as 4xx problem details, not as a 500. */
@SpringBootTest
@Testcontainers
class ApiErrorIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:19beta3");

    MockMvc mvc;

    @BeforeEach
    void setUp(@Autowired WebApplicationContext context) {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void savingAnOutdatedVersionIsAConflict() throws Exception {
        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content("""
                        {"id": 2, "name": "Effective Java", "price": 1.00, "version": -1}"""))
                .andExpect(status().isConflict());
    }

    @Test
    void duplicateNameIsAConflict() throws Exception {
        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Effective Java", "price": 1.00}"""))
                .andExpect(status().isConflict());
    }

    @Test
    void unknownIdIsNotFoundAndUnknownIsolationLevelIsABadRequest() throws Exception {
        mvc.perform(post("/api/relationships/students/999/courses/1")).andExpect(status().isNotFound());
        mvc.perform(get("/api/transactions/isolation/none")).andExpect(status().isBadRequest());
    }

    @Test
    void everyIsolationLevelReportsHowManyRowsItRead() throws Exception {
        for (String level : new String[]{"read-uncommitted", "read-committed", "repeatable-read", "serializable"}) {
            mvc.perform(get("/api/transactions/isolation/" + level))
                    .andExpect(jsonPath("$.employeesRead").value(10));
        }
    }
}
