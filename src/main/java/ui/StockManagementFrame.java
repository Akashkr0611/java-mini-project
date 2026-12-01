package ui;

import model.Admin;
import model.ComboItem;
import model.Product;
import model.StockTransaction;
import service.StockService;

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
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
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
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Stock Management window supporting Stock In, Stock Out, Stock Adjustment,
 * transaction history filtering, and low-stock monitoring.
 */
public class StockManagementFrame extends JFrame {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final String[] HISTORY_COLUMNS = {
            "Tx ID",
            "Product",
            "Type",
            "Qty",
            "Prev Stock",
            "New Stock",
            "Date",
            "Remarks"
    };

    private static final String[] LOW_STOCK_COLUMNS = {
            "ID",
            "Product Name",
            "Category",
            "In Stock",
            "Reorder Level"
    };

    private static final Color ALT_ROW_BG = new Color(248, 250, 252);
    private static final Color BADGE_IN_BG = new Color(220, 252, 231);
    private static final Color BADGE_IN_FG = new Color(21, 128, 61);
    private static final Color BADGE_OUT_BG = new Color(254, 226, 226);
    private static final Color BADGE_OUT_FG = new Color(185, 28, 28);
    private static final Color BADGE_ADJ_BG = new Color(219, 234, 254);
    private static final Color BADGE_ADJ_FG = new Color(29, 78, 216);

    private final Admin authenticatedAdmin;
    private final DashboardFrame parentDashboard;
    private final StockService stockService;

    private JComboBox<ComboItem> productCombo;
    private JLabel availableStockLabel;
    private JLabel reorderLevelLabel;

    private JTextField inQtyField;
    private JTextField inRemarksField;
    private JLabel inValidationLabel;

    private JTextField outQtyField;
    private JTextField outRemarksField;
    private JLabel outValidationLabel;

    private JTextField adjQtyField;
    private JTextField adjRemarksField;
    private JLabel adjValidationLabel;

    private JTextField searchField;
    private JComboBox<String> typeFilterCombo;
    private DefaultTableModel historyTableModel;
    private JTable historyTable;
    private JLabel historyCountLabel;

    private DefaultTableModel lowStockTableModel;
    private JLabel lowStockCountLabel;

    private final Map<Integer, Product> productById = new LinkedHashMap<>();
    private List<StockTransaction> displayedTransactions = new ArrayList<>();
    private boolean suppressFilterEvents;

    public StockManagementFrame(Admin authenticatedAdmin) {
        this(authenticatedAdmin, null, new StockService());
    }

    public StockManagementFrame(Admin authenticatedAdmin, DashboardFrame parentDashboard) {
        this(authenticatedAdmin, parentDashboard, new StockService());
    }

    public StockManagementFrame(
            Admin authenticatedAdmin,
            DashboardFrame parentDashboard,
            StockService stockService
    ) {
        this.authenticatedAdmin = authenticatedAdmin;
        this.parentDashboard = parentDashboard;
        this.stockService = stockService;

        initializeFrame();
        buildLayout();
        refreshAllData();
    }

