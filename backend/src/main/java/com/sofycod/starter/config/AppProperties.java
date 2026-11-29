package com.sofycod.starter.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the application itself (the {@code app.*} keys of application.yml).
 *
 * @param loginMaxFailures failed sign-ins from one address allowed inside the window
 * @param loginWindowSeconds length of that window
 * @param trustedProxyCount proxies in front of the backend whose X-Forwarded-For entry is trusted
 * @param staticDir folder with the built frontend that is served next to /api
 * @param seedAdminEmail e-mail of the administrator the seed command creates
 * @param task one-off task to run instead of serving: "migrate" or "seed" (empty = serve)
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
    int loginMaxFailures,
    int loginWindowSeconds,
    int trustedProxyCount,
    String staticDir,
    String seedAdminEmail,
    String task) {}
