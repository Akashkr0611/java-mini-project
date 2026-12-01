# Inventory Management System

A complete desktop **Inventory Management System** built using **Java 17**, **Java Swing**, **Core Java**, **JDBC**, **MySQL**, and **Apache Maven** following the **MVC + DAO + Service** architecture.

---

## 1. Project Title

**Inventory Management System (Java Desktop Application)**

## 2. Project Description

The Inventory Management System is a standalone Java Swing desktop application designed to streamline stock control, product catalog management, supplier tracking, customer billing, and analytical reporting for small-to-medium retail and warehouse operations. All data is persisted directly in a relational MySQL database using JDBC `PreparedStatement` queries and atomic SQL transactions.

## 3. Project Overview

Traditional manual registers and disconnected spreadsheets cause stock discrepancies, delayed reorder decisions, and billing errors. This system centralizes all core inventory workflows inside a unified dark-blue and white desktop interface:

- **Secure Authentication:** Database-backed login with BCrypt password hashing and role-guarded dashboard access.
- **Live Executive Dashboard:** Real-time MySQL aggregates, recent sales activity, low-stock alerts, and quick navigation.
- **Transactional Integrity:** JDBC transactions (`commit` / `rollback`) guarantee stock levels, sales invoices, and audit trails never fall out of sync.

## 4. Features

- BCrypt-hashed user authentication (`users` table) with automatic first-run default admin provisioning and session logout.
- Live Dashboard displaying 6 KPI cards, Recent Sales, Low Stock Products, and Quick Navigation shortcuts.
- Full CRUD for **Products**, **Categories**, and **Suppliers** with dynamic relational dropdowns and deletion protection when records are linked.
- **Stock Management** supporting Stock In, Stock Out (negative stock prevention), Stock Adjustment (mandatory remarks), and full transaction audit history.
- **Sales & Billing POS** supporting multi-item shopping carts, DB-authoritative pricing, payment methods (`Cash`, `Card`, `UPI`), unique invoice generation, atomic stock deduction, Sales History search, and built-in Java `PrinterJob` invoice printing.
- **Reports & Analytics** for Product Inventory, Sales (with date-range filter), Stock Movements (with type filter), and Suppliers, complete with RFC-4180 **CSV Export** and built-in **Print Report** support.

## 5. Technologies Used

| Layer / Tool | Technology |
| :--- | :--- |
| Programming Language | Java 17 (Core Java) |
| Desktop GUI | Java Swing (`javax.swing`, `java.awt`) |
| Database | MySQL 8.x |
| Database Connectivity | JDBC (`com.mysql:mysql-connector-j:8.4.0`) with `PreparedStatement` |
| Password Hashing | jBCrypt (`org.mindrot:jbcrypt:0.4`) |
| Build & Dependency Management | Apache Maven |
| Printing & Export | Built-in `java.awt.print.PrinterJob`, `JTable.print`, Core Java CSV writer |
| Architecture | MVC + DAO + Service Layers |

## 6. Project Modules

| Module | Description |
| :--- | :--- |
| **Authentication (`LoginFrame`)** | Validates username/password against MySQL `users` table using BCrypt; blocks unauthenticated dashboard access. |
| **Dashboard (`DashboardFrame`)** | Displays 6 KPI cards, Recent Sales, Low Stock Products, Quick Navigation, and sidebar module switching. |
| **Product Management (`ProductFrame`)** | Add, update, delete, search by ID/name, and filter products by category using dynamic dropdowns. |
| **Category Management (`CategoryFrame`)** | Create, edit, search, and delete product categories with foreign-key association checks. |
| **Supplier Management (`SupplierFrame`)** | Register, update, search, and delete suppliers with phone/email validation and product-link protection. |
| **Stock Management (`StockManagementFrame`)** | Perform transactional Stock In, Stock Out, and Stock Adjustment operations; inspect history and low-stock alerts. |
| **Sales Management (`SalesManagementFrame`)** | Build carts, enforce stock availability, record atomic sales/items/stock-outs, view history, and print invoices. |
| **Reports & Export (`ReportsFrame`)** | Generate Inventory, Sales, Stock Movement, and Supplier reports with filters, CSV export, and printing. |

## 7. Project Folder Structure

```text
java mini project/
├── .gitignore
├── pom.xml
├── README.md
├── database/
│   └── inventory_db.sql
├── docs/
│   └── PROJECT_REPORT.md
└── src/
    └── main/
        ├── java/
        │   ├── Main.java
        │   ├── dao/
        │   │   ├── AdminDAO.java
        │   │   ├── CategoryDAO.java
        │   │   ├── DashboardDAO.java
        │   │   ├── ProductDAO.java
        │   │   ├── ReportDAO.java
        │   │   ├── SaleDAO.java
        │   │   ├── StockDAO.java
        │   │   ├── SupplierDAO.java
        │   │   └── UserDAO.java
        │   ├── database/
        │   │   ├── DBConnection.java
        │   │   └── DatabaseInitializer.java
        │   ├── model/
        │   │   ├── Admin.java
        │   │   ├── Category.java
        │   │   ├── ComboItem.java
        │   │   ├── DashboardStats.java
        │   │   ├── Product.java
        │   │   ├── Sale.java
        │   │   ├── SaleItem.java
        │   │   ├── StockTransaction.java
        │   │   ├── Supplier.java
        │   │   └── User.java
        │   ├── service/
        │   │   ├── AdminService.java
        │   │   ├── CategoryService.java
        │   │   ├── DashboardService.java
        │   │   ├── ProductService.java
        │   │   ├── ReportService.java
        │   │   ├── SaleService.java
        │   │   ├── StockService.java
        │   │   └── SupplierService.java
        │   ├── ui/
        │   │   ├── CategoryFrame.java
        │   │   ├── DashboardFrame.java
        │   │   ├── InitialAdminFrame.java
        │   │   ├── LoginFrame.java
        │   │   ├── ProductFrame.java
        │   │   ├── ReportsFrame.java
        │   │   ├── RoundedButton.java
        │   │   ├── SalesManagementFrame.java
        │   │   ├── StockManagementFrame.java
        │   │   ├── SupplierFrame.java
        │   │   └── UITheme.java
        │   └── util/
        │       ├── CsvExporter.java
        │       ├── InvoicePrinter.java
        │       └── PasswordUtil.java
        └── resources/
            └── db.properties.example
```

