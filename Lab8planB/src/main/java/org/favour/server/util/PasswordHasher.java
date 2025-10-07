package org.favour.server.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

public class PasswordHasher {

    private static final Logger logger = Logger.getLogger(PasswordHasher.class.getName());

    // IMPORTANT: For production, use a library like BCrypt or Argon2, NOT SHA-256 directly for passwords.
    // This is a basic example for functionality, not security.
    public static String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            logger.log(Level.SEVERE, "SHA-256 algorithm not found!", e);
            throw new RuntimeException("Error hashing password", e);
        }
    }

    public static boolean checkPassword(String plainPassword, String hashedPassword) {
        return Objects.equals(hashPassword(plainPassword), hashedPassword);
    }
}