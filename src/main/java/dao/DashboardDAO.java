package dao;

import database.DBConnection;
import model.DashboardStats;
import model.Product;
import model.Sale;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * Data Access Object for retrieving live dashboard aggregate statistics,
 * recent sales, and low-stock products from MySQL.
 */
public class DashboardDAO {

    private static final int RECENT_SALES_LIMIT = 8;

    private static final String SQL_TOTAL_PRODUCTS = "SELECT COUNT(*) FROM products";
    private static final String SQL_TOTAL_CATEGORIES = "SELECT COUNT(*) FROM categories";
    private static final String SQL_TOTAL_SUPPLIERS = "SELECT COUNT(*) FROM suppliers";
    private static final String SQL_TOTAL_STOCK = "SELECT COALESCE(SUM(quantity_in_stock), 0) FROM products";
    private static final String SQL_TOTAL_SALES = "SELECT COALESCE(SUM(total_amount), 0.00) FROM sales";
    private static final String SQL_TOTAL_SALES_COUNT = "SELECT COUNT(*) FROM sales";
    private static final String SQL_LOW_STOCK_COUNT =
            "SELECT COUNT(*) FROM products WHERE quantity_in_stock <= reorder_level";

    private final SaleDAO saleDAO;
    private final StockDAO stockDAO;

    public DashboardDAO() {
        this(new SaleDAO(), new StockDAO());
    }

    public DashboardDAO(SaleDAO saleDAO, StockDAO stockDAO) {
        this.saleDAO = saleDAO;
        this.stockDAO = stockDAO;
    }

    /**
     * Fetches all dashboard metrics, recent sales, and low-stock products from MySQL.
     *
     * @return populated {@link DashboardStats} snapshot
     * @throws SQLException if any query fails
     */
    public DashboardStats fetchDashboardStats() throws SQLException {
        int totalProducts;
        int totalCategories;
        int totalSuppliers;
        int totalStock;
        BigDecimal totalSales;
        int totalSalesCount;
        int lowStockCount;

        try (Connection connection = DBConnection.getConnection()) {
            totalProducts = queryForInt(connection, SQL_TOTAL_PRODUCTS);
            totalCategories = queryForInt(connection, SQL_TOTAL_CATEGORIES);
            totalSuppliers = queryForInt(connection, SQL_TOTAL_SUPPLIERS);
            totalStock = queryForInt(connection, SQL_TOTAL_STOCK);
            totalSales = queryForBigDecimal(connection, SQL_TOTAL_SALES);
            totalSalesCount = queryForInt(connection, SQL_TOTAL_SALES_COUNT);
            lowStockCount = queryForInt(connection, SQL_LOW_STOCK_COUNT);
        }

        List<Sale> recentSales = saleDAO.getRecentSales(RECENT_SALES_LIMIT);
        List<Product> lowStockProducts = stockDAO.getLowStockProducts();

        return new DashboardStats(
                totalProducts,
                totalCategories,
                totalSuppliers,
                totalStock,
                totalSales,
                totalSalesCount,
                lowStockCount,
                recentSales,
                lowStockProducts
        );
    }

    public int getTotalProducts() throws SQLException {
        return queryForInt(SQL_TOTAL_PRODUCTS);
    }

    public int getTotalCategories() throws SQLException {
        return queryForInt(SQL_TOTAL_CATEGORIES);
    }

    public int getTotalSuppliers() throws SQLException {
        return queryForInt(SQL_TOTAL_SUPPLIERS);
    }

    public int getTotalStock() throws SQLException {
        return queryForInt(SQL_TOTAL_STOCK);
    }

    public BigDecimal getTotalSales() throws SQLException {
        return queryForBigDecimal(SQL_TOTAL_SALES);
    }

    public int getTotalSalesCount() throws SQLException {
        return queryForInt(SQL_TOTAL_SALES_COUNT);
    }

    public int getLowStockCount() throws SQLException {
        return queryForInt(SQL_LOW_STOCK_COUNT);
    }

    private int queryForInt(String sql) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            return queryForInt(connection, sql);
        }
    }

    private BigDecimal queryForBigDecimal(String sql) throws SQLException {
        try (Connection connection = DBConnection.getConnection()) {
            return queryForBigDecimal(connection, sql);
        }
    }

    private int queryForInt(Connection connection, String sql) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private BigDecimal queryForBigDecimal(Connection connection, String sql) throws SQLException {
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                BigDecimal value = rs.getBigDecimal(1);
                return value != null ? value : BigDecimal.ZERO;
            }
            return BigDecimal.ZERO;
        }
    }
}
