package ui;

import model.Admin;
import model.ComboItem;
import model.Product;
import model.Sale;
import model.SaleItem;
import service.SaleService;
import util.InvoicePrinter;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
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
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.print.PrinterException;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Sales Management and Billing window supporting product selection, cart management,
 * atomic checkout, sales history search, and built-in Java invoice printing.
 */
public class SalesManagementFrame extends JFrame {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final String[] CART_COLUMNS = {
            "Product Name",
            "Quantity",
            "Unit Price",
            "Subtotal"
    };

    private static final String[] SALES_COLUMNS = {
            "Sale ID",
            "Invoice Number",
            "Date",
            "Customer Name",
            "Phone",
            "Payment",
            "Total Amount"
    };

    private static final String[] SALE_ITEMS_COLUMNS = {
            "Item ID",
            "Product Name",
            "Quantity",
            "Unit Price",
            "Subtotal"
    };

    private static final Color ALT_ROW_BG = new Color(248, 250, 252);
    private static final Color EMERALD_PRIMARY = new Color(5, 150, 105);
    private static final Color EMERALD_HOVER = new Color(4, 120, 87);
    private static final Color EMERALD_PRESS = new Color(6, 95, 70);

    private final Admin authenticatedAdmin;
    private final DashboardFrame parentDashboard;
    private final SaleService saleService;

    private JTabbedPane mainTabs;

    private JTextField customerNameField;
    private JTextField customerPhoneField;
    private JTextField invoiceNumberField;
    private JTextField dateField;

    private JRadioButton cashRadio;
    private JRadioButton cardRadio;
    private JRadioButton upiRadio;

    private JComboBox<ComboItem> productCombo;
    private JTextField availableQtyField;
    private JTextField unitPriceField;
    private JTextField quantityField;
    private JLabel validationLabel;

    private DefaultTableModel cartTableModel;
    private JTable cartTable;
    private JLabel totalAmountLabel;

    private JTextField historySearchField;
    private JComboBox<String> historySearchModeCombo;
    private JLabel totalSalesRevenueLabel;
    private DefaultTableModel salesTableModel;
    private JTable salesTable;
    private DefaultTableModel saleItemsTableModel;

    private final Map<Integer, Product> productById = new LinkedHashMap<>();
    private final List<SaleItem> cartItems = new ArrayList<>();
    private List<Sale> displayedSales = new ArrayList<>();
    private List<SaleItem> selectedSaleItems = new ArrayList<>();
    private Sale lastSavedSale;

    public SalesManagementFrame(Admin authenticatedAdmin) {
        this(authenticatedAdmin, null, new SaleService());
    }

    public SalesManagementFrame(Admin authenticatedAdmin, DashboardFrame parentDashboard) {
        this(authenticatedAdmin, parentDashboard, new SaleService());
    }

    public SalesManagementFrame(
            Admin authenticatedAdmin,
            DashboardFrame parentDashboard,
            SaleService saleService
    ) {
        this.authenticatedAdmin = authenticatedAdmin;
        this.parentDashboard = parentDashboard;
        this.saleService = saleService;

        initializeFrame();
        buildLayout();
        loadProducts();
        generateNewInvoiceMetadata();
        refreshSalesHistory(null, null);
    }

