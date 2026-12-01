package service;

import dao.CategoryDAO;
import model.Category;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Service layer for Category Management business rules, uniqueness checks,
 * product-association safeguards, and DAO coordination.
 */
public class CategoryService {

    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_DESCRIPTION_LENGTH = 255;

    private final CategoryDAO categoryDAO;

    public CategoryService() {
        this(new CategoryDAO());
    }

    public CategoryService(CategoryDAO categoryDAO) {
        this.categoryDAO = categoryDAO;
    }

    /**
     * Validates and creates a new unique category.
     */
    public Category addCategory(Category category) throws SQLException {
        validateCategory(category, false);
        String name = category.getCategoryName().trim();

        if (categoryDAO.categoryNameExists(name, null)) {
            throw new IllegalArgumentException("Category '" + name + "' already exists.");
        }

        category.setCategoryName(name);
        return categoryDAO.addCategory(category);
    }

    /**
     * Validates and updates an existing category while preserving name uniqueness.
     */
    public boolean updateCategory(Category category) throws SQLException {
        validateCategory(category, true);
        String name = category.getCategoryName().trim();

        if (categoryDAO.categoryNameExists(name, category.getCategoryId())) {
            throw new IllegalArgumentException("Another category named '" + name + "' already exists.");
        }

        category.setCategoryName(name);
        return categoryDAO.updateCategory(category);
    }

    /**
     * Deletes a category only if no products are currently associated with it.
     */
    public boolean deleteCategory(int categoryId) throws SQLException {
        if (categoryId <= 0) {
            throw new IllegalArgumentException("Please select a valid category to delete.");
        }

        int productCount = categoryDAO.countAssociatedProducts(categoryId);
        if (productCount > 0) {
            throw new IllegalStateException(
                    "Cannot delete this category because " + productCount
                            + (productCount == 1 ? " product is" : " products are")
                            + " currently assigned to it."
            );
        }

        return categoryDAO.deleteCategory(categoryId);
    }

    public List<Category> getAllCategories() throws SQLException {
        return categoryDAO.getAllCategories();
    }

    public Optional<Category> getCategoryById(int categoryId) throws SQLException {
        if (categoryId <= 0) {
            return Optional.empty();
        }
        return categoryDAO.getCategoryById(categoryId);
    }

    public List<Category> searchCategory(String keyword) throws SQLException {
        return categoryDAO.searchCategory(keyword);
    }

    private void validateCategory(Category category, boolean requireId) {
        if (category == null) {
            throw new IllegalArgumentException("Category details must not be empty.");
        }
        if (requireId && category.getCategoryId() <= 0) {
            throw new IllegalArgumentException("Please select a valid category from the table to update.");
        }
        if (category.getCategoryName() == null || category.getCategoryName().isBlank()) {
            throw new IllegalArgumentException("Category name cannot be empty.");
        }
        if (category.getCategoryName().trim().length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException(
                    "Category name cannot exceed " + MAX_NAME_LENGTH + " characters."
            );
        }
        if (category.getDescription() != null && category.getDescription().trim().length() > MAX_DESCRIPTION_LENGTH) {
            throw new IllegalArgumentException(
                    "Description cannot exceed " + MAX_DESCRIPTION_LENGTH + " characters."
            );
        }
    }
}
