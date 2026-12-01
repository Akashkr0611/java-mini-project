package dao;

import database.DBConnection;
import model.Admin;
import util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.Optional;

/**
 * Data Access Object for {@link Admin} persistence and authentication using JDBC {@link PreparedStatement}.
 */
public class AdminDAO {

    private static final String SQL_HAS_ANY_ADMIN = "SELECT 1 FROM admin LIMIT 1";
    private static final String SQL_USERNAME_EXISTS = "SELECT 1 FROM admin WHERE LOWER(username) = LOWER(?) LIMIT 1";
    private static final String SQL_EMAIL_EXISTS = "SELECT 1 FROM admin WHERE LOWER(email) = LOWER(?) LIMIT 1";
    private static final String SQL_FIND_BY_USERNAME =
            "SELECT admin_id, username, password_hash, full_name, email, created_at, updated_at "
                    + "FROM admin WHERE username = ?";
    private static final String SQL_INSERT_ADMIN =
            "INSERT INTO admin (username, password_hash, full_name, email) VALUES (?, ?, ?, ?)";

    /**
     * Checks whether at least one admin account exists in the database.
     *
     * @return {@code true} if an admin account exists; {@code false} otherwise
     * @throws SQLException if a database error occurs
     */
    public boolean hasAnyAdmin() throws SQLException {
        return existsByQuery(SQL_HAS_ANY_ADMIN, null);
    }

    /**
     * Checks whether an admin account with the given username already exists (case-insensitive).
     *
     * @param username username to check
     * @return {@code true} if the username is already taken
     * @throws SQLException if a database error occurs
     */
    public boolean usernameExists(String username) throws SQLException {
        if (username == null || username.isBlank()) {
            return false;
        }
        return existsByQuery(SQL_USERNAME_EXISTS, username.trim());
    }

    /**
     * Checks whether an admin account with the given email already exists (case-insensitive).
     *
     * @param email email address to check
     * @return {@code true} if the email is already in use
     * @throws SQLException if a database error occurs
     */
    public boolean emailExists(String email) throws SQLException {
        if (email == null || email.isBlank()) {
            return false;
        }
        return existsByQuery(SQL_EMAIL_EXISTS, email.trim());
    }

    /**
     * Looks up an admin account by exact username.
     *
     * @param username admin username
     * @return an {@link Optional} containing the matching {@link Admin}, or empty if not found
     * @throws SQLException if a database error occurs
     */
    public Optional<Admin> findByUsername(String username) throws SQLException {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(SQL_FIND_BY_USERNAME)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Authenticates an admin using a database lookup and BCrypt password verification.
     *
     * @param username      entered username
     * @param plainPassword entered password characters
     * @return an {@link Optional} containing the authenticated {@link Admin} (without hash),
     * or empty if credentials are invalid
     * @throws SQLException if a database error occurs
     */
    public Optional<Admin> authenticate(String username, char[] plainPassword) throws SQLException {
        if (username == null || username.isBlank() || plainPassword == null || plainPassword.length == 0) {
            return Optional.empty();
        }

        Optional<Admin> adminOpt = findByUsername(username);
        if (adminOpt.isEmpty()) {
            return Optional.empty();
        }

        Admin admin = adminOpt.get();
        if (!PasswordUtil.verifyPassword(plainPassword, admin.getPasswordHash())) {
            return Optional.empty();
        }

        // Strip stored hash before passing the authenticated Admin object upward.
        admin.setPasswordHash(null);
        return Optional.of(admin);
    }

    /**
     * Inserts a new admin account into the database after verifying no duplicate username exists.
     * The caller must provide a BCrypt-hashed password on {@link Admin#getPasswordHash()}.
     *
     * @param admin admin entity with hashed password
     * @return persisted {@link Admin} populated with its generated {@code adminId}
     * @throws SQLException if insertion fails or a duplicate username is detected
     */
    public Admin createAdmin(Admin admin) throws SQLException {
        if (admin == null) {
            throw new IllegalArgumentException("Admin details must not be null.");
        }
        if (admin.getUsername() == null || admin.getUsername().isBlank()) {
            throw new IllegalArgumentException("Username must not be empty.");
        }
        if (admin.getPasswordHash() == null || admin.getPasswordHash().isBlank()) {
            throw new IllegalArgumentException("Password hash must not be empty.");
        }
        if (admin.getFullName() == null || admin.getFullName().isBlank()) {
            throw new IllegalArgumentException("Full name must not be empty.");
        }

        String normalizedUsername = admin.getUsername().trim();
        String normalizedFullName = admin.getFullName().trim();
        String normalizedEmail = (admin.getEmail() == null || admin.getEmail().isBlank())
                ? null
                : admin.getEmail().trim();

        if (usernameExists(normalizedUsername)) {
            throw new SQLException("An admin with username '" + normalizedUsername + "' already exists.", "23000");
        }

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(SQL_INSERT_ADMIN, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, normalizedUsername);
            ps.setString(2, admin.getPasswordHash());
            ps.setString(3, normalizedFullName);
            if (normalizedEmail == null) {
                ps.setNull(4, Types.VARCHAR);
            } else {
                ps.setString(4, normalizedEmail);
            }

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Creating admin failed; no rows were inserted.");
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    admin.setAdminId(keys.getInt(1));
                }
            }
        }

        admin.setUsername(normalizedUsername);
        admin.setFullName(normalizedFullName);
        admin.setEmail(normalizedEmail);
        return admin;
    }

    private boolean existsByQuery(String sql, String parameter) throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            if (parameter != null) {
                ps.setString(1, parameter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private Admin mapRow(ResultSet rs) throws SQLException {
        Admin admin = new Admin();
        admin.setAdminId(rs.getInt("admin_id"));
        admin.setUsername(rs.getString("username"));
        admin.setPasswordHash(rs.getString("password_hash"));
        admin.setFullName(rs.getString("full_name"));
        admin.setEmail(rs.getString("email"));

        Timestamp createdTs = rs.getTimestamp("created_at");
        if (createdTs != null) {
            admin.setCreatedAt(createdTs.toLocalDateTime());
        }
        Timestamp updatedTs = rs.getTimestamp("updated_at");
        if (updatedTs != null) {
            admin.setUpdatedAt(updatedTs.toLocalDateTime());
        }
        return admin;
    }
}
