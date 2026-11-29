package com.sofycod.starter.api;

import com.sofycod.starter.config.AppProperties;
import com.sofycod.starter.domain.AuthUser;
import com.sofycod.starter.domain.Role;
import com.sofycod.starter.service.ClientAddress;
import com.sofycod.starter.service.RateLimitService;
import com.sofycod.starter.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** POST /api/auth/login, POST /api/auth/logout, GET /api/auth/session (docs/api-contract.yaml). */
@RestController
public class AuthController {

  /** The body of the sign-in request. */
  public record LoginRequest(
      @NotBlank @Size(max = 254) @Pattern(regexp = "^[^@\\s]+@[^@\\s]+$") String email,
      @NotBlank @Size(max = 1024) String password) {}

  /** The signed-in user as the API shows it. */
  public record UserOut(String id, String email, String role) {}

  /** The answer of sign-in and of the session check. */
  public record SessionOut(UserOut user) {}

  private static final Logger LOG = LoggerFactory.getLogger(AuthController.class);

  private final UserService users;
  private final RateLimitService limiter;
  private final AppProperties props;
  private final SecurityContextRepository contextRepository =
      new HttpSessionSecurityContextRepository();

  public AuthController(UserService users, RateLimitService limiter, AppProperties props) {
    this.users = users;
    this.limiter = limiter;
    this.props = props;
  }

  @PostMapping("/api/auth/login")
  SessionOut login(
      @Valid @RequestBody LoginRequest body,
      HttpServletRequest request,
      HttpServletResponse response) {
    String address = ClientAddress.of(request, props.trustedProxyCount());
    limiter.check(address);
    AuthUser user =
        users
            .authenticate(body.email(), body.password())
            .orElseThrow(
                () -> {
                  limiter.recordFailure(address);
                  LOG.info("sign-in failed");
                  return new ProblemException(
                      401,
                      "Invalid credentials",
                      "invalid_credentials",
                      "The e-mail or the password is wrong.");
                });
    limiter.reset(address);
    startSession(user, request, response);
    LOG.atInfo().addKeyValue("userId", user.id()).log("signed in");
    return session(user);
  }

  @PostMapping("/api/auth/logout")
  ResponseEntity<Void> logout(HttpServletRequest request) {
    HttpSession session = request.getSession(false);
    if (session != null) {
      session.invalidate();
    }
    SecurityContextHolder.clearContext();
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/api/auth/session")
  SessionOut session(Authentication authentication) {
    return session((AuthUser) authentication.getPrincipal());
  }

  private void startSession(
      AuthUser user, HttpServletRequest request, HttpServletResponse response) {
    // A new session id at every sign-in, so an id set before sign-in is useless.
    if (request.getSession(false) != null) {
      request.changeSessionId();
    } else {
      request.getSession(true);
    }
    Authentication authentication =
        UsernamePasswordAuthenticationToken.authenticated(
            user,
            null,
            List.of(new SimpleGrantedAuthority(Role.fromValue(user.role()).authority())));
    SecurityContext context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(authentication);
    SecurityContextHolder.setContext(context);
    contextRepository.saveContext(context, request, response);
  }

  private static SessionOut session(AuthUser user) {
    return new SessionOut(new UserOut(user.id(), user.email(), user.role()));
  }
}
