package util;

import org.mindrot.jbcrypt.BCrypt;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * Utility methods for secure BCrypt password hashing and verification.
 */
public final class PasswordUtil {

    private static final int BCRYPT_WORK_FACTOR = 12;
    private static final int MAX_BCRYPT_BYTES = 72;

    private PasswordUtil() {
        // Utility class; prevent instantiation.
    }

    /**
     * Hashes a plain-text password using BCrypt with a freshly generated salt.
     *
     * @param plainPassword character array containing the raw password
     * @return BCrypt password hash string
     * @throws IllegalArgumentException if the password is null, empty, or exceeds 72 UTF-8 bytes
     */
    public static String hashPassword(char[] plainPassword) {
        if (plainPassword == null || plainPassword.length == 0) {
            throw new IllegalArgumentException("Password must not be empty.");
        }
        String raw = new String(plainPassword);
        if (raw.getBytes(StandardCharsets.UTF_8).length > MAX_BCRYPT_BYTES) {
            throw new IllegalArgumentException("Password must not exceed 72 bytes.");
        }
        return BCrypt.hashpw(raw, BCrypt.gensalt(BCRYPT_WORK_FACTOR));
    }

    /**
     * Verifies a plain-text password against a stored BCrypt hash.
     *
     * @param plainPassword character array containing the candidate password
     * @param storedHash    BCrypt hash stored in the database
     * @return {@code true} if the password matches the stored hash; {@code false} otherwise
     */
    public static boolean verifyPassword(char[] plainPassword, String storedHash) {
        if (plainPassword == null || plainPassword.length == 0
                || storedHash == null || storedHash.isBlank()) {
            return false;
        }
        String raw = new String(plainPassword);
        if (raw.getBytes(StandardCharsets.UTF_8).length > MAX_BCRYPT_BYTES) {
            return false;
        }
        try {
            return BCrypt.checkpw(raw, storedHash);
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    /**
     * Overwrites sensitive character arrays in memory after use.
     *
     * @param buffers character arrays to clear
     */
    public static void clearChars(char[]... buffers) {
        if (buffers == null) {
            return;
        }
        for (char[] buffer : buffers) {
            if (buffer != null) {
                Arrays.fill(buffer, '\0');
            }
        }
    }
}
