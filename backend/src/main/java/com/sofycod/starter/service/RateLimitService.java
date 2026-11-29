package com.sofycod.starter.service;

import com.sofycod.starter.api.ProblemException;
import com.sofycod.starter.config.AppProperties;
import java.time.Clock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import org.springframework.stereotype.Service;

/**
 * Limits repeated failed sign-ins from one address: after {@code app.login-max-failures} failures
 * inside the window the answer is 429. In memory and per process; with several instances put a
 * shared limit in front.
 */
@Service
public class RateLimitService {

  private static final int MAX_TRACKED_ADDRESSES = 10_000;

  private final AppProperties props;
  private final Clock clock;
  private final Map<String, Deque<Long>> failures = new HashMap<>();

  public RateLimitService(AppProperties props, Clock clock) {
    this.props = props;
    this.clock = clock;
  }

  /** Throws 429 when this address has used up its failed attempts in the window. */
  public synchronized void check(String address) {
    long now = clock.millis();
    Deque<Long> recent = recent(address, now);
    if (recent.size() >= props.loginMaxFailures()) {
      long windowMillis = props.loginWindowSeconds() * 1000L;
      long retry = Math.max(1, (windowMillis - (now - recent.peekFirst()) + 999) / 1000);
      throw new ProblemException(
          429,
          "Too many attempts",
          "too_many_attempts",
          "Too many failed sign-in attempts. Try again later.",
          Map.of("Retry-After", Long.toString(retry)));
    }
  }

  public synchronized void recordFailure(String address) {
    long now = clock.millis();
    if (failures.size() >= MAX_TRACKED_ADDRESSES) {
      long windowMillis = props.loginWindowSeconds() * 1000L;
      failures
          .entrySet()
          .removeIf(
              (Entry<String, Deque<Long>> e) ->
                  e.getValue().isEmpty() || now - e.getValue().peekLast() > windowMillis);
    }
    recent(address, now).addLast(now);
  }

  public synchronized void reset(String address) {
    failures.remove(address);
  }

  /** Forgets every failure (used by tests). */
  public synchronized void clear() {
    failures.clear();
  }

  private Deque<Long> recent(String address, long now) {
    Deque<Long> queue = failures.computeIfAbsent(address, k -> new ArrayDeque<>());
    long windowMillis = props.loginWindowSeconds() * 1000L;
    while (!queue.isEmpty() && now - queue.peekFirst() > windowMillis) {
      queue.removeFirst();
    }
    return queue;
  }
}
