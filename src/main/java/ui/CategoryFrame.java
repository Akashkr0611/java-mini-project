package ui;

import model.Admin;
import model.Category;
import service.CategoryService;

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
 * Category Management window providing CRUD operations, search by category name,
 * and deletion protection when products are associated with a category.
 */
public class CategoryFrame extends JFrame {

    private static final String AUTO_ID_PLACEHOLDER = "Auto-generated";
    private static final String[] TABLE_COLUMNS = {
            "Category ID",
            "Category Name",
            "Description"
    };

    private static final Color ALT_ROW_BG = new Color(248, 250, 252);

    private final Admin authenticatedAdmin;
    private final DashboardFrame parentDashboard;
    private final CategoryService categoryService;

    private JTextField categoryIdField;
    private JTextField categoryNameField;
    private JTextArea descriptionArea;
    private JLabel validationLabel;

    private JTextField searchField;
    private DefaultTableModel tableModel;
    private JTable categoryTable;
    private JLabel tableCountLabel;

    private List<Category> displayedCategories = new ArrayList<>();

    public CategoryFrame(Admin authenticatedAdmin) {
        this(authenticatedAdmin, null, new CategoryService());
    }

    public CategoryFrame(Admin authenticatedAdmin, DashboardFrame parentDashboard) {
        this(authenticatedAdmin, parentDashboard, new CategoryService());
    }

    public CategoryFrame(
            Admin authenticatedAdmin,
            DashboardFrame parentDashboard,
            CategoryService categoryService
    ) {
        this.authenticatedAdmin = authenticatedAdmin;
        this.parentDashboard = parentDashboard;
        this.categoryService = categoryService;

        initializeFrame();
        buildLayout();
        loadCategories(null);
        clearFields();
    }

