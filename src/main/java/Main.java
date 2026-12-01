import dao.UserDAO;
import database.DBConnection;
import database.DatabaseInitializer;
import ui.LoginFrame;
import ui.UITheme;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.io.IOException;
import java.sql.SQLException;

/**
 * Entry point for the Inventory Management System desktop application.
 */
public class Main {

    /**
     * Verifies database connectivity (initializing the schema if the MySQL server is reachable
     * but {@code inventory_db} has not been created yet), ensures the default administrator
     * account exists, and launches the login window.
     *
     * @param args command-line arguments (unused)
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UITheme.installLookAndFeel();

            if (!ensureDatabaseReady()) {
                JOptionPane.showMessageDialog(
                        null,
                        "Unable to connect to the MySQL database '" + DBConnection.getDatabaseName() + "'.\n\n"
                                + "Please verify that:\n"
                                + "1. MySQL Server is running on localhost:3306\n"
                                + "2. Credentials in src/main/resources/db.properties are valid\n"
                                + "3. The 'inventory_db' schema can be initialized",
                        "Database Connection Error",
                        JOptionPane.ERROR_MESSAGE
                );
                return;
            }

            UserDAO userDAO = new UserDAO();
            try {
                userDAO.ensureDefaultAdminAccount();
                new LoginFrame(userDAO).setVisible(true);
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(
                        null,
                        "Database error while preparing user authentication:\n" + ex.getMessage(),
                        "Startup Error",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        });
    }

    private static boolean ensureDatabaseReady() {
        if (DBConnection.testConnection()) {
            return true;
        }
        if (!DBConnection.testServerConnection()) {
            return false;
        }
        try {
            DatabaseInitializer.initializeSchema();
            return DBConnection.testConnection();
        } catch (IOException | SQLException ex) {
            System.err.println("Automatic database initialization failed: " + ex.getMessage());
            return false;
        }
    }
}
