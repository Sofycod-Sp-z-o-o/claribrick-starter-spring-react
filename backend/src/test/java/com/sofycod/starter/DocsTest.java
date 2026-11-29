package com.sofycod.starter;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

class DocsTest extends IntegrationTest {

  @Test
  void theInteractiveDocsAreAvailableOutsideProduction() {
    ResponseEntity<String> spec = TestSupport.get(http, "/api/openapi", null);

    assertThat(spec.getStatusCode().value()).isEqualTo(200);
    assertThat(spec.getBody()).contains("/api/health").contains("/api/auth/login");
    assertThat(TestSupport.get(http, "/api/docs", null).getStatusCode().is4xxClientError())
        .isFalse();
  }
}
