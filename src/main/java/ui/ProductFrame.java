package ui;

import model.Admin;
import model.ComboItem;
import model.Product;
import service.ProductService;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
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
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Product Management window providing CRUD operations, dynamic category/supplier dropdowns,
 * live search by ID or name, category filtering, and table row selection.
 */
public class ProductFrame extends JFrame {

    private static final String AUTO_ID_PLACEHOLDER = "Auto-generated";
    private static final String[] TABLE_COLUMNS = {
            "Product ID",
            "Product Name",
            "Category",
            "Supplier",
            "Price",
            "Quantity",
            "Reorder Level"
    };

    private static final Color LOW_STOCK_BG = new Color(254, 242, 242);
    private static final Color LOW_STOCK_FG = new Color(185, 28, 28);
    private static final Color ALT_ROW_BG = new Color(248, 250, 252);

    private final Admin authenticatedAdmin;
    private final DashboardFrame parentDashboard;
    private final ProductService productService;

    private JTextField productIdField;
    private JTextField productNameField;
    private JComboBox<ComboItem> categoryCombo;
    private JComboBox<ComboItem> supplierCombo;
    private JTextField priceField;
    private JTextField quantityField;
    private JTextField reorderLevelField;
    private JLabel validationLabel;

    private JTextField searchField;
    private JComboBox<ComboItem> filterCategoryCombo;
    private DefaultTableModel tableModel;
    private JTable productTable;
    private JLabel tableCountLabel;

    private List<Product> displayedProducts = new ArrayList<>();
    private boolean suppressFilterEvents;

    public ProductFrame(Admin authenticatedAdmin) {
        this(authenticatedAdmin, null, new ProductService());
    }

    public ProductFrame(Admin authenticatedAdmin, DashboardFrame parentDashboard) {
        this(authenticatedAdmin, parentDashboard, new ProductService());
    }

    public ProductFrame(
            Admin authenticatedAdmin,
            DashboardFrame parentDashboard,
            ProductService productService
    ) {
        this.authenticatedAdmin = authenticatedAdmin;
        this.parentDashboard = parentDashboard;
        this.productService = productService;

        initializeFrame();
        buildLayout();
        loadDropdownOptions();
        refreshProductTable();
        clearFields();
    }

    private void initializeFrame() {
        setTitle("Inventory Management System - Product Management");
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

        JButton productsBtn = createSidebarButton("Products", true);

        JButton categoriesBtn = createSidebarButton("Categories", false);
        categoriesBtn.addActionListener(e -> openCategoryManagement());

        JButton suppliersBtn = createSidebarButton("Suppliers", false);
        suppliersBtn.addActionListener(e -> openSupplierManagement());

        JButton stockBtn = createSidebarButton("Stock Management", false);
        stockBtn.addActionListener(e -> openFrame(new StockManagementFrame(authenticatedAdmin, parentDashboard)));

        JButton salesBtn = createSidebarButton("Sales", false);
        salesBtn.addActionListener(e -> openFrame(new SalesManagementFrame(authenticatedAdmin, parentDashboard)));

        JButton reportsBtn = createSidebarButton("Reports", false);
        reportsBtn.addActionListener(e -> openFrame(new ReportsFrame(authenticatedAdmin, parentDashboard)));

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

        JLabel title = new JLabel("Product Management");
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
        formScroll.setPreferredSize(new Dimension(370, 600));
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

        JLabel formTitle = new JLabel("Product Details");
        formTitle.setFont(new Font("Segoe UI", Font.BOLD, 18));
        formTitle.setForeground(UITheme.NAVY_DARK);
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 4, 0);
        formCard.add(formTitle, gbc);

