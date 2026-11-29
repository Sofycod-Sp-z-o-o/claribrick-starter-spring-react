package com.sofycod.starter.domain;

import java.io.Serializable;

/**
 * The signed-in user as it is kept in the server-side session (serialized into the session table).
 *
 * @param id the user id
 * @param email the e-mail
 * @param role the role value ("admin" or "user")
 */
public record AuthUser(String id, String email, String role) implements Serializable {

  private static final long serialVersionUID = 1L;
}
