package dao;

import database.DBConnection;
import model.Product;
import model.StockTransaction;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for atomic stock updates, {@code stock_transactions} history,
 * and low-stock product retrieval using JDBC {@link PreparedStatement}.
 */
public class StockDAO {

    private static final String BASE_TX_SELECT =
            "SELECT st.transaction_id, st.product_id, p.product_name, st.transaction_type, "
                    + "st.quantity, st.previous_stock, st.new_stock, st.transaction_date, "
                    + "st.remarks, st.admin_id "
                    + "FROM stock_transactions st "
                    + "INNER JOIN products p ON st.product_id = p.product_id ";

    private static final String SQL_INSERT_TX =
            "INSERT INTO stock_transactions "
                    + "(product_id, transaction_type, quantity, previous_stock, new_stock, remarks, admin_id) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_LOCK_PRODUCT =
            "SELECT product_name, quantity_in_stock FROM products WHERE product_id = ? FOR UPDATE";

    private static final String SQL_UPDATE_PRODUCT_STOCK =
            "UPDATE products SET quantity_in_stock = ? WHERE product_id = ?";

    private static final String SQL_GET_ALL_TX =
            BASE_TX_SELECT + "ORDER BY st.transaction_id DESC";

    private static final String SQL_SEARCH_TX_BY_PRODUCT =
            BASE_TX_SELECT
                    + "WHERE (CAST(p.product_id AS CHAR) LIKE ? OR LOWER(p.product_name) LIKE LOWER(?)) "
                    + "ORDER BY st.transaction_id DESC";

    private static final String SQL_FILTER_TX_BY_TYPE =
            BASE_TX_SELECT + "WHERE st.transaction_type = ? ORDER BY st.transaction_id DESC";

    private static final String SQL_SEARCH_AND_FILTER_TX =
            BASE_TX_SELECT
                    + "WHERE st.transaction_type = ? "
                    + "AND (CAST(p.product_id AS CHAR) LIKE ? OR LOWER(p.product_name) LIKE LOWER(?)) "
                    + "ORDER BY st.transaction_id DESC";

    private static final String SQL_LOW_STOCK_PRODUCTS =
            "SELECT p.product_id, p.sku, p.product_name, p.category_id, c.category_name, "
                    + "p.supplier_id, s.supplier_name, p.unit_price, p.quantity_in_stock, p.reorder_level "
                    + "FROM products p "
                    + "INNER JOIN categories c ON p.category_id = c.category_id "
                    + "INNER JOIN suppliers s ON p.supplier_id = s.supplier_id "
                    + "WHERE p.quantity_in_stock <= p.reorder_level "
                    + "ORDER BY p.quantity_in_stock ASC, p.product_name ASC";

