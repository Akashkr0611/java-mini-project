package ui;

import model.Admin;
import service.AdminService;
import util.PasswordUtil;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.sql.SQLException;

/**
 * One-time initial administrator account setup window displayed when no admin exists in MySQL.
 */
public class InitialAdminFrame extends JFrame {

    private final AdminService adminService;

    private JTextField fullNameField;
    private JTextField usernameField;
    private JTextField emailField;
    private JPasswordField passwordField;
    private JPasswordField confirmPasswordField;
    private JLabel validationLabel;

    public InitialAdminFrame() {
        this(new AdminService());
    }

    public InitialAdminFrame(AdminService adminService) {
        this.adminService = adminService;
        initializeFrame();
        buildContent();
    }

    private void initializeFrame() {
        setTitle("Inventory Management System - Initial Admin Setup");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(860, 580));
        setSize(920, 620);
        setLocationRelativeTo(null);
    }

    private void buildContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.WHITE);

        JPanel brandPanel = UITheme.createBrandPanel(
                "No administrator account was found. Create the initial admin account to secure your workspace.",
                new String[]{
                        "One-time secure setup",
                        "BCrypt password protection",
                        "Direct MySQL persistence"
                }
        );

        JPanel formWrapper = new JPanel(new GridBagLayout());
        formWrapper.setBackground(UITheme.WHITE);
        formWrapper.setBorder(BorderFactory.createEmptyBorder(28, 42, 28, 42));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel heading = new JLabel("Initial Admin Setup");
        heading.setFont(UITheme.FONT_HEADING);
        heading.setForeground(UITheme.NAVY_DARK);
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 4, 0);
        formWrapper.add(heading, gbc);

        JLabel subheading = new JLabel("Create the first administrator credentials for this system.");
        subheading.setFont(UITheme.FONT_SUBHEADING);
        subheading.setForeground(UITheme.TEXT_MUTED);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 18, 0);
        formWrapper.add(subheading, gbc);

        fullNameField = UITheme.createTextField();
        usernameField = UITheme.createTextField();
        emailField = UITheme.createTextField();
        passwordField = UITheme.createPasswordField();
        confirmPasswordField = UITheme.createPasswordField();

        addLabeledComponent(formWrapper, gbc, 2, "Full Name *", fullNameField);
        addLabeledComponent(formWrapper, gbc, 4, "Username *", usernameField);
        addLabeledComponent(formWrapper, gbc, 6, "Email (Optional)", emailField);
        addLabeledComponent(formWrapper, gbc, 8, "Password * (min 8 chars)", UITheme.createPasswordInputGroup(passwordField));
        addLabeledComponent(formWrapper, gbc, 10, "Confirm Password *", UITheme.createPasswordInputGroup(confirmPasswordField));

        validationLabel = new JLabel(" ");
        validationLabel.setFont(UITheme.FONT_VALIDATION);
        validationLabel.setForeground(UITheme.ERROR_RED);
        gbc.gridy = 12;
        gbc.insets = new Insets(6, 0, 12, 0);
        formWrapper.add(validationLabel, gbc);

        RoundedButton createButton = UITheme.createPrimaryButton("Create Admin");
        RoundedButton clearButton = UITheme.createSecondaryButton("Clear");
        RoundedButton exitButton = UITheme.createDangerOutlineButton("Exit");

        createButton.addActionListener(e -> handleCreateAdmin());
        clearButton.addActionListener(e -> handleClear());
        exitButton.addActionListener(e -> System.exit(0));

        JPanel buttonRow = new JPanel(new GridLayout(1, 3, 12, 0));
        buttonRow.setBackground(UITheme.WHITE);
        buttonRow.add(createButton);
        buttonRow.add(clearButton);
        buttonRow.add(exitButton);

        gbc.gridy = 13;
        gbc.insets = new Insets(4, 0, 0, 0);
        formWrapper.add(buttonRow, gbc);

        getRootPane().setDefaultButton(createButton);

        JScrollPane scrollPane = new JScrollPane(formWrapper);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(14);

        root.add(brandPanel, BorderLayout.WEST);
        root.add(scrollPane, BorderLayout.CENTER);
        setContentPane(root);
    }

    private void addLabeledComponent(JPanel panel, GridBagConstraints gbc, int startRow, String labelText, java.awt.Component comp) {
        gbc.gridy = startRow;
        gbc.insets = new Insets(0, 0, 5, 0);
        panel.add(UITheme.createFieldLabel(labelText), gbc);

        gbc.gridy = startRow + 1;
        gbc.insets = new Insets(0, 0, 12, 0);
        panel.add(comp, gbc);
    }

    private void handleCreateAdmin() {
        validationLabel.setText(" ");
        char[] password = passwordField.getPassword();
        char[] confirm = confirmPasswordField.getPassword();

        try {
            Admin created = adminService.registerInitialAdmin(
                    fullNameField.getText(),
                    usernameField.getText(),
                    emailField.getText(),
                    password,
                    confirm
            );

            JOptionPane.showMessageDialog(
                    this,
                    "Administrator account '" + created.getUsername() + "' created successfully.\nYou can now sign in.",
                    "Setup Complete",
                    JOptionPane.INFORMATION_MESSAGE
            );

            new LoginFrame().setVisible(true);
            dispose();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            UITheme.setValidationMessage(validationLabel, ex.getMessage());
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Unable to create administrator account due to a database error:\n" + ex.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE
            );
        } finally {
            PasswordUtil.clearChars(password, confirm);
        }
    }

    private void handleClear() {
        fullNameField.setText("");
        usernameField.setText("");
        emailField.setText("");
        passwordField.setText("");
        confirmPasswordField.setText("");
        UITheme.setValidationMessage(validationLabel, null);
        fullNameField.requestFocusInWindow();
    }
}
