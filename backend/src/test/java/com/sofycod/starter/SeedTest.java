package com.sofycod.starter;

import static org.assertj.core.api.Assertions.assertThat;

import com.sofycod.starter.service.SeedService;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class SeedTest extends IntegrationTest {

  @Autowired private SeedService seed;

  @Test
  void seedCreatesOneAdministratorWhoCanSignInAndOnlyTheHashIsStored() {
    Optional<String> password = seed.createAdmin();

    assertThat(password).isPresent();
    assertThat(password.get()).hasSize(20);
    var response =
        TestSupport.post(
            http,
            "/api/auth/login",
            Map.of("email", "admin@example.com", "password", password.get()),
            null);
    assertThat(response.getStatusCode().value()).isEqualTo(200);
    assertThat(response.getBody()).contains("\"role\":\"admin\"");
    String stored = jdbc.queryForObject("select password_hash from users", String.class);
    assertThat(stored).startsWith("$argon2id$").doesNotContain(password.get());
  }

  @Test
  void seedDoesNothingWhenAnAdministratorExists() {
    seed.createAdmin();

    assertThat(seed.createAdmin()).isEmpty();
    assertThat(jdbc.queryForObject("select count(*) from users", Integer.class)).isEqualTo(1);
  }
}
