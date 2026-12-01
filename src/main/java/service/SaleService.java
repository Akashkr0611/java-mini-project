package service;

import dao.ProductDAO;
import dao.SaleDAO;
import model.Product;
import model.Sale;
import model.SaleItem;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

/**
 * Service layer for Sales Billing, cart calculations, stock validation, and invoice generation.
 */
public class SaleService {

    private static final DateTimeFormatter INVOICE_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final Set<String> VALID_PAYMENT_METHODS = Set.of("Cash", "Card", "UPI");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[+]?[0-9(][0-9\\s()-]{6,19}$");

    private final SaleDAO saleDAO;
    private final ProductDAO productDAO;

    public SaleService() {
        this(new SaleDAO(), new ProductDAO());
    }

    public SaleService(SaleDAO saleDAO, ProductDAO productDAO) {
        this.saleDAO = saleDAO;
        this.productDAO = productDAO;
    }

    /**
     * Generates a unique invoice number in the format {@code INV-YYYYMMDD-XXXX}.
     */
    public String generateInvoiceNumber() throws SQLException {
        String datePart = LocalDate.now().format(INVOICE_DATE_FORMAT);
        for (int attempt = 0; attempt < 20; attempt++) {
            int suffix = ThreadLocalRandom.current().nextInt(1000, 10000);
            String candidate = "INV-" + datePart + "-" + suffix;
            if (!saleDAO.invoiceNumberExists(candidate)) {
                return candidate;
            }
        }
        return "INV-" + datePart + "-" + (System.currentTimeMillis() % 100000);
    }

    public BigDecimal calculateSubtotal(BigDecimal unitPrice, int quantity) {
        if (unitPrice == null || quantity <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateTotal(List<SaleItem> items) {
        if (items == null || items.isEmpty()) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal total = BigDecimal.ZERO;
        for (SaleItem item : items) {
            if (item.getSubtotal() != null) {
                total = total.add(item.getSubtotal());
            }
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Retrieves authoritative product details from MySQL and builds a validated {@link SaleItem}.
     */
    public SaleItem prepareCartItem(int productId, int quantityToAdd, int existingCartQuantity) throws SQLException {
        if (productId <= 0) {
            throw new IllegalArgumentException("Please select a product.");
        }
        if (quantityToAdd <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }

        Optional<Product> productOpt = productDAO.getProductById(productId);
        if (productOpt.isEmpty()) {
            throw new IllegalArgumentException("Selected product was not found in the database.");
        }

        Product product = productOpt.get();
        int requestedTotal = existingCartQuantity + quantityToAdd;
        if (requestedTotal > product.getQuantity()) {
            throw new IllegalStateException(
                    "Insufficient stock for '" + product.getProductName() + "'. Available: "
                            + product.getQuantity() + ", In Cart: " + existingCartQuantity
                            + ", Requested: " + quantityToAdd
            );
        }

        BigDecimal unitPrice = product.getPrice();
        BigDecimal subtotal = calculateSubtotal(unitPrice, quantityToAdd);
        return new SaleItem(product.getProductId(), product.getProductName(), quantityToAdd, unitPrice, subtotal);
    }

    /**
     * Validates customer/payment details and saves the sale atomically in MySQL.
     */
    public Sale completeSale(Sale sale, List<SaleItem> items) throws SQLException {
        if (sale == null) {
            throw new IllegalArgumentException("Sale details are required.");
        }
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Cannot save sale: shopping cart is empty.");
        }
        if (sale.getInvoiceNumber() == null || sale.getInvoiceNumber().isBlank()) {
            sale.setInvoiceNumber(generateInvoiceNumber());
        }
        if (sale.getPaymentMethod() == null || !VALID_PAYMENT_METHODS.contains(sale.getPaymentMethod())) {
            throw new IllegalArgumentException("Please select a valid payment method (Cash, Card, or UPI).");
        }

        String customerName = sale.getCustomerName();
        if (customerName != null && customerName.trim().length() > 120) {
            throw new IllegalArgumentException("Customer name cannot exceed 120 characters.");
        }

        String phone = sale.getCustomerPhone();
        if (phone != null && !phone.isBlank()) {
            String trimmedPhone = phone.trim();
            String digitsOnly = trimmedPhone.replaceAll("[^0-9]", "");
            if (trimmedPhone.length() > 20
                    || !PHONE_PATTERN.matcher(trimmedPhone).matches()
                    || digitsOnly.length() < 7
                    || digitsOnly.length() > 15) {
                throw new IllegalArgumentException("Please enter a valid customer phone number (7-15 digits).");
            }
        }

        sale.setTotalAmount(calculateTotal(items));
        return saleDAO.createSale(sale, items);
    }

    public List<Product> getAllProducts() throws SQLException {
        return productDAO.getAllProducts();
    }

    public List<Sale> getAllSales() throws SQLException {
        return saleDAO.getAllSales();
    }

    public List<Sale> searchSalesByInvoice(String invoiceKeyword) throws SQLException {
        return saleDAO.searchSalesByInvoice(invoiceKeyword);
    }

    public List<Sale> searchSalesByCustomer(String customerKeyword) throws SQLException {
        return saleDAO.searchSalesByCustomer(customerKeyword);
    }

    public List<SaleItem> getSaleItems(int saleId) throws SQLException {
        return saleDAO.getSaleItems(saleId);
    }

    public BigDecimal calculateTotalSales() throws SQLException {
        return saleDAO.calculateTotalSales();
    }
}
