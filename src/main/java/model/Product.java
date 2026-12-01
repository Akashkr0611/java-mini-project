package model;

import java.math.BigDecimal;

/**
 * Domain model representing a product record in the {@code products} table.
 */
public class Product {

    private int productId;
    private String sku;
    private String productName;
    private int categoryId;
    private String categoryName;
    private int supplierId;
    private String supplierName;
    private BigDecimal price;
    private int quantity;
    private int reorderLevel;

    public Product() {
    }

    public Product(
            String productName,
            int categoryId,
            int supplierId,
            BigDecimal price,
            int quantity,
            int reorderLevel
    ) {
        this.productName = productName;
        this.categoryId = categoryId;
        this.supplierId = supplierId;
        this.price = price;
        this.quantity = quantity;
        this.reorderLevel = reorderLevel;
    }

    public Product(
            int productId,
            String productName,
            int categoryId,
            int supplierId,
            BigDecimal price,
            int quantity,
            int reorderLevel
    ) {
        this(productName, categoryId, supplierId, price, quantity, reorderLevel);
        this.productId = productId;
    }

    public Product(
            int productId,
            String sku,
            String productName,
            int categoryId,
            String categoryName,
            int supplierId,
            String supplierName,
            BigDecimal price,
            int quantity,
            int reorderLevel
    ) {
        this(productId, productName, categoryId, supplierId, price, quantity, reorderLevel);
        this.sku = sku;
        this.categoryName = categoryName;
        this.supplierName = supplierName;
    }

    public int getProductId() {
        return productId;
    }

    public void setProductId(int productId) {
        this.productId = productId;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public int getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(int supplierId) {
        this.supplierId = supplierId;
    }

    public String getSupplierName() {
        return supplierName;
    }

    public void setSupplierName(String supplierName) {
        this.supplierName = supplierName;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(int reorderLevel) {
        this.reorderLevel = reorderLevel;
    }

    @Override
    public String toString() {
        return "Product{"
                + "productId=" + productId
                + ", productName='" + productName + '\''
                + ", categoryId=" + categoryId
                + ", supplierId=" + supplierId
                + ", price=" + price
                + ", quantity=" + quantity
                + ", reorderLevel=" + reorderLevel
                + '}';
    }
}
