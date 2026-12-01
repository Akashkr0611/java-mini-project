package dao;

import database.DBConnection;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object generating tabular report datasets directly from MySQL
 * using JDBC {@link PreparedStatement}.
 */
public class ReportDAO {

    private static final DateTimeFormatter DATE_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /**
     * Fetches Product Inventory Report rows with optional keyword filtering.
     */
    public List<Object[]> getProductInventoryReport(String keyword) throws SQLException {
        boolean hasKeyword = keyword != null && !keyword.isBlank();
        StringBuilder sql = new StringBuilder(
                "SELECT p.product_id, p.sku, p.product_name, c.category_name, s.supplier_name, "
                        + "p.unit_price, p.quantity_in_stock, p.reorder_level, "
                        + "(p.unit_price * p.quantity_in_stock) AS stock_value "
                        + "FROM products p "
                        + "INNER JOIN categories c ON p.category_id = c.category_id "
                        + "INNER JOIN suppliers s ON p.supplier_id = s.supplier_id "
        );
        if (hasKeyword) {
            sql.append("WHERE (CAST(p.product_id AS CHAR) LIKE ? OR LOWER(p.product_name) LIKE LOWER(?) "
                    + "OR LOWER(c.category_name) LIKE LOWER(?) OR LOWER(s.supplier_name) LIKE LOWER(?)) ");
        }
        sql.append("ORDER BY p.product_id DESC");

        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (hasKeyword) {
                String pattern = "%" + keyword.trim() + "%";
                ps.setString(1, pattern);
                ps.setString(2, pattern);
                ps.setString(3, pattern);
                ps.setString(4, pattern);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Object[]{
                            rs.getInt("product_id"),
                            rs.getString("sku"),
                            rs.getString("product_name"),
                            rs.getString("category_name"),
                            rs.getString("supplier_name"),
                            formatMoney(rs.getBigDecimal("unit_price")),
                            rs.getInt("quantity_in_stock"),
                            rs.getInt("reorder_level"),
                            formatMoney(rs.getBigDecimal("stock_value"))
                    });
                }
            }
        }
        return rows;
    }

    /**
     * Fetches Sales Report rows with optional keyword search and optional inclusive date range.
     */
    public List<Object[]> getSalesReport(String keyword, LocalDate fromDate, LocalDate toDate) throws SQLException {
        boolean hasKeyword = keyword != null && !keyword.isBlank();
        StringBuilder sql = new StringBuilder(
                "SELECT sale_id, invoice_number, sale_date, customer_name, customer_phone, "
                        + "payment_method, total_amount "
                        + "FROM sales WHERE 1=1 "
        );
        if (hasKeyword) {
            sql.append("AND (LOWER(invoice_number) LIKE LOWER(?) "
                    + "OR LOWER(COALESCE(customer_name, '')) LIKE LOWER(?) "
                    + "OR COALESCE(customer_phone, '') LIKE ?) ");
        }
        if (fromDate != null) {
            sql.append("AND DATE(sale_date) >= ? ");
        }
        if (toDate != null) {
            sql.append("AND DATE(sale_date) <= ? ");
        }
        sql.append("ORDER BY sale_date DESC, sale_id DESC");

        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            if (hasKeyword) {
                String pattern = "%" + keyword.trim() + "%";
                ps.setString(idx++, pattern);
                ps.setString(idx++, pattern);
                ps.setString(idx++, pattern);
            }
            if (fromDate != null) {
                ps.setDate(idx++, Date.valueOf(fromDate));
            }
            if (toDate != null) {
                ps.setDate(idx++, Date.valueOf(toDate));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("sale_date");
                    String customer = rs.getString("customer_name");
                    String phone = rs.getString("customer_phone");
                    rows.add(new Object[]{
                            rs.getInt("sale_id"),
                            rs.getString("invoice_number"),
                            ts != null ? ts.toLocalDateTime().format(DATE_TIME_FMT) : "",
                            customer != null ? customer : "Walk-in Customer",
                            phone != null ? phone : "",
                            rs.getString("payment_method"),
                            formatMoney(rs.getBigDecimal("total_amount"))
                    });
                }
            }
        }
        return rows;
    }

    /**
     * Fetches Stock Movement Report rows filtered by product keyword and transaction type.
     */
    public List<Object[]> getStockMovementReport(String keyword, String transactionType) throws SQLException {
        boolean hasKeyword = keyword != null && !keyword.isBlank();
        boolean hasType = transactionType != null
                && !transactionType.isBlank()
                && !"ALL".equalsIgnoreCase(transactionType);

        StringBuilder sql = new StringBuilder(
                "SELECT st.transaction_id, p.product_name, st.transaction_type, st.quantity, "
                        + "st.previous_stock, st.new_stock, st.transaction_date, st.remarks "
                        + "FROM stock_transactions st "
                        + "INNER JOIN products p ON st.product_id = p.product_id "
                        + "WHERE 1=1 "
        );
        if (hasKeyword) {
            sql.append("AND (CAST(p.product_id AS CHAR) LIKE ? OR LOWER(p.product_name) LIKE LOWER(?)) ");
        }
        if (hasType) {
            sql.append("AND st.transaction_type = ? ");
        }
        sql.append("ORDER BY st.transaction_id DESC");

        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            int idx = 1;
            if (hasKeyword) {
                String pattern = "%" + keyword.trim() + "%";
                ps.setString(idx++, pattern);
                ps.setString(idx++, pattern);
            }
            if (hasType) {
                ps.setString(idx++, transactionType.trim());
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp ts = rs.getTimestamp("transaction_date");
                    String remarks = rs.getString("remarks");
                    rows.add(new Object[]{
                            rs.getInt("transaction_id"),
                            rs.getString("product_name"),
                            rs.getString("transaction_type"),
                            rs.getInt("quantity"),
                            rs.getInt("previous_stock"),
                            rs.getInt("new_stock"),
                            ts != null ? ts.toLocalDateTime().format(DATE_TIME_FMT) : "",
                            remarks != null ? remarks : ""
                    });
                }
            }
        }
        return rows;
    }

    /**
     * Fetches Supplier Report rows including product count supplied per supplier.
     */
    public List<Object[]> getSupplierReport(String keyword) throws SQLException {
        boolean hasKeyword = keyword != null && !keyword.isBlank();
        StringBuilder sql = new StringBuilder(
                "SELECT s.supplier_id, s.supplier_name, s.contact_person, s.phone, s.email, s.address, "
                        + "COUNT(p.product_id) AS products_supplied "
                        + "FROM suppliers s "
                        + "LEFT JOIN products p ON s.supplier_id = p.supplier_id "
        );
        if (hasKeyword) {
            sql.append("WHERE (LOWER(s.supplier_name) LIKE LOWER(?) "
                    + "OR LOWER(COALESCE(s.contact_person, '')) LIKE LOWER(?) "
                    + "OR LOWER(COALESCE(s.email, '')) LIKE LOWER(?)) ");
        }
        sql.append("GROUP BY s.supplier_id, s.supplier_name, s.contact_person, s.phone, s.email, s.address ");
        sql.append("ORDER BY s.supplier_id DESC");

        List<Object[]> rows = new ArrayList<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (hasKeyword) {
                String pattern = "%" + keyword.trim() + "%";
                ps.setString(1, pattern);
                ps.setString(2, pattern);
                ps.setString(3, pattern);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Object[]{
                            rs.getInt("supplier_id"),
                            rs.getString("supplier_name"),
                            nullToEmpty(rs.getString("contact_person")),
                            nullToEmpty(rs.getString("phone")),
                            nullToEmpty(rs.getString("email")),
                            nullToEmpty(rs.getString("address")),
                            rs.getInt("products_supplied")
                    });
                }
            }
        }
        return rows;
    }

    private String formatMoney(BigDecimal value) {
        return value != null ? String.format("%.2f", value) : "0.00";
    }

    private String nullToEmpty(String value) {
        return value != null ? value : "";
    }
}