    private void initializeFrame() {
        setTitle("Inventory Management System - Category Management");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1020, 620));
        setSize(1140, 680);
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
        sidebar.setPreferredSize(new Dimension(240, 680));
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

        JButton categoriesBtn = createSidebarButton("Categories", true);

        JButton suppliersBtn = createSidebarButton("Suppliers", false);
        suppliersBtn.addActionListener(e -> openSupplierManagement());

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

        JLabel title = new JLabel("Category Management");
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
        formScroll.setPreferredSize(new Dimension(360, 560));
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

        JLabel formTitle = new JLabel("Category Details");
        formTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        formTitle.setForeground(UITheme.NAVY_DARK);
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 4, 0);
        formCard.add(formTitle, gbc);

        JLabel formHint = new JLabel("Create a category or select a row to edit/delete.");
        formHint.setFont(UITheme.FONT_SUBHEADING);
        formHint.setForeground(UITheme.TEXT_MUTED);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 18, 0);
        formCard.add(formHint, gbc);

        categoryIdField = UITheme.createTextField();
        categoryIdField.setEditable(false);
        categoryIdField.setBackground(UITheme.SURFACE_LIGHT);
        categoryIdField.setForeground(UITheme.TEXT_MUTED);

        categoryNameField = UITheme.createTextField();

        descriptionArea = new JTextArea(4, 20);
        descriptionArea.setFont(UITheme.FONT_INPUT);
        descriptionArea.setForeground(UITheme.TEXT_PRIMARY);
        descriptionArea.setBackground(UITheme.WHITE);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));

        JScrollPane descriptionScroll = new JScrollPane(descriptionArea);
        descriptionScroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1));
        descriptionScroll.setPreferredSize(new Dimension(280, 96));

        addFormField(formCard, gbc, 2, "Category ID", categoryIdField);
        addFormField(formCard, gbc, 4, "Category Name *", categoryNameField);
        addFormField(formCard, gbc, 6, "Description", descriptionScroll);

        validationLabel = new JLabel(" ");
        validationLabel.setFont(UITheme.FONT_VALIDATION);
        validationLabel.setForeground(UITheme.ERROR_RED);
        gbc.gridy = 8;
        gbc.insets = new Insets(4, 0, 14, 0);
        formCard.add(validationLabel, gbc);

        RoundedButton addButton = UITheme.createPrimaryButton("Add Category");
        RoundedButton updateButton = new RoundedButton(
                "Update Category",
                UITheme.BLUE_PRIMARY,
                UITheme.NAVY_DARK,
                UITheme.BLUE_ACCENT_PRESS,
                UITheme.WHITE,
                null,
                14
        );
        RoundedButton deleteButton = UITheme.createDangerOutlineButton("Delete Category");
        RoundedButton clearButton = UITheme.createSecondaryButton("Clear");

        addButton.addActionListener(e -> handleAddCategory());
        updateButton.addActionListener(e -> handleUpdateCategory());
        deleteButton.addActionListener(e -> handleDeleteCategory());
        clearButton.addActionListener(e -> clearFields());

        JPanel buttonGrid = new JPanel(new GridLayout(2, 2, 10, 10));
        buttonGrid.setBackground(UITheme.WHITE);
        buttonGrid.add(addButton);
        buttonGrid.add(updateButton);
        buttonGrid.add(deleteButton);
        buttonGrid.add(clearButton);

        gbc.gridy = 9;
        gbc.insets = new Insets(4, 0, 0, 0);
        formCard.add(buttonGrid, gbc);

        gbc.gridy = 10;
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

        JLabel searchLabel = UITheme.createFieldLabel("Search Category:");
        gbc.gridx = 0;
        gbc.weightx = 0;
        toolbar.add(searchLabel, gbc);

        searchField = UITheme.createTextField();
        searchField.setPreferredSize(new Dimension(240, 38));
        searchField.setToolTipText("Search categories by name");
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

        categoryTable = new JTable(tableModel);
        styleCategoryTable(categoryTable);
        categoryTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                populateFormFromSelectedRow();
            }
        });

        JScrollPane tableScroll = new JScrollPane(categoryTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1));
        tableScroll.getViewport().setBackground(UITheme.WHITE);

        tableCountLabel = new JLabel("Showing 0 categories");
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
        gbc.insets = new Insets(0, 0, 14, 0);
        panel.add(comp, gbc);
    }

    private void styleCategoryTable(JTable table) {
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
                setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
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

        table.getColumnModel().getColumn(0).setPreferredWidth(100);
        table.getColumnModel().getColumn(1).setPreferredWidth(190);
        table.getColumnModel().getColumn(2).setPreferredWidth(360);
    }

    private void loadCategories(String keyword) {
        try {
            displayedCategories = (keyword == null || keyword.isBlank())
                    ? categoryService.getAllCategories()
                    : categoryService.searchCategory(keyword);

            tableModel.setRowCount(0);
            for (Category category : displayedCategories) {
                tableModel.addRow(new Object[]{
                        category.getCategoryId(),
                        category.getCategoryName(),
                        category.getDescription() != null ? category.getDescription() : ""
                });
            }

            tableCountLabel.setText("Showing " + displayedCategories.size()
                    + (displayedCategories.size() == 1 ? " category" : " categories"));
        } catch (SQLException ex) {
            showDatabaseError("Failed to load categories from MySQL", ex);
        }
    }

    private void populateFormFromSelectedRow() {
        int selectedRow = categoryTable.getSelectedRow();
        if (selectedRow < 0 || selectedRow >= displayedCategories.size()) {
            return;
        }

        Category category = displayedCategories.get(selectedRow);
        categoryIdField.setText(String.valueOf(category.getCategoryId()));
        categoryNameField.setText(category.getCategoryName());
        descriptionArea.setText(category.getDescription() != null ? category.getDescription() : "");
        UITheme.setValidationMessage(validationLabel, null);
    }

    private void handleAddCategory() {
        UITheme.setValidationMessage(validationLabel, null);
        try {
            Category category = new Category(categoryNameField.getText(), descriptionArea.getText());
            Category created = categoryService.addCategory(category);
            loadCategories(searchField.getText());
            clearFields();
            JOptionPane.showMessageDialog(
                    this,
                    "Category '" + created.getCategoryName() + "' (ID: " + created.getCategoryId() + ") added successfully.",
                    "Category Added",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (IllegalArgumentException ex) {
            UITheme.setValidationMessage(validationLabel, ex.getMessage());
        } catch (SQLException ex) {
            showDatabaseError("Unable to add category", ex);
        }
    }

    private void handleUpdateCategory() {
        UITheme.setValidationMessage(validationLabel, null);
        int categoryId = parseSelectedCategoryId();
        if (categoryId <= 0) {
            UITheme.setValidationMessage(validationLabel, "Please select a category from the table to update.");
            return;
        }

        try {
            Category category = new Category(categoryId, categoryNameField.getText(), descriptionArea.getText());
            boolean updated = categoryService.updateCategory(category);
            if (updated) {
                loadCategories(searchField.getText());
                clearFields();
                JOptionPane.showMessageDialog(
                        this,
                        "Category #" + categoryId + " updated successfully.",
                        "Category Updated",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } else {
                UITheme.setValidationMessage(validationLabel, "Selected category was not found in the database.");
            }
        } catch (IllegalArgumentException ex) {
            UITheme.setValidationMessage(validationLabel, ex.getMessage());
        } catch (SQLException ex) {
            showDatabaseError("Unable to update category", ex);
        }
    }

    private void handleDeleteCategory() {
        UITheme.setValidationMessage(validationLabel, null);
        int categoryId = parseSelectedCategoryId();
        if (categoryId <= 0) {
            UITheme.setValidationMessage(validationLabel, "Please select a category from the table to delete.");
            return;
        }

        String name = categoryNameField.getText().trim();
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to delete category #" + categoryId
                        + (name.isEmpty() ? "" : " ('" + name + "')") + "?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            boolean deleted = categoryService.deleteCategory(categoryId);
            if (deleted) {
                loadCategories(searchField.getText());
                clearFields();
                JOptionPane.showMessageDialog(
                        this,
                        "Category #" + categoryId + " deleted successfully.",
                        "Category Deleted",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } else {
                UITheme.setValidationMessage(validationLabel, "Selected category was not found in the database.");
            }
        } catch (IllegalArgumentException | IllegalStateException ex) {
            UITheme.setValidationMessage(validationLabel, ex.getMessage());
            JOptionPane.showMessageDialog(
                    this,
                    ex.getMessage(),
                    "Cannot Delete Category",
                    JOptionPane.WARNING_MESSAGE
            );
        } catch (SQLException ex) {
            showDatabaseError("Unable to delete category", ex);
        }
    }

    private void handleSearch() {
        loadCategories(searchField.getText());
    }

    private void handleRefresh() {
        searchField.setText("");
        loadCategories(null);
    }

    private int parseSelectedCategoryId() {
        String idText = categoryIdField.getText().trim();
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
        categoryIdField.setText(AUTO_ID_PLACEHOLDER);
        categoryNameField.setText("");
        descriptionArea.setText("");
        UITheme.setValidationMessage(validationLabel, null);
        categoryTable.clearSelection();
        categoryNameField.requestFocusInWindow();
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

    private void openSupplierManagement() {
        new SupplierFrame(authenticatedAdmin, parentDashboard).setVisible(true);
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
