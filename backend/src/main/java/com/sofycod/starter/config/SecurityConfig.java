package com.sofycod.starter.config;

import com.sofycod.starter.api.Problem;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.savedrequest.NullRequestCache;

/**
 * Who may call what. The API is closed except health, sign-in, sign-out and the API docs;
 * everything outside /api is the static frontend. Sessions are server-side (Spring Session JDBC); a
 * missing or expired session is 401 and a missing role is 403, both as problem+json.
 *
 * <p>CSRF tokens are off: the API takes only JSON, the session cookie is SameSite=Lax, and the
 * sign-in route must answer a plain POST from a script (docs/api-contract.yaml).
 */
@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableMethodSecurity
public class SecurityConfig {

  @Bean
  SecurityFilterChain filterChain(HttpSecurity http, ProblemWriter writer) throws Exception {
    http.csrf(AbstractHttpConfigurer::disable)
        .httpBasic(AbstractHttpConfigurer::disable)
        .formLogin(AbstractHttpConfigurer::disable)
        .logout(AbstractHttpConfigurer::disable)
        .requestCache(cache -> cache.requestCache(new NullRequestCache()))
        .authorizeHttpRequests(
            auth ->
                auth.requestMatchers(
                        "/api/health",
                        "/api/auth/login",
                        "/api/auth/logout",
                        "/api/docs",
                        "/api/docs/**",
                        "/api/openapi",
                        "/api/openapi/**",
                        "/api/swagger-ui/**",
                        "/swagger-ui/**",
                        "/swagger-ui.html")
                    .permitAll()
                    .requestMatchers("/api/**")
                    .authenticated()
                    .anyRequest()
                    .permitAll())
        .exceptionHandling(
            handling ->
                handling
                    .authenticationEntryPoint(
                        (request, response, e) ->
                            writer.write(
                                response,
                                Problem.of(
                                    401,
                                    "Not signed in",
                                    "unauthenticated",
                                    "Sign in to use this endpoint.")))
                    .accessDeniedHandler(
                        (request, response, e) ->
                            writer.write(
                                response,
                                Problem.of(
                                    403,
                                    "Forbidden",
                                    "forbidden",
                                    "Your role does not allow this."))));
    return http.build();
  }
}