    private void initializeFrame() {
        setTitle("Inventory Management System - Stock Management");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1140, 700));
        setSize(1280, 760);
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
        sidebar.setPreferredSize(new Dimension(240, 760));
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
        addSidebarNavItem(navPanel, "Stock Management", true, null);
        addSidebarNavItem(navPanel, "Sales", false, e -> openFrame(new SalesManagementFrame(authenticatedAdmin, parentDashboard)));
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

        JLabel title = new JLabel("Stock Management");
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
        JPanel body = new JPanel(new BorderLayout(20, 0));
        body.setBackground(UITheme.SURFACE_LIGHT);
        body.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));

        body.add(buildLeftFormsPanel(), BorderLayout.WEST);
        body.add(buildRightTablesPanel(), BorderLayout.CENTER);
        return body;
    }

    private JPanel buildLeftFormsPanel() {
        JPanel leftPanel = new JPanel(new BorderLayout(0, 14));
        leftPanel.setOpaque(false);
        leftPanel.setPreferredSize(new Dimension(385, 650));

        JPanel productCard = new JPanel(new GridBagLayout());
        productCard.setBackground(UITheme.WHITE);
        productCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(18, 20, 18, 20)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel selectTitle = new JLabel("Select Product");
        selectTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        selectTitle.setForeground(UITheme.NAVY_DARK);
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 10, 0);
        productCard.add(selectTitle, gbc);

        productCombo = new JComboBox<>();
        productCombo.setFont(UITheme.FONT_INPUT);
        productCombo.setBackground(UITheme.WHITE);
        productCombo.setPreferredSize(new Dimension(320, 40));
        productCombo.addActionListener(e -> updateSelectedProductBanner());
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 12, 0);
        productCard.add(productCombo, gbc);

        JPanel stockStatsRow = new JPanel(new GridLayout(1, 2, 12, 0));
        stockStatsRow.setBackground(UITheme.SURFACE_LIGHT);
        stockStatsRow.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));

        availableStockLabel = new JLabel("Available: --");
        availableStockLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        availableStockLabel.setForeground(UITheme.NAVY_DARK);

        reorderLevelLabel = new JLabel("Reorder Level: --");
        reorderLevelLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        reorderLevelLabel.setForeground(UITheme.TEXT_MUTED);

        stockStatsRow.add(availableStockLabel);
        stockStatsRow.add(reorderLevelLabel);

        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 0, 0);
        productCard.add(stockStatsRow, gbc);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.BOLD, 13));
        tabbedPane.setBackground(UITheme.WHITE);

        inQtyField = UITheme.createTextField();
        inRemarksField = UITheme.createTextField();
        inValidationLabel = new JLabel(" ");
        tabbedPane.addTab("Stock In", buildMovementFormTab(
                "Add Inventory Stock",
                "Increase stock quantity for the selected product.",
                "Quantity to Add *",
                inQtyField,
                "Remarks (Optional)",
                inRemarksField,
                inValidationLabel,
                StockTransaction.TYPE_IN
        ));

        outQtyField = UITheme.createTextField();
        outRemarksField = UITheme.createTextField();
        outValidationLabel = new JLabel(" ");
        tabbedPane.addTab("Stock Out", buildMovementFormTab(
                "Remove Inventory Stock",
                "Deduct stock without allowing negative inventory.",
                "Quantity to Remove *",
                outQtyField,
                "Remarks (Optional)",
                outRemarksField,
                outValidationLabel,
                StockTransaction.TYPE_OUT
        ));

        adjQtyField = UITheme.createTextField();
        adjRemarksField = UITheme.createTextField();
        adjValidationLabel = new JLabel(" ");
        tabbedPane.addTab("Adjustment", buildMovementFormTab(
                "Stock Quantity Adjustment",
                "Set the exact corrected stock count (remarks required).",
                "Corrected Stock Quantity *",
                adjQtyField,
                "Adjustment Remarks *",
                adjRemarksField,
                adjValidationLabel,
                StockTransaction.TYPE_ADJUSTMENT
        ));

        JPanel tabsWrapper = new JPanel(new BorderLayout());
        tabsWrapper.setBackground(UITheme.WHITE);
        tabsWrapper.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1));
        tabsWrapper.add(tabbedPane, BorderLayout.CENTER);

        leftPanel.add(productCard, BorderLayout.NORTH);
        leftPanel.add(tabsWrapper, BorderLayout.CENTER);
        return leftPanel;
    }

    private JPanel buildMovementFormTab(
            String title,
            String subtitle,
            String qtyLabel,
            JTextField qtyField,
            String remarksLabel,
            JTextField remarksField,
            JLabel validationLbl,
            String transactionType
    ) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(UITheme.WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(new Font("Segoe UI", Font.BOLD, 16));
        titleLbl.setForeground(UITheme.NAVY_DARK);
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 4, 0);
        panel.add(titleLbl, gbc);

        JLabel subLbl = new JLabel("<html><div style='width:300px;'>" + subtitle + "</div></html>");
        subLbl.setFont(UITheme.FONT_SUBHEADING);
        subLbl.setForeground(UITheme.TEXT_MUTED);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 16, 0);
        panel.add(subLbl, gbc);

        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 5, 0);
        panel.add(UITheme.createFieldLabel(qtyLabel), gbc);

        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 14, 0);
        panel.add(qtyField, gbc);

        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 5, 0);
        panel.add(UITheme.createFieldLabel(remarksLabel), gbc);

        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 12, 0);
        panel.add(remarksField, gbc);

        validationLbl.setFont(UITheme.FONT_VALIDATION);
        validationLbl.setForeground(UITheme.ERROR_RED);
        gbc.gridy = 6;
        gbc.insets = new Insets(2, 0, 14, 0);
        panel.add(validationLbl, gbc);

        RoundedButton submitButton = UITheme.createPrimaryButton("Submit");
        RoundedButton clearButton = UITheme.createSecondaryButton("Clear");

        submitButton.addActionListener(e -> handleSubmit(transactionType, qtyField, remarksField, validationLbl));
        clearButton.addActionListener(e -> clearFormFields(qtyField, remarksField, validationLbl));

        JPanel buttonRow = new JPanel(new GridLayout(1, 2, 12, 0));
        buttonRow.setBackground(UITheme.WHITE);
        buttonRow.add(submitButton);
        buttonRow.add(clearButton);

        gbc.gridy = 7;
        gbc.insets = new Insets(4, 0, 0, 0);
        panel.add(buttonRow, gbc);

        gbc.gridy = 8;
        gbc.weighty = 1.0;
        panel.add(Box.createVerticalGlue(), gbc);
        return panel;
    }

    private Component buildRightTablesPanel() {
        JSplitPane splitPane = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                buildStockHistoryCard(),
                buildLowStockCard()
        );
        splitPane.setResizeWeight(0.66);
        splitPane.setDividerSize(8);
        splitPane.setBorder(null);
        splitPane.setBackground(UITheme.SURFACE_LIGHT);
        return splitPane;
    }

    private JPanel buildStockHistoryCard() {
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(UITheme.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(16, 18, 14, 18)
        ));

        JPanel topRow = new JPanel(new BorderLayout(0, 10));
        topRow.setOpaque(false);

        JLabel title = new JLabel("Stock Transaction History");
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        title.setForeground(UITheme.NAVY_DARK);

        JPanel toolbar = new JPanel(new GridBagLayout());
        toolbar.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 0, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.weightx = 0;
        toolbar.add(UITheme.createFieldLabel("Product:"), gbc);

        searchField = UITheme.createTextField();
        searchField.setPreferredSize(new Dimension(190, 36));
        searchField.setToolTipText("Search transactions by Product ID or Name");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                onHistoryFilterChanged();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                onHistoryFilterChanged();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                onHistoryFilterChanged();
            }
        });
        gbc.gridx = 1;
        gbc.weightx = 0.6;
        toolbar.add(searchField, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        toolbar.add(UITheme.createFieldLabel("Type:"), gbc);

        typeFilterCombo = new JComboBox<>(new String[]{
                "ALL",
                StockTransaction.TYPE_IN,
                StockTransaction.TYPE_OUT,
                StockTransaction.TYPE_ADJUSTMENT
        });
        typeFilterCombo.setFont(UITheme.FONT_INPUT);
        typeFilterCombo.setBackground(UITheme.WHITE);
        typeFilterCombo.setPreferredSize(new Dimension(140, 36));
        typeFilterCombo.addActionListener(e -> onHistoryFilterChanged());
        gbc.gridx = 3;
        gbc.weightx = 0.4;
        toolbar.add(typeFilterCombo, gbc);

        RoundedButton refreshBtn = UITheme.createSecondaryButton("Refresh");
        refreshBtn.setPreferredSize(new Dimension(100, 36));
        refreshBtn.addActionListener(e -> handleRefresh());
        gbc.gridx = 4;
        gbc.weightx = 0;
        gbc.insets = new Insets(0, 0, 0, 0);
        toolbar.add(refreshBtn, gbc);

        topRow.add(title, BorderLayout.NORTH);
        topRow.add(toolbar, BorderLayout.SOUTH);

        historyTableModel = new DefaultTableModel(HISTORY_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        historyTable = new JTable(historyTableModel);
        styleHistoryTable(historyTable);

        JScrollPane scroll = new JScrollPane(historyTable);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1));
        scroll.getViewport().setBackground(UITheme.WHITE);

        historyCountLabel = new JLabel("Showing 0 transactions");
        historyCountLabel.setFont(UITheme.FONT_VALIDATION);
        historyCountLabel.setForeground(UITheme.TEXT_MUTED);

        card.add(topRow, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        card.add(historyCountLabel, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildLowStockCard() {
        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(UITheme.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(14, 18, 14, 18)
        ));

        JPanel headerRow = new JPanel(new BorderLayout());
        headerRow.setOpaque(false);

        JLabel title = new JLabel("Low Stock Products (At or Below Reorder Level)");
        title.setFont(new Font("Segoe UI", Font.BOLD, 15));
        title.setForeground(UITheme.ERROR_RED);

        lowStockCountLabel = new JLabel("0 low-stock items");
        lowStockCountLabel.setFont(UITheme.FONT_VALIDATION);
        lowStockCountLabel.setForeground(UITheme.TEXT_MUTED);

        headerRow.add(title, BorderLayout.WEST);
        headerRow.add(lowStockCountLabel, BorderLayout.EAST);

        lowStockTableModel = new DefaultTableModel(LOW_STOCK_COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable lowStockTable = new JTable(lowStockTableModel);
        styleLowStockTable(lowStockTable);

        JScrollPane scroll = new JScrollPane(lowStockTable);
        scroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1));
        scroll.getViewport().setBackground(UITheme.WHITE);

        card.add(headerRow, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private void styleHistoryTable(JTable table) {
        configureBaseTable(table);
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column
            ) {
                Component comp = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                setHorizontalAlignment((column == 0 || column == 2 || column == 3 || column == 4 || column == 5)
                        ? SwingConstants.CENTER : SwingConstants.LEFT);

                if (!isSelected) {
                    if (column == 2 && value != null) {
                        String type = value.toString();
                        switch (type) {
                            case StockTransaction.TYPE_IN -> {
                                comp.setBackground(BADGE_IN_BG);
                                comp.setForeground(BADGE_IN_FG);
                            }
                            case StockTransaction.TYPE_OUT -> {
                                comp.setBackground(BADGE_OUT_BG);
                                comp.setForeground(BADGE_OUT_FG);
                            }
                            default -> {
                                comp.setBackground(BADGE_ADJ_BG);
                                comp.setForeground(BADGE_ADJ_FG);
                            }
                        }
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
        table.getColumnModel().getColumn(0).setPreferredWidth(55);
        table.getColumnModel().getColumn(1).setPreferredWidth(150);
        table.getColumnModel().getColumn(2).setPreferredWidth(95);
        table.getColumnModel().getColumn(3).setPreferredWidth(55);
        table.getColumnModel().getColumn(4).setPreferredWidth(75);
        table.getColumnModel().getColumn(5).setPreferredWidth(75);
        table.getColumnModel().getColumn(6).setPreferredWidth(120);
        table.getColumnModel().getColumn(7).setPreferredWidth(170);
    }

    private void styleLowStockTable(JTable table) {
        configureBaseTable(table);
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column
            ) {
                Component comp = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                setHorizontalAlignment((column == 0 || column == 3 || column == 4)
                        ? SwingConstants.CENTER : SwingConstants.LEFT);
                if (!isSelected) {
                    if (column == 3) {
                        comp.setBackground(BADGE_OUT_BG);
                        comp.setForeground(BADGE_OUT_FG);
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
        table.getColumnModel().getColumn(0).setPreferredWidth(60);
        table.getColumnModel().getColumn(1).setPreferredWidth(210);
        table.getColumnModel().getColumn(2).setPreferredWidth(140);
        table.getColumnModel().getColumn(3).setPreferredWidth(90);
        table.getColumnModel().getColumn(4).setPreferredWidth(105);
    }

    private void configureBaseTable(JTable table) {
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setRowHeight(30);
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
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 34));
        header.setReorderingAllowed(false);
    }

    private void refreshAllData() {
        loadProductDropdownPreservingSelection();
        refreshHistoryTable();
        refreshLowStockTable();
    }

    private void loadProductDropdownPreservingSelection() {
        ComboItem previouslySelected = (ComboItem) productCombo.getSelectedItem();
        int selectedId = previouslySelected != null ? previouslySelected.getId() : 0;

        try {
            List<Product> products = stockService.getAllProducts();
            products.sort(Comparator.comparing(Product::getProductName, String.CASE_INSENSITIVE_ORDER));
            productById.clear();

            DefaultComboBoxModel<ComboItem> model = new DefaultComboBoxModel<>();
            model.addElement(new ComboItem(0, "-- Select Product --"));
            for (Product product : products) {
                productById.put(product.getProductId(), product);
                model.addElement(new ComboItem(
                        product.getProductId(),
                        product.getProductName() + " (Stock: " + product.getQuantity() + ")"
                ));
            }
            productCombo.setModel(model);
            selectProductComboById(selectedId);
            updateSelectedProductBanner();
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

    private void updateSelectedProductBanner() {
        ComboItem selected = (ComboItem) productCombo.getSelectedItem();
        if (selected == null || selected.getId() <= 0) {
            availableStockLabel.setText("Available: --");
            availableStockLabel.setForeground(UITheme.NAVY_DARK);
            reorderLevelLabel.setText("Reorder Level: --");
            return;
        }
        Product product = productById.get(selected.getId());
        if (product == null) {
            return;
        }
        availableStockLabel.setText("Available: " + product.getQuantity());
        availableStockLabel.setForeground(
                product.getQuantity() <= product.getReorderLevel() ? UITheme.ERROR_RED : UITheme.NAVY_DARK
        );
        reorderLevelLabel.setText("Reorder Level: " + product.getReorderLevel());
    }

    private void onHistoryFilterChanged() {
        if (!suppressFilterEvents) {
            refreshHistoryTable();
        }
    }

    private void handleRefresh() {
        suppressFilterEvents = true;
        searchField.setText("");
        typeFilterCombo.setSelectedIndex(0);
        suppressFilterEvents = false;
        refreshAllData();
    }

    private void refreshHistoryTable() {
        String keyword = searchField != null ? searchField.getText() : "";
        String type = typeFilterCombo != null ? (String) typeFilterCombo.getSelectedItem() : "ALL";
        try {
            displayedTransactions = stockService.searchAndFilterTransactions(keyword, type);
            historyTableModel.setRowCount(0);
            for (StockTransaction tx : displayedTransactions) {
                historyTableModel.addRow(new Object[]{
                        tx.getTransactionId(),
                        tx.getProductName(),
                        tx.getTransactionType(),
                        tx.getQuantity(),
                        tx.getPreviousStock(),
                        tx.getNewStock(),
                        tx.getTransactionDate() != null ? tx.getTransactionDate().format(DATE_FORMATTER) : "",
                        tx.getRemarks() != null ? tx.getRemarks() : ""
                });
            }
            historyCountLabel.setText("Showing " + displayedTransactions.size()
                    + (displayedTransactions.size() == 1 ? " transaction" : " transactions"));
        } catch (SQLException ex) {
            showDatabaseError("Failed to load stock transactions from MySQL", ex);
        }
    }

    private void refreshLowStockTable() {
        try {
            List<Product> lowStockProducts = stockService.getLowStockProducts();
            lowStockTableModel.setRowCount(0);
            for (Product product : lowStockProducts) {
                lowStockTableModel.addRow(new Object[]{
                        product.getProductId(),
                        product.getProductName(),
                        product.getCategoryName(),
                        product.getQuantity(),
                        product.getReorderLevel()
                });
            }
            lowStockCountLabel.setText(lowStockProducts.size()
                    + (lowStockProducts.size() == 1 ? " low-stock item" : " low-stock items"));
        } catch (SQLException ex) {
            showDatabaseError("Failed to load low-stock products", ex);
        }
    }

    private void handleSubmit(
            String transactionType,
            JTextField qtyField,
            JTextField remarksField,
            JLabel validationLbl
    ) {
        UITheme.setValidationMessage(validationLbl, null);
        ComboItem selected = (ComboItem) productCombo.getSelectedItem();
        int productId = selected != null ? selected.getId() : 0;
        if (productId <= 0) {
            UITheme.setValidationMessage(validationLbl, "Please select a product first.");
            return;
        }

        int quantity;
        String rawQty = qtyField.getText();
        if (rawQty == null || rawQty.isBlank()) {
            UITheme.setValidationMessage(validationLbl, "Quantity is required.");
            qtyField.requestFocusInWindow();
            return;
        }
        try {
            quantity = Integer.parseInt(rawQty.trim());
        } catch (NumberFormatException ex) {
            UITheme.setValidationMessage(validationLbl, "Quantity must be a valid whole number.");
            qtyField.requestFocusInWindow();
            return;
        }

        Integer adminId = authenticatedAdmin != null && authenticatedAdmin.getAdminId() > 0
                ? authenticatedAdmin.getAdminId()
                : null;
        String remarks = remarksField.getText();

        try {
            StockTransaction tx = switch (transactionType) {
                case StockTransaction.TYPE_IN -> stockService.stockIn(productId, quantity, remarks, adminId);
                case StockTransaction.TYPE_OUT -> stockService.stockOut(productId, quantity, remarks, adminId);
                case StockTransaction.TYPE_ADJUSTMENT -> stockService.adjustStock(productId, quantity, remarks, adminId);
                default -> throw new IllegalArgumentException("Unsupported operation.");
            };

            clearFormFields(qtyField, remarksField, validationLbl);
            refreshAllData();

            JOptionPane.showMessageDialog(
                    this,
                    "Stock updated for '" + tx.getProductName() + "'.\n"
                            + "Type: " + tx.getTransactionType() + "\n"
                            + "Previous Stock: " + tx.getPreviousStock() + " -> New Stock: " + tx.getNewStock(),
                    "Stock Updated",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (IllegalArgumentException | IllegalStateException ex) {
            UITheme.setValidationMessage(validationLbl, ex.getMessage());
        } catch (SQLException ex) {
            showDatabaseError("Stock update failed", ex);
        }
    }

    private void clearFormFields(JTextField qtyField, JTextField remarksField, JLabel validationLbl) {
        qtyField.setText("");
        remarksField.setText("");
        UITheme.setValidationMessage(validationLbl, null);
        qtyField.requestFocusInWindow();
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
