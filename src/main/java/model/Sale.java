package model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Domain model representing a sales invoice header in the {@code sales} table.
 */
public class Sale {

    private int saleId;
    private String invoiceNumber;
    private LocalDateTime saleDate;
    private String customerName;
    private String customerPhone;
    private BigDecimal totalAmount;
    private String paymentMethod;
    private Integer adminId;
    private List<SaleItem> items = new ArrayList<>();

    public Sale() {
    }

    public Sale(
            String invoiceNumber,
            String customerName,
            String customerPhone,
            BigDecimal totalAmount,
            String paymentMethod,
            Integer adminId
    ) {
        this.invoiceNumber = invoiceNumber;
        this.customerName = customerName;
        this.customerPhone = customerPhone;
        this.totalAmount = totalAmount;
        this.paymentMethod = paymentMethod;
        this.adminId = adminId;
    }

    public Sale(
            int saleId,
            String invoiceNumber,
            LocalDateTime saleDate,
            String customerName,
            String customerPhone,
            BigDecimal totalAmount,
            String paymentMethod,
            Integer adminId
    ) {
        this(invoiceNumber, customerName, customerPhone, totalAmount, paymentMethod, adminId);
        this.saleId = saleId;
        this.saleDate = saleDate;
    }

    public int getSaleId() {
        return saleId;
    }

    public void setSaleId(int saleId) {
        this.saleId = saleId;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public void setInvoiceNumber(String invoiceNumber) {
        this.invoiceNumber = invoiceNumber;
    }

    public LocalDateTime getSaleDate() {
        return saleDate;
    }

    public void setSaleDate(LocalDateTime saleDate) {
        this.saleDate = saleDate;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public Integer getAdminId() {
        return adminId;
    }

    public void setAdminId(Integer adminId) {
        this.adminId = adminId;
    }

    public List<SaleItem> getItems() {
        return items;
    }

    public void setItems(List<SaleItem> items) {
        this.items = items != null ? items : new ArrayList<>();
    }

    @Override
    public String toString() {
        return "Sale{"
                + "saleId=" + saleId
                + ", invoiceNumber='" + invoiceNumber + '\''
                + ", saleDate=" + saleDate
                + ", customerName='" + customerName + '\''
                + ", totalAmount=" + totalAmount
                + ", paymentMethod='" + paymentMethod + '\''
                + '}';
    }
}
