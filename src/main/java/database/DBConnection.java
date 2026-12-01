package database;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Manages MySQL JDBC connections using configuration loaded from db.properties.
 */
public final class DBConnection {

    private static final String PROPERTIES_FILE = "db.properties";
    private static final Path FALLBACK_PROPERTIES_PATH = Path.of("src", "main", "resources", PROPERTIES_FILE);
    private static final int CONNECTION_VALIDATION_TIMEOUT_SECONDS = 5;

    private static final Properties PROPERTIES = loadProperties();
    private static volatile String runtimePassword;

    private DBConnection() {
        // Utility class; prevent instantiation.
    }

    /**
     * Opens a JDBC connection to the configured application database.
     *
     * @return an active {@link Connection} to the target database
     * @throws SQLException if configuration is invalid or connection fails
     */
    public static Connection getConnection() throws SQLException {
        return openConnection(getRequiredProperty("db.url"));
    }

    /**
     * Opens a JDBC connection to the MySQL server without selecting a specific database.
     * Used during initial schema creation before {@code inventory_db} exists.
     *
     * @return an active {@link Connection} to the MySQL server
     * @throws SQLException if configuration is invalid or connection fails
     */
    public static Connection getServerConnection() throws SQLException {
        return openConnection(getRequiredProperty("db.server.url"));
    }

    /**
     * Tests connectivity to the configured application database.
     *
     * @return {@code true} if a connection can be established and validated; {@code false} otherwise
     */
    public static boolean testConnection() {
        return testUrlConnection(getRequiredPropertyUnchecked("db.url"), "database");
    }

    /**
     * Tests connectivity to the MySQL server instance.
     *
     * @return {@code true} if the MySQL server accepts connections; {@code false} otherwise
     */
    public static boolean testServerConnection() {
        return testUrlConnection(getRequiredPropertyUnchecked("db.server.url"), "MySQL server");
    }

    /**
     * Returns the configured database name (e.g., {@code inventory_db}).
     *
     * @return configured database name
     */
    public static String getDatabaseName() {
        return getRequiredPropertyUnchecked("db.name");
    }

    /**
     * Returns the configured database username.
     *
     * @return configured username
     */
    public static String getUsername() {
        return getRequiredPropertyUnchecked("db.username");
    }

    /**
     * Checks whether a non-empty password is already configured via properties,
     * environment variable, or runtime input.
     *
     * @return {@code true} if a password is available
     */
    public static boolean hasPasswordConfigured() {
        String password = resolvePassword();
        return password != null && !password.isEmpty();
    }

    /**
     * Sets an in-memory password for the current process without writing it to disk or logs.
     *
     * @param password password characters read securely from user input
     */
    public static void setRuntimePassword(char[] password) {
        if (password == null) {
            runtimePassword = null;
            return;
        }
        runtimePassword = new String(password);
    }

    private static Connection openConnection(String url) throws SQLException {
        String username = getRequiredProperty("db.username");
        String password = resolvePassword();

        try {
            return DriverManager.getConnection(url, username, password == null ? "" : password);
        } catch (SQLException ex) {
            throw new SQLException(
                    "Unable to connect to MySQL at '" + sanitizeUrl(url) + "' as user '" + username + "': " + ex.getMessage(),
                    ex.getSQLState(),
                    ex.getErrorCode(),
                    ex
            );
        }
    }

    private static boolean testUrlConnection(String url, String targetLabel) {
        if (url == null || url.isBlank()) {
            System.err.println("Database configuration error: missing URL for " + targetLabel + ".");
            return false;
        }

        try (Connection connection = openConnection(url)) {
            return connection.isValid(CONNECTION_VALIDATION_TIMEOUT_SECONDS);
        } catch (SQLException ex) {
            System.err.println("Failed to connect to " + targetLabel + ": " + ex.getMessage());
            return false;
        }
    }

    private static String resolvePassword() {
        if (runtimePassword != null) {
            return runtimePassword;
        }
        String propPassword = PROPERTIES.getProperty("db.password");
        if (propPassword != null && !propPassword.isEmpty()) {
            return propPassword;
        }
        String envPassword = System.getenv("IMS_DB_PASSWORD");
        if (envPassword != null && !envPassword.isEmpty()) {
            return envPassword;
        }
        return "";
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream classpathStream = DBConnection.class.getClassLoader().getResourceAsStream(PROPERTIES_FILE)) {
            if (classpathStream != null) {
                props.load(classpathStream);
                return props;
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to read " + PROPERTIES_FILE + " from classpath.", ex);
        }

        if (Files.exists(FALLBACK_PROPERTIES_PATH)) {
            try (InputStream fileStream = Files.newInputStream(FALLBACK_PROPERTIES_PATH)) {
                props.load(fileStream);
                return props;
            } catch (IOException ex) {
                throw new IllegalStateException("Failed to read " + FALLBACK_PROPERTIES_PATH + ".", ex);
            }
        }

        throw new IllegalStateException(
                "Database configuration file '" + PROPERTIES_FILE + "' was not found on the classpath or at "
                        + FALLBACK_PROPERTIES_PATH + "."
        );
    }

    private static String getRequiredProperty(String key) throws SQLException {
        String value = PROPERTIES.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new SQLException("Missing required property '" + key + "' in " + PROPERTIES_FILE + ".");
        }
        return value.trim();
    }

    private static String getRequiredPropertyUnchecked(String key) {
        String value = PROPERTIES.getProperty(key);
        return value == null ? "" : value.trim();
    }

    private static String sanitizeUrl(String url) {
        int queryIndex = url.indexOf('?');
        return queryIndex >= 0 ? url.substring(0, queryIndex) : url;
    }
}
