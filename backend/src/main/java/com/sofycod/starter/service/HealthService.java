package com.sofycod.starter.service;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.info.BuildProperties;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/** The facts GET /api/health reports. */
@Service
public class HealthService {

  /** The report. */
  public record Report(String status, String version, String database, String migration) {}

  private static final Logger LOG = LoggerFactory.getLogger(HealthService.class);

  private final JdbcTemplate jdbc;
  private final String version;

  public HealthService(JdbcTemplate jdbc, ObjectProvider<BuildProperties> build) {
    this.jdbc = jdbc;
    // The version comes from the build (build-info.properties); "dev" when run without it (an IDE).
    BuildProperties properties = build.getIfAvailable();
    this.version = properties == null ? "dev" : properties.getVersion();
  }

  public Report report() {
    try {
      jdbc.queryForObject("select 1", Integer.class);
    } catch (RuntimeException e) {
      LOG.warn("database is down", e);
      return new Report("degraded", version, "down", "unknown");
    }
    return new Report("ok", version, "ok", currentMigration());
  }

  /**
   * The version of the last migration Flyway applied successfully ("none" before the first one).
   */
  private String currentMigration() {
    try {
      List<String> versions =
          jdbc.queryForList(
              "select version from flyway_schema_history where success and version is not null"
                  + " order by installed_rank desc limit 1",
              String.class);
      return versions.isEmpty() ? "none" : versions.get(0);
    } catch (RuntimeException e) {
      return "none";
    }
  }
}
