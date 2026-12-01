package ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.border.Border;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;

/**
 * Shared dark-blue and white visual theme and Swing component factories.
 */
public final class UITheme {

    public static final Color NAVY_DARK = new Color(15, 39, 68);
    public static final Color BLUE_PRIMARY = new Color(30, 58, 138);
    public static final Color BLUE_ACCENT = new Color(37, 99, 235);
    public static final Color BLUE_ACCENT_HOVER = new Color(29, 78, 216);
    public static final Color BLUE_ACCENT_PRESS = new Color(30, 64, 175);
    public static final Color BLUE_SOFT = new Color(219, 234, 254);

    public static final Color WHITE = Color.WHITE;
    public static final Color SURFACE_LIGHT = new Color(248, 250, 252);
    public static final Color SURFACE_HOVER = new Color(241, 245, 249);
    public static final Color BORDER_SUBTLE = new Color(203, 213, 225);

    public static final Color TEXT_PRIMARY = new Color(15, 23, 42);
    public static final Color TEXT_MUTED = new Color(71, 85, 105);
    public static final Color ERROR_RED = new Color(220, 38, 38);
    public static final Color ERROR_HOVER = new Color(254, 242, 242);

    public static final Font FONT_BRAND_TITLE = new Font("Segoe UI", Font.BOLD, 24);
    public static final Font FONT_HEADING = new Font("Segoe UI", Font.BOLD, 22);
    public static final Font FONT_SUBHEADING = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_LABEL = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_INPUT = new Font("Segoe UI", Font.PLAIN, 14);
    public static final Font FONT_VALIDATION = new Font("Segoe UI", Font.PLAIN, 12);

    private static final int BUTTON_RADIUS = 14;

    private UITheme() {
        // Utility class; prevent instantiation.
    }