        JLabel formHint = new JLabel("Add a new product or select a row to edit/delete.");
        formHint.setFont(UITheme.FONT_SUBHEADING);
        formHint.setForeground(UITheme.TEXT_MUTED);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 16, 0);
        formCard.add(formHint, gbc);

        productIdField = UITheme.createTextField();
        productIdField.setEditable(false);
        productIdField.setBackground(UITheme.SURFACE_LIGHT);
        productIdField.setForeground(UITheme.TEXT_MUTED);

        productNameField = UITheme.createTextField();
        categoryCombo = createStyledComboBox();
        supplierCombo = createStyledComboBox();
        priceField = UITheme.createTextField();
        quantityField = UITheme.createTextField();
        reorderLevelField = UITheme.createTextField();

        addFormField(formCard, gbc, 2, "Product ID", productIdField);
        addFormField(formCard, gbc, 4, "Product Name *", productNameField);
        addFormField(formCard, gbc, 6, "Category *", categoryCombo);
        addFormField(formCard, gbc, 8, "Supplier *", supplierCombo);
        addFormField(formCard, gbc, 10, "Price *", priceField);
        addFormField(formCard, gbc, 12, "Quantity *", quantityField);
        addFormField(formCard, gbc, 14, "Reorder Level *", reorderLevelField);

        validationLabel = new JLabel(" ");
        validationLabel.setFont(UITheme.FONT_VALIDATION);
        validationLabel.setForeground(UITheme.ERROR_RED);
        gbc.gridy = 16;
        gbc.insets = new Insets(4, 0, 12, 0);
        formCard.add(validationLabel, gbc);

        RoundedButton addButton = UITheme.createPrimaryButton("Add Product");
        RoundedButton updateButton = new RoundedButton(
                "Update Product",
                UITheme.BLUE_PRIMARY,
                UITheme.NAVY_DARK,
                UITheme.BLUE_ACCENT_PRESS,
                UITheme.WHITE,
                null,
                14
        );
        RoundedButton deleteButton = UITheme.createDangerOutlineButton("Delete Product");
        RoundedButton clearButton = UITheme.createSecondaryButton("Clear Fields");

        addButton.addActionListener(e -> handleAddProduct());
        updateButton.addActionListener(e -> handleUpdateProduct());
        deleteButton.addActionListener(e -> handleDeleteProduct());
        clearButton.addActionListener(e -> clearFields());

        JPanel buttonGrid = new JPanel(new GridLayout(2, 2, 10, 10));
        buttonGrid.setBackground(UITheme.WHITE);
        buttonGrid.add(addButton);
        buttonGrid.add(updateButton);
        buttonGrid.add(deleteButton);
        buttonGrid.add(clearButton);

        gbc.gridy = 17;
        gbc.insets = new Insets(4, 0, 0, 0);
        formCard.add(buttonGrid, gbc);

        gbc.gridy = 18;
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

        JLabel searchLabel = UITheme.createFieldLabel("Search (ID / Name):");
        gbc.gridx = 0;
        gbc.weightx = 0;
        toolbar.add(searchLabel, gbc);

        searchField = UITheme.createTextField();
        searchField.setPreferredSize(new Dimension(210, 38));
        searchField.setToolTipText("Search by Product ID or Product Name");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                onFilterChanged();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                onFilterChanged();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                onFilterChanged();
            }
        });
        gbc.gridx = 1;
        gbc.weightx = 0.55;
        toolbar.add(searchField, gbc);

        JLabel filterLabel = UITheme.createFieldLabel("Category:");
        gbc.gridx = 2;
        gbc.weightx = 0;
        toolbar.add(filterLabel, gbc);

        filterCategoryCombo = createStyledComboBox();
        filterCategoryCombo.setPreferredSize(new Dimension(180, 38));
        filterCategoryCombo.addActionListener(e -> onFilterChanged());
        gbc.gridx = 3;
        gbc.weightx = 0.45;
        toolbar.add(filterCategoryCombo, gbc);

        RoundedButton resetFilterBtn = UITheme.createSecondaryButton("Reset");
        resetFilterBtn.setPreferredSize(new Dimension(90, 38));
        resetFilterBtn.addActionListener(e -> resetFilters());
        gbc.gridx = 4;
        gbc.weightx = 0;
        gbc.insets = new Insets(0, 0, 0, 0);
        toolbar.add(resetFilterBtn, gbc);

        tableModel = new DefaultTableModel(TABLE_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        productTable = new JTable(tableModel);
        styleProductTable(productTable);
        productTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                populateFormFromSelectedRow();
            }
        });

        JScrollPane tableScroll = new JScrollPane(productTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1));
        tableScroll.getViewport().setBackground(UITheme.WHITE);

        tableCountLabel = new JLabel("Showing 0 products");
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
        gbc.insets = new Insets(0, 0, 12, 0);
        panel.add(comp, gbc);
    }

    private JComboBox<ComboItem> createStyledComboBox() {
        JComboBox<ComboItem> combo = new JComboBox<>();
        combo.setFont(UITheme.FONT_INPUT);
        combo.setBackground(UITheme.WHITE);
        combo.setForeground(UITheme.TEXT_PRIMARY);
        combo.setPreferredSize(new Dimension(280, 40));
        return combo;
    }

    private void styleProductTable(JTable table) {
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

                if (column == 0 || column == 5 || column == 6) {
                    setHorizontalAlignment(SwingConstants.CENTER);
                } else if (column == 4) {
                    setHorizontalAlignment(SwingConstants.RIGHT);
                } else {
                    setHorizontalAlignment(SwingConstants.LEFT);
                }

                if (!isSelected) {
                    boolean isLowStock = false;
                    if (row >= 0 && row < displayedProducts.size()) {
                        Product p = displayedProducts.get(row);
                        isLowStock = p.getQuantity() <= p.getReorderLevel();
                    }
                    if (column == 5 && isLowStock) {
                        comp.setBackground(LOW_STOCK_BG);
                        comp.setForeground(LOW_STOCK_FG);
                    } else {
                        comp.setBackground(row % 2 == 0 ? UITheme.WHITE : ALT_ROW_BG);
                        comp.setForeground(UITheme.TEXT_PRIMARY);
                    }
                }
                return comp;
            }
        };

        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(cellRenderer);
        }

        table.getColumnModel().getColumn(0).setPreferredWidth(85);
        table.getColumnModel().getColumn(1).setPreferredWidth(180);
        table.getColumnModel().getColumn(2).setPreferredWidth(130);
        table.getColumnModel().getColumn(3).setPreferredWidth(160);
        table.getColumnModel().getColumn(4).setPreferredWidth(95);
        table.getColumnModel().getColumn(5).setPreferredWidth(85);
        table.getColumnModel().getColumn(6).setPreferredWidth(100);
    }

    private void loadDropdownOptions() {
        suppressFilterEvents = true;
        int prevFormCategoryId = getSelectedComboId(categoryCombo);
        int prevFilterCategoryId = getSelectedComboId(filterCategoryCombo);
        int prevSupplierId = getSelectedComboId(supplierCombo);
        try {
            List<ComboItem> categories = productService.getCategoryOptions();
            List<ComboItem> suppliers = productService.getSupplierOptions();

            DefaultComboBoxModel<ComboItem> formCatModel = new DefaultComboBoxModel<>();
            formCatModel.addElement(new ComboItem(0, "-- Select Category --"));
            for (ComboItem category : categories) {
                formCatModel.addElement(category);
            }
            categoryCombo.setModel(formCatModel);
            selectComboById(categoryCombo, prevFormCategoryId);

            DefaultComboBoxModel<ComboItem> filterCatModel = new DefaultComboBoxModel<>();
            filterCatModel.addElement(new ComboItem(0, "All Categories"));
            for (ComboItem category : categories) {
                filterCatModel.addElement(category);
            }
            filterCategoryCombo.setModel(filterCatModel);
            selectComboById(filterCategoryCombo, prevFilterCategoryId);

            DefaultComboBoxModel<ComboItem> supplierModel = new DefaultComboBoxModel<>();
            supplierModel.addElement(new ComboItem(0, "-- Select Supplier --"));
            for (ComboItem supplier : suppliers) {
                supplierModel.addElement(supplier);
            }
            supplierCombo.setModel(supplierModel);
            selectComboById(supplierCombo, prevSupplierId);
        } catch (SQLException ex) {
            showDatabaseError("Failed to load categories and suppliers from MySQL", ex);
        } finally {
            suppressFilterEvents = false;
        }
    }

    private int getSelectedComboId(JComboBox<ComboItem> combo) {
        if (combo == null) {
            return 0;
        }
        ComboItem selected = (ComboItem) combo.getSelectedItem();
        return selected != null ? selected.getId() : 0;
    }

    private void onFilterChanged() {
        if (!suppressFilterEvents) {
            refreshProductTable();
        }
    }

    private void resetFilters() {
        suppressFilterEvents = true;
        searchField.setText("");
        if (filterCategoryCombo.getItemCount() > 0) {
            filterCategoryCombo.setSelectedIndex(0);
        }
        suppressFilterEvents = false;
        loadDropdownOptions();
        refreshProductTable();
    }

    private void refreshProductTable() {
        String keyword = searchField != null ? searchField.getText() : "";
        ComboItem selectedCategory = filterCategoryCombo != null
                ? (ComboItem) filterCategoryCombo.getSelectedItem()
                : null;
        Integer categoryId = selectedCategory != null ? selectedCategory.getId() : 0;

        try {
            displayedProducts = productService.searchAndFilterProducts(keyword, categoryId);
            tableModel.setRowCount(0);

            for (Product product : displayedProducts) {
                tableModel.addRow(new Object[]{
                        product.getProductId(),
                        product.getProductName(),
                        product.getCategoryName(),
                        product.getSupplierName(),
                        String.format("%.2f", product.getPrice()),
                        product.getQuantity(),
                        product.getReorderLevel()
                });
            }
            tableCountLabel.setText("Showing " + displayedProducts.size()
                    + (displayedProducts.size() == 1 ? " product" : " products"));
        } catch (SQLException ex) {
            showDatabaseError("Failed to load products from MySQL", ex);
        }
    }

    private void populateFormFromSelectedRow() {
        int selectedRow = productTable.getSelectedRow();
        if (selectedRow < 0 || selectedRow >= displayedProducts.size()) {
            return;
        }

        Product product = displayedProducts.get(selectedRow);
        productIdField.setText(String.valueOf(product.getProductId()));
        productNameField.setText(product.getProductName());
        selectComboById(categoryCombo, product.getCategoryId());
        selectComboById(supplierCombo, product.getSupplierId());
        priceField.setText(product.getPrice() != null ? product.getPrice().toPlainString() : "");
        quantityField.setText(String.valueOf(product.getQuantity()));
        reorderLevelField.setText(String.valueOf(product.getReorderLevel()));
        UITheme.setValidationMessage(validationLabel, null);
    }

    private void selectComboById(JComboBox<ComboItem> combo, int targetId) {
        for (int i = 0; i < combo.getItemCount(); i++) {
            ComboItem item = combo.getItemAt(i);
            if (item != null && item.getId() == targetId) {
                combo.setSelectedIndex(i);
                return;
            }
        }
        if (combo.getItemCount() > 0) {
            combo.setSelectedIndex(0);
        }
    }

    private void handleAddProduct() {
        UITheme.setValidationMessage(validationLabel, null);
        try {
            Product product = buildProductFromForm(false);
            Product created = productService.addProduct(product);
            refreshProductTable();
            clearFields();
            JOptionPane.showMessageDialog(
                    this,
                    "Product '" + created.getProductName() + "' (ID: " + created.getProductId() + ") added successfully.",
                    "Product Added",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (IllegalArgumentException ex) {
            UITheme.setValidationMessage(validationLabel, ex.getMessage());
        } catch (SQLException ex) {
            showDatabaseError("Unable to add product", ex);
        }
    }

    private void handleUpdateProduct() {
        UITheme.setValidationMessage(validationLabel, null);
        try {
            Product product = buildProductFromForm(true);
            boolean updated = productService.updateProduct(product);
            if (updated) {
                refreshProductTable();
                clearFields();
                JOptionPane.showMessageDialog(
                        this,
                        "Product #" + product.getProductId() + " updated successfully.",
                        "Product Updated",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } else {
                UITheme.setValidationMessage(validationLabel, "Selected product was not found in the database.");
            }
        } catch (IllegalArgumentException ex) {
            UITheme.setValidationMessage(validationLabel, ex.getMessage());
        } catch (SQLException ex) {
            showDatabaseError("Unable to update product", ex);
        }
    }

    private void handleDeleteProduct() {
        UITheme.setValidationMessage(validationLabel, null);
        int productId = parseSelectedProductId();
        if (productId <= 0) {
            UITheme.setValidationMessage(validationLabel, "Please select a product from the table to delete.");
            return;
        }

        String name = productNameField.getText().trim();
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to delete product #" + productId
                        + (name.isEmpty() ? "" : " ('" + name + "')") + "?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            boolean deleted = productService.deleteProduct(productId);
            if (deleted) {
                refreshProductTable();
                clearFields();
                JOptionPane.showMessageDialog(
                        this,
                        "Product #" + productId + " deleted successfully.",
                        "Product Deleted",
                        JOptionPane.INFORMATION_MESSAGE
                );
            } else {
                UITheme.setValidationMessage(validationLabel, "Selected product was not found in the database.");
            }
        } catch (IllegalArgumentException ex) {
            UITheme.setValidationMessage(validationLabel, ex.getMessage());
        } catch (SQLException ex) {
            showDatabaseError("Unable to delete product", ex);
        }
    }

    private Product buildProductFromForm(boolean requireExistingId) {
        int productId = 0;
        if (requireExistingId) {
            productId = parseSelectedProductId();
            if (productId <= 0) {
                throw new IllegalArgumentException("Please select a product from the table to update.");
            }
        }

        String name = productNameField.getText();
        ComboItem selectedCategory = (ComboItem) categoryCombo.getSelectedItem();
        ComboItem selectedSupplier = (ComboItem) supplierCombo.getSelectedItem();
        int categoryId = selectedCategory != null ? selectedCategory.getId() : 0;
        int supplierId = selectedSupplier != null ? selectedSupplier.getId() : 0;

        BigDecimal price = parsePrice(priceField.getText());
        int quantity = parseWholeNumber(quantityField.getText(), "Quantity");
        int reorderLevel = parseWholeNumber(reorderLevelField.getText(), "Reorder level");

        return new Product(productId, name, categoryId, supplierId, price, quantity, reorderLevel);
    }

    private int parseSelectedProductId() {
        String idText = productIdField.getText().trim();
        if (idText.isEmpty() || AUTO_ID_PLACEHOLDER.equals(idText)) {
            return 0;
        }
        try {
            return Integer.parseInt(idText);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private BigDecimal parsePrice(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            throw new IllegalArgumentException("Price is required.");
        }
        try {
            return new BigDecimal(rawText.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Price must be a valid decimal number.");
        }
    }

    private int parseWholeNumber(String rawText, String fieldLabel) {
        if (rawText == null || rawText.isBlank()) {
            throw new IllegalArgumentException(fieldLabel + " is required.");
        }
        try {
            return Integer.parseInt(rawText.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(fieldLabel + " must be a valid whole number.");
        }
    }

    private void clearFields() {
        productIdField.setText(AUTO_ID_PLACEHOLDER);
        productNameField.setText("");
        if (categoryCombo.getItemCount() > 0) {
            categoryCombo.setSelectedIndex(0);
        }
        if (supplierCombo.getItemCount() > 0) {
            supplierCombo.setSelectedIndex(0);
        }
        priceField.setText("");
        quantityField.setText("");
        reorderLevelField.setText("");
        UITheme.setValidationMessage(validationLabel, null);
        productTable.clearSelection();
        productNameField.requestFocusInWindow();
    }

    private void navigateBackToDashboard() {
        if (parentDashboard != null) {
            parentDashboard.showAndRefresh();
        } else {
            new DashboardFrame(authenticatedAdmin).setVisible(true);
        }
        dispose();
    }

    private void openCategoryManagement() {
        new CategoryFrame(authenticatedAdmin, parentDashboard).setVisible(true);
        dispose();
    }

    private void openSupplierManagement() {
        openFrame(new SupplierFrame(authenticatedAdmin, parentDashboard));
    }

    private void openFrame(JFrame frame) {
        frame.setVisible(true);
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
