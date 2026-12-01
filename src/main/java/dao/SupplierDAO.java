package dao;

import database.DBConnection;
import model.Supplier;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object for {@link Supplier} CRUD and search operations using JDBC {@link PreparedStatement}.
 */
public class SupplierDAO {

    private static final String SQL_INSERT =
            "INSERT INTO suppliers (supplier_name, contact_person, phone, email, address) "
                    + "VALUES (?, ?, ?, ?, ?)";

    private static final String SQL_UPDATE =
            "UPDATE suppliers SET supplier_name = ?, contact_person = ?, phone = ?, email = ?, address = ? "
                    + "WHERE supplier_id = ?";

    private static final String SQL_DELETE =
            "DELETE FROM suppliers WHERE supplier_id = ?";

    private static final String SQL_GET_ALL =
            "SELECT supplier_id, supplier_name, contact_person, phone, email, address "
                    + "FROM suppliers ORDER BY supplier_id DESC";

    private static final String SQL_GET_BY_ID =
            "SELECT supplier_id, supplier_name, contact_person, phone, email, address "
                    + "FROM suppliers WHERE supplier_id = ?";

    private static final String SQL_SEARCH_BY_NAME =
            "SELECT supplier_id, supplier_name, contact_person, phone, email, address "
                    + "FROM suppliers WHERE LOWER(supplier_name) LIKE LOWER(?) ORDER BY supplier_id DESC";

    private static final String SQL_NAME_EXISTS =
            "SELECT 1 FROM suppliers WHERE LOWER(supplier_name) = LOWER(?) LIMIT 1";

    private static final String SQL_NAME_EXISTS_EXCLUDING_ID =
            "SELECT 1 FROM suppliers WHERE LOWER(supplier_name) = LOWER(?) AND supplier_id <> ? LIMIT 1";

    private static final String SQL_EMAIL_EXISTS =
            "SELECT 1 FROM suppliers WHERE LOWER(email) = LOWER(?) LIMIT 1";

    private static final String SQL_EMAIL_EXISTS_EXCLUDING_ID =
            "SELECT 1 FROM suppliers WHERE LOWER(email) = LOWER(?) AND supplier_id <> ? LIMIT 1";

    private static final String SQL_COUNT_PRODUCTS_BY_SUPPLIER =
            "SELECT COUNT(*) FROM products WHERE supplier_id = ?";

