package com.sofycod.starter;

import com.sofycod.starter.service.RateLimitService;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Base of the integration tests: the real application on a random port against a real PostgreSQL.
 * By default the database is a Testcontainers container (Docker is needed); when TEST_DATABASE_URL
 * is set (CI uses a PostgreSQL service) that database is used instead. Every test starts with empty
 * users and sessions.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class IntegrationTest {

  private static PostgreSQLContainer<?> container;

  @Autowired protected TestRestTemplate http;
  @Autowired protected JdbcTemplate jdbc;
  @Autowired private RateLimitService limiter;

  @DynamicPropertySource
  static void database(DynamicPropertyRegistry registry) {
    String url = System.getenv("TEST_DATABASE_URL");
    if (url != null && !url.isBlank()) {
      registry.add("spring.datasource.url", () -> url);
      registry.add(
          "spring.datasource.username",
          () -> System.getenv().getOrDefault("TEST_DATABASE_USER", "starter"));
      registry.add(
          "spring.datasource.password",
          () -> System.getenv().getOrDefault("TEST_DATABASE_PASSWORD", "starter"));
      return;
    }
    synchronized (IntegrationTest.class) {
      if (container == null) {
        container = new PostgreSQLContainer<>("postgres:16-alpine");
        container.start();
      }
    }
    registry.add("spring.datasource.url", container::getJdbcUrl);
    registry.add("spring.datasource.username", container::getUsername);
    registry.add("spring.datasource.password", container::getPassword);
  }

  @BeforeEach
  void cleanState() {
    jdbc.update("delete from spring_session");
    jdbc.update("delete from users");
    limiter.clear();
  }
}
