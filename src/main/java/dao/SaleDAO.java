package dao;

import database.DBConnection;
import model.Sale;
import model.SaleItem;
import model.StockTransaction;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for atomic sales creation, invoice search, sale item retrieval,
 * and total sales calculation using JDBC {@link PreparedStatement}.
 */
public class SaleDAO {

    private static final String SQL_LOCK_PRODUCT_FOR_SALE =
            "SELECT product_name, unit_price, quantity_in_stock FROM products WHERE product_id = ? FOR UPDATE";

    private static final String SQL_INSERT_SALE =
            "INSERT INTO sales (invoice_number, customer_name, customer_phone, admin_id, total_amount, payment_method) "
                    + "VALUES (?, ?, ?, ?, ?, ?)";

    private static final String SQL_INSERT_SALE_ITEM =
            "INSERT INTO sale_items (sale_id, product_id, quantity, unit_price, subtotal) "
                    + "VALUES (?, ?, ?, ?, ?)";

    private static final String BASE_SALE_SELECT =
            "SELECT sale_id, invoice_number, sale_date, customer_name, customer_phone, "
                    + "total_amount, payment_method, admin_id FROM sales ";

    private static final String SQL_GET_ALL_SALES =
            BASE_SALE_SELECT + "ORDER BY sale_id DESC";

    private static final String SQL_GET_RECENT_SALES =
            BASE_SALE_SELECT + "ORDER BY sale_date DESC, sale_id DESC LIMIT ?";

    private static final String SQL_SEARCH_BY_INVOICE =
            BASE_SALE_SELECT + "WHERE LOWER(invoice_number) LIKE LOWER(?) ORDER BY sale_id DESC";

    private static final String SQL_SEARCH_BY_CUSTOMER =
            BASE_SALE_SELECT
                    + "WHERE (LOWER(COALESCE(customer_name, '')) LIKE LOWER(?) OR COALESCE(customer_phone, '') LIKE ?) "
                    + "ORDER BY sale_id DESC";

    private static final String SQL_GET_SALE_ITEMS =
            "SELECT si.sale_item_id, si.sale_id, si.product_id, p.product_name, "
                    + "si.quantity, si.unit_price, si.subtotal "
                    + "FROM sale_items si "
                    + "INNER JOIN products p ON si.product_id = p.product_id "
                    + "WHERE si.sale_id = ? "
                    + "ORDER BY si.sale_item_id ASC";

    private static final String SQL_CALCULATE_TOTAL_SALES =
            "SELECT COALESCE(SUM(total_amount), 0.00) FROM sales";

    private static final String SQL_INVOICE_EXISTS =
            "SELECT 1 FROM sales WHERE invoice_number = ? LIMIT 1";

    private final StockDAO stockDAO;

    public SaleDAO() {
        this(new StockDAO());
    }

    public SaleDAO(StockDAO stockDAO) {
        this.stockDAO = stockDAO;
    }

