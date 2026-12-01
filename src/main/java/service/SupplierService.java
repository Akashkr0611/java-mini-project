package service;

import dao.SupplierDAO;
import model.Supplier;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Service layer for Supplier Management business rules, input validation, and DAO coordination.
 */
public class SupplierService {

    private static final int MAX_NAME_LENGTH = 120;
    private static final int MAX_CONTACT_LENGTH = 100;
    private static final int MAX_PHONE_LENGTH = 20;
    private static final int MAX_EMAIL_LENGTH = 100;
    private static final int MAX_ADDRESS_LENGTH = 255;

    private static final Pattern PHONE_PATTERN = Pattern.compile("^[+]?[0-9(][0-9\\s()-]{6,19}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final SupplierDAO supplierDAO;

    public SupplierService() {
        this(new SupplierDAO());
    }

    public SupplierService(SupplierDAO supplierDAO) {
        this.supplierDAO = supplierDAO;
    }

    /**
     * Validates and adds a new supplier.
     */
    public Supplier addSupplier(Supplier supplier) throws SQLException {
        validateSupplier(supplier, false);
        String name = supplier.getSupplierName().trim();
        String email = normalizeOptional(supplier.getEmail());

        if (supplierDAO.supplierNameExists(name, null)) {
            throw new IllegalArgumentException("Supplier '" + name + "' already exists.");
        }
        if (email != null && supplierDAO.emailExists(email, null)) {
            throw new IllegalArgumentException("Email '" + email + "' is already registered to another supplier.");
        }

        supplier.setSupplierName(name);
        return supplierDAO.addSupplier(supplier);
    }

    /**
     * Validates and updates an existing supplier.
     */
    public boolean updateSupplier(Supplier supplier) throws SQLException {
        validateSupplier(supplier, true);
        String name = supplier.getSupplierName().trim();
        String email = normalizeOptional(supplier.getEmail());

        if (supplierDAO.supplierNameExists(name, supplier.getSupplierId())) {
            throw new IllegalArgumentException("Another supplier named '" + name + "' already exists.");
        }
        if (email != null && supplierDAO.emailExists(email, supplier.getSupplierId())) {
            throw new IllegalArgumentException("Email '" + email + "' is already registered to another supplier.");
        }

        supplier.setSupplierName(name);
        return supplierDAO.updateSupplier(supplier);
    }

    /**
     * Deletes a supplier only if no products are currently linked to it.
     */
    public boolean deleteSupplier(int supplierId) throws SQLException {
        if (supplierId <= 0) {
            throw new IllegalArgumentException("Please select a valid supplier to delete.");
        }

        int productCount = supplierDAO.countAssociatedProducts(supplierId);
        if (productCount > 0) {
            throw new IllegalStateException(
                    "Cannot delete this supplier because " + productCount
                            + (productCount == 1 ? " product is" : " products are")
                            + " currently assigned to it."
            );
        }

        return supplierDAO.deleteSupplier(supplierId);
    }

    public List<Supplier> getAllSuppliers() throws SQLException {
        return supplierDAO.getAllSuppliers();
    }

    public Optional<Supplier> getSupplierById(int supplierId) throws SQLException {
        if (supplierId <= 0) {
            return Optional.empty();
        }
        return supplierDAO.getSupplierById(supplierId);
    }

    public List<Supplier> searchSuppliersByName(String keyword) throws SQLException {
        return supplierDAO.searchSuppliersByName(keyword);
    }

    private void validateSupplier(Supplier supplier, boolean requireId) {
        if (supplier == null) {
            throw new IllegalArgumentException("Supplier details must not be empty.");
        }
        if (requireId && supplier.getSupplierId() <= 0) {
            throw new IllegalArgumentException("Please select a valid supplier from the table to update.");
        }

        String name = supplier.getSupplierName();
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Supplier name cannot be empty.");
        }
        if (name.trim().length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException(
                    "Supplier name cannot exceed " + MAX_NAME_LENGTH + " characters."
            );
        }

        String contact = normalizeOptional(supplier.getContactPerson());
        if (contact != null && contact.length() > MAX_CONTACT_LENGTH) {
            throw new IllegalArgumentException(
                    "Contact person cannot exceed " + MAX_CONTACT_LENGTH + " characters."
            );
        }

        String phone = normalizeOptional(supplier.getPhone());
        if (phone != null) {
            String digitsOnly = phone.replaceAll("[^0-9]", "");
            if (phone.length() > MAX_PHONE_LENGTH
                    || !PHONE_PATTERN.matcher(phone).matches()
                    || digitsOnly.length() < 7
                    || digitsOnly.length() > 15) {
                throw new IllegalArgumentException(
                        "Please enter a valid phone number (7-15 digits; optional '+', spaces, '()', or '-')."
                );
            }
        }

        String email = normalizeOptional(supplier.getEmail());
        if (email != null) {
            if (email.length() > MAX_EMAIL_LENGTH || !EMAIL_PATTERN.matcher(email).matches()) {
                throw new IllegalArgumentException("Please enter a valid email address (e.g., contact@company.com).");
            }
        }

        String address = normalizeOptional(supplier.getAddress());
        if (address != null && address.length() > MAX_ADDRESS_LENGTH) {
            throw new IllegalArgumentException(
                    "Address cannot exceed " + MAX_ADDRESS_LENGTH + " characters."
            );
        }
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
