package service;

import dao.DashboardDAO;
import model.DashboardStats;

import java.sql.SQLException;

/**
 * Service layer coordinating dashboard metric retrieval between the Swing UI and {@link DashboardDAO}.
 */
public class DashboardService {

    private final DashboardDAO dashboardDAO;

    public DashboardService() {
        this(new DashboardDAO());
    }

    public DashboardService(DashboardDAO dashboardDAO) {
        this.dashboardDAO = dashboardDAO;
    }

    /**
     * Loads the latest aggregate dashboard statistics from the database.
     *
     * @return current {@link DashboardStats}
     * @throws SQLException if a database access error occurs
     */
    public DashboardStats loadDashboardStats() throws SQLException {
        return dashboardDAO.fetchDashboardStats();
    }
}