## 8. Database Design

Database name: `inventory_db` (`utf8mb4` / `utf8mb4_unicode_ci`)

| Table | Primary Key | Key Relationships & Purpose |
| :--- | :--- | :--- |
| `users` | `user_id` | Stores login credentials (`username`, BCrypt `password`, `role`). |
| `admin` | `admin_id` | Optional extended administrator profile referenced by audit FKs. |
| `categories` | `category_id` | Unique product category names and descriptions. |
| `suppliers` | `supplier_id` | Supplier contact details, unique names and emails. |
| `products` | `product_id` | Catalog items with `sku`, `unit_price`, `quantity_in_stock`, `reorder_level`, and FKs to `categories` & `suppliers`. |
| `sales` | `sale_id` | Invoice headers (`invoice_number`, `customer_name`, `customer_phone`, `total_amount`, `payment_method`, `sale_date`). |
| `sale_items` | `sale_item_id` | Line items linked to `sales(sale_id)` (`ON DELETE CASCADE`) and `products(product_id)` (`ON DELETE RESTRICT`). |
| `stock_transactions` | `transaction_id` | Audit log for `IN`, `OUT`, and `ADJUSTMENT` movements linked to `products(product_id)`. |

## 9. MySQL Database Setup Instructions

1. Install and start **MySQL Server** on `localhost:3306`.
2. Initialize the schema using either the MySQL CLI or the built-in Java initializer:

**Option A — Using MySQL CLI:**
```bash
mysql -u root -p < database/inventory_db.sql
```

**Option B — Using Java `DatabaseInitializer` (after step 10):**
```bash
mvn exec:java -Dexec.mainClass="database.DatabaseInitializer"
```

The script uses `CREATE DATABASE IF NOT EXISTS` and `CREATE TABLE IF NOT EXISTS` and `INSERT IGNORE` for sample categories and suppliers, preserving any existing records.

## 10. JDBC Configuration Instructions

1. Copy the template properties file to create your local configuration (which is excluded from Git by `.gitignore`):
   ```bash
   cp src/main/resources/db.properties.example src/main/resources/db.properties
   ```
   *(On Windows PowerShell: `Copy-Item src\main\resources\db.properties.example src\main\resources\db.properties`)*
2. Edit `src/main/resources/db.properties` and set your local MySQL credentials:
   ```properties
   db.host=localhost
   db.port=3306
   db.name=inventory_db
   db.url=jdbc:mysql://localhost:3306/inventory_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
   db.server.url=jdbc:mysql://localhost:3306/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
   db.username=root
   db.password=YOUR_LOCAL_MYSQL_PASSWORD
   ```
3. Alternatively, leave `db.password=` empty and set the `IMS_DB_PASSWORD` environment variable before running.

## 11. How to Install and Run the Application

### Prerequisites
- **Java JDK 17** (`JAVA_HOME` configured)
- **Apache Maven 3.8+**
- **MySQL Server 8.x**

### Compile and Launch
```bash
# 1. Compile the project
mvn clean compile

# 2. Initialize database tables and default admin (if not already run)
mvn exec:java -Dexec.mainClass="database.DatabaseInitializer"

# 3. Launch the Java Swing desktop application
mvn exec:java
```

## 12. Default Administrator Login Instructions

On first startup (when the `users` table is empty), `Main` and `DatabaseInitializer` automatically provision a default administrator account in MySQL with a freshly generated **BCrypt** password hash:

- **Username:** `admin`
- **Password:** `admin123`
- **Role:** `ADMIN`

> **Security Note:** Change or replace the default credentials in your local database before deploying to any shared environment.

## 13. Screenshots

Place desktop UI screenshots under `docs/screenshots/` and link them below once captured locally:

- `Login Screen` (`LoginFrame`)
- `Admin Dashboard` (`DashboardFrame`)
- `Product Management` (`ProductFrame`)
- `Stock & Sales Billing` (`StockManagementFrame`, `SalesManagementFrame`)
- `Reports & CSV Export` (`ReportsFrame`)

## 14. Future Enhancements

- Multi-user role management UI (creating Cashiers / Inventory Clerks with restricted permissions).
- Purchase Order workflow and automated supplier restock email alerts.
- Barcode scanner integration for fast POS checkout and stock counting.
- Visual charts (`JFreeChart` or custom `Graphics2D` charts) on the Dashboard and Reports screens.
- Automated JUnit 5 + Testcontainers integration test suite.

## 15. Author Information

- **Author:** Akashkr0611
- **GitHub Repository:** [https://github.com/Akashkr0611/java-mini-project](https://github.com/Akashkr0611/java-mini-project)
- **Project Type:** College Mini-Project (Core Java 17 + Swing + JDBC + MySQL)
