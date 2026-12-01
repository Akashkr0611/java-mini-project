package ui;

import model.Admin;
import model.Supplier;
import service.SupplierService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Supplier Management window providing registration, updates, deletion with product-link protection,
 * and search by supplier name.
 */
public class SupplierFrame extends JFrame {

    private static final String AUTO_ID_PLACEHOLDER = "Auto-generated";
    private static final String[] TABLE_COLUMNS = {
            "Supplier ID",
            "Supplier Name",
            "Contact Person",
            "Phone",
            "Email",
            "Address"
    };

    private static final Color ALT_ROW_BG = new Color(248, 250, 252);

    private final Admin authenticatedAdmin;
    private final DashboardFrame parentDashboard;
    private final SupplierService supplierService;

    private JTextField supplierIdField;
    private JTextField supplierNameField;
    private JTextField contactPersonField;
    private JTextField phoneField;
    private JTextField emailField;
    private JTextArea addressArea;
    private JLabel validationLabel;

    private JTextField searchField;
    private DefaultTableModel tableModel;
    private JTable supplierTable;
    private JLabel tableCountLabel;

    private List<Supplier> displayedSuppliers = new ArrayList<>();

    public SupplierFrame(Admin authenticatedAdmin) {
        this(authenticatedAdmin, null, new SupplierService());
    }

    public SupplierFrame(Admin authenticatedAdmin, DashboardFrame parentDashboard) {
        this(authenticatedAdmin, parentDashboard, new SupplierService());
    }

    public SupplierFrame(
            Admin authenticatedAdmin,
            DashboardFrame parentDashboard,
            SupplierService supplierService
    ) {
        this.authenticatedAdmin = authenticatedAdmin;
        this.parentDashboard = parentDashboard;
        this.supplierService = supplierService;

        initializeFrame();
        buildLayout();
        loadSuppliers(null);
        clearFields();
    }

