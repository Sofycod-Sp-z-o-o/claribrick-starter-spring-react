package com.sofycod.starter.service;

import com.sofycod.starter.domain.AuthUser;
import com.sofycod.starter.domain.Role;
import com.sofycod.starter.domain.User;
import com.sofycod.starter.repository.UserRepository;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Checks sign-in credentials and creates users. Plain passwords exist only inside these methods.
 */
@Service
public class UserService {

  private final UserRepository users;
  private final PasswordEncoder encoder;
  private final String dummyHash;

  public UserService(UserRepository users, PasswordEncoder encoder) {
    this.users = users;
    this.encoder = encoder;
    // Checked against when the e-mail is unknown, so a wrong e-mail and a wrong password take
    // equally long.
    this.dummyHash = encoder.encode("no-such-user");
  }

  /** The user for these credentials, or empty when the e-mail or the password is wrong. */
  @Transactional(readOnly = true)
  public Optional<AuthUser> authenticate(String email, String password) {
    Optional<User> user = users.findByEmailIgnoreCase(email.trim());
    if (user.isEmpty()) {
      encoder.matches(password, dummyHash);
      return Optional.empty();
    }
    if (!encoder.matches(password, user.get().getPasswordHash())) {
      return Optional.empty();
    }
    return Optional.of(toAuthUser(user.get()));
  }

  @Transactional
  public User create(String email, String password, Role role) {
    return users.save(new User(email.trim().toLowerCase(), encoder.encode(password), role));
  }

  @Transactional(readOnly = true)
  public boolean emailTaken(String email) {
    return users.findByEmailIgnoreCase(email.trim()).isPresent();
  }

  private static AuthUser toAuthUser(User user) {
    return new AuthUser(user.getId().toString(), user.getEmail(), user.getRole().value());
  }
}
