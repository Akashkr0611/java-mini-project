package database;

import java.io.Console;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Initializes the {@code inventory_db} database schema from {@code database/inventory_db.sql}
 * without dropping existing databases/tables or deleting existing data.
 */
public final class DatabaseInitializer {

    private static final Path DEFAULT_SQL_SCRIPT_PATH = Path.of("database", "inventory_db.sql");

    private static final List<String> EXPECTED_TABLES = List.of(
            "users",
            "admin",
            "categories",
            "suppliers",
            "products",
            "sales",
            "sale_items",
            "stock_transactions"
    );

    private static final List<String> FORBIDDEN_PREFIXES = List.of(
            "DROP ",
            "TRUNCATE ",
            "DELETE "
    );

    private DatabaseInitializer() {
        // Utility class; prevent instantiation.
    }

    /**
     * Initializes the database schema using the default SQL script at {@code database/inventory_db.sql}.
     *
     * @throws IOException  if the SQL script cannot be read
     * @throws SQLException if a database connection or SQL execution error occurs
     */
    public static void initializeSchema() throws IOException, SQLException {
        initializeSchema(DEFAULT_SQL_SCRIPT_PATH);
    }

    /**
     * Initializes the database schema from the specified SQL script file.
     *
     * @param sqlScriptPath path to the SQL initialization script
     * @throws IOException  if the SQL script cannot be found or read
     * @throws SQLException if a database connection or SQL execution error occurs
     */
    public static void initializeSchema(Path sqlScriptPath) throws IOException, SQLException {
        if (sqlScriptPath == null || !Files.isRegularFile(sqlScriptPath)) {
            throw new IOException("SQL initialization script not found at: " + sqlScriptPath);
        }

        String scriptContent = Files.readString(sqlScriptPath, StandardCharsets.UTF_8);
        List<String> statements = parseSqlStatements(scriptContent);

        try (Connection connection = DBConnection.getServerConnection();
             Statement statement = connection.createStatement()) {
            for (String sql : statements) {
                validateNonDestructive(sql);
                statement.execute(sql);
            }
            ensureSalesPaymentMethodColumn(connection);
        }
        new dao.UserDAO().ensureDefaultAdminAccount();
    }