    /**
     * Persists a sale, inserts its line items, deducts product stock, and records OUT stock transactions
     * within a single atomic JDBC transaction.
     */
    public Sale createSale(Sale sale, List<SaleItem> items) throws SQLException {
        if (sale == null || items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Sale and sale items must not be empty.");
        }

        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                BigDecimal computedTotal = BigDecimal.ZERO;

                // Validate stock and lock each product row, using authoritative unit_price from MySQL.
                for (SaleItem item : items) {
                    if (item.getQuantity() <= 0) {
                        throw new IllegalArgumentException("Item quantity must be greater than zero.");
                    }

                    String productName;
                    BigDecimal dbPrice;
                    int availableStock;

                    try (PreparedStatement lockPs = connection.prepareStatement(SQL_LOCK_PRODUCT_FOR_SALE)) {
                        lockPs.setInt(1, item.getProductId());
                        try (ResultSet rs = lockPs.executeQuery()) {
                            if (!rs.next()) {
                                throw new IllegalArgumentException(
                                        "Product #" + item.getProductId() + " no longer exists."
                                );
                            }
                            productName = rs.getString("product_name");
                            dbPrice = rs.getBigDecimal("unit_price");
                            availableStock = rs.getInt("quantity_in_stock");
                        }
                    }

                    if (availableStock < item.getQuantity()) {
                        throw new IllegalStateException(
                                "Insufficient stock for '" + productName + "'. Available: "
                                        + availableStock + ", Requested: " + item.getQuantity()
                        );
                    }

                    BigDecimal subtotal = dbPrice
                            .multiply(BigDecimal.valueOf(item.getQuantity()))
                            .setScale(2, RoundingMode.HALF_UP);
                    item.setProductName(productName);
                    item.setUnitPrice(dbPrice);
                    item.setSubtotal(subtotal);
                    computedTotal = computedTotal.add(subtotal);

                    stockDAO.applyMovementInTransaction(
                            connection,
                            item.getProductId(),
                            StockTransaction.TYPE_OUT,
                            item.getQuantity(),
                            "Sale Invoice: " + sale.getInvoiceNumber(),
                            sale.getAdminId()
                    );
                }

                sale.setTotalAmount(computedTotal.setScale(2, RoundingMode.HALF_UP));

                try (PreparedStatement salePs = connection.prepareStatement(SQL_INSERT_SALE, Statement.RETURN_GENERATED_KEYS)) {
                    salePs.setString(1, sale.getInvoiceNumber().trim());
                    setNullableString(salePs, 2, normalizeOptional(sale.getCustomerName()));
                    setNullableString(salePs, 3, normalizeOptional(sale.getCustomerPhone()));
                    if (sale.getAdminId() == null || sale.getAdminId() <= 0) {
                        salePs.setNull(4, Types.INTEGER);
                    } else {
                        salePs.setInt(4, sale.getAdminId());
                    }
                    salePs.setBigDecimal(5, sale.getTotalAmount());
                    salePs.setString(6, sale.getPaymentMethod());

                    if (salePs.executeUpdate() == 0) {
                        throw new SQLException("Creating sale failed; no rows were inserted.");
                    }
                    try (ResultSet keys = salePs.getGeneratedKeys()) {
                        if (keys.next()) {
                            sale.setSaleId(keys.getInt(1));
                        }
                    }
                }

                try (PreparedStatement itemPs = connection.prepareStatement(SQL_INSERT_SALE_ITEM)) {
                    for (SaleItem item : items) {
                        item.setSaleId(sale.getSaleId());
                        itemPs.setInt(1, sale.getSaleId());
                        itemPs.setInt(2, item.getProductId());
                        itemPs.setInt(3, item.getQuantity());
                        itemPs.setBigDecimal(4, item.getUnitPrice());
                        itemPs.setBigDecimal(5, item.getSubtotal());
                        itemPs.addBatch();
                    }
                    itemPs.executeBatch();
                }

                if (sale.getSaleDate() == null) {
                    sale.setSaleDate(LocalDateTime.now());
                }
                sale.setItems(new ArrayList<>(items));
                connection.commit();
                return sale;
            } catch (Exception ex) {
                rollbackQuietly(connection);
                if (ex instanceof SQLException sqlEx) {
                    throw sqlEx;
                }
                if (ex instanceof RuntimeException runtimeEx) {
                    throw runtimeEx;
                }
                throw new SQLException("Failed to create sale: " + ex.getMessage(), ex);
            } finally {
                restoreAutoCommit(connection);
            }
        }
    }

    public List<Sale> getAllSales() throws SQLException {
        return querySales(SQL_GET_ALL_SALES, ps -> { });
    }

    public List<Sale> getRecentSales(int limit) throws SQLException {
        return querySales(SQL_GET_RECENT_SALES, ps -> ps.setInt(1, Math.max(1, limit)));
    }

    public List<Sale> searchSalesByInvoice(String invoiceKeyword) throws SQLException {
        if (invoiceKeyword == null || invoiceKeyword.isBlank()) {
            return getAllSales();
        }
        String pattern = "%" + invoiceKeyword.trim() + "%";
        return querySales(SQL_SEARCH_BY_INVOICE, ps -> ps.setString(1, pattern));
    }

    public List<Sale> searchSalesByCustomer(String customerKeyword) throws SQLException {
        if (customerKeyword == null || customerKeyword.isBlank()) {
            return getAllSales();
        }
        String pattern = "%" + customerKeyword.trim() + "%";
        return querySales(SQL_SEARCH_BY_CUSTOMER, ps -> {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
        });
    }

    public List<SaleItem> getSaleItems(int saleId) throws SQLException {
        List<SaleItem> items = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(SQL_GET_SALE_ITEMS)) {
            ps.setInt(1, saleId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(new SaleItem(
                            rs.getInt("sale_item_id"),
                            rs.getInt("sale_id"),
                            rs.getInt("product_id"),
                            rs.getString("product_name"),
                            rs.getInt("quantity"),
                            rs.getBigDecimal("unit_price"),
                            rs.getBigDecimal("subtotal")
                    ));
                }
            }
        }
        return items;
    }

    public BigDecimal calculateTotalSales() throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(SQL_CALCULATE_TOTAL_SALES);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                BigDecimal total = rs.getBigDecimal(1);
                return total != null ? total : BigDecimal.ZERO;
            }
            return BigDecimal.ZERO;
        }
    }

    public boolean invoiceNumberExists(String invoiceNumber) throws SQLException {
        if (invoiceNumber == null || invoiceNumber.isBlank()) {
            return false;
        }
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(SQL_INVOICE_EXISTS)) {
            ps.setString(1, invoiceNumber.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private List<Sale> querySales(String sql, StatementBinder binder) throws SQLException {
        List<Sale> sales = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("sale_date");
                    int adminRaw = rs.getInt("admin_id");
                    Integer adminId = rs.wasNull() ? null : adminRaw;

                    sales.add(new Sale(
                            rs.getInt("sale_id"),
                            rs.getString("invoice_number"),
                            ts != null ? ts.toLocalDateTime() : null,
                            rs.getString("customer_name"),
                            rs.getString("customer_phone"),
                            rs.getBigDecimal("total_amount"),
                            rs.getString("payment_method"),
                            adminId
                    ));
                }
            }
        }
        return sales;
    }

    private void setNullableString(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, value);
        }
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // Preserve primary exception.
        }
    }

    private void restoreAutoCommit(Connection connection) {
        try {
            connection.setAutoCommit(true);
        } catch (SQLException ignored) {
            // Connection closing via try-with-resources.
        }
    }

    @FunctionalInterface
    private interface StatementBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }
}
