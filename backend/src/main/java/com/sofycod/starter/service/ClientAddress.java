package com.sofycod.starter.service;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.List;

/** The address the sign-in limit counts. */
public final class ClientAddress {

  private ClientAddress() {}

  /**
   * The connection address, or - with {@code trustedProxies} proxies in front - the address the
   * last trusted proxy reports in X-Forwarded-For (entries a client could forge are ignored).
   */
  public static String of(HttpServletRequest request, int trustedProxies) {
    String header = request.getHeader("X-Forwarded-For");
    if (trustedProxies > 0 && header != null) {
      List<String> parts =
          Arrays.stream(header.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
      if (parts.size() >= trustedProxies) {
        return parts.get(parts.size() - trustedProxies);
      }
    }
    return request.getRemoteAddr();
  }
}
