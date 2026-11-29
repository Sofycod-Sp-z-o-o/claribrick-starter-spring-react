package com.sofycod.starter.service;

import com.sofycod.starter.config.AppProperties;
import com.sofycod.starter.domain.Role;
import com.sofycod.starter.repository.UserRepository;
import java.security.SecureRandom;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Creates the first administrator. The generated password is returned once and stored only as a
 * hash.
 */
@Service
public class SeedService {

  private static final String ALPHABET =
      "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  private static final int PASSWORD_LENGTH = 20;

  private final AppProperties props;
  private final UserService users;
  private final UserRepository repository;
  private final SecureRandom random = new SecureRandom();

  public SeedService(AppProperties props, UserService users, UserRepository repository) {
    this.props = props;
    this.users = users;
    this.repository = repository;
  }

  /**
   * The password of the administrator that was created, or empty when an administrator already
   * exists.
   */
  public Optional<String> createAdmin() {
    String email = props.seedAdminEmail();
    if (repository.existsByRole(Role.ADMIN.value()) || users.emailTaken(email)) {
      return Optional.empty();
    }
    String password = generatePassword();
    users.create(email, password, Role.ADMIN);
    return Optional.of(password);
  }

  private String generatePassword() {
    StringBuilder password = new StringBuilder();
    for (int i = 0; i < PASSWORD_LENGTH; i++) {
      password.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
    }
    return password.toString();
  }
}
