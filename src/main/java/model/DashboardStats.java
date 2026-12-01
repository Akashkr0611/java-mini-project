package model;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/**
 * Immutable data transfer model holding aggregate statistics, recent sales,
 * and low-stock products for the admin dashboard.
 */
public class DashboardStats {

    private final int totalProducts;
    private final int totalCategories;
    private final int totalSuppliers;
    private final int totalStock;
    private final BigDecimal totalSales;
    private final int totalSalesCount;
    private final int lowStockCount;
    private final List<Sale> recentSales;
    private final List<Product> lowStockProducts;

    public DashboardStats(
            int totalProducts,
            int totalCategories,
            int totalSuppliers,
            int totalStock,
            BigDecimal totalSales,
            int totalSalesCount,
            int lowStockCount
    ) {
        this(
                totalProducts,
                totalCategories,
                totalSuppliers,
                totalStock,
                totalSales,
                totalSalesCount,
                lowStockCount,
                List.of(),
                List.of()
        );
    }

    public DashboardStats(
            int totalProducts,
            int totalCategories,
            int totalSuppliers,
            int totalStock,
            BigDecimal totalSales,
            int totalSalesCount,
            int lowStockCount,
            List<Sale> recentSales,
            List<Product> lowStockProducts
    ) {
        this.totalProducts = totalProducts;
        this.totalCategories = totalCategories;
        this.totalSuppliers = totalSuppliers;
        this.totalStock = totalStock;
        this.totalSales = totalSales != null ? totalSales : BigDecimal.ZERO;
        this.totalSalesCount = totalSalesCount;
        this.lowStockCount = lowStockCount;
        this.recentSales = recentSales != null ? List.copyOf(recentSales) : List.of();
        this.lowStockProducts = lowStockProducts != null ? List.copyOf(lowStockProducts) : List.of();
    }

    public int getTotalProducts() {
        return totalProducts;
    }

    public int getTotalCategories() {
        return totalCategories;
    }

    public int getTotalSuppliers() {
        return totalSuppliers;
    }

    public int getTotalStock() {
        return totalStock;
    }

    public BigDecimal getTotalSales() {
        return totalSales;
    }

    public int getTotalSalesCount() {
        return totalSalesCount;
    }

    public int getLowStockCount() {
        return lowStockCount;
    }

    public List<Sale> getRecentSales() {
        return Collections.unmodifiableList(recentSales);
    }

    public List<Product> getLowStockProducts() {
        return Collections.unmodifiableList(lowStockProducts);
    }
}
