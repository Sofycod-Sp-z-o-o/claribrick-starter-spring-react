package com.sofycod.starter;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "app.static-dir=src/test/resources/static-test")
class StaticFrontendTest extends IntegrationTest {

  @Test
  void theBuiltFrontendIsServedAndUnknownPagesFallBackToIt() {
    for (String path : new String[] {"/", "/index.html", "/login", "/some/page"}) {
      ResponseEntity<String> response = TestSupport.get(http, path, null);
      assertThat(response.getStatusCode().value()).as(path).isEqualTo(200);
      assertThat(response.getBody()).as(path).contains("id=\"root\"");
    }
  }

  @Test
  void anUnknownApiPathIsNeverTheFrontend() {
    ResponseEntity<String> response = TestSupport.get(http, "/api/health/nope", null);

    assertThat(response.getBody()).doesNotContain("id=\"root\"");
  }
}
