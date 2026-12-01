package dao;

import database.DBConnection;
import model.ComboItem;
import model.Product;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Data Access Object for {@link Product} CRUD, search, filtering, and dropdown lookups
 * using JDBC {@link PreparedStatement}.
 */
public class ProductDAO {

    private static final String BASE_SELECT =
            "SELECT p.product_id, p.sku, p.product_name, p.category_id, c.category_name, "
                    + "p.supplier_id, s.supplier_name, p.unit_price, p.quantity_in_stock, p.reorder_level "
                    + "FROM products p "
                    + "INNER JOIN categories c ON p.category_id = c.category_id "
                    + "INNER JOIN suppliers s ON p.supplier_id = s.supplier_id ";

    private static final String SQL_INSERT_PRODUCT =
            "INSERT INTO products (sku, product_name, category_id, supplier_id, unit_price, quantity_in_stock, reorder_level) "
                    + "VALUES (?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_UPDATE_PRODUCT =
            "UPDATE products SET product_name = ?, category_id = ?, supplier_id = ?, "
                    + "unit_price = ?, quantity_in_stock = ?, reorder_level = ? "
                    + "WHERE product_id = ?";

    private static final String SQL_DELETE_PRODUCT =
            "DELETE FROM products WHERE product_id = ?";

    private static final String SQL_GET_BY_ID =
            BASE_SELECT + "WHERE p.product_id = ?";

    private static final String SQL_GET_ALL =
            BASE_SELECT + "ORDER BY p.product_id DESC";

    private static final String SQL_GET_BY_CATEGORY =
            BASE_SELECT + "WHERE p.category_id = ? ORDER BY p.product_id DESC";

    private static final String SQL_SEARCH_BY_KEYWORD =
            BASE_SELECT
                    + "WHERE (CAST(p.product_id AS CHAR) LIKE ? OR LOWER(p.product_name) LIKE LOWER(?)) "
                    + "ORDER BY p.product_id DESC";

    private static final String SQL_SEARCH_WITH_CATEGORY =
            BASE_SELECT
                    + "WHERE p.category_id = ? "
                    + "AND (CAST(p.product_id AS CHAR) LIKE ? OR LOWER(p.product_name) LIKE LOWER(?)) "
                    + "ORDER BY p.product_id DESC";

    private static final String SQL_GET_CATEGORY_OPTIONS =
            "SELECT category_id, category_name FROM categories ORDER BY category_name ASC";

    private static final String SQL_GET_SUPPLIER_OPTIONS =
            "SELECT supplier_id, supplier_name FROM suppliers ORDER BY supplier_name ASC";

