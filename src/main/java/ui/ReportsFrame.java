package ui;

import model.Admin;
import model.StockTransaction;
import service.ReportService;
import util.CsvExporter;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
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
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.print.PrinterException;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.text.MessageFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Reports & Analytics window supporting Product Inventory, Sales, Stock Movement,
 * and Supplier reports with filtering, CSV export, and built-in Java printing.
 */
public class ReportsFrame extends JFrame {

    private static final DateTimeFormatter FILE_TIMESTAMP_FMT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final Color ALT_ROW_BG = new Color(248, 250, 252);

    private static final String[] INVENTORY_COLUMNS = {
            "Product ID", "SKU", "Product Name", "Category", "Supplier",
            "Unit Price", "In Stock", "Reorder Level", "Stock Value"
    };

    private static final String[] SALES_COLUMNS = {
            "Sale ID", "Invoice #", "Sale Date", "Customer", "Phone", "Payment", "Total Amount"
    };

    private static final String[] STOCK_COLUMNS = {
            "Tx ID", "Product", "Type", "Quantity", "Prev Stock", "New Stock", "Date", "Remarks"
    };

    private static final String[] SUPPLIER_COLUMNS = {
            "Supplier ID", "Supplier Name", "Contact Person", "Phone", "Email", "Address", "Products Supplied"
    };

    private final Admin authenticatedAdmin;
    private final DashboardFrame parentDashboard;
    private final ReportService reportService;

    private JTextField invSearchField;
    private DefaultTableModel invModel;
    private JTable invTable;
    private JLabel invSummaryLabel;

    private JTextField salesSearchField;
    private JTextField salesFromField;
    private JTextField salesToField;
    private DefaultTableModel salesModel;
    private JTable salesTable;
    private JLabel salesSummaryLabel;

    private JTextField stockSearchField;
    private JComboBox<String> stockTypeCombo;
    private DefaultTableModel stockModel;
    private JTable stockTable;
    private JLabel stockSummaryLabel;

    private JTextField supSearchField;
    private DefaultTableModel supModel;
    private JTable supTable;
    private JLabel supSummaryLabel;

    public ReportsFrame(Admin authenticatedAdmin) {
        this(authenticatedAdmin, null, new ReportService());
    }

    public ReportsFrame(Admin authenticatedAdmin, DashboardFrame parentDashboard) {
        this(authenticatedAdmin, parentDashboard, new ReportService());
    }

    public ReportsFrame(
            Admin authenticatedAdmin,
            DashboardFrame parentDashboard,
            ReportService reportService
    ) {
        this.authenticatedAdmin = authenticatedAdmin;
        this.parentDashboard = parentDashboard;
        this.reportService = reportService;

        initializeFrame();
        buildLayout();
        loadAllReports();
    }

