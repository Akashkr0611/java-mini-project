package ui;

import model.Admin;
import model.DashboardStats;
import model.Product;
import model.Sale;
import model.User;
import service.DashboardService;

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
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Main administrator dashboard displaying sidebar navigation, quick-access module buttons,
 * six live MySQL statistic cards, recent sales, and low-stock alerts.
 */
public class DashboardFrame extends JFrame {

    private static final String CARD_DASHBOARD = "Dashboard";
    private static final String NAV_PRODUCTS = "Products";
    private static final String NAV_CATEGORIES = "Categories";
    private static final String NAV_SUPPLIERS = "Suppliers";
    private static final String NAV_STOCK = "Stock Management";
    private static final String NAV_SALES = "Sales";
    private static final String NAV_REPORTS = "Reports";

    private static final String[] MODULE_NAV_ITEMS = {
            CARD_DASHBOARD,
            NAV_PRODUCTS,
            NAV_CATEGORIES,
            NAV_SUPPLIERS,
            NAV_STOCK,
            NAV_SALES,
            NAV_REPORTS
    };

    private static final String[] RECENT_SALES_COLUMNS = {
            "Invoice #",
            "Customer",
            "Payment",
            "Total",
            "Date"
    };

    private static final String[] LOW_STOCK_COLUMNS = {
            "ID",
            "Product Name",
            "Category",
            "In Stock",
            "Reorder"
    };

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final Color SIDEBAR_HOVER = new Color(25, 56, 98);
    private static final Color SIDEBAR_ACTIVE = UITheme.BLUE_ACCENT;
    private static final Color COLOR_TEAL = new Color(2, 132, 199);
    private static final Color COLOR_INDIGO = new Color(79, 70, 229);
    private static final Color COLOR_EMERALD = new Color(5, 150, 105);
    private static final Color COLOR_AMBER = new Color(217, 119, 6);
    private static final Color ALT_ROW_BG = new Color(248, 250, 252);
    private static final Color LOW_STOCK_BG = new Color(254, 226, 226);
    private static final Color LOW_STOCK_FG = new Color(185, 28, 28);

    private final User authenticatedUser;
    private final Admin authenticatedAdmin;
    private final DashboardService dashboardService;

    private final Map<String, SidebarNavButton> navButtons = new LinkedHashMap<>();
    private final CardLayout contentCardLayout = new CardLayout();
    private final JPanel contentCardPanel = new JPanel(contentCardLayout);

    private JLabel headerSectionTitle;
    private JLabel statusBannerLabel;
    private RoundedButton refreshButton;

    private StatCard totalProductsCard;
    private StatCard totalCategoriesCard;
    private StatCard totalSuppliersCard;
    private StatCard totalStockCard;
    private StatCard totalSalesCard;
    private StatCard lowStockCard;

    private DefaultTableModel recentSalesModel;
    private DefaultTableModel lowStockModel;

    public DashboardFrame(Admin authenticatedAdmin) {
        this(null, authenticatedAdmin, new DashboardService());
    }

    public DashboardFrame(User authenticatedUser, Admin authenticatedAdmin) {
        this(authenticatedUser, authenticatedAdmin, new DashboardService());
    }

    public DashboardFrame(Admin authenticatedAdmin, DashboardService dashboardService) {
        this(null, authenticatedAdmin, dashboardService);
    }

    public DashboardFrame(User authenticatedUser, Admin authenticatedAdmin, DashboardService dashboardService) {
        if (authenticatedUser == null && authenticatedAdmin == null) {
            throw new IllegalStateException("Authentication is required to access the Dashboard.");
        }
        this.authenticatedUser = authenticatedUser;
        this.authenticatedAdmin = authenticatedAdmin != null ? authenticatedAdmin : buildAdminFromUser(authenticatedUser);
        this.dashboardService = dashboardService;
        initializeFrame();
        buildLayout();
        selectNavigation(CARD_DASHBOARD);
    }

    public User getAuthenticatedUser() {
        return authenticatedUser;
    }

    public Admin getAuthenticatedAdmin() {
        return authenticatedAdmin;
    }

    private Admin buildAdminFromUser(User user) {
        Admin admin = new Admin();
        admin.setAdminId(0);
        admin.setUsername(user.getUsername());
        admin.setFullName(user.getUsername() + " (" + user.getRole() + ")");
        return admin;
    }

