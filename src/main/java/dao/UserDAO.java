package dao;

import database.DBConnection;
import model.User;
import util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.Optional;

/**
 * Data Access Object for {@link User} authentication, lookup, and default administrator setup
 * using JDBC {@link PreparedStatement} and BCrypt password hashing.
 */
public class UserDAO {

    private static final String DEFAULT_ADMIN_USERNAME = "admin";
    private static final String DEFAULT_ADMIN_INITIAL_SECRET = "admin123";
    private static final String DEFAULT_ADMIN_ROLE = "ADMIN";

    private static final String SQL_COUNT_USERS = "SELECT COUNT(*) FROM users";
    private static final String SQL_FIND_BY_USERNAME =
            "SELECT user_id, username, password, role, created_at FROM users WHERE username = ?";
    private static final String SQL_INSERT_USER =
            "INSERT INTO users (username, password, role) VALUES (?, ?, ?)";

    /**
     * Ensures at least one default administrator account exists in the {@code users} table.
     * Generates a fresh BCrypt hash when inserting the default account on first startup.
     */
    public void ensureDefaultAdminAccount() throws SQLException {
        if (hasAnyUsers()) {
            return;
        }
        char[] defaultChars = DEFAULT_ADMIN_INITIAL_SECRET.toCharArray();
        try {
            String hashed = PasswordUtil.hashPassword(defaultChars);
            createUser(new User(DEFAULT_ADMIN_USERNAME, hashed, DEFAULT_ADMIN_ROLE));
        } finally {
            PasswordUtil.clearChars(defaultChars);
        }
    }

    /**
     * Returns {@code true} if at least one user exists in the {@code users} table.
     */
    public boolean hasAnyUsers() throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(SQL_COUNT_USERS);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() && rs.getInt(1) > 0;
        }
    }

    /**
     * Finds a user record by exact username.
     */
    public Optional<User> findByUsername(String username) throws SQLException {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(SQL_FIND_BY_USERNAME)) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Timestamp ts = rs.getTimestamp("created_at");
                    return Optional.of(new User(
                            rs.getInt("user_id"),
                            rs.getString("username"),
                            rs.getString("password"),
                            rs.getString("role"),
                            ts != null ? ts.toLocalDateTime() : null
                    ));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Authenticates a user against the {@code users} table using BCrypt password verification.
     * Strips the stored password hash before returning the authenticated {@link User}.
     */
    public Optional<User> authenticate(String username, char[] plainPassword) throws SQLException {
        if (username == null || username.isBlank() || plainPassword == null || plainPassword.length == 0) {
            return Optional.empty();
        }

        Optional<User> userOpt = findByUsername(username);
        if (userOpt.isEmpty()) {
            return Optional.empty();
        }

        User user = userOpt.get();
        if (!PasswordUtil.verifyPassword(plainPassword, user.getPassword())) {
            return Optional.empty();
        }

        user.setPassword(null);
        return Optional.of(user);
    }

    /**
     * Inserts a new user into the {@code users} table.
     */
    public User createUser(User user) throws SQLException {
        if (user == null || user.getUsername() == null || user.getUsername().isBlank()
                || user.getPassword() == null || user.getPassword().isBlank()) {
            throw new IllegalArgumentException("Username and hashed password are required.");
        }

        String cleanUsername = user.getUsername().trim();
        String role = (user.getRole() == null || user.getRole().isBlank())
                ? DEFAULT_ADMIN_ROLE
                : user.getRole().trim().toUpperCase();

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(SQL_INSERT_USER, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, cleanUsername);
            ps.setString(2, user.getPassword());
            ps.setString(3, role);

            if (ps.executeUpdate() == 0) {
                throw new SQLException("Creating user failed; no rows were inserted.");
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    user.setUserId(keys.getInt(1));
                }
            }
        }

        user.setUsername(cleanUsername);
        user.setRole(role);
        return user;
    }
}
