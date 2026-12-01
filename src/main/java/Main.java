import dao.UserDAO;
import database.DBConnection;
import ui.LoginFrame;
import ui.UITheme;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.sql.SQLException;

/**
 * Entry point for the Inventory Management System desktop application.
 */
public class Main {

    /**
     * Verifies database connectivity, ensures the default administrator account exists,
     * and launches the login window.
     *
     * @param args command-line arguments (unused)
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UITheme.installLookAndFeel();

            if (!DBConnection.testConnection()) {
                JOptionPane.showMessageDialog(
                        null,
                        "Unable to connect to the MySQL database '" + DBConnection.getDatabaseName() + "'.\n\n"
                                + "Please verify that:\n"
                                + "1. MySQL Server is running on localhost:3306\n"
                                + "2. The 'inventory_db' schema has been initialized\n"
                                + "3. Credentials in src/main/resources/db.properties are valid",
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
}