    private static void ensureSalesPaymentMethodColumn(Connection connection) throws SQLException {
        String checkSql = "SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS "
                + "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = 'sales' AND COLUMN_NAME = 'payment_method' LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(checkSql)) {
            ps.setString(1, DBConnection.getDatabaseName());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    try (Statement alter = connection.createStatement()) {
                        alter.execute(
                                "ALTER TABLE `" + DBConnection.getDatabaseName()
                                        + "`.sales ADD COLUMN payment_method ENUM('Cash', 'Card', 'UPI') "
                                        + "NOT NULL DEFAULT 'Cash' AFTER total_amount"
                        );
                    }
                }
            }
        }
    }

    /**
     * Verifies which expected tables exist in the configured database.
     *
     * @return list of missing table names (empty if all seven tables exist)
     * @throws SQLException if querying {@code INFORMATION_SCHEMA.TABLES} fails
     */
    public static List<String> findMissingTables() throws SQLException {
        String schemaName = DBConnection.getDatabaseName();
        Set<String> existingTables = new HashSet<>();

        String query = "SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = ?";
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(query)) {
            ps.setString(1, schemaName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    existingTables.add(rs.getString("TABLE_NAME").toLowerCase(Locale.ROOT));
                }
            }
        }

        List<String> missing = new ArrayList<>();
        for (String expected : EXPECTED_TABLES) {
            if (!existingTables.contains(expected)) {
                missing.add(expected);
            }
        }
        return missing;
    }

    /**
     * Returns {@code true} if all seven expected tables exist in the configured database.
     *
     * @return {@code true} when all required tables are present
     * @throws SQLException if verification fails
     */
    public static boolean verifyAllTablesExist() throws SQLException {
        return findMissingTables().isEmpty();
    }

    /**
     * Standalone entry point to run database initialization and verification.
     *
     * @param args optional first argument overrides the path to {@code inventory_db.sql}
     */
    public static void main(String[] args) {
        Path scriptPath = args.length > 0 ? Path.of(args[0]) : DEFAULT_SQL_SCRIPT_PATH;

        promptForPasswordIfMissing();

        try {
            System.out.println("Testing MySQL server connectivity...");
            if (!DBConnection.testServerConnection()) {
                System.err.println("Error: MySQL server is not reachable. Please ensure MySQL is running and credentials are valid.");
                return;
            }

            System.out.println("Initializing database schema from: " + scriptPath);
            initializeSchema(scriptPath);

            System.out.println("Testing connection to database '" + DBConnection.getDatabaseName() + "'...");
            if (!DBConnection.testConnection()) {
                System.err.println("Error: Connected to MySQL server, but failed to validate database '" + DBConnection.getDatabaseName() + "'.");
                return;
            }

            List<String> missingTables = findMissingTables();
            if (missingTables.isEmpty()) {
                System.out.println("Success: All " + EXPECTED_TABLES.size() + " tables verified in '"
                        + DBConnection.getDatabaseName() + "': " + EXPECTED_TABLES);
            } else {
                System.err.println("Warning: Missing tables in '" + DBConnection.getDatabaseName() + "': " + missingTables);
            }
        } catch (IOException ex) {
            System.err.println("File error during database initialization: " + ex.getMessage());
        } catch (IllegalStateException ex) {
            System.err.println("Safety check aborted initialization: " + ex.getMessage());
        } catch (SQLException ex) {
            System.err.println("Database error (" + ex.getSQLState() + "): " + ex.getMessage());
        }
    }

    private static void promptForPasswordIfMissing() {
        if (DBConnection.hasPasswordConfigured()) {
            return;
        }
        Console console = System.console();
        if (console == null) {
            return;
        }
        char[] entered = console.readPassword("Enter MySQL password for user '%s': ", DBConnection.getUsername());
        if (entered != null) {
            DBConnection.setRuntimePassword(entered);
            Arrays.fill(entered, '\0');
        }
    }

    private static void validateNonDestructive(String sql) {
        String normalized = sql.stripLeading().toUpperCase(Locale.ROOT);
        for (String forbiddenPrefix : FORBIDDEN_PREFIXES) {
            if (normalized.startsWith(forbiddenPrefix)) {
                throw new IllegalStateException(
                        "Destructive SQL statement blocked during initialization: " + forbiddenPrefix.trim()
                );
            }
        }
    }

    /**
     * Splits SQL script text into executable statements while ignoring comments
     * and respecting single-quoted string literals.
     */
    static List<String> parseSqlStatements(String scriptContent) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingleQuote = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;

        int length = scriptContent.length();
        for (int i = 0; i < length; i++) {
            char ch = scriptContent.charAt(i);
            char next = (i + 1 < length) ? scriptContent.charAt(i + 1) : '\0';

            if (inLineComment) {
                if (ch == '\n' || ch == '\r') {
                    inLineComment = false;
                    current.append(ch);
                }
                continue;
            }

            if (inBlockComment) {
                if (ch == '*' && next == '/') {
                    inBlockComment = false;
                    i++;
                }
                continue;
            }

            if (inSingleQuote) {
                current.append(ch);
                if (ch == '\\' && next != '\0') {
                    current.append(next);
                    i++;
                } else if (ch == '\'') {
                    if (next == '\'') {
                        current.append(next);
                        i++;
                    } else {
                        inSingleQuote = false;
                    }
                }
                continue;
            }

            if ((ch == '-' && next == '-') || ch == '#') {
                inLineComment = true;
                if (ch == '-') {
                    i++;
                }
                continue;
            }

            if (ch == '/' && next == '*') {
                inBlockComment = true;
                i++;
                continue;
            }

            if (ch == '\'') {
                inSingleQuote = true;
                current.append(ch);
                continue;
            }

            if (ch == ';') {
                String stmt = current.toString().trim();
                if (!stmt.isEmpty()) {
                    statements.add(stmt);
                }
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }

        String trailing = current.toString().trim();
        if (!trailing.isEmpty()) {
            statements.add(trailing);
        }
        return statements;
    }
}
