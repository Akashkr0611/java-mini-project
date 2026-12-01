package service;

import dao.ProductDAO;
import dao.StockDAO;
import model.Product;
import model.StockTransaction;

import java.sql.SQLException;
import java.util.List;

/**
 * Service layer for Stock In, Stock Out, Stock Adjustment, and low-stock monitoring.
 */
public class StockService {

    private static final int MAX_REMARKS_LENGTH = 255;

    private final StockDAO stockDAO;
    private final ProductDAO productDAO;

    public StockService() {
        this(new StockDAO(), new ProductDAO());
    }

    public StockService(StockDAO stockDAO, ProductDAO productDAO) {
        this.stockDAO = stockDAO;
        this.productDAO = productDAO;
    }

    /**
     * Increases available stock for a product and records a {@code IN} transaction.
     */
    public StockTransaction stockIn(int productId, int quantity, String remarks, Integer adminId) throws SQLException {
        validateProductAndRemarks(productId, remarks, false);
        if (quantity <= 0) {
            throw new IllegalArgumentException("Stock In quantity must be greater than zero.");
        }
        return stockDAO.executeStockMovement(productId, StockTransaction.TYPE_IN, quantity, remarks, adminId);
    }

    /**
     * Decreases available stock after ensuring stock will not become negative, and records an {@code OUT} transaction.
     */
    public StockTransaction stockOut(int productId, int quantity, String remarks, Integer adminId) throws SQLException {
        validateProductAndRemarks(productId, remarks, false);
        if (quantity <= 0) {
            throw new IllegalArgumentException("Stock Out quantity must be greater than zero.");
        }
        return stockDAO.executeStockMovement(productId, StockTransaction.TYPE_OUT, quantity, remarks, adminId);
    }

    /**
     * Sets a corrected stock level with mandatory adjustment remarks and records an {@code ADJUSTMENT} transaction.
     */
    public StockTransaction adjustStock(int productId, int correctedQuantity, String remarks, Integer adminId)
            throws SQLException {
        validateProductAndRemarks(productId, remarks, true);
        if (correctedQuantity < 0) {
            throw new IllegalArgumentException("Corrected stock quantity cannot be negative.");
        }
        return stockDAO.executeStockMovement(
                productId, StockTransaction.TYPE_ADJUSTMENT, correctedQuantity, remarks, adminId
        );
    }

    public List<StockTransaction> getAllTransactions() throws SQLException {
        return stockDAO.getAllTransactions();
    }

    public List<StockTransaction> searchTransactionsByProduct(String keyword) throws SQLException {
        return stockDAO.searchTransactionsByProduct(keyword);
    }

    public List<StockTransaction> getTransactionsByType(String transactionType) throws SQLException {
        return stockDAO.getTransactionsByType(transactionType);
    }

    public List<StockTransaction> searchAndFilterTransactions(String keyword, String transactionType)
            throws SQLException {
        return stockDAO.searchAndFilterTransactions(keyword, transactionType);
    }

    public List<Product> getLowStockProducts() throws SQLException {
        return stockDAO.getLowStockProducts();
    }

    public List<Product> getAllProducts() throws SQLException {
        return productDAO.getAllProducts();
    }

    private void validateProductAndRemarks(int productId, String remarks, boolean remarksRequired) {
        if (productId <= 0) {
            throw new IllegalArgumentException("Please select a valid product.");
        }
        if (remarksRequired && (remarks == null || remarks.isBlank())) {
            throw new IllegalArgumentException("Adjustment remarks are required.");
        }
        if (remarks != null && remarks.trim().length() > MAX_REMARKS_LENGTH) {
            throw new IllegalArgumentException("Remarks cannot exceed " + MAX_REMARKS_LENGTH + " characters.");
        }
    }
}
