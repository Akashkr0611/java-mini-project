package service;

import dao.ReportDAO;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Service layer for generating inventory, sales, stock movement, and supplier reports.
 */
public class ReportService {

    private final ReportDAO reportDAO;

    public ReportService() {
        this(new ReportDAO());
    }

    public ReportService(ReportDAO reportDAO) {
        this.reportDAO = reportDAO;
    }

    public List<Object[]> getProductInventoryReport(String keyword) throws SQLException {
        return reportDAO.getProductInventoryReport(keyword);
    }

    public List<Object[]> getSalesReport(String keyword, String fromDateText, String toDateText) throws SQLException {
        LocalDate fromDate = parseOptionalDate(fromDateText, "From Date");
        LocalDate toDate = parseOptionalDate(toDateText, "To Date");

        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("From Date cannot be later than To Date.");
        }
        return reportDAO.getSalesReport(keyword, fromDate, toDate);
    }

    public List<Object[]> getStockMovementReport(String keyword, String transactionType) throws SQLException {
        return reportDAO.getStockMovementReport(keyword, transactionType);
    }

    public List<Object[]> getSupplierReport(String keyword) throws SQLException {
        return reportDAO.getSupplierReport(keyword);
    }

    private LocalDate parseOptionalDate(String raw, String fieldName) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(fieldName + " must use YYYY-MM-DD format (e.g., 2026-12-01).");
        }
    }
}
