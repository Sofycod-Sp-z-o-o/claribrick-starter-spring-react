package com.sofycod.starter.domain;

/** The two roles of the starter. The stored and the API value is the lower-case name. */
public enum Role {
  ADMIN("admin"),
  USER("user");

  private final String value;

  Role(String value) {
    this.value = value;
  }

  public String value() {
    return value;
  }

  public String authority() {
    return "ROLE_" + name();
  }

  public static Role fromValue(String value) {
    for (Role role : values()) {
      if (role.value.equals(value)) {
        return role;
      }
    }
    throw new IllegalArgumentException("unknown role");
  }
}