    private void initializeFrame() {
        setTitle("Inventory Management System - Supplier Management");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1120, 680));
        setSize(1240, 740);
        setLocationRelativeTo(null);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                navigateBackToDashboard();
            }
        });
    }

    private void buildLayout() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.SURFACE_LIGHT);

        root.add(buildSidebar(), BorderLayout.WEST);

        JPanel rightContainer = new JPanel(new BorderLayout());
        rightContainer.setBackground(UITheme.SURFACE_LIGHT);
        rightContainer.add(buildTopHeader(), BorderLayout.NORTH);
        rightContainer.add(buildMainBody(), BorderLayout.CENTER);

        root.add(rightContainer, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(UITheme.NAVY_DARK);
        sidebar.setPreferredSize(new Dimension(240, 720));
        sidebar.setBorder(BorderFactory.createEmptyBorder(24, 16, 24, 16));

        JPanel brandBox = new JPanel();
        brandBox.setOpaque(false);
        brandBox.setLayout(new BoxLayout(brandBox, BoxLayout.Y_AXIS));
        brandBox.setBorder(BorderFactory.createEmptyBorder(4, 10, 22, 10));

        JLabel logoTag = new JLabel("IMS");
        logoTag.setOpaque(true);
        logoTag.setBackground(UITheme.BLUE_ACCENT);
        logoTag.setForeground(UITheme.WHITE);
        logoTag.setFont(new Font("Segoe UI", Font.BOLD, 13));
        logoTag.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        logoTag.setAlignmentX(JLabel.LEFT_ALIGNMENT);

        JLabel appTitle = new JLabel("<html>INVENTORY<br>MANAGEMENT SYSTEM</html>");
        appTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        appTitle.setForeground(UITheme.WHITE);
        appTitle.setAlignmentX(JLabel.LEFT_ALIGNMENT);

        brandBox.add(logoTag);
        brandBox.add(Box.createVerticalStrut(10));
        brandBox.add(appTitle);

        JPanel navPanel = new JPanel();
        navPanel.setOpaque(false);
        navPanel.setLayout(new BoxLayout(navPanel, BoxLayout.Y_AXIS));

        JButton dashboardBtn = createSidebarButton("Dashboard", false);
        dashboardBtn.addActionListener(e -> navigateBackToDashboard());

        JButton productsBtn = createSidebarButton("Products", false);
        productsBtn.addActionListener(e -> openProductManagement());

        JButton categoriesBtn = createSidebarButton("Categories", false);
        categoriesBtn.addActionListener(e -> openCategoryManagement());

        JButton suppliersBtn = createSidebarButton("Suppliers", true);

        JButton stockBtn = createSidebarButton("Stock Management", false);
        stockBtn.addActionListener(e -> {
            new StockManagementFrame(authenticatedAdmin, parentDashboard).setVisible(true);
            dispose();
        });

        JButton salesBtn = createSidebarButton("Sales", false);
        salesBtn.addActionListener(e -> {
            new SalesManagementFrame(authenticatedAdmin, parentDashboard).setVisible(true);
            dispose();
        });

        JButton reportsBtn = createSidebarButton("Reports", false);
        reportsBtn.addActionListener(e -> {
            new ReportsFrame(authenticatedAdmin, parentDashboard).setVisible(true);
            dispose();
        });

        navPanel.add(dashboardBtn);
        navPanel.add(Box.createVerticalStrut(6));
        navPanel.add(productsBtn);
        navPanel.add(Box.createVerticalStrut(6));
        navPanel.add(categoriesBtn);
        navPanel.add(Box.createVerticalStrut(6));
        navPanel.add(suppliersBtn);
        navPanel.add(Box.createVerticalStrut(6));
        navPanel.add(stockBtn);
        navPanel.add(Box.createVerticalStrut(6));
        navPanel.add(salesBtn);
        navPanel.add(Box.createVerticalStrut(6));
        navPanel.add(reportsBtn);

        JPanel footerPanel = new JPanel(new BorderLayout());
        footerPanel.setOpaque(false);
        RoundedButton logoutButton = new RoundedButton(
                "Logout",
                new Color(185, 28, 28),
                new Color(220, 38, 38),
                new Color(153, 27, 27),
                UITheme.WHITE,
                null,
                12
        );
        logoutButton.setPreferredSize(new Dimension(208, 42));
        logoutButton.addActionListener(e -> handleLogout());
        footerPanel.add(logoutButton, BorderLayout.CENTER);

        sidebar.add(brandBox, BorderLayout.NORTH);
        sidebar.add(navPanel, BorderLayout.CENTER);
        sidebar.add(footerPanel, BorderLayout.SOUTH);
        return sidebar;
    }

    private JButton createSidebarButton(String text, boolean active) {
        JButton button = new JButton(text);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFont(new Font("Segoe UI", Font.BOLD, 14));
        button.setForeground(UITheme.WHITE);
        button.setBackground(active ? UITheme.BLUE_ACCENT : UITheme.NAVY_DARK);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createEmptyBorder(11, 16, 11, 16));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        button.setAlignmentX(JButton.LEFT_ALIGNMENT);
        return button;
    }

    private JPanel buildTopHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UITheme.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_SUBTLE),
                BorderFactory.createEmptyBorder(16, 26, 16, 26)
        ));

        JLabel title = new JLabel("Supplier Management");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(UITheme.NAVY_DARK);

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));

        String adminText = authenticatedAdmin != null
                ? authenticatedAdmin.getFullName() + " (@" + authenticatedAdmin.getUsername() + ")"
                : "Administrator";
        JLabel adminLabel = new JLabel("Admin: " + adminText);
        adminLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        adminLabel.setForeground(UITheme.TEXT_MUTED);

        RoundedButton backButton = UITheme.createSecondaryButton("Back to Dashboard");
        backButton.setPreferredSize(new Dimension(170, 36));
        backButton.setMaximumSize(new Dimension(170, 36));
        backButton.addActionListener(e -> navigateBackToDashboard());

        actions.add(adminLabel);
        actions.add(Box.createHorizontalStrut(18));
        actions.add(backButton);

        header.add(title, BorderLayout.WEST);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildMainBody() {
        JPanel mainBody = new JPanel(new BorderLayout(20, 0));
        mainBody.setBackground(UITheme.SURFACE_LIGHT);
        mainBody.setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));

        JScrollPane formScroll = new JScrollPane(buildFormCard());
        formScroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1));
        formScroll.setPreferredSize(new Dimension(375, 600));
        formScroll.getViewport().setBackground(UITheme.WHITE);
        formScroll.getVerticalScrollBar().setUnitIncrement(14);

        mainBody.add(formScroll, BorderLayout.WEST);
        mainBody.add(buildTableCard(), BorderLayout.CENTER);
        return mainBody;
    }

    private JPanel buildFormCard() {
        JPanel formCard = new JPanel(new GridBagLayout());
        formCard.setBackground(UITheme.WHITE);
        formCard.setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel formTitle = new JLabel("Supplier Details");
        formTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        formTitle.setForeground(UITheme.NAVY_DARK);
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 4, 0);
        formCard.add(formTitle, gbc);

        JLabel formHint = new JLabel("Register a supplier or select a row to edit/delete.");
        formHint.setFont(UITheme.FONT_SUBHEADING);
        formHint.setForeground(UITheme.TEXT_MUTED);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 16, 0);
        formCard.add(formHint, gbc);

        supplierIdField = UITheme.createTextField();
        supplierIdField.setEditable(false);
        supplierIdField.setBackground(UITheme.SURFACE_LIGHT);
        supplierIdField.setForeground(UITheme.TEXT_MUTED);

        supplierNameField = UITheme.createTextField();
        contactPersonField = UITheme.createTextField();
        phoneField = UITheme.createTextField();
        emailField = UITheme.createTextField();

        addressArea = new JTextArea(3, 20);
        addressArea.setFont(UITheme.FONT_INPUT);
        addressArea.setForeground(UITheme.TEXT_PRIMARY);
        addressArea.setBackground(UITheme.WHITE);
        addressArea.setLineWrap(true);
        addressArea.setWrapStyleWord(true);
        addressArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        JScrollPane addressScroll = new JScrollPane(addressArea);
        addressScroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1));
        addressScroll.setPreferredSize(new Dimension(280, 78));

        addFormField(formCard, gbc, 2, "Supplier ID", supplierIdField);
        addFormField(formCard, gbc, 4, "Supplier Name *", supplierNameField);
        addFormField(formCard, gbc, 6, "Contact Person", contactPersonField);
        addFormField(formCard, gbc, 8, "Phone", phoneField);
        addFormField(formCard, gbc, 10, "Email", emailField);
        addFormField(formCard, gbc, 12, "Address", addressScroll);

        validationLabel = new JLabel(" ");
        validationLabel.setFont(UITheme.FONT_VALIDATION);
        validationLabel.setForeground(UITheme.ERROR_RED);
        gbc.gridy = 14;
        gbc.insets = new Insets(4, 0, 12, 0);
        formCard.add(validationLabel, gbc);

        RoundedButton addButton = UITheme.createPrimaryButton("Add Supplier");
        RoundedButton updateButton = new RoundedButton(
                "Update Supplier",
                UITheme.BLUE_PRIMARY,
                UITheme.NAVY_DARK,
                UITheme.BLUE_ACCENT_PRESS,
                UITheme.WHITE,
                null,
                14
        );
        RoundedButton deleteButton = UITheme.createDangerOutlineButton("Delete Supplier");
        RoundedButton clearButton = UITheme.createSecondaryButton("Clear");

        addButton.addActionListener(e -> handleAddSupplier());
        updateButton.addActionListener(e -> handleUpdateSupplier());
        deleteButton.addActionListener(e -> handleDeleteSupplier());
        clearButton.addActionListener(e -> clearFields());

        JPanel buttonGrid = new JPanel(new GridLayout(2, 2, 10, 10));
        buttonGrid.setBackground(UITheme.WHITE);
        buttonGrid.add(addButton);
        buttonGrid.add(updateButton);
        buttonGrid.add(deleteButton);
        buttonGrid.add(clearButton);

        gbc.gridy = 15;
        gbc.insets = new Insets(4, 0, 0, 0);
        formCard.add(buttonGrid, gbc);

        gbc.gridy = 16;
        gbc.weighty = 1.0;
        formCard.add(Box.createVerticalGlue(), gbc);

        return formCard;
    }

    private JPanel buildTableCard() {
        JPanel tableCard = new JPanel(new BorderLayout(0, 14));
        tableCard.setBackground(UITheme.WHITE);
        tableCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(20, 22, 18, 22)
        ));

        JPanel toolbar = new JPanel(new GridBagLayout());
        toolbar.setBackground(UITheme.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 0, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel searchLabel = UITheme.createFieldLabel("Search Supplier:");
        gbc.gridx = 0;
        gbc.weightx = 0;
        toolbar.add(searchLabel, gbc);

        searchField = UITheme.createTextField();
        searchField.setPreferredSize(new Dimension(240, 38));
        searchField.setToolTipText("Search suppliers by name");
        searchField.addActionListener(e -> handleSearch());
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        toolbar.add(searchField, gbc);

        RoundedButton searchButton = UITheme.createPrimaryButton("Search");
        searchButton.setPreferredSize(new Dimension(105, 38));
        searchButton.addActionListener(e -> handleSearch());
        gbc.gridx = 2;
        gbc.weightx = 0;
        toolbar.add(searchButton, gbc);

        RoundedButton refreshButton = UITheme.createSecondaryButton("Refresh");
        refreshButton.setPreferredSize(new Dimension(105, 38));
        refreshButton.addActionListener(e -> handleRefresh());
        gbc.gridx = 3;
        gbc.weightx = 0;
        gbc.insets = new Insets(0, 0, 0, 0);
        toolbar.add(refreshButton, gbc);

        tableModel = new DefaultTableModel(TABLE_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        supplierTable = new JTable(tableModel);
        styleSupplierTable(supplierTable);
        supplierTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                populateFormFromSelectedRow();
            }
        });

        JScrollPane tableScroll = new JScrollPane(supplierTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1));
        tableScroll.getViewport().setBackground(UITheme.WHITE);

        tableCountLabel = new JLabel("Showing 0 suppliers");
        tableCountLabel.setFont(UITheme.FONT_VALIDATION);
        tableCountLabel.setForeground(UITheme.TEXT_MUTED);

        tableCard.add(toolbar, BorderLayout.NORTH);
        tableCard.add(tableScroll, BorderLayout.CENTER);
        tableCard.add(tableCountLabel, BorderLayout.SOUTH);
        return tableCard;
    }

    private void addFormField(JPanel panel, GridBagConstraints gbc, int row, String label, Component comp) {
        gbc.gridy = row;
        gbc.insets = new Insets(0, 0, 4, 0);
        panel.add(UITheme.createFieldLabel(label), gbc);

        gbc.gridy = row + 1;
        gbc.insets = new Insets(0, 0, 11, 0);
        panel.add(comp, gbc);
    }

    private void styleSupplierTable(JTable table) {
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setRowHeight(32);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setGridColor(new Color(226, 232, 240));
        table.setShowVerticalLines(false);
        table.setSelectionBackground(UITheme.BLUE_SOFT);
        table.setSelectionForeground(UITheme.NAVY_DARK);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setBackground(UITheme.NAVY_DARK);
        header.setForeground(UITheme.WHITE);
        header.setFont(new Font("Segoe UI", Font.BOLD, 13));
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 38));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl,
                    Object value,
                    boolean isSelected,
                    boolean hasFocus,
                    int row,
                    int column
            ) {
                Component comp = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                setHorizontalAlignment(column == 0 ? SwingConstants.CENTER : SwingConstants.LEFT);
                if (!isSelected) {
                    comp.setBackground(row % 2 == 0 ? UITheme.WHITE : ALT_ROW_BG);
                    comp.setForeground(UITheme.TEXT_PRIMARY);
                }
                return comp;
            }
        };

        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(cellRenderer);
        }

        table.getColumnModel().getColumn(0).setPreferredWidth(80);
        table.getColumnModel().getColumn(1).setPreferredWidth(160);
        table.getColumnModel().getColumn(2).setPreferredWidth(120);
        table.getColumnModel().getColumn(3).setPreferredWidth(110);
        table.getColumnModel().getColumn(4).setPreferredWidth(175);
        table.getColumnModel().getColumn(5).setPreferredWidth(190);
    }

    private void loadSuppliers(String keyword) {
        try {
            displayedSuppliers = (keyword == null || keyword.isBlank())
                    ? supplierService.getAllSuppliers()
                    : supplierService.searchSuppliersByName(keyword);

            tableModel.setRowCount(0);
            for (Supplier supplier : displayedSuppliers) {
                tableModel.addRow(new Object[]{
                        supplier.getSupplierId(),
                        supplier.getSupplierName(),
                        nullToEmpty(supplier.getContactPerson()),
                        nullToEmpty(supplier.getPhone()),
                        nullToEmpty(supplier.getEmail()),
                        nullToEmpty(supplier.getAddress())
                });
            }

            tableCountLabel.setText("Showing " + displayedSuppliers.size()
                    + (displayedSuppliers.size() == 1 ? " supplier" : " suppliers"));
        } catch (SQLException ex) {
            showDatabaseError("Failed to load suppliers from MySQL", ex);
        }
    }

    private void populateFormFromSelectedRow() {
        int selectedRow = supplierTable.getSelectedRow();
        if (selectedRow < 0 || selectedRow >= displayedSuppliers.size()) {
            return;
        }

        Supplier supplier = displayedSuppliers.get(selectedRow);
        supplierIdField.setText(String.valueOf(supplier.getSupplierId()));
        supplierNameField.setText(supplier.getSupplierName());
        contactPersonField.setText(nullToEmpty(supplier.getContactPerson()));
        phoneField.setText(nullToEmpty(supplier.getPhone()));
        emailField.setText(nullToEmpty(supplier.getEmail()));
        addressArea.setText(nullToEmpty(supplier.getAddress()));
        UITheme.setValidationMessage(validationLabel, null);
    }

    private void handleAddSupplier() {
        UITheme.setValidationMessage(validationLabel, null);
        try {
            Supplier supplier = buildSupplierFromForm(false);
            Supplier created = supplierService.addSupplier(supplier);
            searchField.setText("");
            loadSuppliers(null);
            clearFields();
            JOptionPane.showMessageDialog(
                    this,
                    "Supplier '" + created.getSupplierName() + "' (ID: " + created.getSupplierId() + ") added successfully.",
                    "Supplier Added",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (IllegalArgumentException ex) {
            UITheme.setValidationMessage(validationLabel, ex.getMessage());
        } catch (SQLException ex) {
            showDatabaseError("Unable to add supplier", ex);
        }
    }

    private void handleUpdateSupplier() {
        UITheme.setValidationMessage(validationLabel, null);
        try {
            Supplier supplier = buildSupplierFromForm(true);
            boolean updated = supplierService.updateSupplier(supplier);
            if (updated) {
                loadSuppliers(searchField.getText());
                clearFields();
                JOptionPane.showMessageDialog(
                        this,
                        "Supplier #" + supplier.getSupplierId() + " updated successfully.",
                        "Supplier Updated",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } else {
                UITheme.setValidationMessage(validationLabel, "Selected supplier was not found in the database.");
            }
        } catch (IllegalArgumentException ex) {
            UITheme.setValidationMessage(validationLabel, ex.getMessage());
        } catch (SQLException ex) {
            showDatabaseError("Unable to update supplier", ex);
        }
    }

    private void handleDeleteSupplier() {
        UITheme.setValidationMessage(validationLabel, null);
        int supplierId = parseSelectedSupplierId();
        if (supplierId <= 0) {
            UITheme.setValidationMessage(validationLabel, "Please select a supplier from the table to delete.");
            return;
        }

        String name = supplierNameField.getText().trim();
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to delete supplier #" + supplierId
                        + (name.isEmpty() ? "" : " ('" + name + "')") + "?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            boolean deleted = supplierService.deleteSupplier(supplierId);
            if (deleted) {
                loadSuppliers(searchField.getText());
                clearFields();
                JOptionPane.showMessageDialog(
                        this,
                        "Supplier #" + supplierId + " deleted successfully.",
                        "Supplier Deleted",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } else {
                UITheme.setValidationMessage(validationLabel, "Selected supplier was not found in the database.");
            }
        } catch (IllegalArgumentException | IllegalStateException ex) {
            UITheme.setValidationMessage(validationLabel, ex.getMessage());
            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Cannot Delete Supplier",
                    JOptionPane.WARNING_MESSAGE
            );
        } catch (SQLException ex) {
            showDatabaseError("Unable to delete supplier", ex);
        }
    }

    private void handleSearch() {
        loadSuppliers(searchField.getText());
    }

    private void handleRefresh() {
        searchField.setText("");
        loadSuppliers(null);
    }

    private Supplier buildSupplierFromForm(boolean requireExistingId) {
        int supplierId = 0;
        if (requireExistingId) {
            supplierId = parseSelectedSupplierId();
            if (supplierId <= 0) {
                throw new IllegalArgumentException("Please select a supplier from the table to update.");
            }
        }

        return new Supplier(
                supplierId,
                supplierNameField.getText(),
                contactPersonField.getText(),
                phoneField.getText(),
                emailField.getText(),
                addressArea.getText()
        );
    }

    private int parseSelectedSupplierId() {
        String idText = supplierIdField.getText().trim();
        if (idText.isEmpty() || AUTO_ID_PLACEHOLDER.equals(idText)) {
            return 0;
        }
        try {
            return Integer.parseInt(idText);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private void clearFields() {
        supplierIdField.setText(AUTO_ID_PLACEHOLDER);
        supplierNameField.setText("");
        contactPersonField.setText("");
        phoneField.setText("");
        emailField.setText("");
        addressArea.setText("");
        UITheme.setValidationMessage(validationLabel, null);
        supplierTable.clearSelection();
        supplierNameField.requestFocusInWindow();
    }

    private String nullToEmpty(String value) {
        return value != null ? value : "";
    }

    private void navigateBackToDashboard() {
        if (parentDashboard != null) {
            parentDashboard.showAndRefresh();
        } else {
            new DashboardFrame(authenticatedAdmin).setVisible(true);
        }
        dispose();
    }

    private void openProductManagement() {
        new ProductFrame(authenticatedAdmin, parentDashboard).setVisible(true);
        dispose();
    }

    private void openCategoryManagement() {
        new CategoryFrame(authenticatedAdmin, parentDashboard).setVisible(true);
        dispose();
    }

    private void handleLogout() {
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to logout?",
                "Confirm Logout",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );
        if (choice == JOptionPane.YES_OPTION) {
            if (parentDashboard != null) {
                parentDashboard.dispose();
            }
            new LoginFrame().setVisible(true);
            dispose();
        }
    }

    private void showDatabaseError(String title, SQLException ex) {
        JOptionPane.showMessageDialog(
                this,
                title + ":\n" + ex.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE
        );
    }
}
