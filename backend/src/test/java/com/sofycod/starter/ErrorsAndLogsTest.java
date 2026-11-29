package com.sofycod.starter;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sofycod.starter.domain.Role;
import com.sofycod.starter.service.UserService;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.ResponseEntity;

@ExtendWith(OutputCaptureExtension.class)
class ErrorsAndLogsTest extends IntegrationTest {

  @Autowired private UserService users;

  @Test
  void anUnknownApiPathIsAProblemJson404ForASignedInUser() throws Exception {
    users.create("someone@example.com", "a-long-test-passphrase", Role.USER);
    String cookie =
        TestSupport.sessionCookie(
            TestSupport.post(
                http,
                "/api/auth/login",
                Map.of("email", "someone@example.com", "password", "a-long-test-passphrase"),
                null));

    ResponseEntity<String> response = TestSupport.get(http, "/api/nothing-here", cookie);

    assertThat(response.getStatusCode().value()).isEqualTo(404);
    assertThat(response.getHeaders().getContentType().toString())
        .startsWith("application/problem+json");
    assertThat(new ObjectMapper().readTree(response.getBody()).get("code").asText())
        .isEqualTo("not_found");
  }

  @Test
  void aWrongMethodIsAProblemJson405WithoutTheSubmittedValue() throws Exception {
    ResponseEntity<String> response =
        TestSupport.post(http, "/api/health", Map.of("password", "sekret-value"), null);

    assertThat(response.getStatusCode().value()).isEqualTo(405);
    assertThat(response.getHeaders().getContentType().toString())
        .startsWith("application/problem+json");
    assertThat(response.getBody()).doesNotContain("sekret-value");
  }

  @Test
  void everyRequestGetsAnIdThatIsInTheResponseAndInTheJsonLog(CapturedOutput output)
      throws Exception {
    ResponseEntity<String> response = TestSupport.get(http, "/api/health", null);
    String id = response.getHeaders().getFirst("X-Request-Id");

    assertThat(id).isNotBlank();
    String line =
        output
            .getAll()
            .lines()
            .filter(l -> l.contains(id) && l.contains("\"request\""))
            .findFirst()
            .orElseThrow(() -> new AssertionError("no log line for request " + id));
    JsonNode log = new ObjectMapper().readTree(line);
    assertThat(log.get("requestId").asText()).isEqualTo(id);
    assertThat(log.get("path").asText()).isEqualTo("/api/health");
    assertThat(log.get("status").asInt()).isEqualTo(200);
  }

  @Test
  void aClientSuppliedRequestIdIsKept() {
    org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
    headers.add("X-Request-Id", "test-id-123");
    ResponseEntity<String> response =
        http.exchange(
            "/api/health",
            org.springframework.http.HttpMethod.GET,
            new org.springframework.http.HttpEntity<>(headers),
            String.class);

    assertThat(response.getHeaders().getFirst("X-Request-Id")).isEqualTo("test-id-123");
  }

  @Test
  void springDoesNotInventALoggedPassword(
      @Autowired org.springframework.context.ApplicationContext context) {
    assertThat(
            context.getBeanNamesForType(
                org.springframework.security.core.userdetails.UserDetailsService.class))
        .isEmpty();
  }

  @Test
  void passwordsAndHashesAreNeverLogged(CapturedOutput output) {
    TestSupport.post(
        http,
        "/api/auth/login",
        Map.of("email", "someone@example.com", "password", "never-in-the-log-9876"),
        null);

    assertThat(output.getAll()).doesNotContain("never-in-the-log-9876").doesNotContain("argon2");
  }
}
