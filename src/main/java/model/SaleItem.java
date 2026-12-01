package model;

import java.math.BigDecimal;

/**
 * Domain model representing a line item belonging to a {@link Sale} in the {@code sale_items} table.
 */
public class SaleItem {

    private int saleItemId;
    private int saleId;
    private int productId;
    private String productName;
    private int quantity;
    private BigDecimal unitPrice;
    private BigDecimal subtotal;

    public SaleItem() {
    }

    public SaleItem(int productId, String productName, int quantity, BigDecimal unitPrice, BigDecimal subtotal) {
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.subtotal = subtotal;
    }

    public SaleItem(
            int saleItemId,
            int saleId,
            int productId,
            String productName,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal subtotal
    ) {
        this(productId, productName, quantity, unitPrice, subtotal);
        this.saleItemId = saleItemId;
        this.saleId = saleId;
    }

    public int getSaleItemId() {
        return saleItemId;
    }

    public void setSaleItemId(int saleItemId) {
        this.saleItemId = saleItemId;
    }

    public int getSaleId() {
        return saleId;
    }

    public void setSaleId(int saleId) {
        this.saleId = saleId;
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

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    @Override
    public String toString() {
        return "SaleItem{"
                + "saleItemId=" + saleItemId
                + ", saleId=" + saleId
                + ", productId=" + productId
                + ", productName='" + productName + '\''
                + ", quantity=" + quantity
                + ", unitPrice=" + unitPrice
                + ", subtotal=" + subtotal
                + '}';
    }
}
