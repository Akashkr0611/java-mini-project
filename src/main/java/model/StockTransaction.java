package model;

import java.time.LocalDateTime;

/**
 * Domain model representing a stock movement record in the {@code stock_transactions} table.
 */
public class StockTransaction {

    public static final String TYPE_IN = "IN";
    public static final String TYPE_OUT = "OUT";
    public static final String TYPE_ADJUSTMENT = "ADJUSTMENT";

    private int transactionId;
    private int productId;
    private String productName;
    private String transactionType;
    private int quantity;
    private int previousStock;
    private int newStock;
    private LocalDateTime transactionDate;
    private String remarks;
    private Integer adminId;

    public StockTransaction() {
    }

    public StockTransaction(
            int productId,
            String transactionType,
            int quantity,
            int previousStock,
            int newStock,
            String remarks,
            Integer adminId
    ) {
        this.productId = productId;
        this.transactionType = transactionType;
        this.quantity = quantity;
        this.previousStock = previousStock;
        this.newStock = newStock;
        this.remarks = remarks;
        this.adminId = adminId;
    }

    public StockTransaction(
            int transactionId,
            int productId,
            String productName,
            String transactionType,
            int quantity,
            int previousStock,
            int newStock,
            LocalDateTime transactionDate,
            String remarks,
            Integer adminId
    ) {
        this(productId, transactionType, quantity, previousStock, newStock, remarks, adminId);
        this.transactionId = transactionId;
        this.productName = productName;
        this.transactionDate = transactionDate;
    }

    public int getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(int transactionId) {
        this.transactionId = transactionId;
    }

    public int getProductId() {
        return productId;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(String transactionType) {
        this.transactionType = transactionType;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public int getPreviousStock() {
        return previousStock;
    }

    public void setPreviousStock(int previousStock) {
        this.previousStock = previousStock;
    }

    public int getNewStock() {
        return newStock;
    }

    public void setNewStock(int newStock) {
        this.newStock = newStock;
    }

    public LocalDateTime getTransactionDate() {
        return transactionDate;
    }

    public void setTransactionDate(LocalDateTime transactionDate) {
        this.transactionDate = transactionDate;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public Integer getAdminId() {
        return adminId;
    }

    public void setAdminId(Integer adminId) {
        this.adminId = adminId;
    }

    @Override
    public String toString() {
        return "StockTransaction{"
                + "transactionId=" + transactionId
                + ", productId=" + productId
                + ", transactionType='" + transactionType + '\''
                + ", quantity=" + quantity
                + ", previousStock=" + previousStock
                + ", newStock=" + newStock
                + ", transactionDate=" + transactionDate
                + ", remarks='" + remarks + '\''
                + '}';
    }
}
