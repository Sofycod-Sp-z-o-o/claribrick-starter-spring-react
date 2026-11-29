package com.sofycod.starter;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

class HealthTest extends IntegrationTest {

  @Test
  void healthAnswers200WithStatusVersionDatabaseAndMigration() throws Exception {
    ResponseEntity<String> response = TestSupport.get(http, "/api/health", null);

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    JsonNode body = new ObjectMapper().readTree(response.getBody());
    assertThat(body.get("status").asText()).isEqualTo("ok");
    assertThat(body.get("version").asText()).isNotBlank();
    assertThat(body.get("database").asText()).isEqualTo("ok");
    assertThat(body.get("migration").asText()).isEqualTo("1");
  }
}
