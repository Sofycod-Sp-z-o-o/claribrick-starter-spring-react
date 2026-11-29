package com.sofycod.starter;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sofycod.starter.domain.Role;
import com.sofycod.starter.service.UserService;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;

class AuthTest extends IntegrationTest {

  private static final String EMAIL = "person@example.com";
  private static final String PASSWORD = "pw-" + java.util.UUID.randomUUID();
  private final ObjectMapper json = new ObjectMapper();

  @Autowired private UserService users;

  @BeforeEach
  void createUser() {
    users.create(EMAIL, PASSWORD, Role.USER);
  }

  private ResponseEntity<String> login(String email, String password) {
    return TestSupport.post(
        http, "/api/auth/login", Map.of("email", email, "password", password), null);
  }

  @Test
  void loginWithTheRightPasswordReturnsTheUserAndASafeCookie() throws Exception {
    ResponseEntity<String> response = login(EMAIL, PASSWORD);

    assertThat(response.getStatusCode().value()).isEqualTo(200);
    JsonNode user = json.readTree(response.getBody()).get("user");
    assertThat(user.get("email").asText()).isEqualTo(EMAIL);
    assertThat(user.get("role").asText()).isEqualTo("user");
    assertThat(user.get("id").asText()).isNotBlank();
    String cookie = response.getHeaders().getFirst(HttpHeaders.SET_COOKIE);
    assertThat(cookie).startsWith("starter_session=");
    assertThat(cookie).contains("HttpOnly").contains("Secure").contains("SameSite=Lax");
    // Neither the password nor its hash is in the answer.
    assertThat(response.getBody()).doesNotContain(PASSWORD).doesNotContain("argon2");
  }

  @Test
  void theSessionIsStoredInTheDatabaseAndEndsAfterEightHoursOfInactivity() {
    ResponseEntity<String> response = login(EMAIL, PASSWORD);

    assertThat(
            TestSupport.is(
                TestSupport.get(http, "/api/auth/session", TestSupport.sessionCookie(response)),
                200))
        .isTrue();
    Integer rows = jdbc.queryForObject("select count(*) from spring_session", Integer.class);
    Integer interval =
        jdbc.queryForObject("select max(max_inactive_interval) from spring_session", Integer.class);
    assertThat(rows).isEqualTo(1);
    assertThat(interval).isEqualTo(8 * 3600);
  }

  @Test
  void aWrongPasswordIsRefusedAsProblemJson() throws Exception {
    ResponseEntity<String> response = login(EMAIL, "not-the-password");

    assertProblem(response, 401, "invalid_credentials");
    assertThat(response.getBody()).doesNotContain("not-the-password");
  }

  @Test
  void anUnknownEmailLooksTheSameAsAWrongPassword() throws Exception {
    assertProblem(login("nobody@example.com", PASSWORD), 401, "invalid_credentials");
  }

  @Test
  void aMalformedRequestIsA400Problem() throws Exception {
    ResponseEntity<String> response =
        TestSupport.post(
            http, "/api/auth/login", Map.of("email", "not-an-email", "password", "x"), null);

    assertProblem(response, 400, "invalid_request");
  }

  @Test
  void theSessionEndpointNeedsASession() throws Exception {
    assertProblem(TestSupport.get(http, "/api/auth/session", null), 401, "unauthenticated");
  }

  @Test
  void aRequestWithoutASessionDoesNotCreateOne() {
    TestSupport.get(http, "/api/auth/session", null);
    TestSupport.get(http, "/api/admin/ping", null);

    Integer rows = jdbc.queryForObject("select count(*) from spring_session", Integer.class);
    assertThat(rows).isZero();
  }

  @Test
  void logoutEndsTheSession() {
    String cookie = TestSupport.sessionCookie(login(EMAIL, PASSWORD));

    ResponseEntity<String> out = TestSupport.post(http, "/api/auth/logout", null, cookie);

    assertThat(out.getStatusCode().value()).isEqualTo(204);
    assertThat(TestSupport.get(http, "/api/auth/session", cookie).getStatusCode().value())
        .isEqualTo(401);
  }

  @Test
  void logoutWithoutASessionIsStill204() {
    assertThat(TestSupport.post(http, "/api/auth/logout", null, null).getStatusCode().value())
        .isEqualTo(204);
  }

  @Test
  void anExpiredSessionIsRefused() throws Exception {
    String cookie = TestSupport.sessionCookie(login(EMAIL, PASSWORD));
    assertThat(TestSupport.get(http, "/api/auth/session", cookie).getStatusCode().value())
        .isEqualTo(200);

    // Eight hours of inactivity later: the session's expiry time is in the past.
    jdbc.update(
        "update spring_session set last_access_time = last_access_time - ?, expiry_time = expiry_time - ?",
        9 * 3600 * 1000L,
        9 * 3600 * 1000L);

    assertProblem(TestSupport.get(http, "/api/auth/session", cookie), 401, "unauthenticated");
  }

  @Test
  void repeatedFailedLoginsFromOneAddressAreLimited() throws Exception {
    for (int i = 0; i < 5; i++) {
      assertProblem(login(EMAIL, "wrong-" + i), 401, "invalid_credentials");
    }

    ResponseEntity<String> blocked = login(EMAIL, PASSWORD);

    assertProblem(blocked, 429, "too_many_attempts");
    assertThat(blocked.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isNotBlank();
  }

  private void assertProblem(ResponseEntity<String> response, int status, String code)
      throws Exception {
    assertThat(response.getStatusCode().value()).isEqualTo(status);
    assertThat(response.getHeaders().getContentType().toString())
        .startsWith("application/problem+json");
    JsonNode body = json.readTree(response.getBody());
    assertThat(body.get("status").asInt()).isEqualTo(status);
    assertThat(body.get("code").asText()).isEqualTo(code);
    assertThat(body.get("type").asText()).isNotBlank();
    assertThat(body.get("title").asText()).isNotBlank();
    assertThat(body.get("detail").asText()).isNotBlank();
  }
}