    /**
     * Applies the system look and feel safely before rendering Swing windows.
     */
    public static void installLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // Fall back to default Swing look and feel.
        }
    }

    /**
     * Creates the dark-blue branding sidebar used across authentication screens.
     */
    public static JPanel createBrandPanel(String subtitle, String[] highlights) {
        JPanel brandPanel = new JPanel();
        brandPanel.setBackground(NAVY_DARK);
        brandPanel.setLayout(new BoxLayout(brandPanel, BoxLayout.Y_AXIS));
        brandPanel.setBorder(BorderFactory.createEmptyBorder(44, 36, 44, 36));
        brandPanel.setPreferredSize(new Dimension(320, 480));

        JLabel badge = new JLabel("ADMIN PORTAL");
        badge.setFont(new Font("Segoe UI", Font.BOLD, 11));
        badge.setForeground(BLUE_SOFT);
        badge.setAlignmentX(JLabel.LEFT_ALIGNMENT);

        JLabel title = new JLabel("<html>INVENTORY<br>MANAGEMENT<br>SYSTEM</html>");
        title.setFont(FONT_BRAND_TITLE);
        title.setForeground(WHITE);
        title.setAlignmentX(JLabel.LEFT_ALIGNMENT);

        JPanel divider = new JPanel();
        divider.setBackground(BLUE_ACCENT);
        divider.setMaximumSize(new Dimension(64, 4));
        divider.setPreferredSize(new Dimension(64, 4));
        divider.setAlignmentX(JPanel.LEFT_ALIGNMENT);

        JLabel desc = new JLabel("<html><div style='width:220px;'>" + subtitle + "</div></html>");
        desc.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        desc.setForeground(new Color(203, 213, 225));
        desc.setAlignmentX(JLabel.LEFT_ALIGNMENT);

        brandPanel.add(Box.createVerticalGlue());
        brandPanel.add(badge);
        brandPanel.add(Box.createVerticalStrut(12));
        brandPanel.add(title);
        brandPanel.add(Box.createVerticalStrut(16));
        brandPanel.add(divider);
        brandPanel.add(Box.createVerticalStrut(16));
        brandPanel.add(desc);

        if (highlights != null && highlights.length > 0) {
            brandPanel.add(Box.createVerticalStrut(24));
            for (String item : highlights) {
                JLabel bullet = new JLabel("•  " + item);
                bullet.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                bullet.setForeground(BLUE_SOFT);
                bullet.setAlignmentX(JLabel.LEFT_ALIGNMENT);
                brandPanel.add(bullet);
                brandPanel.add(Box.createVerticalStrut(8));
            }
        }

        brandPanel.add(Box.createVerticalGlue());
        return brandPanel;
    }

    public static JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(FONT_LABEL);
        label.setForeground(TEXT_PRIMARY);
        return label;
    }

    public static JTextField createTextField() {
        JTextField field = new JTextField();
        styleInputField(field);
        return field;
    }

    public static JPasswordField createPasswordField() {
        JPasswordField field = new JPasswordField();
        styleInputField(field);
        return field;
    }

    /**
     * Wraps a {@link JPasswordField} with an inline Show/Hide toggle button.
     */
    public static JPanel createPasswordInputGroup(JPasswordField passwordField) {
        char defaultEchoChar = passwordField.getEchoChar();

        JPanel container = new JPanel(new BorderLayout());
        container.setBackground(WHITE);
        container.setBorder(BorderFactory.createLineBorder(BORDER_SUBTLE, 1));
        container.setPreferredSize(new Dimension(280, 40));

        passwordField.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 6));
        passwordField.setFont(FONT_INPUT);
        passwordField.setForeground(TEXT_PRIMARY);
        passwordField.setBackground(WHITE);

        JButton toggleButton = new JButton("Show");
        toggleButton.setFont(new Font("Segoe UI", Font.BOLD, 12));
        toggleButton.setForeground(BLUE_PRIMARY);
        toggleButton.setBackground(SURFACE_LIGHT);
        toggleButton.setFocusPainted(false);
        toggleButton.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        toggleButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        toggleButton.addActionListener(e -> {
            if (passwordField.getEchoChar() == (char) 0) {
                passwordField.setEchoChar(defaultEchoChar);
                toggleButton.setText("Show");
            } else {
                passwordField.setEchoChar((char) 0);
                toggleButton.setText("Hide");
            }
        });

        container.add(passwordField, BorderLayout.CENTER);
        container.add(toggleButton, BorderLayout.EAST);
        return container;
    }

    public static RoundedButton createPrimaryButton(String text) {
        return new RoundedButton(
                text,
                BLUE_ACCENT,
                BLUE_ACCENT_HOVER,
                BLUE_ACCENT_PRESS,
                WHITE,
                null,
                BUTTON_RADIUS
        );
    }

    public static RoundedButton createSecondaryButton(String text) {
        return new RoundedButton(
                text,
                SURFACE_LIGHT,
                SURFACE_HOVER,
                BORDER_SUBTLE,
                NAVY_DARK,
                BORDER_SUBTLE,
                BUTTON_RADIUS
        );
    }

    public static RoundedButton createDangerOutlineButton(String text) {
        return new RoundedButton(
                text,
                WHITE,
                ERROR_HOVER,
                new Color(254, 226, 226),
                ERROR_RED,
                ERROR_RED,
                BUTTON_RADIUS
        );
    }

    private static void styleInputField(JTextField field) {
        Border outer = BorderFactory.createLineBorder(BORDER_SUBTLE, 1);
        Border inner = BorderFactory.createEmptyBorder(8, 12, 8, 12);
        field.setBorder(BorderFactory.createCompoundBorder(outer, inner));
        field.setFont(FONT_INPUT);
        field.setForeground(TEXT_PRIMARY);
        field.setBackground(WHITE);
        field.setPreferredSize(new Dimension(280, 40));
    }

    /**
     * Displays a wrapped validation message on a {@link JLabel}, or clears it when blank.
     */
    public static void setValidationMessage(JLabel label, String message) {
        if (message == null || message.isBlank()) {
            label.setText(" ");
            return;
        }
        String escaped = message
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
        label.setText("<html><div style='width:340px;'>" + escaped + "</div></html>");
    }
}
