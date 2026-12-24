package com.learning.database;

import com.learning.database.relationship.controller.RelationshipController;
import com.learning.database.relationship.dto.EnrollmentCount;
import com.learning.database.relationship.entity.UserEntity;
import jakarta.persistence.EntityManager;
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

/** Association mappings. Every test runs in a transaction that is rolled back. */
@SpringBootTest
@Testcontainers
@Transactional
class RelationshipIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:19beta3");

    @Autowired
    RelationshipController relationships;

    @Autowired
    EntityManager entityManager;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void userWithoutAnAddressIsStillListed() {
        jdbc.update("INSERT INTO jpa_user (name, email) VALUES ('Harry Newman', 'harry@example.com')");

        assertThat(relationships.usersWithAddress()).extracting(UserEntity::getName)
                .containsExactlyInAnyOrder("Alice Smith", "Bob Jones", "Harry Newman");
    }

    @Test
    void enrollingInsertsOneRowAndLeavesTheOthersAlone() {
        String existingRows = "SELECT ctid::text FROM jpa_student_course WHERE student_id = 1 AND course_id IN (1, 2)";
        var before = jdbc.queryForList(existingRows, String.class);

        relationships.enroll(1L, 3L);
        entityManager.flush();

        // ctid is a row's physical position: it changes when a row is deleted and inserted again
        assertThat(jdbc.queryForList(existingRows, String.class)).isEqualTo(before);
        assertThat(relationships.studentWithCourses(1L).getCourses()).hasSize(3);
    }

    @Test
    void coursesThatShareATitleAreCountedSeparately() {
        jdbc.update("INSERT INTO jpa_course (title) VALUES ('Microservices')");

        assertThat(relationships.enrollments()).filteredOn(c -> c.title().equals("Microservices"))
                .extracting(EnrollmentCount::students).containsExactly(2, 0);
    }
}
