package com.learning.graph;

import com.learning.graph.service.SocialGraphService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Runs the Flyway migrations (CREATE PROPERTY GRAPH) and real GRAPH_TABLE / MATCH queries.
 * SQL/PGQ only exists in the PostgreSQL 19 betas up to 19beta3: it was reverted in 19beta4
 * (Sep 2026) and will not ship in PostgreSQL 19, so the image is pinned to the same beta as
 * docker-compose.yml.
 */
@SpringBootTest
@Testcontainers
class SocialGraphIT {

    // 19beta3 on purpose: 19beta4 dropped SQL/PGQ (CREATE PROPERTY GRAPH / GRAPH_TABLE).
    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:19beta3");

    @Autowired
    SocialGraphService social;

    @Test
    void matchListsEveryPersonVertex() {
        assertThat(social.listPersons()).containsExactly("Alice", "Bob", "Carol", "Dan", "Eve", "Frank");
    }

    @Test
    void undirectedEdgePatternMatchesBothDirections() {
        // Alice -> Bob, Alice -> Carol, Bob -> Alice, Frank -> Alice
        assertThat(social.connections("Alice")).containsExactly("Bob", "Carol", "Frank");
    }

    @Test
    void twoHopPatternDropsTheWayBackToTheStart() {
        assertThat(social.friendsOfFriends("Alice")).extracting("via", "c").containsExactly(
                tuple("Carol", "Bob"), tuple("Bob", "Carol"), tuple("Carol", "Dan"));
    }

    @Test
    void reachableReportsTheShortestDistance() {
        assertThat(social.reachable("Alice", 4)).extracting("name", "depth").containsExactly(
                tuple("Bob", 1), tuple("Carol", 1), tuple("Alice", 2), tuple("Dan", 2),
                tuple("Eve", 3), tuple("Frank", 4));
    }

    @Test
    @Timeout(value = 20, unit = TimeUnit.SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void reachableStaysCheapHoweverDeepTheCallerAsks() {
        // The graph has cycles: with UNION ALL the number of paths grew exponentially with maxDepth
        assertThat(social.reachable("Alice", 1_000_000)).hasSize(6);
    }
}
