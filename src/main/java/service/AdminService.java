package service;

import dao.AdminDAO;
import model.Admin;
import util.PasswordUtil;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Service layer for administrator authentication and one-time initial setup.
 */
public class AdminService {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9._-]{3,50}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final AdminDAO adminDAO;

    public AdminService() {
        this(new AdminDAO());
    }

    public AdminService(AdminDAO adminDAO) {
        this.adminDAO = adminDAO;
    }

    /**
     * Checks whether any admin account already exists.
     *
     * @return {@code true} if at least one admin is registered
     * @throws SQLException if a database error occurs
     */
    public boolean hasAnyAdmin() throws SQLException {
        return adminDAO.hasAnyAdmin();
    }

    /**
     * Authenticates an admin with username and password.
     *
     * @param username entered username
     * @param password entered password characters
     * @return authenticated {@link Admin} if valid, or empty if invalid
     * @throws IllegalArgumentException if required inputs are blank
     * @throws SQLException             if a database error occurs
     */
    public Optional<Admin> login(String username, char[] password) throws SQLException {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Please enter your username.");
        }
        if (password == null || password.length == 0) {
            throw new IllegalArgumentException("Please enter your password.");
        }
        return adminDAO.authenticate(username.trim(), password);
    }

    /**
     * Performs the one-time creation of the initial administrator account.
     *
     * @param fullName        administrator full name
     * @param username        unique username (3-50 characters)
     * @param email           optional email address
     * @param password        plain-text password characters (hashed via BCrypt before persistence)
     * @param confirmPassword confirmation password characters
     * @return newly created {@link Admin} (without password hash)
     * @throws IllegalArgumentException if validation fails or an admin already exists
     * @throws SQLException             if a database error occurs
     */
    public Admin registerInitialAdmin(
            String fullName,
            String username,
            String email,
            char[] password,
            char[] confirmPassword
    ) throws SQLException {
        if (adminDAO.hasAnyAdmin()) {
            throw new IllegalStateException("Initial admin setup has already been completed.");
        }

        String cleanFullName = validateFullName(fullName);
        String cleanUsername = validateUsername(username);
        String cleanEmail = validateEmail(email);
        validatePasswords(password, confirmPassword);

        if (adminDAO.usernameExists(cleanUsername)) {
            throw new IllegalArgumentException("Username '" + cleanUsername + "' is already taken.");
        }
        if (cleanEmail != null && adminDAO.emailExists(cleanEmail)) {
            throw new IllegalArgumentException("Email '" + cleanEmail + "' is already registered.");
        }

        String passwordHash = PasswordUtil.hashPassword(password);
        Admin newAdmin = new Admin(cleanUsername, passwordHash, cleanFullName, cleanEmail);
        Admin created = adminDAO.createAdmin(newAdmin);
        created.setPasswordHash(null);
        return created;
    }

    private String validateFullName(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Full name is required.");
        }
        String trimmed = fullName.trim();
        if (trimmed.length() < 2 || trimmed.length() > 100) {
            throw new IllegalArgumentException("Full name must be between 2 and 100 characters.");
        }
        return trimmed;
    }

    private String validateUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username is required.");
        }
        String trimmed = username.trim();
        if (!USERNAME_PATTERN.matcher(trimmed).matches()) {
            throw new IllegalArgumentException(
                    "Username must be 3-50 characters and contain only letters, digits, '.', '_', or '-'."
            );
        }
        return trimmed;
    }

    private String validateEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        String trimmed = email.trim();
        if (trimmed.length() > 100 || !EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }
        return trimmed;
    }

    private void validatePasswords(char[] password, char[] confirmPassword) {
        if (password == null || password.length < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException(
                    "Password must be at least " + MIN_PASSWORD_LENGTH + " characters long."
            );
        }
        if (confirmPassword == null || !Arrays.equals(password, confirmPassword)) {
            throw new IllegalArgumentException("Passwords do not match.");
        }
    }
}