    private void initializeFrame() {
        setTitle("Inventory Management System - Reports & Analytics");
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

        JTabbedPane reportTabs = new JTabbedPane();
        reportTabs.setFont(new Font("Segoe UI", Font.BOLD, 13));
        reportTabs.setBorder(BorderFactory.createEmptyBorder(12, 18, 18, 18));
        reportTabs.addTab("Product Inventory Report", buildInventoryReportTab());
        reportTabs.addTab("Sales Report", buildSalesReportTab());
        reportTabs.addTab("Stock Movement Report", buildStockMovementReportTab());
        reportTabs.addTab("Supplier Report", buildSupplierReportTab());

        rightContainer.add(reportTabs, BorderLayout.CENTER);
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
        addSidebarNavItem(navPanel, "Stock Management", false, e -> openFrame(new StockManagementFrame(authenticatedAdmin, parentDashboard)));
        addSidebarNavItem(navPanel, "Sales", false, e -> openFrame(new SalesManagementFrame(authenticatedAdmin, parentDashboard)));
        addSidebarNavItem(navPanel, "Reports", true, null);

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

        JLabel title = new JLabel("Reports & Analytics");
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

    private JPanel buildInventoryReportTab() {
        invModel = createNonEditableModel(INVENTORY_COLUMNS);
        invTable = new JTable(invModel);
        styleReportTable(invTable);

        invSearchField = UITheme.createTextField();
        invSearchField.setPreferredSize(new Dimension(260, 36));
        invSearchField.addActionListener(e -> loadInventoryReport());
        invSummaryLabel = new JLabel("0 products");

        JPanel filterBar = createSimpleSearchToolbar(
                "Search (ID / Name / Category / Supplier):",
                invSearchField,
                e -> loadInventoryReport(),
                e -> {
                    invSearchField.setText("");
                    loadInventoryReport();
                }
        );

        return assembleReportTab(
                filterBar,
                invTable,
                invSummaryLabel,
                "product_inventory_report",
                "Product Inventory Report"
        );
    }

    private JPanel buildSalesReportTab() {
        salesModel = createNonEditableModel(SALES_COLUMNS);
        salesTable = new JTable(salesModel);
        styleReportTable(salesTable);

        salesSearchField = UITheme.createTextField();
        salesSearchField.setPreferredSize(new Dimension(200, 36));
        salesSearchField.addActionListener(e -> loadSalesReport());

        salesFromField = UITheme.createTextField();
        salesFromField.setPreferredSize(new Dimension(120, 36));
        salesFromField.setToolTipText("YYYY-MM-DD");

        salesToField = UITheme.createTextField();
        salesToField.setPreferredSize(new Dimension(120, 36));
        salesToField.setToolTipText("YYYY-MM-DD");

        JPanel filterBar = new JPanel(new GridBagLayout());
        filterBar.setBackground(UITheme.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 0, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        filterBar.add(UITheme.createFieldLabel("Search:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        filterBar.add(salesSearchField, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        filterBar.add(UITheme.createFieldLabel("From (YYYY-MM-DD):"), gbc);
        gbc.gridx = 3;
        filterBar.add(salesFromField, gbc);

        gbc.gridx = 4;
        filterBar.add(UITheme.createFieldLabel("To (YYYY-MM-DD):"), gbc);
        gbc.gridx = 5;
        filterBar.add(salesToField, gbc);

        RoundedButton searchBtn = UITheme.createPrimaryButton("Filter");
        searchBtn.setPreferredSize(new Dimension(90, 36));
        searchBtn.addActionListener(e -> loadSalesReport());
        gbc.gridx = 6;
        filterBar.add(searchBtn, gbc);

        RoundedButton resetBtn = UITheme.createSecondaryButton("Reset");
        resetBtn.setPreferredSize(new Dimension(90, 36));
        resetBtn.addActionListener(e -> {
            salesSearchField.setText("");
            salesFromField.setText("");
            salesToField.setText("");
            loadSalesReport();
        });
        gbc.gridx = 7;
        gbc.insets = new Insets(0, 0, 0, 0);
        filterBar.add(resetBtn, gbc);

        salesSummaryLabel = new JLabel("0 sales");
        return assembleReportTab(
                filterBar,
                salesTable,
                salesSummaryLabel,
                "sales_report",
                "Sales Report"
        );
    }

    private JPanel buildStockMovementReportTab() {
        stockModel = createNonEditableModel(STOCK_COLUMNS);
        stockTable = new JTable(stockModel);
        styleReportTable(stockTable);

        stockSearchField = UITheme.createTextField();
        stockSearchField.setPreferredSize(new Dimension(220, 36));
        stockSearchField.addActionListener(e -> loadStockReport());

        stockTypeCombo = new JComboBox<>(new String[]{
                "ALL",
                StockTransaction.TYPE_IN,
                StockTransaction.TYPE_OUT,
                StockTransaction.TYPE_ADJUSTMENT
        });
        stockTypeCombo.setFont(UITheme.FONT_INPUT);
        stockTypeCombo.setBackground(UITheme.WHITE);
        stockTypeCombo.setPreferredSize(new Dimension(140, 36));
        stockTypeCombo.addActionListener(e -> loadStockReport());

        JPanel filterBar = new JPanel(new GridBagLayout());
        filterBar.setBackground(UITheme.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 0, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        filterBar.add(UITheme.createFieldLabel("Product:"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 1.0;
        filterBar.add(stockSearchField, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        filterBar.add(UITheme.createFieldLabel("Type:"), gbc);
        gbc.gridx = 3;
        filterBar.add(stockTypeCombo, gbc);

        RoundedButton searchBtn = UITheme.createPrimaryButton("Filter");
        searchBtn.setPreferredSize(new Dimension(90, 36));
        searchBtn.addActionListener(e -> loadStockReport());
        gbc.gridx = 4;
        filterBar.add(searchBtn, gbc);

        RoundedButton resetBtn = UITheme.createSecondaryButton("Reset");
        resetBtn.setPreferredSize(new Dimension(90, 36));
        resetBtn.addActionListener(e -> {
            stockSearchField.setText("");
            stockTypeCombo.setSelectedIndex(0);
            loadStockReport();
        });
        gbc.gridx = 5;
        gbc.insets = new Insets(0, 0, 0, 0);
        filterBar.add(resetBtn, gbc);

        stockSummaryLabel = new JLabel("0 transactions");
        return assembleReportTab(
                filterBar,
                stockTable,
                stockSummaryLabel,
                "stock_movement_report",
                "Stock Movement Report"
        );
    }

    private JPanel buildSupplierReportTab() {
        supModel = createNonEditableModel(SUPPLIER_COLUMNS);
        supTable = new JTable(supModel);
        styleReportTable(supTable);

        supSearchField = UITheme.createTextField();
        supSearchField.setPreferredSize(new Dimension(260, 36));
        supSearchField.addActionListener(e -> loadSupplierReport());
        supSummaryLabel = new JLabel("0 suppliers");

        JPanel filterBar = createSimpleSearchToolbar(
                "Search (Name / Contact / Email):",
                supSearchField,
                e -> loadSupplierReport(),
                e -> {
                    supSearchField.setText("");
                    loadSupplierReport();
                }
        );

        return assembleReportTab(
                filterBar,
                supTable,
                supSummaryLabel,
                "supplier_report",
                "Supplier Report"
        );
    }

    private JPanel createSimpleSearchToolbar(
            String labelText,
            JTextField field,
            java.awt.event.ActionListener onSearch,
            java.awt.event.ActionListener onReset
    ) {
        JPanel toolbar = new JPanel(new GridBagLayout());
        toolbar.setBackground(UITheme.WHITE);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 0, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        toolbar.add(UITheme.createFieldLabel(labelText), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        toolbar.add(field, gbc);

        RoundedButton searchBtn = UITheme.createPrimaryButton("Search");
        searchBtn.setPreferredSize(new Dimension(100, 36));
        searchBtn.addActionListener(onSearch);
        gbc.gridx = 2;
        gbc.weightx = 0;
        toolbar.add(searchBtn, gbc);

        RoundedButton resetBtn = UITheme.createSecondaryButton("Reset");
        resetBtn.setPreferredSize(new Dimension(100, 36));
        resetBtn.addActionListener(onReset);
        gbc.gridx = 3;
        gbc.insets = new Insets(0, 0, 0, 0);
        toolbar.add(resetBtn, gbc);

        return toolbar;
    }

    private JPanel assembleReportTab(
            JPanel filterBar,
            JTable table,
            JLabel summaryLabel,
            String filePrefix,
            String printTitle
    ) {
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(UITheme.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(16, 18, 16, 18)
        ));

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(UITheme.BORDER_SUBTLE, 1));
        tableScroll.getViewport().setBackground(UITheme.WHITE);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);

        summaryLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));
        summaryLabel.setForeground(UITheme.NAVY_DARK);

        JPanel exportButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        exportButtons.setOpaque(false);

        RoundedButton csvBtn = new RoundedButton(
                "Export to CSV",
                new Color(5, 150, 105),
                new Color(4, 120, 87),
                new Color(6, 95, 70),
                UITheme.WHITE,
                null,
                12
        );
        csvBtn.setPreferredSize(new Dimension(145, 36));
        csvBtn.addActionListener(e -> exportTableToCsv(table, filePrefix));

        RoundedButton printBtn = UITheme.createPrimaryButton("Print Report");
        printBtn.setPreferredSize(new Dimension(135, 36));
        printBtn.addActionListener(e -> printReportTable(table, printTitle));

        exportButtons.add(csvBtn);
        exportButtons.add(printBtn);

        footer.add(summaryLabel, BorderLayout.WEST);
        footer.add(exportButtons, BorderLayout.EAST);

        card.add(filterBar, BorderLayout.NORTH);
        card.add(tableScroll, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private DefaultTableModel createNonEditableModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private void styleReportTable(JTable table) {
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
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 36));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column
            ) {
                Component comp = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
                if (!isSelected) {
                    comp.setBackground(row % 2 == 0 ? UITheme.WHITE : ALT_ROW_BG);
                    comp.setForeground(UITheme.TEXT_PRIMARY);
                }
                return comp;
            }
        };
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }
    }

    private void loadAllReports() {
        loadInventoryReport();
        loadSalesReport();
        loadStockReport();
        loadSupplierReport();
    }

    private void loadInventoryReport() {
        try {
            List<Object[]> rows = reportService.getProductInventoryReport(invSearchField.getText());
            invModel.setRowCount(0);
            BigDecimal totalValue = BigDecimal.ZERO;
            for (Object[] row : rows) {
                invModel.addRow(row);
                totalValue = totalValue.add(new BigDecimal(row[8].toString()));
            }
            invSummaryLabel.setText(String.format("Total Products: %d   |   Total Inventory Value: Rs. %.2f",
                    rows.size(), totalValue));
        } catch (SQLException ex) {
            showDatabaseError("Failed to generate Product Inventory Report", ex);
        }
    }

    private void loadSalesReport() {
        try {
            List<Object[]> rows = reportService.getSalesReport(
                    salesSearchField.getText(),
                    salesFromField.getText(),
                    salesToField.getText()
            );
            salesModel.setRowCount(0);
            BigDecimal totalRevenue = BigDecimal.ZERO;
            for (Object[] row : rows) {
                salesModel.addRow(row);
                totalRevenue = totalRevenue.add(new BigDecimal(row[6].toString()));
            }
            salesSummaryLabel.setText(String.format("Total Sales: %d   |   Revenue: Rs. %.2f",
                    rows.size(), totalRevenue));
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Invalid Date Filter", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            showDatabaseError("Failed to generate Sales Report", ex);
        }
    }

    private void loadStockReport() {
        try {
            String type = (String) stockTypeCombo.getSelectedItem();
            List<Object[]> rows = reportService.getStockMovementReport(stockSearchField.getText(), type);
            stockModel.setRowCount(0);
            for (Object[] row : rows) {
                stockModel.addRow(row);
            }
            stockSummaryLabel.setText("Total Stock Transactions: " + rows.size());
        } catch (SQLException ex) {
            showDatabaseError("Failed to generate Stock Movement Report", ex);
        }
    }

    private void loadSupplierReport() {
        try {
            List<Object[]> rows = reportService.getSupplierReport(supSearchField.getText());
            supModel.setRowCount(0);
            for (Object[] row : rows) {
                supModel.addRow(row);
            }
            supSummaryLabel.setText("Total Suppliers: " + rows.size());
        } catch (SQLException ex) {
            showDatabaseError("Failed to generate Supplier Report", ex);
        }
    }

    private void exportTableToCsv(JTable table, String filePrefix) {
        if (table.getRowCount() == 0) {
            JOptionPane.showMessageDialog(
                    this,
                    "There are no rows in the current report to export.",
                    "Empty Report",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Report to CSV");
        chooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        String defaultName = filePrefix + "_" + LocalDateTime.now().format(FILE_TIMESTAMP_FMT) + ".csv";
        chooser.setSelectedFile(new File(defaultName));

        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File selectedFile = chooser.getSelectedFile();
        String pathStr = selectedFile.getAbsolutePath();
        if (!pathStr.toLowerCase().endsWith(".csv")) {
            selectedFile = new File(pathStr + ".csv");
        }

        try {
            Path outputPath = selectedFile.toPath();
            CsvExporter.exportTableToCsv(table, outputPath);
            JOptionPane.showMessageDialog(
                    this,
                    "Report exported successfully to:\n" + outputPath,
                    "Export Complete",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Failed to export CSV file:\n" + ex.getMessage(),
                    "Export Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void printReportTable(JTable table, String reportTitle) {
        if (table.getRowCount() == 0) {
            JOptionPane.showMessageDialog(
                    this,
                    "There are no rows in the current report to print.",
                    "Empty Report",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        try {
            MessageFormat header = new MessageFormat("Inventory Management System - " + reportTitle);
            MessageFormat footer = new MessageFormat("Page - {0}");
            boolean complete = table.print(JTable.PrintMode.FIT_WIDTH, header, footer);
            if (complete) {
                JOptionPane.showMessageDialog(
                        this,
                        reportTitle + " printed successfully.",
                        "Print Complete",
                        JOptionPane.INFORMATION_MESSAGE
                );
            }
        } catch (PrinterException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Unable to print report:\n" + ex.getMessage(),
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
