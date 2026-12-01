package ui;

import dao.AdminDAO;
import dao.UserDAO;
import model.Admin;
import model.User;
import util.PasswordUtil;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Login window authenticating users against the MySQL {@code users} table via {@link UserDAO}.
 */
public class LoginFrame extends JFrame {

    private final UserDAO userDAO;
    private final AdminDAO adminDAO;

    private JTextField usernameField;
    private JPasswordField passwordField;
    private JLabel validationLabel;

    public LoginFrame() {
        this(new UserDAO(), new AdminDAO());
    }

    public LoginFrame(UserDAO userDAO) {
        this(userDAO, new AdminDAO());
    }

    public LoginFrame(UserDAO userDAO, AdminDAO adminDAO) {
        this.userDAO = userDAO;
        this.adminDAO = adminDAO;
        initializeFrame();
        buildContent();
    }

    private void initializeFrame() {
        setTitle("Inventory Management System - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(820, 490));
        setSize(880, 530);
        setLocationRelativeTo(null);
    }

    private void buildContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.WHITE);

        JPanel brandPanel = UITheme.createBrandPanel(
                "Sign in with your account credentials to manage inventory, suppliers, stock, sales, and reports.",
                new String[]{
                        "Database-backed authentication",
                        "BCrypt-hashed passwords",
                        "Role-verified Dashboard access"
                }
        );

        JPanel formWrapper = new JPanel(new GridBagLayout());
        formWrapper.setBackground(UITheme.WHITE);
        formWrapper.setBorder(BorderFactory.createEmptyBorder(36, 48, 36, 48));

        JPanel formCard = new JPanel(new GridBagLayout());
        formCard.setBackground(UITheme.WHITE);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel titleLabel = new JLabel("System Sign In");
        titleLabel.setFont(UITheme.FONT_HEADING);
        titleLabel.setForeground(UITheme.NAVY_DARK);
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 6, 0);
        formCard.add(titleLabel, gbc);

        JLabel subtitleLabel = new JLabel("Enter your username and password to open the dashboard.");
        subtitleLabel.setFont(UITheme.FONT_SUBHEADING);
        subtitleLabel.setForeground(UITheme.TEXT_MUTED);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 24, 0);
        formCard.add(subtitleLabel, gbc);

        JLabel usernameLabel = UITheme.createFieldLabel("Username");
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 6, 0);
        formCard.add(usernameLabel, gbc);

        usernameField = UITheme.createTextField();
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 16, 0);
        formCard.add(usernameField, gbc);

        JLabel passwordLabel = UITheme.createFieldLabel("Password");
        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 6, 0);
        formCard.add(passwordLabel, gbc);

        passwordField = UITheme.createPasswordField();
        JPanel passwordGroup = UITheme.createPasswordInputGroup(passwordField);
        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 10, 0);
        formCard.add(passwordGroup, gbc);

        validationLabel = new JLabel(" ");
        validationLabel.setFont(UITheme.FONT_VALIDATION);
        validationLabel.setForeground(UITheme.ERROR_RED);
        gbc.gridy = 6;
        gbc.insets = new Insets(2, 0, 16, 0);
        formCard.add(validationLabel, gbc);

        RoundedButton loginButton = UITheme.createPrimaryButton("Login");
        RoundedButton clearButton = UITheme.createSecondaryButton("Clear");
        RoundedButton exitButton = UITheme.createDangerOutlineButton("Exit");

        loginButton.addActionListener(e -> handleLogin());
        clearButton.addActionListener(e -> handleClear());
        exitButton.addActionListener(e -> handleExit());

        JPanel buttonPanel = new JPanel(new GridLayout(1, 3, 12, 0));
        buttonPanel.setBackground(UITheme.WHITE);
        buttonPanel.add(loginButton);
        buttonPanel.add(clearButton);
        buttonPanel.add(exitButton);

        gbc.gridy = 7;
        gbc.insets = new Insets(4, 0, 0, 0);
        formCard.add(buttonPanel, gbc);

        GridBagConstraints wrapperConstraints = new GridBagConstraints();
        wrapperConstraints.gridx = 0;
        wrapperConstraints.gridy = 0;
        wrapperConstraints.fill = GridBagConstraints.HORIZONTAL;
        wrapperConstraints.weightx = 1.0;
        formWrapper.add(formCard, wrapperConstraints);

        getRootPane().setDefaultButton(loginButton);

        root.add(brandPanel, BorderLayout.WEST);
        root.add(formWrapper, BorderLayout.CENTER);
        setContentPane(root);
    }

    private void handleLogin() {
        UITheme.setValidationMessage(validationLabel, null);
        String username = usernameField.getText();
        char[] password = passwordField.getPassword();

        if (username == null || username.isBlank()) {
            UITheme.setValidationMessage(validationLabel, "Please enter your username.");
            usernameField.requestFocusInWindow();
            PasswordUtil.clearChars(password);
            return;
        }
        if (password == null || password.length == 0) {
            UITheme.setValidationMessage(validationLabel, "Please enter your password.");
            passwordField.requestFocusInWindow();
            PasswordUtil.clearChars(password);
            return;
        }

        try {
            Optional<User> authenticatedUser = userDAO.authenticate(username.trim(), password);
            if (authenticatedUser.isPresent()) {
                Admin sessionAdmin = resolveAdminSession(authenticatedUser.get());
                DashboardFrame dashboard = new DashboardFrame(authenticatedUser.get(), sessionAdmin);
                dashboard.setVisible(true);
                dispose();
            } else {
                UITheme.setValidationMessage(validationLabel, "Invalid username or password. Please try again.");
                passwordField.setText("");
                passwordField.requestFocusInWindow();
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Database error while verifying login credentials:\n" + ex.getMessage(),
                    "Authentication Error",
                    JOptionPane.ERROR_MESSAGE
            );
        } finally {
            PasswordUtil.clearChars(password);
        }
    }

    private Admin resolveAdminSession(User user) throws SQLException {
        Optional<Admin> existingProfile = adminDAO.findByUsername(user.getUsername());
        if (existingProfile.isPresent()) {
            Admin profile = existingProfile.get();
            profile.setPasswordHash(null);
            return profile;
        }
        Admin fallback = new Admin();
        fallback.setAdminId(0);
        fallback.setUsername(user.getUsername());
        fallback.setFullName(user.getUsername() + " (" + user.getRole() + ")");
        return fallback;
    }

    private void handleClear() {
        usernameField.setText("");
        passwordField.setText("");
        UITheme.setValidationMessage(validationLabel, null);
        usernameField.requestFocusInWindow();
    }

    private void handleExit() {
        dispose();
        System.exit(0);
    }
}
