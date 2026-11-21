package com.acadence.bl.security;

public interface PasswordHasher {

    String hash(String password);

    boolean matches(String password, String storedHash);
}
