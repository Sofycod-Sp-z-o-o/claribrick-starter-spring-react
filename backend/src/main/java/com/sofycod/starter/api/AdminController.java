package com.sofycod.starter.api;

import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** An example of a route that needs a role: only an admin may call it (anybody else gets 403). */
@RestController
public class AdminController {

  @GetMapping("/api/admin/ping")
  @PreAuthorize("hasRole('ADMIN')")
  Map<String, String> ping() {
    return Map.of("status", "ok");
  }
}
