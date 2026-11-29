package com.sofycod.starter;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sofycod.starter.domain.Role;
import com.sofycod.starter.service.UserService;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;

class RoleTest extends IntegrationTest {

  @Autowired private UserService users;

  private String signIn(String email, Role role) {
    users.create(email, "a-long-test-passphrase", role);
    return TestSupport.sessionCookie(
        TestSupport.post(
            http,
            "/api/auth/login",
            Map.of("email", email, "password", "a-long-test-passphrase"),
            null));
  }

  @Test
  void anAdminMayCallAnAdminEndpoint() {
    String cookie = signIn("admin@example.com", Role.ADMIN);

    assertThat(TestSupport.get(http, "/api/admin/ping", cookie).getStatusCode().value())
        .isEqualTo(200);
  }

  @Test
  void aUserWithoutTheRoleGets403() throws Exception {
    String cookie = signIn("user@example.com", Role.USER);

    ResponseEntity<String> response = TestSupport.get(http, "/api/admin/ping", cookie);

    assertThat(response.getStatusCode().value()).isEqualTo(403);
    assertThat(response.getHeaders().getContentType().toString())
        .startsWith("application/problem+json");
    assertThat(new ObjectMapper().readTree(response.getBody()).get("code").asText())
        .isEqualTo("forbidden");
  }

  @Test
  void aVisitorWithoutASessionGets401NotAccess() {
    assertThat(TestSupport.get(http, "/api/admin/ping", null).getStatusCode().value())
        .isEqualTo(401);
  }
}