    private void initializeFrame() {
        setTitle("Inventory Management System - Sales Management");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1180, 720));
        setSize(1300, 780);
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

        mainTabs = new JTabbedPane();
        mainTabs.setFont(new Font("Segoe UI", Font.BOLD, 14));
        mainTabs.setBackground(UITheme.SURFACE_LIGHT);
        mainTabs.addTab("Billing & Invoice", buildBillingTab());
        mainTabs.addTab("Sales History", buildSalesHistoryTab());

        rightContainer.add(mainTabs, BorderLayout.CENTER);
        root.add(rightContainer, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(UITheme.NAVY_DARK);
        sidebar.setPreferredSize(new Dimension(240, 780));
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

        addSidebarNavItem(navPanel, "Dashboard", false, e -> navigateBackToDashboard());
        addSidebarNavItem(navPanel, "Products", false, e -> openFrame(new ProductFrame(authenticatedAdmin, parentDashboard)));
        addSidebarNavItem(navPanel, "Categories", false, e -> openFrame(new CategoryFrame(authenticatedAdmin, parentDashboard)));
        addSidebarNavItem(navPanel, "Suppliers", false, e -> openFrame(new SupplierFrame(authenticatedAdmin, parentDashboard)));
        addSidebarNavItem(navPanel, "Stock Management", false, e -> openFrame(new StockManagementFrame(authenticatedAdmin, parentDashboard)));
        addSidebarNavItem(navPanel, "Sales", true, null);
        addSidebarNavItem(navPanel, "Reports", false, e -> openFrame(new ReportsFrame(authenticatedAdmin, parentDashboard)));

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

    private void addSidebarNavItem(
            JPanel navPanel,
            String label,
            boolean active,
            java.awt.event.ActionListener listener
    ) {
        JButton btn = new JButton(label);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setForeground(UITheme.WHITE);
        btn.setBackground(active ? UITheme.BLUE_ACCENT : UITheme.NAVY_DARK);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createEmptyBorder(11, 16, 11, 16));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btn.setAlignmentX(JButton.LEFT_ALIGNMENT);
        if (listener != null) {
            btn.addActionListener(listener);
        }
        navPanel.add(btn);
        navPanel.add(Box.createVerticalStrut(6));
    }

    private JPanel buildTopHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UITheme.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_SUBTLE),
                BorderFactory.createEmptyBorder(16, 26, 16, 26)
        ));

        JLabel title = new JLabel("Sales Management & Billing");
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

    private JPanel buildBillingTab() {
        JPanel panel = new JPanel(new BorderLayout(18, 0));
        panel.setBackground(UITheme.SURFACE_LIGHT);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JScrollPane leftScroll = new JScrollPane(buildBillingLeftColumn());
        leftScroll.setBorder(null);
        leftScroll.setPreferredSize(new Dimension(415, 650));
        leftScroll.getViewport().setBackground(UITheme.SURFACE_LIGHT);
        leftScroll.getVerticalScrollBar().setUnitIncrement(14);

        panel.add(leftScroll, BorderLayout.WEST);
        panel.add(buildCartAndBillingCard(), BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildBillingLeftColumn() {
        JPanel col = new JPanel();
        col.setOpaque(false);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        col.add(buildCustomerAndInvoiceCard());
        col.add(Box.createVerticalStrut(16));
        col.add(buildProductSelectionCard());
        col.add(Box.createVerticalGlue());
        return col;
    }

    private JPanel buildCustomerAndInvoiceCard() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(UITheme.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(16, 18, 16, 18)
        ));
        card.setAlignmentX(JPanel.LEFT_ALIGNMENT);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel title = new JLabel("Customer & Invoice Details");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setForeground(UITheme.NAVY_DARK);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(0, 0, 12, 0);
        card.add(title, gbc);

        customerNameField = UITheme.createTextField();
        customerPhoneField = UITheme.createTextField();

        invoiceNumberField = createReadOnlyField();
        dateField = createReadOnlyField();

        gbc.gridwidth = 1;
        addGridField(card, gbc, 0, 1, "Invoice Number", invoiceNumberField);
        addGridField(card, gbc, 1, 1, "Date", dateField);
        addGridField(card, gbc, 0, 3, "Customer Name", customerNameField);
        addGridField(card, gbc, 1, 3, "Phone Number", customerPhoneField);

        JLabel paymentLbl = UITheme.createFieldLabel("Payment Method");
        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(4, 0, 4, 0);
        card.add(paymentLbl, gbc);

        cashRadio = new JRadioButton("Cash", true);
        cardRadio = new JRadioButton("Card");
        upiRadio = new JRadioButton("UPI");
        ButtonGroup paymentGroup = new ButtonGroup();
        paymentGroup.add(cashRadio);
        paymentGroup.add(cardRadio);
        paymentGroup.add(upiRadio);

        JPanel paymentPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        paymentPanel.setBackground(UITheme.WHITE);
        for (JRadioButton radio : List.of(cashRadio, cardRadio, upiRadio)) {
            radio.setBackground(UITheme.WHITE);
            radio.setFont(new Font("Segoe UI", Font.BOLD, 13));
            radio.setForeground(UITheme.TEXT_PRIMARY);
            paymentPanel.add(radio);
        }

        gbc.gridy = 6;
        gbc.insets = new Insets(0, 0, 0, 0);
        card.add(paymentPanel, gbc);
        return card;
    }

    private JPanel buildProductSelectionCard() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(UITheme.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(16, 18, 16, 18)
        ));
        card.setAlignmentX(JPanel.LEFT_ALIGNMENT);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel title = new JLabel("Product Selection");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setForeground(UITheme.NAVY_DARK);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(0, 0, 12, 0);
        card.add(title, gbc);

        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 4, 0);
        card.add(UITheme.createFieldLabel("Select Product *"), gbc);

        productCombo = new JComboBox<>();
        productCombo.setFont(UITheme.FONT_INPUT);
        productCombo.setBackground(UITheme.WHITE);
        productCombo.setPreferredSize(new Dimension(340, 40));
        productCombo.addActionListener(e -> updateSelectedProductDetails());
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 12, 0);
        card.add(productCombo, gbc);

        availableQtyField = createReadOnlyField();
        unitPriceField = createReadOnlyField();
        quantityField = UITheme.createTextField();

        gbc.gridwidth = 1;
        addGridField(card, gbc, 0, 3, "Available Quantity", availableQtyField);
        addGridField(card, gbc, 1, 3, "Unit Price (Rs.)", unitPriceField);

        gbc.gridx = 0;
        gbc.gridy = 5;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(0, 0, 4, 0);
        card.add(UITheme.createFieldLabel("Quantity *"), gbc);

        gbc.gridy = 6;
        gbc.insets = new Insets(0, 0, 8, 0);
        card.add(quantityField, gbc);

        validationLabel = new JLabel(" ");
        validationLabel.setFont(UITheme.FONT_VALIDATION);
        validationLabel.setForeground(UITheme.ERROR_RED);
        gbc.gridy = 7;
        gbc.insets = new Insets(2, 0, 10, 0);
        card.add(validationLabel, gbc);

        RoundedButton addToCartBtn = UITheme.createPrimaryButton("Add to Cart");
        addToCartBtn.addActionListener(e -> handleAddToCart());
        gbc.gridy = 8;
        gbc.insets = new Insets(0, 0, 0, 0);
        card.add(addToCartBtn, gbc);

        return card;
    }

    private JPanel buildCartAndBillingCard() {
        JPanel card = new JPanel(new BorderLayout(0, 14));
        card.setBackground(UITheme.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(18, 20, 18, 20)
        ));

        JPanel topHeader = new JPanel(new BorderLayout());
        topHeader.setOpaque(false);

        JLabel cartTitle = new JLabel("Shopping Cart");
        cartTitle.setFont(new Font("Segoe UI", Font.BOLD, 17));
        cartTitle.setForeground(UITheme.NAVY_DARK);

        JPanel cartActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        cartActions.setOpaque(false);

        RoundedButton removeItemBtn = UITheme.createDangerOutlineButton("Remove Item");
        removeItemBtn.setPreferredSize(new Dimension(130, 36));
        removeItemBtn.addActionListener(e -> handleRemoveCartItem());

        RoundedButton clearCartBtn = UITheme.createSecondaryButton("Clear Cart");
        clearCartBtn.setPreferredSize(new Dimension(115, 36));
        clearCartBtn.addActionListener(e -> handleClearCart());

        cartActions.add(removeItemBtn);
        cartActions.add(clearCartBtn);

        topHeader.add(cartTitle, BorderLayout.WEST);
        topHeader.add(cartActions, BorderLayout.EAST);

        cartTableModel = new DefaultTableModel(CART_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        cartTable = new JTable(cartTableModel);
        styleCartTable(cartTable);

        JScrollPane cartScroll = new JScrollPane(cartTable);
        cartScroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1));
        cartScroll.getViewport().setBackground(UITheme.WHITE);

        JPanel footer = new JPanel(new BorderLayout(0, 14));
        footer.setOpaque(false);

        JPanel totalBanner = new JPanel(new BorderLayout());
        totalBanner.setBackground(UITheme.SURFACE_LIGHT);
        totalBanner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(14, 18, 14, 18)
        ));

        JLabel totalCaption = new JLabel("TOTAL AMOUNT");
        totalCaption.setFont(new Font("Segoe UI", Font.BOLD, 14));
        totalCaption.setForeground(UITheme.TEXT_MUTED);

        totalAmountLabel = new JLabel("Rs. 0.00");
        totalAmountLabel.setFont(new Font("Segoe UI", Font.BOLD, 24));
        totalAmountLabel.setForeground(UITheme.NAVY_DARK);

        totalBanner.add(totalCaption, BorderLayout.WEST);
        totalBanner.add(totalAmountLabel, BorderLayout.EAST);

        JPanel billingButtons = new JPanel(new GridLayout(1, 4, 10, 0));
        billingButtons.setOpaque(false);

        RoundedButton generateInvoiceBtn = UITheme.createSecondaryButton("Generate Invoice");
        RoundedButton saveSaleBtn = new RoundedButton(
                "Save Sale",
                EMERALD_PRIMARY,
                EMERALD_HOVER,
                EMERALD_PRESS,
                UITheme.WHITE,
                null,
                14
        );
        RoundedButton printInvoiceBtn = UITheme.createPrimaryButton("Print Invoice");
        RoundedButton viewHistoryBtn = new RoundedButton(
                "View Sales History",
                UITheme.BLUE_PRIMARY,
                UITheme.NAVY_DARK,
                UITheme.BLUE_ACCENT_PRESS,
                UITheme.WHITE,
                null,
                14
        );

        generateInvoiceBtn.addActionListener(e -> handleGenerateInvoice());
        saveSaleBtn.addActionListener(e -> handleSaveSale());
        printInvoiceBtn.addActionListener(e -> handlePrintCurrentOrSavedInvoice());
        viewHistoryBtn.addActionListener(e -> {
            refreshSalesHistory(null, null);
            mainTabs.setSelectedIndex(1);
        });

        billingButtons.add(generateInvoiceBtn);
        billingButtons.add(saveSaleBtn);
        billingButtons.add(printInvoiceBtn);
        billingButtons.add(viewHistoryBtn);

        footer.add(totalBanner, BorderLayout.NORTH);
        footer.add(billingButtons, BorderLayout.SOUTH);

        card.add(topHeader, BorderLayout.NORTH);
        card.add(cartScroll, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildSalesHistoryTab() {
        JPanel panel = new JPanel(new BorderLayout(0, 14));
        panel.setBackground(UITheme.SURFACE_LIGHT);
        panel.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));

        JPanel topCard = new JPanel(new BorderLayout(0, 12));
        topCard.setBackground(UITheme.WHITE);
        topCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(16, 18, 16, 18)
        ));

        JPanel toolbar = new JPanel(new GridBagLayout());
        toolbar.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 0, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.weightx = 0;
        toolbar.add(UITheme.createFieldLabel("Search By:"), gbc);

        historySearchModeCombo = new JComboBox<>(new String[]{"Invoice Number", "Customer"});
        historySearchModeCombo.setFont(UITheme.FONT_INPUT);
        historySearchModeCombo.setBackground(UITheme.WHITE);
        historySearchModeCombo.setPreferredSize(new Dimension(150, 38));
        gbc.gridx = 1;
        gbc.weightx = 0;
        toolbar.add(historySearchModeCombo, gbc);

        historySearchField = UITheme.createTextField();
        historySearchField.setPreferredSize(new Dimension(240, 38));
        historySearchField.addActionListener(e -> handleHistorySearch());
        gbc.gridx = 2;
        gbc.weightx = 1.0;
        toolbar.add(historySearchField, gbc);

        RoundedButton searchBtn = UITheme.createPrimaryButton("Search");
        searchBtn.setPreferredSize(new Dimension(105, 38));
        searchBtn.addActionListener(e -> handleHistorySearch());
        gbc.gridx = 3;
        gbc.weightx = 0;
        toolbar.add(searchBtn, gbc);

        RoundedButton refreshBtn = UITheme.createSecondaryButton("Refresh");
        refreshBtn.setPreferredSize(new Dimension(105, 38));
        refreshBtn.addActionListener(e -> {
            historySearchField.setText("");
            refreshSalesHistory(null, null);
        });
        gbc.gridx = 4;
        gbc.weightx = 0;
        toolbar.add(refreshBtn, gbc);

        totalSalesRevenueLabel = new JLabel("Total Sales: Rs. 0.00");
        totalSalesRevenueLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
        totalSalesRevenueLabel.setForeground(UITheme.NAVY_DARK);
        gbc.gridx = 5;
        gbc.weightx = 0;
        gbc.insets = new Insets(0, 10, 0, 0);
        toolbar.add(totalSalesRevenueLabel, gbc);

        salesTableModel = new DefaultTableModel(SALES_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        salesTable = new JTable(salesTableModel);
        styleSalesTable(salesTable);
        salesTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedSaleItems();
            }
        });

        JScrollPane salesScroll = new JScrollPane(salesTable);
        salesScroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1));
        salesScroll.getViewport().setBackground(UITheme.WHITE);

        topCard.add(toolbar, BorderLayout.NORTH);
        topCard.add(salesScroll, BorderLayout.CENTER);

        JPanel bottomCard = new JPanel(new BorderLayout(0, 10));
        bottomCard.setBackground(UITheme.WHITE);
        bottomCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(14, 18, 16, 18)
        ));

        JPanel itemsHeader = new JPanel(new BorderLayout());
        itemsHeader.setOpaque(false);

        JLabel itemsTitle = new JLabel("Selected Invoice Line Items");
        itemsTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        itemsTitle.setForeground(UITheme.NAVY_DARK);

        JPanel itemActionButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        itemActionButtons.setOpaque(false);

        RoundedButton previewSelectedBtn = UITheme.createSecondaryButton("Preview Invoice");
        previewSelectedBtn.setPreferredSize(new Dimension(145, 34));
        previewSelectedBtn.addActionListener(e -> handlePreviewSelectedSaleInvoice());

        RoundedButton printSelectedBtn = UITheme.createPrimaryButton("Print Invoice");
        printSelectedBtn.setPreferredSize(new Dimension(130, 34));
        printSelectedBtn.addActionListener(e -> handlePrintSelectedSaleInvoice());

        itemActionButtons.add(previewSelectedBtn);
        itemActionButtons.add(printSelectedBtn);

        itemsHeader.add(itemsTitle, BorderLayout.WEST);
        itemsHeader.add(itemActionButtons, BorderLayout.EAST);

        saleItemsTableModel = new DefaultTableModel(SALE_ITEMS_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable saleItemsTable = new JTable(saleItemsTableModel);
        styleSaleItemsTable(saleItemsTable);

        JScrollPane itemsScroll = new JScrollPane(saleItemsTable);
        itemsScroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1));
        itemsScroll.getViewport().setBackground(UITheme.WHITE);

        bottomCard.add(itemsHeader, BorderLayout.NORTH);
        bottomCard.add(itemsScroll, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, topCard, bottomCard);
        split.setResizeWeight(0.6);
        split.setDividerSize(8);
        split.setBorder(null);
        split.setBackground(UITheme.SURFACE_LIGHT);

        panel.add(split, BorderLayout.CENTER);
        return panel;
    }

    private void addGridField(JPanel panel, GridBagConstraints gbc, int col, int labelRow, String label, Component comp) {
        Insets insets = col == 0 ? new Insets(0, 0, 4, 8) : new Insets(0, 8, 4, 0);
        gbc.gridx = col;
        gbc.gridy = labelRow;
        gbc.insets = insets;
        panel.add(UITheme.createFieldLabel(label), gbc);

        gbc.gridy = labelRow + 1;
        gbc.insets = col == 0 ? new Insets(0, 0, 10, 8) : new Insets(0, 8, 10, 0);
        panel.add(comp, gbc);
    }

    private JTextField createReadOnlyField() {
        JTextField field = UITheme.createTextField();
        field.setEditable(false);
        field.setBackground(UITheme.SURFACE_LIGHT);
        field.setForeground(UITheme.NAVY_DARK);
        field.setPreferredSize(new Dimension(160, 38));
        return field;
    }

    private void styleCartTable(JTable table) {
        configureBaseTable(table);
        DefaultTableCellRenderer renderer = createAlignedRenderer(new int[]{SwingConstants.LEFT, SwingConstants.CENTER, SwingConstants.RIGHT, SwingConstants.RIGHT});
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }
    }

    private void styleSalesTable(JTable table) {
        configureBaseTable(table);
        DefaultTableCellRenderer renderer = createAlignedRenderer(new int[]{
                SwingConstants.CENTER, SwingConstants.LEFT, SwingConstants.LEFT,
                SwingConstants.LEFT, SwingConstants.LEFT, SwingConstants.CENTER, SwingConstants.RIGHT
        });
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }
    }

    private void styleSaleItemsTable(JTable table) {
        configureBaseTable(table);
        DefaultTableCellRenderer renderer = createAlignedRenderer(new int[]{
                SwingConstants.CENTER, SwingConstants.LEFT, SwingConstants.CENTER,
                SwingConstants.RIGHT, SwingConstants.RIGHT
        });
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }
    }

    private DefaultTableCellRenderer createAlignedRenderer(int[] alignments) {
        return new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column
            ) {
                Component comp = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                setHorizontalAlignment(column < alignments.length ? alignments[column] : SwingConstants.LEFT);
                if (!isSelected) {
                    comp.setBackground(row % 2 == 0 ? UITheme.WHITE : ALT_ROW_BG);
                    comp.setForeground(UITheme.TEXT_PRIMARY);
                }
                return comp;
            }
        };
    }

    private void configureBaseTable(JTable table) {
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
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 36));
        header.setReorderingAllowed(false);
    }

    private void loadProducts() {
        ComboItem previous = (ComboItem) productCombo.getSelectedItem();
        int prevId = previous != null ? previous.getId() : 0;
        try {
            List<Product> products = saleService.getAllProducts();
            products.sort(Comparator.comparing(Product::getProductName, String.CASE_INSENSITIVE_ORDER));
            productById.clear();

            DefaultComboBoxModel<ComboItem> model = new DefaultComboBoxModel<>();
            model.addElement(new ComboItem(0, "-- Select Product --"));
            for (Product product : products) {
                productById.put(product.getProductId(), product);
                model.addElement(new ComboItem(product.getProductId(), product.getProductName()));
            }
            productCombo.setModel(model);
            selectProductComboById(prevId);
            updateSelectedProductDetails();
        } catch (SQLException ex) {
            showDatabaseError("Failed to load products from MySQL", ex);
        }
    }

    private void selectProductComboById(int productId) {
        for (int i = 0; i < productCombo.getItemCount(); i++) {
            ComboItem item = productCombo.getItemAt(i);
            if (item != null && item.getId() == productId) {
                productCombo.setSelectedIndex(i);
                return;
            }
        }
        if (productCombo.getItemCount() > 0) {
            productCombo.setSelectedIndex(0);
        }
    }

    private void updateSelectedProductDetails() {
        ComboItem selected = (ComboItem) productCombo.getSelectedItem();
        if (selected == null || selected.getId() <= 0) {
            availableQtyField.setText("--");
            unitPriceField.setText("--");
            return;
        }
        Product product = productById.get(selected.getId());
        if (product == null) {
            return;
        }
        int remainingAfterCart = Math.max(0, product.getQuantity() - getCartQuantityForProduct(product.getProductId()));
        availableQtyField.setText(String.valueOf(remainingAfterCart));
        unitPriceField.setText(String.format("%.2f", product.getPrice()));
    }

    private int getCartQuantityForProduct(int productId) {
        for (SaleItem item : cartItems) {
            if (item.getProductId() == productId) {
                return item.getQuantity();
            }
        }
        return 0;
    }

    private void generateNewInvoiceMetadata() {
        dateField.setText(LocalDateTime.now().format(DATE_FORMATTER));
        try {
            invoiceNumberField.setText(saleService.generateInvoiceNumber());
        } catch (SQLException ex) {
            invoiceNumberField.setText("INV-" + System.currentTimeMillis() % 1000000);
        }
    }

    private void handleAddToCart() {
        UITheme.setValidationMessage(validationLabel, null);
        ComboItem selected = (ComboItem) productCombo.getSelectedItem();
        int productId = selected != null ? selected.getId() : 0;
        if (productId <= 0) {
            UITheme.setValidationMessage(validationLabel, "Please select a product.");
            return;
        }

        String rawQty = quantityField.getText();
        if (rawQty == null || rawQty.isBlank()) {
            UITheme.setValidationMessage(validationLabel, "Please enter a quantity.");
            quantityField.requestFocusInWindow();
            return;
        }
        int qty;
        try {
            qty = Integer.parseInt(rawQty.trim());
        } catch (NumberFormatException ex) {
            UITheme.setValidationMessage(validationLabel, "Quantity must be a valid whole number.");
            quantityField.requestFocusInWindow();
            return;
        }

        try {
            int existingQty = getCartQuantityForProduct(productId);
            SaleItem prepared = saleService.prepareCartItem(productId, qty, existingQty);

            boolean merged = false;
            for (SaleItem existing : cartItems) {
                if (existing.getProductId() == productId) {
                    int combinedQty = existing.getQuantity() + prepared.getQuantity();
                    existing.setQuantity(combinedQty);
                    existing.setUnitPrice(prepared.getUnitPrice());
                    existing.setSubtotal(saleService.calculateSubtotal(prepared.getUnitPrice(), combinedQty));
                    merged = true;
                    break;
                }
            }
            if (!merged) {
                cartItems.add(prepared);
            }

            quantityField.setText("");
            refreshCartTable();
            updateSelectedProductDetails();
        } catch (IllegalArgumentException | IllegalStateException ex) {
            UITheme.setValidationMessage(validationLabel, ex.getMessage());
        } catch (SQLException ex) {
            showDatabaseError("Unable to verify product price/stock", ex);
        }
    }

    private void handleRemoveCartItem() {
        int row = cartTable.getSelectedRow();
        if (row < 0 || row >= cartItems.size()) {
            UITheme.setValidationMessage(validationLabel, "Select an item in the cart to remove.");
            return;
        }
        cartItems.remove(row);
        refreshCartTable();
        updateSelectedProductDetails();
    }

    private void handleClearCart() {
        cartItems.clear();
        refreshCartTable();
        updateSelectedProductDetails();
        UITheme.setValidationMessage(validationLabel, null);
    }

    private void refreshCartTable() {
        cartTableModel.setRowCount(0);
        for (SaleItem item : cartItems) {
            cartTableModel.addRow(new Object[]{
                    item.getProductName(),
                    item.getQuantity(),
                    String.format("%.2f", item.getUnitPrice()),
                    String.format("%.2f", item.getSubtotal())
            });
        }
        BigDecimal total = saleService.calculateTotal(cartItems);
        totalAmountLabel.setText(String.format("Rs. %.2f", total));
    }

    private void handleGenerateInvoice() {
        UITheme.setValidationMessage(validationLabel, null);
        generateNewInvoiceMetadata();
        if (!cartItems.isEmpty()) {
            Sale previewSale = buildDraftSale();
            showInvoicePreviewDialog(previewSale, cartItems, false);
        } else if (lastSavedSale != null && !lastSavedSale.getItems().isEmpty()) {
            showInvoicePreviewDialog(lastSavedSale, lastSavedSale.getItems(), true);
        } else {
            JOptionPane.showMessageDialog(
                    this,
                    "New invoice number generated: " + invoiceNumberField.getText(),
                    "Invoice Generated",
                    JOptionPane.INFORMATION_MESSAGE
            );
        }
    }

    private void handleSaveSale() {
        UITheme.setValidationMessage(validationLabel, null);
        if (cartItems.isEmpty()) {
            UITheme.setValidationMessage(validationLabel, "Add at least one product to the cart before saving.");
            return;
        }

        Sale sale = buildDraftSale();
        try {
            Sale saved = saleService.completeSale(sale, new ArrayList<>(cartItems));
            lastSavedSale = saved;

            cartItems.clear();
            refreshCartTable();
            customerNameField.setText("");
            customerPhoneField.setText("");
            quantityField.setText("");
            loadProducts();
            generateNewInvoiceMetadata();
            refreshSalesHistory(null, null);

            int printChoice = JOptionPane.showConfirmDialog(
                    this,
                    "Sale saved successfully!\n"
                            + "Invoice Number: " + saved.getInvoiceNumber() + "\n"
                            + "Total Amount: Rs. " + String.format("%.2f", saved.getTotalAmount()) + "\n\n"
                            + "Would you like to preview/print the invoice now?",
                    "Sale Completed",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.INFORMATION_MESSAGE
            );
            if (printChoice == JOptionPane.YES_OPTION) {
                showInvoicePreviewDialog(saved, saved.getItems(), true);
            }
        } catch (IllegalArgumentException | IllegalStateException ex) {
            UITheme.setValidationMessage(validationLabel, ex.getMessage());
        } catch (SQLException ex) {
            showDatabaseError("Failed to save sale", ex);
        }
    }

    private void handlePrintCurrentOrSavedInvoice() {
        if (lastSavedSale != null && !lastSavedSale.getItems().isEmpty() && cartItems.isEmpty()) {
            printSaleWithErrorHandling(lastSavedSale, lastSavedSale.getItems());
            return;
        }
        if (!cartItems.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please click 'Save Sale' first to record this transaction before printing the final invoice.",
                    "Save Sale Required",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }
        JOptionPane.showMessageDialog(
                this,
                "No invoice available to print. Complete a sale or select an invoice from Sales History.",
                "No Invoice Selected",
                JOptionPane.WARNING_MESSAGE
        );
    }

    private Sale buildDraftSale() {
        String payment = "Cash";
        if (cardRadio.isSelected()) {
            payment = "Card";
        } else if (upiRadio.isSelected()) {
            payment = "UPI";
        }
        Integer adminId = authenticatedAdmin != null && authenticatedAdmin.getAdminId() > 0
                ? authenticatedAdmin.getAdminId()
                : null;

        Sale sale = new Sale(
                invoiceNumberField.getText(),
                customerNameField.getText(),
                customerPhoneField.getText(),
                saleService.calculateTotal(cartItems),
                payment,
                adminId
        );
        sale.setSaleDate(LocalDateTime.now());
        return sale;
    }

    private void handleHistorySearch() {
        String keyword = historySearchField.getText();
        String mode = (String) historySearchModeCombo.getSelectedItem();
        refreshSalesHistory(keyword, mode);
    }

    private void refreshSalesHistory(String keyword, String searchMode) {
        try {
            if (keyword == null || keyword.isBlank()) {
                displayedSales = saleService.getAllSales();
            } else if ("Customer".equals(searchMode)) {
                displayedSales = saleService.searchSalesByCustomer(keyword);
            } else {
                displayedSales = saleService.searchSalesByInvoice(keyword);
            }

            salesTableModel.setRowCount(0);
            for (Sale sale : displayedSales) {
                salesTableModel.addRow(new Object[]{
                        sale.getSaleId(),
                        sale.getInvoiceNumber(),
                        sale.getSaleDate() != null ? sale.getSaleDate().format(DATE_FORMATTER) : "",
                        sale.getCustomerName() != null ? sale.getCustomerName() : "Walk-in Customer",
                        sale.getCustomerPhone() != null ? sale.getCustomerPhone() : "",
                        sale.getPaymentMethod(),
                        String.format("%.2f", sale.getTotalAmount())
                });
            }

            saleItemsTableModel.setRowCount(0);
            selectedSaleItems = new ArrayList<>();

            BigDecimal totalRevenue = saleService.calculateTotalSales();
            totalSalesRevenueLabel.setText(String.format("Total Sales: Rs. %.2f", totalRevenue));
        } catch (SQLException ex) {
            showDatabaseError("Failed to load sales history", ex);
        }
    }

    private void loadSelectedSaleItems() {
        int row = salesTable.getSelectedRow();
        if (row < 0 || row >= displayedSales.size()) {
            saleItemsTableModel.setRowCount(0);
            selectedSaleItems = new ArrayList<>();
            return;
        }

        Sale selectedSale = displayedSales.get(row);
        try {
            selectedSaleItems = saleService.getSaleItems(selectedSale.getSaleId());
            saleItemsTableModel.setRowCount(0);
            for (SaleItem item : selectedSaleItems) {
                saleItemsTableModel.addRow(new Object[]{
                        item.getSaleItemId(),
                        item.getProductName(),
                        item.getQuantity(),
                        String.format("%.2f", item.getUnitPrice()),
                        String.format("%.2f", item.getSubtotal())
                });
            }
        } catch (SQLException ex) {
            showDatabaseError("Failed to load sale items", ex);
        }
    }

    private Sale getSelectedHistorySaleWithItems() {
        int row = salesTable.getSelectedRow();
        if (row < 0 || row >= displayedSales.size()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Please select a sale from the Sales History table.",
                    "No Sale Selected",
                    JOptionPane.WARNING_MESSAGE
            );
            return null;
        }
        Sale sale = displayedSales.get(row);
        if (selectedSaleItems.isEmpty()) {
            loadSelectedSaleItems();
        }
        sale.setItems(selectedSaleItems);
        return sale;
    }

    private void handlePreviewSelectedSaleInvoice() {
        Sale sale = getSelectedHistorySaleWithItems();
        if (sale != null && !sale.getItems().isEmpty()) {
            showInvoicePreviewDialog(sale, sale.getItems(), true);
        }
    }

    private void handlePrintSelectedSaleInvoice() {
        Sale sale = getSelectedHistorySaleWithItems();
        if (sale != null && !sale.getItems().isEmpty()) {
            printSaleWithErrorHandling(sale, sale.getItems());
        }
    }

    private void showInvoicePreviewDialog(Sale sale, List<SaleItem> items, boolean allowPrint) {
        JDialog dialog = new JDialog(this, "Invoice Preview - " + sale.getInvoiceNumber(), true);
        dialog.setSize(600, 520);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(0, 12));

        JTextArea previewArea = new JTextArea(InvoicePrinter.formatInvoiceText(sale, items));
        previewArea.setEditable(false);
        previewArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        previewArea.setBackground(UITheme.WHITE);
        previewArea.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JPanel buttonBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        buttonBar.setBackground(UITheme.SURFACE_LIGHT);

        if (allowPrint) {
            RoundedButton printBtn = UITheme.createPrimaryButton("Print Invoice");
            printBtn.setPreferredSize(new Dimension(135, 36));
            printBtn.addActionListener(e -> printSaleWithErrorHandling(sale, items));
            buttonBar.add(printBtn);
        }

        RoundedButton closeBtn = UITheme.createSecondaryButton("Close");
        closeBtn.setPreferredSize(new Dimension(100, 36));
        closeBtn.addActionListener(e -> dialog.dispose());
        buttonBar.add(closeBtn);

        dialog.add(new JScrollPane(previewArea), BorderLayout.CENTER);
        dialog.add(buttonBar, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void printSaleWithErrorHandling(Sale sale, List<SaleItem> items) {
        try {
            boolean printed = InvoicePrinter.printInvoice(sale, items);
            if (printed) {
                JOptionPane.showMessageDialog(
                        this,
                        "Invoice '" + sale.getInvoiceNumber() + "' sent to printer.",
                        "Print Complete",
                        JOptionPane.INFORMATION_MESSAGE
                );
            }
        } catch (PrinterException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Unable to print invoice:\n" + ex.getMessage(),
                    "Print Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void navigateBackToDashboard() {
        if (parentDashboard != null) {
            parentDashboard.showAndRefresh();
        } else {
            new DashboardFrame(authenticatedAdmin).setVisible(true);
        }
        dispose();
    }

    private void openFrame(JFrame targetFrame) {
        targetFrame.setVisible(true);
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
