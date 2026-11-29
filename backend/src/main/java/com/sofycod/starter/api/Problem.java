package com.sofycod.starter.api;

/**
 * The body of every error: application/problem+json {type, title, status, code, detail}.
 *
 * @param type a URI that names the kind of problem
 * @param title a short, fixed summary
 * @param status the HTTP status
 * @param code a stable machine-readable code (for example invalid_credentials)
 * @param detail a sentence for people; never a submitted value
 */
public record Problem(String type, String title, int status, String code, String detail) {

  public static final String MEDIA_TYPE = "application/problem+json";

  public static Problem of(int status, String title, String code, String detail) {
    return new Problem("urn:problem:" + code, title, status, code, detail);
  }
}
