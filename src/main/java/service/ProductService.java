package service;

import dao.ProductDAO;
import model.Category;
import model.ComboItem;
import model.Product;
import model.Supplier;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Service layer for Product Management business rules, validation, and DAO coordination.
 */
public class ProductService {

    private static final int MAX_PRODUCT_NAME_LENGTH = 150;

    private final ProductDAO productDAO;
    private final CategoryService categoryService;
    private final SupplierService supplierService;

    public ProductService() {
        this(new ProductDAO(), new CategoryService(), new SupplierService());
    }

    public ProductService(ProductDAO productDAO) {
        this(productDAO, new CategoryService(), new SupplierService());
    }

    public ProductService(
            ProductDAO productDAO,
            CategoryService categoryService,
            SupplierService supplierService
    ) {
        this.productDAO = productDAO;
        this.categoryService = categoryService;
        this.supplierService = supplierService;
    }

    /**
     * Validates and adds a new product.
     */
    public Product addProduct(Product product) throws SQLException {
        validateProduct(product, false);
        product.setProductName(product.getProductName().trim());
        return productDAO.addProduct(product);
    }

    /**
     * Validates and updates an existing product.
     */
    public boolean updateProduct(Product product) throws SQLException {
        validateProduct(product, true);
        product.setProductName(product.getProductName().trim());
        return productDAO.updateProduct(product);
    }

    /**
     * Deletes a product by its ID after validating the ID.
     */
    public boolean deleteProduct(int productId) throws SQLException {
        if (productId <= 0) {
            throw new IllegalArgumentException("Please select a valid product to delete.");
        }
        return productDAO.deleteProduct(productId);
    }

    public List<Product> getAllProducts() throws SQLException {
        return productDAO.getAllProducts();
    }

    public Optional<Product> getProductById(int productId) throws SQLException {
        if (productId <= 0) {
            return Optional.empty();
        }
        return productDAO.getProductById(productId);
    }

    public List<Product> searchProduct(String keyword) throws SQLException {
        return productDAO.searchProduct(keyword);
    }

    public List<Product> getProductsByCategory(int categoryId) throws SQLException {
        if (categoryId <= 0) {
            return getAllProducts();
        }
        return productDAO.getProductsByCategory(categoryId);
    }

    public List<Product> searchAndFilterProducts(String keyword, Integer categoryId) throws SQLException {
        return productDAO.searchProducts(keyword, categoryId);
    }

    public List<ComboItem> getCategoryOptions() throws SQLException {
        return categoryService.getAllCategories().stream()
                .sorted(Comparator.comparing(Category::getCategoryName, String.CASE_INSENSITIVE_ORDER))
                .map(c -> new ComboItem(c.getCategoryId(), c.getCategoryName()))
                .toList();
    }

    public List<ComboItem> getSupplierOptions() throws SQLException {
        return supplierService.getAllSuppliers().stream()
                .sorted(Comparator.comparing(Supplier::getSupplierName, String.CASE_INSENSITIVE_ORDER))
                .map(s -> new ComboItem(s.getSupplierId(), s.getSupplierName()))
                .toList();
    }

    private void validateProduct(Product product, boolean requireId) {
        if (product == null) {
            throw new IllegalArgumentException("Product details must not be empty.");
        }
        if (requireId && product.getProductId() <= 0) {
            throw new IllegalArgumentException("Please select a valid product from the table to update.");
        }
        if (product.getProductName() == null || product.getProductName().isBlank()) {
            throw new IllegalArgumentException("Product name cannot be empty.");
        }
        if (product.getProductName().trim().length() > MAX_PRODUCT_NAME_LENGTH) {
            throw new IllegalArgumentException(
                    "Product name cannot exceed " + MAX_PRODUCT_NAME_LENGTH + " characters."
            );
        }
        if (product.getCategoryId() <= 0) {
            throw new IllegalArgumentException("Please select a category.");
        }
        if (product.getSupplierId() <= 0) {
            throw new IllegalArgumentException("Please select a supplier.");
        }
        if (product.getPrice() == null || product.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Price must be greater than zero.");
        }
        if (product.getQuantity() < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative.");
        }
        if (product.getReorderLevel() < 0) {
            throw new IllegalArgumentException("Reorder level cannot be negative.");
        }
    }
}
