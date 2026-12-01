package util;

import model.Sale;
import model.SaleItem;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Built-in Java {@link PrinterJob} utility for printing formatted sales invoices
 * without external PDF libraries.
 */
public final class InvoicePrinter {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private InvoicePrinter() {
        // Utility class; prevent instantiation.
    }

    /**
     * Opens the system print dialog and prints the specified {@link Sale} invoice.
     *
     * @param sale  saved sale header
     * @param items line items included in the invoice
     * @return {@code true} if the user confirmed and the print job succeeded; {@code false} if cancelled
     * @throws PrinterException if printing fails
     */
    public static boolean printInvoice(Sale sale, List<SaleItem> items) throws PrinterException {
        if (sale == null || items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Invoice cannot be printed without sale items.");
        }

        PrinterJob job = PrinterJob.getPrinterJob();
        job.setJobName("Invoice-" + sale.getInvoiceNumber());
        job.setPrintable(new InvoicePrintable(sale, items));

        if (!job.printDialog()) {
            return false;
        }
        job.print();
        return true;
    }

    /**
     * Builds a plain-text formatted invoice preview string for screen inspection.
     */
    public static String formatInvoiceText(Sale sale, List<SaleItem> items) {
        StringBuilder sb = new StringBuilder();
        sb.append("============================================================\n");
        sb.append("                INVENTORY MANAGEMENT SYSTEM                 \n");
        sb.append("                       SALES INVOICE                        \n");
        sb.append("============================================================\n");
        sb.append("Invoice No   : ").append(sale.getInvoiceNumber()).append('\n');
        sb.append("Date         : ").append(
                sale.getSaleDate() != null ? sale.getSaleDate().format(DATE_FORMATTER) : "N/A"
        ).append('\n');
        sb.append("Customer     : ").append(
                sale.getCustomerName() != null && !sale.getCustomerName().isBlank()
                        ? sale.getCustomerName()
                        : "Walk-in Customer"
        ).append('\n');
        sb.append("Phone        : ").append(
                sale.getCustomerPhone() != null && !sale.getCustomerPhone().isBlank()
                        ? sale.getCustomerPhone()
                        : "N/A"
        ).append('\n');
        sb.append("Payment Mode : ").append(sale.getPaymentMethod()).append('\n');
        sb.append("------------------------------------------------------------\n");
        sb.append(String.format("%-24s %6s %12s %14s%n", "Product", "Qty", "Unit Price", "Subtotal"));
        sb.append("------------------------------------------------------------\n");

        for (SaleItem item : items) {
            String name = item.getProductName() != null ? item.getProductName() : ("#" + item.getProductId());
            if (name.length() > 24) {
                name = name.substring(0, 21) + "...";
            }
            sb.append(String.format(
                    "%-24s %6d %12.2f %14.2f%n",
                    name,
                    item.getQuantity(),
                    item.getUnitPrice(),
                    item.getSubtotal()
            ));
        }

        sb.append("------------------------------------------------------------\n");
        sb.append(String.format("%44s Rs. %10.2f%n", "TOTAL AMOUNT:", sale.getTotalAmount()));
        sb.append("============================================================\n");
        sb.append("                Thank you for your business!                \n");
        return sb.toString();
    }

    private static final class InvoicePrintable implements Printable {

        private final Sale sale;
        private final List<SaleItem> items;

        InvoicePrintable(Sale sale, List<SaleItem> items) {
            this.sale = sale;
            this.items = items;
        }

        @Override
        public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) {
            if (pageIndex > 0) {
                return NO_SUCH_PAGE;
            }

            Graphics2D g2 = (Graphics2D) graphics;
            g2.translate(pageFormat.getImageableX(), pageFormat.getImageableY());

            int width = (int) pageFormat.getImageableWidth();
            int y = 28;

            g2.setColor(new Color(15, 39, 68));
            g2.setFont(new Font("Segoe UI", Font.BOLD, 16));
            g2.drawString("INVENTORY MANAGEMENT SYSTEM", 20, y);

            y += 18;
            g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
            g2.setColor(new Color(71, 85, 105));
            g2.drawString("SALES INVOICE", 20, y);

            y += 12;
            g2.setColor(new Color(203, 213, 225));
            g2.setStroke(new BasicStroke(1f));
            g2.drawLine(20, y, width - 20, y);

            y += 22;
            g2.setColor(Color.BLACK);
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            String dateStr = sale.getSaleDate() != null ? sale.getSaleDate().format(DATE_FORMATTER) : "N/A";
            String customer = (sale.getCustomerName() != null && !sale.getCustomerName().isBlank())
                    ? sale.getCustomerName()
                    : "Walk-in Customer";
            String phone = (sale.getCustomerPhone() != null && !sale.getCustomerPhone().isBlank())
                    ? sale.getCustomerPhone()
                    : "N/A";

            g2.drawString("Invoice No: " + sale.getInvoiceNumber(), 20, y);
            g2.drawString("Date: " + dateStr, width - 190, y);
            y += 16;
            g2.drawString("Customer: " + customer, 20, y);
            g2.drawString("Payment: " + sale.getPaymentMethod(), width - 190, y);
            y += 16;
            g2.drawString("Phone: " + phone, 20, y);

            y += 16;
            g2.setColor(new Color(15, 39, 68));
            g2.fillRect(20, y, width - 40, 22);
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("Segoe UI", Font.BOLD, 10));

            int colProduct = 28;
            int colQty = width - 210;
            int colPrice = width - 140;
            int colSubtotal = width - 70;

            g2.drawString("Product", colProduct, y + 15);
            g2.drawString("Qty", colQty, y + 15);
            g2.drawString("Unit Price", colPrice, y + 15);
            g2.drawString("Subtotal", colSubtotal, y + 15);

            y += 34;
            g2.setColor(Color.BLACK);
            g2.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            FontMetrics fm = g2.getFontMetrics();

            for (SaleItem item : items) {
                String name = item.getProductName() != null ? item.getProductName() : ("#" + item.getProductId());
                if (name.length() > 36) {
                    name = name.substring(0, 33) + "...";
                }
                g2.drawString(name, colProduct, y);
                g2.drawString(String.valueOf(item.getQuantity()), colQty, y);
                g2.drawString(String.format("%.2f", item.getUnitPrice()), colPrice, y);
                g2.drawString(String.format("%.2f", item.getSubtotal()), colSubtotal, y);
                y += 18;
            }

            y += 6;
            g2.setColor(new Color(203, 213, 225));
            g2.drawLine(20, y, width - 20, y);

            y += 20;
            g2.setColor(new Color(15, 39, 68));
            g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
            String totalText = String.format("TOTAL AMOUNT: Rs. %.2f", sale.getTotalAmount());
            int totalWidth = fm.stringWidth(totalText) + 28;
            g2.drawString(totalText, Math.max(20, width - 20 - totalWidth), y);

            y += 28;
            g2.setColor(new Color(71, 85, 105));
            g2.setFont(new Font("Segoe UI", Font.ITALIC, 10));
            g2.drawString("Thank you for your business!", 20, y);

            return PAGE_EXISTS;
        }
    }
}