    /**
     * Inserts a stock transaction record on its own connection.
     */
    public StockTransaction addStockTransaction(StockTransaction tx) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            return addStockTransaction(connection, tx);
        }
    }

    /**
     * Inserts a stock transaction record within an existing JDBC transaction.
     */
    public StockTransaction addStockTransaction(Connection connection, StockTransaction tx) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(SQL_INSERT_TX, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, tx.getProductId());
            ps.setString(2, tx.getTransactionType());
            ps.setInt(3, tx.getQuantity());
            ps.setInt(4, tx.getPreviousStock());
            ps.setInt(5, tx.getNewStock());

            String remarks = (tx.getRemarks() == null || tx.getRemarks().isBlank()) ? null : tx.getRemarks().trim();
            if (remarks == null) {
                ps.setNull(6, Types.VARCHAR);
            } else {
                ps.setString(6, remarks);
            }

            if (tx.getAdminId() == null || tx.getAdminId() <= 0) {
                ps.setNull(7, Types.INTEGER);
            } else {
                ps.setInt(7, tx.getAdminId());
            }

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Failed to insert stock transaction record.");
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    tx.setTransactionId(keys.getInt(1));
                }
            }
            return tx;
        }
    }

    /**
     * Atomically updates product stock and inserts a {@code stock_transactions} entry inside
     * a JDBC transaction (commits only when both succeed, rolls back on failure).
     */
    public StockTransaction executeStockMovement(
            int productId,
            String transactionType,
            int quantityInput,
            String remarks,
            Integer adminId
    ) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            connection.setAutoCommit(false);
            try {
                StockTransaction tx = applyMovementInTransaction(
                        connection, productId, transactionType, quantityInput, remarks, adminId
                );
                connection.commit();
                return tx;
            } catch (Exception ex) {
                rollbackQuietly(connection);
                if (ex instanceof SQLException sqlEx) {
                    throw sqlEx;
                }
                if (ex instanceof RuntimeException runtimeEx) {
                    throw runtimeEx;
                }
                throw new SQLException("Stock movement failed: " + ex.getMessage(), ex);
            } finally {
                restoreAutoCommit(connection);
            }
        }
    }

    /**
     * Applies a stock movement (IN, OUT, or ADJUSTMENT) on an active JDBC transaction.
     */
    public StockTransaction applyMovementInTransaction(
            Connection connection,
            int productId,
            String transactionType,
            int quantityInput,
            String remarks,
            Integer adminId
    ) throws SQLException {
        String productName;
        int previousStock;

        try (PreparedStatement lockPs = connection.prepareStatement(SQL_LOCK_PRODUCT)) {
            lockPs.setInt(1, productId);
            try (ResultSet rs = lockPs.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("Product #" + productId + " was not found.");
                }
                productName = rs.getString("product_name");
                previousStock = rs.getInt("quantity_in_stock");
            }
        }

        int newStock;
        int txQuantity;
        switch (transactionType) {
            case StockTransaction.TYPE_IN -> {
                if (quantityInput <= 0) {
                    throw new IllegalArgumentException("Stock In quantity must be greater than zero.");
                }
                newStock = previousStock + quantityInput;
                txQuantity = quantityInput;
            }
            case StockTransaction.TYPE_OUT -> {
                if (quantityInput <= 0) {
                    throw new IllegalArgumentException("Stock Out quantity must be greater than zero.");
                }
                if (previousStock < quantityInput) {
                    throw new IllegalStateException(
                            "Insufficient stock for '" + productName + "'. Available: "
                                    + previousStock + ", Requested: " + quantityInput
                    );
                }
                newStock = previousStock - quantityInput;
                txQuantity = quantityInput;
            }
            case StockTransaction.TYPE_ADJUSTMENT -> {
                if (quantityInput < 0) {
                    throw new IllegalArgumentException("Adjusted stock quantity cannot be negative.");
                }
                if (quantityInput == previousStock) {
                    throw new IllegalArgumentException(
                            "Adjusted stock (" + quantityInput + ") is identical to current stock (" + previousStock + ")."
                    );
                }
                newStock = quantityInput;
                txQuantity = Math.abs(newStock - previousStock);
            }
            default -> throw new IllegalArgumentException("Unsupported transaction type: " + transactionType);
        }

        try (PreparedStatement updatePs = connection.prepareStatement(SQL_UPDATE_PRODUCT_STOCK)) {
            updatePs.setInt(1, newStock);
            updatePs.setInt(2, productId);
            if (updatePs.executeUpdate() == 0) {
                throw new SQLException("Failed to update stock for product #" + productId);
            }
        }

        StockTransaction tx = new StockTransaction(
                productId,
                transactionType,
                txQuantity,
                previousStock,
                newStock,
                remarks,
                adminId
        );
        tx.setProductName(productName);
        return addStockTransaction(connection, tx);
    }

    public List<StockTransaction> getAllTransactions() throws SQLException {
        return queryTransactions(SQL_GET_ALL_TX, ps -> { });
    }

    public List<StockTransaction> searchTransactionsByProduct(String keyword) throws SQLException {
        if (keyword == null || keyword.isBlank()) {
            return getAllTransactions();
        }
        String pattern = "%" + keyword.trim() + "%";
        return queryTransactions(SQL_SEARCH_TX_BY_PRODUCT, ps -> {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
        });
    }

    public List<StockTransaction> getTransactionsByType(String transactionType) throws SQLException {
        if (transactionType == null || transactionType.isBlank() || "ALL".equalsIgnoreCase(transactionType)) {
            return getAllTransactions();
        }
        return queryTransactions(SQL_FILTER_TX_BY_TYPE, ps -> ps.setString(1, transactionType.trim()));
    }

    public List<StockTransaction> searchAndFilterTransactions(String keyword, String transactionType) throws SQLException {
        boolean hasKeyword = keyword != null && !keyword.isBlank();
        boolean hasType = transactionType != null
                && !transactionType.isBlank()
                && !"ALL".equalsIgnoreCase(transactionType);

        if (!hasKeyword && !hasType) {
            return getAllTransactions();
        }
        if (!hasKeyword) {
            return getTransactionsByType(transactionType);
        }
        if (!hasType) {
            return searchTransactionsByProduct(keyword);
        }

        String pattern = "%" + keyword.trim() + "%";
        return queryTransactions(SQL_SEARCH_AND_FILTER_TX, ps -> {
            ps.setString(1, transactionType.trim());
            ps.setString(2, pattern);
            ps.setString(3, pattern);
        });
    }

    public List<Product> getLowStockProducts() throws SQLException {
        List<Product> lowStock = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(SQL_LOW_STOCK_PRODUCTS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lowStock.add(new Product(
                        rs.getInt("product_id"),
                        rs.getString("sku"),
                        rs.getString("product_name"),
                        rs.getInt("category_id"),
                        rs.getString("category_name"),
                        rs.getInt("supplier_id"),
                        rs.getString("supplier_name"),
                        rs.getBigDecimal("unit_price"),
                        rs.getInt("quantity_in_stock"),
                        rs.getInt("reorder_level")
                ));
            }
        }
        return lowStock;
    }

    private List<StockTransaction> queryTransactions(String sql, StatementBinder binder) throws SQLException {
        List<StockTransaction> list = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("transaction_date");
                    int adminRaw = rs.getInt("admin_id");
                    Integer adminId = rs.wasNull() ? null : adminRaw;

                    list.add(new StockTransaction(
                            rs.getInt("transaction_id"),
                            rs.getInt("product_id"),
                            rs.getString("product_name"),
                            rs.getString("transaction_type"),
                            rs.getInt("quantity"),
                            rs.getInt("previous_stock"),
                            rs.getInt("new_stock"),
                            ts != null ? ts.toLocalDateTime() : null,
                            rs.getString("remarks"),
                            adminId
                    ));
                }
            }
        }
        return list;
    }

    private void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignored) {
            // Suppress secondary rollback failure so primary error surfaces.
        }
    }

    private void restoreAutoCommit(Connection connection) {
        try {
            connection.setAutoCommit(true);
        } catch (SQLException ignored) {
            // Connection is closing via try-with-resources.
        }
    }

    @FunctionalInterface
    private interface StatementBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }
}
