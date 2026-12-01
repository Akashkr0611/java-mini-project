package dao;

import database.DBConnection;
import model.Category;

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
 * Data Access Object for {@link Category} CRUD and search operations using JDBC {@link PreparedStatement}.
 */
public class CategoryDAO {

    private static final String SQL_INSERT =
            "INSERT INTO categories (category_name, description) VALUES (?, ?)";

    private static final String SQL_UPDATE =
            "UPDATE categories SET category_name = ?, description = ? WHERE category_id = ?";

    private static final String SQL_DELETE =
            "DELETE FROM categories WHERE category_id = ?";

    private static final String SQL_GET_ALL =
            "SELECT category_id, category_name, description FROM categories ORDER BY category_id DESC";

    private static final String SQL_GET_BY_ID =
            "SELECT category_id, category_name, description FROM categories WHERE category_id = ?";

    private static final String SQL_SEARCH_BY_NAME =
            "SELECT category_id, category_name, description FROM categories "
                    + "WHERE LOWER(category_name) LIKE LOWER(?) ORDER BY category_id DESC";

    private static final String SQL_NAME_EXISTS =
            "SELECT 1 FROM categories WHERE LOWER(category_name) = LOWER(?) LIMIT 1";

    private static final String SQL_NAME_EXISTS_EXCLUDING_ID =
            "SELECT 1 FROM categories WHERE LOWER(category_name) = LOWER(?) AND category_id <> ? LIMIT 1";

    private static final String SQL_COUNT_PRODUCTS_BY_CATEGORY =
            "SELECT COUNT(*) FROM products WHERE category_id = ?";

    /**
     * Inserts a new category and populates its generated {@code categoryId}.
     *
     * @param category category to insert
     * @return persisted {@link Category} with generated ID
     * @throws SQLException if insertion fails or a duplicate name violates constraints
     */
    public Category addCategory(Category category) throws SQLException {
        String normalizedDesc = normalizeDescription(category.getDescription());
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, category.getCategoryName().trim());
            if (normalizedDesc == null) {
                ps.setNull(2, Types.VARCHAR);
            } else {
                ps.setString(2, normalizedDesc);
            }

            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new SQLException("Adding category failed; no rows were inserted.");
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    category.setCategoryId(keys.getInt(1));
                }
            }
            category.setCategoryName(category.getCategoryName().trim());
            category.setDescription(normalizedDesc);
            return category;
        }
    }

    /**
     * Updates an existing category record.
     *
     * @param category category with updated values and valid {@code categoryId}
     * @return {@code true} if a matching category was updated
     * @throws SQLException if a database error occurs
     */
    public boolean updateCategory(Category category) throws SQLException {
        String normalizedDesc = normalizeDescription(category.getDescription());
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(SQL_UPDATE)) {
            ps.setString(1, category.getCategoryName().trim());
            if (normalizedDesc == null) {
                ps.setNull(2, Types.VARCHAR);
            } else {
                ps.setString(2, normalizedDesc);
            }
            ps.setInt(3, category.getCategoryId());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Deletes a category by ID.
     *
     * @param categoryId ID of the category to delete
     * @return {@code true} if a matching category was deleted
     * @throws SQLException if deletion fails or foreign-key constraints prevent removal
     */
    public boolean deleteCategory(int categoryId) throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(SQL_DELETE)) {
            ps.setInt(1, categoryId);
            return ps.executeUpdate() > 0;
        } catch (SQLIntegrityConstraintViolationException ex) {
            throw new SQLException(
                    "Cannot delete category #" + categoryId
                            + " because one or more products are associated with it.",
                    ex.getSQLState(),
                    ex.getErrorCode(),
                    ex
            );
        }
    }

    /**
     * Retrieves all categories from MySQL.
     */
    public List<Category> getAllCategories() throws SQLException {
        return queryCategoryList(SQL_GET_ALL, ps -> { });
    }

    /**
     * Finds a single category by primary key.
     */
    public Optional<Category> getCategoryById(int categoryId) throws SQLException {
        List<Category> results = queryCategoryList(SQL_GET_BY_ID, ps -> ps.setInt(1, categoryId));
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    /**
     * Searches categories by partial case-insensitive name match.
     */
    public List<Category> searchCategory(String keyword) throws SQLException {
        if (keyword == null || keyword.isBlank()) {
            return getAllCategories();
        }
        String pattern = "%" + keyword.trim() + "%";
        return queryCategoryList(SQL_SEARCH_BY_NAME, ps -> ps.setString(1, pattern));
    }

    /**
     * Checks whether a category name already exists, optionally excluding a specific category ID.
     */
    public boolean categoryNameExists(String categoryName, Integer excludeCategoryId) throws SQLException {
        if (categoryName == null || categoryName.isBlank()) {
            return false;
        }
        String sql = (excludeCategoryId == null || excludeCategoryId <= 0)
                ? SQL_NAME_EXISTS
                : SQL_NAME_EXISTS_EXCLUDING_ID;

        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, categoryName.trim());
            if (excludeCategoryId != null && excludeCategoryId > 0) {
                ps.setInt(2, excludeCategoryId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Returns the number of products currently linked to the specified category.
     */
    public int countAssociatedProducts(int categoryId) throws SQLException {
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(SQL_COUNT_PRODUCTS_BY_CATEGORY)) {
            ps.setInt(1, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private List<Category> queryCategoryList(String sql, StatementBinder binder) throws SQLException {
        List<Category> categories = new ArrayList<>();
        try (Connection connection = DBConnection.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    categories.add(new Category(
                            rs.getInt("category_id"),
                            rs.getString("category_name"),
                            rs.getString("description")
                    ));
                }
            }
        }
        return categories;
    }

    private String normalizeDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        return description.trim();
    }

    @FunctionalInterface
    private interface StatementBinder {
        void bind(PreparedStatement ps) throws SQLException;
    }
}
