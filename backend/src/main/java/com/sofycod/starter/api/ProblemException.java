package com.sofycod.starter.api;

import java.util.Map;

/** Throw this from a service or a route to answer with a problem+json body. */
public class ProblemException extends RuntimeException {

  private final transient Problem problem;
  private final transient Map<String, String> headers;

  public ProblemException(int status, String title, String code, String detail) {
    this(status, title, code, detail, Map.of());
  }

  public ProblemException(
      int status, String title, String code, String detail, Map<String, String> headers) {
    super(code);
    this.problem = Problem.of(status, title, code, detail);
    this.headers = headers;
  }

  public Problem problem() {
    return problem;
  }

  public Map<String, String> headers() {
    return headers;
  }
}
