package com.mlconf.core.domain.team;

public interface PasswordHasher {

    String hash(String password);

    boolean matches(String password, String hash);
}
