package com.sofycod.starter;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("production")
class DocsInProductionTest extends IntegrationTest {

  @Test
  void theInteractiveDocsAreNotServedInProduction() {
    assertThat(TestSupport.get(http, "/api/docs", null).getStatusCode().value()).isEqualTo(404);
    assertThat(TestSupport.get(http, "/api/openapi", null).getStatusCode().value()).isEqualTo(404);
  }
}