    /**
     * Inserts a new supplier record into MySQL and populates its generated {@code supplierId}.
     */
    public Supplier addSupplier(Supplier supplier) throws SQLException {
        if (supplier == null || supplier.getSupplierName() == null || supplier.getSupplierName().isBlank()) {
            throw new IllegalArgumentException("Supplier name must not be empty.");
        }
        String cleanName = supplier.getSupplierName().trim();
        String cleanContact = normalizeOptional(supplier.getContactPerson());
        String cleanPhone = normalizeOptional(supplier.getPhone());
        String cleanEmail = normalizeOptional(supplier.getEmail());
        String cleanAddress = normalizeOptional(supplier.getAddress());

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            bindSupplierFields(ps, cleanName, cleanContact, cleanPhone, cleanEmail, cleanAddress);

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Adding supplier failed; no rows were inserted.");
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    supplier.setSupplierId(keys.getInt(1));
                }
            }
        }

        supplier.setSupplierName(cleanName);
        supplier.setContactPerson(cleanContact);
        supplier.setPhone(cleanPhone);
        supplier.setEmail(cleanEmail);
        supplier.setAddress(cleanAddress);
        return supplier;
    }

    /**
     * Retrieves all suppliers ordered newest first.
     */
    public List<Supplier> getAllSuppliers() throws SQLException {
        return querySupplierList(SQL_GET_ALL, ps -> { });
    }

    /**
     * Finds a supplier by primary key.
     */
    public Optional<Supplier> getSupplierById(int supplierId) throws SQLException {
        List<Supplier> results = querySupplierList(SQL_GET_BY_ID, ps -> ps.setInt(1, supplierId));
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    /**
     * Updates an existing supplier record.
     */
    public boolean updateSupplier(Supplier supplier) throws SQLException {
        if (supplier == null || supplier.getSupplierId() <= 0
                || supplier.getSupplierName() == null || supplier.getSupplierName().isBlank()) {
            throw new IllegalArgumentException("Valid supplier ID and supplier name are required for update.");
        }
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(SQL_UPDATE)) {
            bindSupplierFields(
                    ps,
                    supplier.getSupplierName().trim(),
                    normalizeOptional(supplier.getContactPerson()),
                    normalizeOptional(supplier.getPhone()),
                    normalizeOptional(supplier.getEmail()),
                    normalizeOptional(supplier.getAddress())
            );
            ps.setInt(6, supplier.getSupplierId());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Deletes a supplier by ID.
     */
    public boolean deleteSupplier(int supplierId) throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(SQL_DELETE)) {
            ps.setInt(1, supplierId);
            return ps.executeUpdate() > 0;
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new SQLException(
                    "Cannot delete supplier #" + supplierId
                            + " because one or more products are associated with it.",
                    ex.getSQLState(),
                    ex.getErrorCode(),
                    ex
            );
        }
    }

    /**
     * Searches suppliers by partial case-insensitive supplier name match.
     */
    public List<Supplier> searchSuppliersByName(String keyword) throws SQLException {
        if (keyword == null || keyword.isBlank()) {
            return getAllSuppliers();
        }
        String pattern = "%" + keyword.trim() + "%";
        return querySupplierList(SQL_SEARCH_BY_NAME, ps -> ps.setString(1, pattern));
    }

    public boolean supplierNameExists(String supplierName, Integer excludeSupplierId) throws SQLException {
        return valueExists(
                supplierName,
                excludeSupplierId,
                SQL_NAME_EXISTS,
                SQL_NAME_EXISTS_EXCLUDING_ID
        );
    }

    public boolean emailExists(String email, Integer excludeSupplierId) throws SQLException {
        return valueExists(
                email,
                excludeSupplierId,
                SQL_EMAIL_EXISTS,
                SQL_EMAIL_EXISTS_EXCLUDING_ID
        );
    }

    public int countAssociatedProducts(int supplierId) throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(SQL_COUNT_PRODUCTS_BY_SUPPLIER)) {
            ps.setInt(1, supplierId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private void bindSupplierFields(
            PreparedStatement ps,
            String name,
            String contactPerson,
            String phone,
            String email,
            String address
    ) throws SQLException {
        ps.setString(1, name);
        setNullableString(ps, 2, contactPerson);
        setNullableString(ps, 3, phone);
        setNullableString(ps, 4, email);
        setNullableString(ps, 5, address);
    }

    private void setNullableString(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, value);
        }
    }

    private boolean valueExists(
            String value,
            Integer excludeSupplierId,
            String sqlAll,
            String sqlExcluding
    ) throws SQLException {
        if (value == null || value.isBlank()) {
            return false;
        }
        String sql = (excludeSupplierId == null || excludeSupplierId <= 0) ? sqlAll : sqlExcluding;
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, value.trim());
            if (excludeSupplierId != null && excludeSupplierId > 0) {
                ps.setInt(2, excludeSupplierId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private List<Supplier> querySupplierList(String sql, StatementBinder binder) throws SQLException {
        List<Supplier> suppliers = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    suppliers.add(new Supplier(
                            rs.getInt("supplier_id"),
                            rs.getString("supplier_name"),
                            rs.getString("contact_person"),
                            rs.getString("phone"),
                            rs.getString("email"),
                            rs.getString("address")
                    ));
                }
            }
        }
        return suppliers;
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    @FunctionalInterface
    private interface StatementBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }
}
