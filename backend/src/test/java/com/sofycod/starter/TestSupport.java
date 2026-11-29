package com.sofycod.starter;

import java.util.List;
import java.util.Map;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** Small helpers shared by the tests: send JSON, carry the session cookie by hand. */
final class TestSupport {

  private TestSupport() {}

  static ResponseEntity<String> post(
      TestRestTemplate http, String path, Map<String, String> body, String cookie) {
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    if (cookie != null) {
      headers.add(HttpHeaders.COOKIE, cookie);
    }
    String json =
        body == null
            ? ""
            : "{"
                + String.join(
                    ",",
                    body.entrySet().stream()
                        .map(e -> "\"" + e.getKey() + "\":\"" + e.getValue() + "\"")
                        .toList())
                + "}";
    return http.exchange(
        path,
        HttpMethod.POST,
        new org.springframework.http.HttpEntity<>(json, headers),
        String.class);
  }

  static ResponseEntity<String> get(TestRestTemplate http, String path, String cookie) {
    HttpHeaders headers = new HttpHeaders();
    if (cookie != null) {
      headers.add(HttpHeaders.COOKIE, cookie);
    }
    return http.exchange(
        path, HttpMethod.GET, new org.springframework.http.HttpEntity<>(headers), String.class);
  }

  /** "name=value" of the session cookie a response sets, to send back as the Cookie header. */
  static String sessionCookie(ResponseEntity<String> response) {
    List<String> cookies = response.getHeaders().get(HttpHeaders.SET_COOKIE);
    if (cookies == null || cookies.isEmpty()) {
      throw new AssertionError("no Set-Cookie header");
    }
    return cookies.get(0).split(";", 2)[0];
  }

  static boolean is(ResponseEntity<?> response, int status) {
    HttpStatusCode code = response.getStatusCode();
    return code.value() == status;
  }
}