    /**
     * Inserts a new product into MySQL and populates its generated {@code productId}.
     *
     * @param product product to persist
     * @return persisted {@link Product} with generated ID
     * @throws SQLException if insertion fails or a foreign key/constraint violation occurs
     */
    public Product addProduct(Product product) throws SQLException {
        String sku = (product.getSku() == null || product.getSku().isBlank())
                ? generateSku()
                : product.getSku().trim();

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(SQL_INSERT_PRODUCT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, sku);
            ps.setString(2, product.getProductName().trim());
            ps.setInt(3, product.getCategoryId());
            ps.setInt(4, product.getSupplierId());
            ps.setBigDecimal(5, product.getPrice());
            ps.setInt(6, product.getQuantity());
            ps.setInt(7, product.getReorderLevel());

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Adding product failed; no rows were inserted.");
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    product.setProductId(keys.getInt(1));
                }
            }
            product.setSku(sku);
            return product;
        }
    }

    /**
     * Updates an existing product record in MySQL.
     *
     * @param product product with updated fields and valid {@code productId}
     * @return {@code true} if the product existed and was updated
     * @throws SQLException if a database error occurs
     */
    public boolean updateProduct(Product product) throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(SQL_UPDATE_PRODUCT)) {
            ps.setString(1, product.getProductName().trim());
            ps.setInt(2, product.getCategoryId());
            ps.setInt(3, product.getSupplierId());
            ps.setBigDecimal(4, product.getPrice());
            ps.setInt(5, product.getQuantity());
            ps.setInt(6, product.getReorderLevel());
            ps.setInt(7, product.getProductId());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Deletes a product by ID.
     *
     * @param productId ID of the product to remove
     * @return {@code true} if a matching product was deleted
     * @throws SQLException if deletion fails or the product is referenced by sales/stock history
     */
    public boolean deleteProduct(int productId) throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(SQL_DELETE_PRODUCT)) {
            ps.setInt(1, productId);
            return ps.executeUpdate() > 0;
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new SQLException(
                    "Cannot delete product #" + productId
                            + " because it is referenced by existing sales or stock history records.",
                    ex.getSQLState(),
                    ex.getErrorCode(),
                    ex
            );
        }
    }

    /**
     * Returns all products joined with their category and supplier names.
     *
     * @return list of all products
     * @throws SQLException if a database error occurs
     */
    public List<Product> getAllProducts() throws SQLException {
        return queryProductList(SQL_GET_ALL, ps -> { });
    }

    /**
     * Finds a single product by its primary key.
     *
     * @param productId product ID
     * @return matching {@link Product} if found
     * @throws SQLException if a database error occurs
     */
    public Optional<Product> getProductById(int productId) throws SQLException {
        List<Product> results = queryProductList(SQL_GET_BY_ID, ps -> ps.setInt(1, productId));
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    /**
     * Searches products by matching either Product ID or Product Name.
     *
     * @param keyword search text
     * @return matching products
     * @throws SQLException if a database error occurs
     */
    public List<Product> searchProduct(String keyword) throws SQLException {
        if (keyword == null || keyword.isBlank()) {
            return getAllProducts();
        }
        String pattern = "%" + keyword.trim() + "%";
        return queryProductList(SQL_SEARCH_BY_KEYWORD, ps -> {
            ps.setString(1, pattern);
            ps.setString(2, pattern);
        });
    }

    /**
     * Returns all products belonging to a specific category.
     *
     * @param categoryId category ID
     * @return products in the given category
     * @throws SQLException if a database error occurs
     */
    public List<Product> getProductsByCategory(int categoryId) throws SQLException {
        return queryProductList(SQL_GET_BY_CATEGORY, ps -> ps.setInt(1, categoryId));
    }

    /**
     * Searches products with optional keyword and optional category filter.
     *
     * @param keyword    search text (nullable/blank for all)
     * @param categoryId category filter ID (null or <= 0 for all categories)
     * @return filtered list of products
     * @throws SQLException if a database error occurs
     */
    public List<Product> searchProducts(String keyword, Integer categoryId) throws SQLException {
        boolean hasKeyword = keyword != null && !keyword.isBlank();
        boolean hasCategory = categoryId != null && categoryId > 0;

        if (!hasKeyword && !hasCategory) {
            return getAllProducts();
        }
        if (!hasKeyword) {
            return getProductsByCategory(categoryId);
        }
        if (!hasCategory) {
            return searchProduct(keyword);
        }

        String pattern = "%" + keyword.trim() + "%";
        return queryProductList(SQL_SEARCH_WITH_CATEGORY, ps -> {
            ps.setInt(1, categoryId);
            ps.setString(2, pattern);
            ps.setString(3, pattern);
        });
    }

    /**
     * Loads category options dynamically from the {@code categories} table.
     */
    public List<ComboItem> getCategoryOptions() throws SQLException {
        return queryComboOptions(SQL_GET_CATEGORY_OPTIONS, "category_id", "category_name");
    }

    /**
     * Loads supplier options dynamically from the {@code suppliers} table.
     */
    public List<ComboItem> getSupplierOptions() throws SQLException {
        return queryComboOptions(SQL_GET_SUPPLIER_OPTIONS, "supplier_id", "supplier_name");
    }

    private List<Product> queryProductList(String sql, StatementBinder binder) throws SQLException {
        List<Product> products = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    products.add(mapProduct(rs));
                }
            }
        }
        return products;
    }

    private List<ComboItem> queryComboOptions(String sql, String idColumn, String nameColumn) throws SQLException {
        List<ComboItem> options = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                options.add(new ComboItem(rs.getInt(idColumn), rs.getString(nameColumn)));
            }
        }
        return options;
    }

    private Product mapProduct(ResultSet rs) throws SQLException {
        return new Product(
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
        );
    }

    private String generateSku() {
        return "SKU-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
    }

    @FunctionalInterface
    private interface StatementBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }
}
