package com.sofycod.starter.api;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Turns every exception into application/problem+json. A response never carries a stack trace, a
 * submitted value or a database message; the cause of an unexpected failure is only logged.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

  private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

  @ExceptionHandler(ProblemException.class)
  ResponseEntity<Problem> problem(ProblemException e) {
    HttpHeaders headers = new HttpHeaders();
    e.headers().forEach(headers::add);
    return answer(e.problem(), headers);
  }

  @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
  ResponseEntity<Problem> invalidRequest(Exception e) {
    return answer(
        Problem.of(
            400, "Invalid request", "invalid_request", "The request body is missing or invalid."),
        new HttpHeaders());
  }

  @ExceptionHandler(NoResourceFoundException.class)
  ResponseEntity<Problem> notFound(NoResourceFoundException e) {
    return answer(
        Problem.of(404, "Not found", "not_found", "There is nothing at this address."),
        new HttpHeaders());
  }

  @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
  ResponseEntity<Problem> methodNotAllowed(HttpRequestMethodNotSupportedException e) {
    return answer(
        Problem.of(
            405, "Method not allowed", "method_not_allowed", "This method is not supported here."),
        new HttpHeaders());
  }

  @ExceptionHandler(AccessDeniedException.class)
  ResponseEntity<Problem> forbidden(AccessDeniedException e) {
    return answer(
        Problem.of(403, "Forbidden", "forbidden", "Your role does not allow this."),
        new HttpHeaders());
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<Problem> unexpected(Exception e) {
    LOG.error("unexpected error", e);
    return answer(
        Problem.of(500, "Internal error", "internal_error", "Something went wrong on our side."),
        new HttpHeaders());
  }

  private static ResponseEntity<Problem> answer(Problem problem, HttpHeaders headers) {
    return ResponseEntity.status(HttpStatus.valueOf(problem.status()))
        .headers(headers)
        .contentType(MediaType.parseMediaType(Problem.MEDIA_TYPE))
        .body(problem);
  }
}
