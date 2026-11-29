package com.sofycod.starter.api;

import com.sofycod.starter.service.HealthService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** GET /api/health (docs/api-contract.yaml). */
@RestController
public class HealthController {

  private final HealthService health;

  public HealthController(HealthService health) {
    this.health = health;
  }

  @GetMapping("/api/health")
  HealthService.Report health() {
    return health.report();
  }
}