    private void initializeFrame() {
        setTitle("Inventory Management System - Admin Dashboard");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1080, 680));
        setSize(1240, 780);
        setLocationRelativeTo(null);
    }

    private void buildLayout() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.SURFACE_LIGHT);

        root.add(buildSidebar(), BorderLayout.WEST);

        JPanel rightContainer = new JPanel(new BorderLayout());
        rightContainer.setBackground(UITheme.SURFACE_LIGHT);
        rightContainer.add(buildTopHeader(), BorderLayout.NORTH);

        buildContentCards();
        rightContainer.add(contentCardPanel, BorderLayout.CENTER);

        root.add(rightContainer, BorderLayout.CENTER);
        setContentPane(root);
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(UITheme.NAVY_DARK);
        sidebar.setPreferredSize(new Dimension(250, 780));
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

        JPanel navList = new JPanel();
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));

        for (String item : MODULE_NAV_ITEMS) {
            SidebarNavButton navButton = new SidebarNavButton(item);
            navButton.addActionListener(e -> selectNavigation(item));
            navButtons.put(item, navButton);
            navList.add(navButton);
            navList.add(Box.createVerticalStrut(6));
        }

        JPanel footerPanel = new JPanel(new BorderLayout());
        footerPanel.setOpaque(false);
        footerPanel.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));

        RoundedButton logoutButton = new RoundedButton(
                "Logout",
                new Color(185, 28, 28),
                new Color(220, 38, 38),
                new Color(153, 27, 27),
                UITheme.WHITE,
                null,
                12
        );
        logoutButton.setPreferredSize(new Dimension(218, 42));
        logoutButton.addActionListener(e -> handleLogout());
        footerPanel.add(logoutButton, BorderLayout.CENTER);

        sidebar.add(brandBox, BorderLayout.NORTH);
        sidebar.add(navList, BorderLayout.CENTER);
        sidebar.add(footerPanel, BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel buildTopHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UITheme.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UITheme.BORDER_SUBTLE),
                BorderFactory.createEmptyBorder(16, 28, 16, 28)
        ));

        headerSectionTitle = new JLabel(CARD_DASHBOARD);
        headerSectionTitle.setFont(new Font("Segoe UI", Font.BOLD, 20));
        headerSectionTitle.setForeground(UITheme.NAVY_DARK);

        JPanel rightActions = new JPanel();
        rightActions.setOpaque(false);
        rightActions.setLayout(new BoxLayout(rightActions, BoxLayout.X_AXIS));

        String adminText = authenticatedAdmin != null
                ? authenticatedAdmin.getFullName() + " (@" + authenticatedAdmin.getUsername() + ")"
                : "Administrator";
        JLabel adminLabel = new JLabel("Admin: " + adminText);
        adminLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        adminLabel.setForeground(UITheme.TEXT_MUTED);

        refreshButton = UITheme.createPrimaryButton("Refresh");
        refreshButton.setPreferredSize(new Dimension(110, 36));
        refreshButton.setMaximumSize(new Dimension(110, 36));
        refreshButton.addActionListener(e -> loadStatisticsAsync());

        rightActions.add(adminLabel);
        rightActions.add(Box.createHorizontalStrut(18));
        rightActions.add(refreshButton);

        header.add(headerSectionTitle, BorderLayout.WEST);
        header.add(rightActions, BorderLayout.EAST);
        return header;
    }

    private void buildContentCards() {
        contentCardPanel.setBackground(UITheme.SURFACE_LIGHT);
        contentCardPanel.add(buildDashboardOverviewPanel(), CARD_DASHBOARD);

        for (String item : MODULE_NAV_ITEMS) {
            if (!CARD_DASHBOARD.equals(item)) {
                contentCardPanel.add(buildModulePlaceholderPanel(item), item);
            }
        }
    }

    private JScrollPane buildDashboardOverviewPanel() {
        JPanel container = new JPanel();
        container.setBackground(UITheme.SURFACE_LIGHT);
        container.setLayout(new BoxLayout(container, BoxLayout.Y_AXIS));
        container.setBorder(BorderFactory.createEmptyBorder(22, 26, 26, 26));

        JPanel welcomeBanner = new JPanel(new BorderLayout());
        welcomeBanner.setBackground(UITheme.BLUE_PRIMARY);
        welcomeBanner.setBorder(BorderFactory.createEmptyBorder(20, 26, 20, 26));
        welcomeBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
        welcomeBanner.setAlignmentX(JPanel.LEFT_ALIGNMENT);

        JPanel welcomeTextPanel = new JPanel();
        welcomeTextPanel.setOpaque(false);
        welcomeTextPanel.setLayout(new BoxLayout(welcomeTextPanel, BoxLayout.Y_AXIS));

        JLabel welcomeTitle = new JLabel("Welcome to Inventory Management System");
        welcomeTitle.setFont(new Font("Segoe UI", Font.BOLD, 22));
        welcomeTitle.setForeground(UITheme.WHITE);

        String greetingName = authenticatedAdmin != null ? authenticatedAdmin.getFullName() : "Administrator";
        JLabel welcomeSubtitle = new JLabel(
                "Hello, " + greetingName + ". Monitor real-time inventory metrics, sales, and low-stock alerts from MySQL."
        );
        welcomeSubtitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        welcomeSubtitle.setForeground(UITheme.BLUE_SOFT);

        welcomeTextPanel.add(welcomeTitle);
        welcomeTextPanel.add(Box.createVerticalStrut(6));
        welcomeTextPanel.add(welcomeSubtitle);
        welcomeBanner.add(welcomeTextPanel, BorderLayout.CENTER);

        statusBannerLabel = new JLabel(" ");
        statusBannerLabel.setFont(UITheme.FONT_VALIDATION);
        statusBannerLabel.setForeground(UITheme.TEXT_MUTED);
        statusBannerLabel.setBorder(BorderFactory.createEmptyBorder(8, 2, 8, 2));
        statusBannerLabel.setAlignmentX(JLabel.LEFT_ALIGNMENT);

        JPanel cardsGrid = new JPanel(new GridLayout(2, 3, 18, 18));
        cardsGrid.setOpaque(false);
        cardsGrid.setAlignmentX(JPanel.LEFT_ALIGNMENT);
        cardsGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 320));

        totalProductsCard = new StatCard("Total Products", "Registered catalog items", UITheme.BLUE_ACCENT);
        totalCategoriesCard = new StatCard("Total Categories", "Active product categories", UITheme.BLUE_PRIMARY);
        totalSuppliersCard = new StatCard("Total Suppliers", "Verified supply partners", COLOR_TEAL);
        totalStockCard = new StatCard("Total Stock Quantity", "Units currently in stock", COLOR_INDIGO);
        totalSalesCard = new StatCard("Total Sales", "Cumulative sales revenue", COLOR_EMERALD);
        lowStockCard = new StatCard("Low Stock Products", "At or below reorder level", COLOR_AMBER);

        cardsGrid.add(totalProductsCard);
        cardsGrid.add(totalCategoriesCard);
        cardsGrid.add(totalSuppliersCard);
        cardsGrid.add(totalStockCard);
        cardsGrid.add(totalSalesCard);
        cardsGrid.add(lowStockCard);

        JPanel quickNavPanel = buildQuickNavigationBar();
        JPanel tablesRow = buildDashboardTablesSection();

        container.add(welcomeBanner);
        container.add(statusBannerLabel);
        container.add(cardsGrid);
        container.add(Box.createVerticalStrut(18));
        container.add(quickNavPanel);
        container.add(Box.createVerticalStrut(18));
        container.add(tablesRow);

        JScrollPane scrollPane = new JScrollPane(container);
        scrollPane.setBorder(null);
        scrollPane.getViewport().setBackground(UITheme.SURFACE_LIGHT);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        return scrollPane;
    }

    private JPanel buildQuickNavigationBar() {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(UITheme.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(14, 18, 16, 18)
        ));
        card.setAlignmentX(JPanel.LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 105));

        JLabel title = new JLabel("Quick Navigation");
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        title.setForeground(UITheme.NAVY_DARK);

        JPanel buttonsRow = new JPanel(new GridLayout(1, 5, 12, 0));
        buttonsRow.setOpaque(false);

        buttonsRow.add(createQuickNavButton("Product Management", NAV_PRODUCTS, UITheme.BLUE_ACCENT));
        buttonsRow.add(createQuickNavButton("Category Management", NAV_CATEGORIES, UITheme.BLUE_PRIMARY));
        buttonsRow.add(createQuickNavButton("Supplier Management", NAV_SUPPLIERS, COLOR_TEAL));
        buttonsRow.add(createQuickNavButton("Stock Management", NAV_STOCK, COLOR_INDIGO));
        buttonsRow.add(createQuickNavButton("Sales Management", NAV_SALES, COLOR_EMERALD));

        card.add(title, BorderLayout.NORTH);
        card.add(buttonsRow, BorderLayout.CENTER);
        return card;
    }

    private RoundedButton createQuickNavButton(String label, String navKey, Color baseColor) {
        RoundedButton btn = new RoundedButton(
                label,
                baseColor,
                baseColor.darker(),
                UITheme.NAVY_DARK,
                UITheme.WHITE,
                null,
                12
        );
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setPreferredSize(new Dimension(160, 40));
        btn.addActionListener(e -> selectNavigation(navKey));
        return btn;
    }

    private JPanel buildDashboardTablesSection() {
        JPanel row = new JPanel(new GridLayout(1, 2, 18, 0));
        row.setOpaque(false);
        row.setAlignmentX(JPanel.LEFT_ALIGNMENT);
        row.setPreferredSize(new Dimension(900, 260));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 320));

        recentSalesModel = new DefaultTableModel(RECENT_SALES_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable recentSalesTable = new JTable(recentSalesModel);
        styleDashboardTable(recentSalesTable, false);

        JPanel recentSalesCard = wrapTableCard(
                "Recent Sales",
                "Open Sales",
                e -> selectNavigation(NAV_SALES),
                recentSalesTable
        );

        lowStockModel = new DefaultTableModel(LOW_STOCK_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable lowStockTable = new JTable(lowStockModel);
        styleDashboardTable(lowStockTable, true);

        JPanel lowStockCardPanel = wrapTableCard(
                "Low Stock Products",
                "Manage Stock",
                e -> selectNavigation(NAV_STOCK),
                lowStockTable
        );

        row.add(recentSalesCard);
        row.add(lowStockCardPanel);
        return row;
    }

    private JPanel wrapTableCard(
            String titleText,
            String actionLabel,
            java.awt.event.ActionListener actionListener,
            JTable table
    ) {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(UITheme.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)
        ));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel title = new JLabel(titleText);
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        title.setForeground(UITheme.NAVY_DARK);

        RoundedButton actionBtn = UITheme.createSecondaryButton(actionLabel);
        actionBtn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        actionBtn.setPreferredSize(new Dimension(115, 30));
        actionBtn.addActionListener(actionListener);

        header.add(title, BorderLayout.WEST);
        header.add(actionBtn, BorderLayout.EAST);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1));
        scroll.getViewport().setBackground(UITheme.WHITE);

        card.add(header, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private void styleDashboardTable(JTable table, boolean highlightLowStockColumn) {
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.setRowHeight(28);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setGridColor(new Color(226, 232, 240));
        table.setShowVerticalLines(false);
        table.setSelectionBackground(UITheme.BLUE_SOFT);
        table.setSelectionForeground(UITheme.NAVY_DARK);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setBackground(UITheme.NAVY_DARK);
        header.setForeground(UITheme.WHITE);
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 32));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column
            ) {
                Component comp = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                if (highlightLowStockColumn) {
                    setHorizontalAlignment((column == 0 || column == 3 || column == 4)
                            ? SwingConstants.CENTER : SwingConstants.LEFT);
                } else {
                    setHorizontalAlignment(column == 3 ? SwingConstants.RIGHT : SwingConstants.LEFT);
                }

                if (!isSelected) {
                    if (highlightLowStockColumn && column == 3) {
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
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }
    }

    private JPanel buildModulePlaceholderPanel(String moduleName) {
        JPanel wrapper = new JPanel(new java.awt.GridBagLayout());
        wrapper.setBackground(UITheme.SURFACE_LIGHT);

        JPanel card = new JPanel();
        card.setBackground(UITheme.WHITE);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(36, 48, 36, 48)
        ));

        JLabel title = new JLabel(moduleName);
        title.setFont(UITheme.FONT_HEADING);
        title.setForeground(UITheme.NAVY_DARK);
        title.setAlignmentX(JLabel.CENTER_ALIGNMENT);

        JLabel subtitle = new JLabel(
                "The " + moduleName + " module will be implemented in the upcoming development step."
        );
        subtitle.setFont(UITheme.FONT_SUBHEADING);
        subtitle.setForeground(UITheme.TEXT_MUTED);
        subtitle.setAlignmentX(JLabel.CENTER_ALIGNMENT);

        RoundedButton backButton = UITheme.createPrimaryButton("Back to Dashboard");
        backButton.setPreferredSize(new Dimension(180, 40));
        backButton.setMaximumSize(new Dimension(180, 40));
        backButton.setAlignmentX(RoundedButton.CENTER_ALIGNMENT);
        backButton.addActionListener(e -> selectNavigation(CARD_DASHBOARD));

        card.add(title);
        card.add(Box.createVerticalStrut(10));
        card.add(subtitle);
        card.add(Box.createVerticalStrut(24));
        card.add(backButton);

        wrapper.add(card, new GridBagConstraints());
        return wrapper;
    }

    /**
     * Restores the dashboard window after returning from a module frame and refreshes live stats.
     */
    public void showAndRefresh() {
        setVisible(true);
        toFront();
        selectNavigation(CARD_DASHBOARD);
    }

    private void selectNavigation(String navKey) {
        switch (navKey) {
            case NAV_PRODUCTS -> {
                openChildFrame(new ProductFrame(authenticatedAdmin, this));
                return;
            }
            case NAV_CATEGORIES -> {
                openChildFrame(new CategoryFrame(authenticatedAdmin, this));
                return;
            }
            case NAV_SUPPLIERS -> {
                openChildFrame(new SupplierFrame(authenticatedAdmin, this));
                return;
            }
            case NAV_STOCK -> {
                openChildFrame(new StockManagementFrame(authenticatedAdmin, this));
                return;
            }
            case NAV_SALES -> {
                openChildFrame(new SalesManagementFrame(authenticatedAdmin, this));
                return;
            }
            case NAV_REPORTS -> {
                openChildFrame(new ReportsFrame(authenticatedAdmin, this));
                return;
            }
            default -> {
                // Show Dashboard or placeholder card inside DashboardFrame.
            }
        }

        headerSectionTitle.setText(navKey);
        contentCardLayout.show(contentCardPanel, navKey);

        for (Map.Entry<String, SidebarNavButton> entry : navButtons.entrySet()) {
            entry.getValue().setActive(entry.getKey().equals(navKey));
        }

        boolean isDashboard = CARD_DASHBOARD.equals(navKey);
        refreshButton.setVisible(isDashboard);
        if (isDashboard) {
            loadStatisticsAsync();
        }
    }

    private void openChildFrame(JFrame frame) {
        frame.setVisible(true);
        setVisible(false);
    }

    private void loadStatisticsAsync() {
        refreshButton.setEnabled(false);
        statusBannerLabel.setForeground(UITheme.TEXT_MUTED);
        statusBannerLabel.setText("Loading live statistics from MySQL...");

        SwingWorker<DashboardStats, Void> worker = new SwingWorker<>() {
            @Override
            protected DashboardStats doInBackground() throws Exception {
                return dashboardService.loadDashboardStats();
            }

            @Override
            protected void done() {
                refreshButton.setEnabled(true);
                try {
                    DashboardStats stats = get();
                    applyStatistics(stats);
                    statusBannerLabel.setForeground(UITheme.TEXT_MUTED);
                    statusBannerLabel.setText("Live metrics synchronized with MySQL.");
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    statusBannerLabel.setForeground(UITheme.ERROR_RED);
                    statusBannerLabel.setText("Failed to load statistics: " + cause.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void applyStatistics(DashboardStats stats) {
        NumberFormat integerFormat = NumberFormat.getIntegerInstance(Locale.US);
        totalProductsCard.setValue(integerFormat.format(stats.getTotalProducts()));
        totalCategoriesCard.setValue(integerFormat.format(stats.getTotalCategories()));
        totalSuppliersCard.setValue(integerFormat.format(stats.getTotalSuppliers()));
        totalStockCard.setValue(integerFormat.format(stats.getTotalStock()));
        totalSalesCard.setValue(formatCurrency(stats.getTotalSales()));
        totalSalesCard.setSubtitle(integerFormat.format(stats.getTotalSalesCount()) + " completed sales");

        int lowStock = stats.getLowStockCount();
        lowStockCard.setValue(integerFormat.format(lowStock));
        lowStockCard.setAccentColor(lowStock > 0 ? UITheme.ERROR_RED : COLOR_EMERALD);
        lowStockCard.setSubtitle(lowStock > 0 ? "Action needed: reorder threshold reached" : "All products sufficiently stocked");

        recentSalesModel.setRowCount(0);
        for (Sale sale : stats.getRecentSales()) {
            recentSalesModel.addRow(new Object[]{
                    sale.getInvoiceNumber(),
                    sale.getCustomerName() != null ? sale.getCustomerName() : "Walk-in",
                    sale.getPaymentMethod(),
                    String.format("Rs. %.2f", sale.getTotalAmount()),
                    sale.getSaleDate() != null ? sale.getSaleDate().format(DATE_FORMATTER) : ""
            });
        }

        lowStockModel.setRowCount(0);
        for (Product product : stats.getLowStockProducts()) {
            lowStockModel.addRow(new Object[]{
                    product.getProductId(),
                    product.getProductName(),
                    product.getCategoryName(),
                    product.getQuantity(),
                    product.getReorderLevel()
            });
        }
    }

    private String formatCurrency(BigDecimal amount) {
        NumberFormat currencyFormat = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN"));
        currencyFormat.setMinimumFractionDigits(2);
        currencyFormat.setMaximumFractionDigits(2);
        return "Rs. " + currencyFormat.format(amount);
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
            new LoginFrame().setVisible(true);
            dispose();
        }
    }

    /**
     * Reusable statistic card displaying a metric title, value, subtitle, and colored top accent bar.
     */
    private static final class StatCard extends JPanel {

        private final JPanel accentBar;
        private final JLabel valueLabel;
        private final JLabel subtitleLabel;

        StatCard(String title, String subtitle, Color accentColor) {
            setBackground(UITheme.WHITE);
            setLayout(new BorderLayout());
            setBorder(BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1));
            setPreferredSize(new Dimension(240, 140));

            accentBar = new JPanel();
            accentBar.setBackground(accentColor);
            accentBar.setPreferredSize(new Dimension(0, 5));

            JPanel content = new JPanel();
            content.setOpaque(false);
            content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
            content.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));

            JLabel titleLabel = new JLabel(title);
            titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 14));
            titleLabel.setForeground(UITheme.TEXT_MUTED);
            titleLabel.setAlignmentX(JLabel.LEFT_ALIGNMENT);

            valueLabel = new JLabel("--");
            valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 28));
            valueLabel.setForeground(UITheme.NAVY_DARK);
            valueLabel.setAlignmentX(JLabel.LEFT_ALIGNMENT);

            subtitleLabel = new JLabel(subtitle);
            subtitleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            subtitleLabel.setForeground(UITheme.TEXT_MUTED);
            subtitleLabel.setAlignmentX(JLabel.LEFT_ALIGNMENT);

            content.add(titleLabel);
            content.add(Box.createVerticalStrut(8));
            content.add(valueLabel);
            content.add(Box.createVerticalGlue());
            content.add(subtitleLabel);

            add(accentBar, BorderLayout.NORTH);
            add(content, BorderLayout.CENTER);
        }

        void setValue(String value) {
            valueLabel.setText(value);
        }

        void setSubtitle(String subtitle) {
            subtitleLabel.setText(subtitle);
        }

        void setAccentColor(Color accentColor) {
            accentBar.setBackground(accentColor);
        }
    }

    /**
     * Styled sidebar navigation button supporting active and hover states.
     */
    private static final class SidebarNavButton extends JButton {

        private boolean active;

        SidebarNavButton(String text) {
            super(text);
            setHorizontalAlignment(SwingConstants.LEFT);
            setFont(new Font("Segoe UI", Font.BOLD, 14));
            setForeground(UITheme.WHITE);
            setBackground(UITheme.NAVY_DARK);
            setFocusPainted(false);
            setBorderPainted(false);
            setOpaque(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(11, 16, 11, 16));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            setAlignmentX(JButton.LEFT_ALIGNMENT);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    if (!active) {
                        setBackground(SIDEBAR_HOVER);
                    }
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    if (!active) {
                        setBackground(UITheme.NAVY_DARK);
                    }
                }
            });
        }

        void setActive(boolean active) {
            this.active = active;
            setBackground(active ? SIDEBAR_ACTIVE : UITheme.NAVY_DARK);
            setForeground(UITheme.WHITE);
        }
    }
}
