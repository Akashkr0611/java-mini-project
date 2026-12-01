# Project Report: Inventory Management System

---

## 1. Abstract

The **Inventory Management System (IMS)** is a standalone desktop application developed in **Java 17** using **Java Swing** for the graphical user interface and **MySQL** via direct **JDBC (`PreparedStatement`)** connectivity for persistent storage. Built strictly in Core Java without heavy external web frameworks, the application adheres to **Object-Oriented Programming (OOP)** principles and a layered **MVC + DAO + Service** architecture. It unifies user authentication, live executive analytics, product/category/supplier catalog management, transactional stock control, point-of-sale (POS) billing with printable invoices, and filterable CSV-exportable reporting into a single cohesive platform.

---

## 2. Introduction

Effective inventory management is essential for retail stores, distributors, and warehouses to prevent stockouts, avoid overstocking, track supplier relationships, and maintain accurate sales records. Relying on paper ledgers or isolated spreadsheets introduces human calculation errors, lacks real-time visibility, and fails to enforce referential integrity between sales and stock quantities. This project provides a reliable, responsive desktop solution tailored for small and medium businesses as well as academic demonstration of enterprise Core Java architecture.

---

## 3. Problem Statement

Manual and spreadsheet-driven inventory tracking systems suffer from:
1. **Inconsistent Stock Counts:** Sales and stock adjustments are often recorded separately, leading to negative or inaccurate inventory balances.
2. **Lack of Auditability:** No chronological history exists showing who adjusted stock, when it changed, and why.
3. **Slow Billing & Reporting:** Generating invoices, computing line-item subtotals, and compiling periodic sales or inventory reports manually is error-prone and time-consuming.
4. **Weak Security & Data Integrity:** Unprotected files expose business data and allow accidental deletion of referenced categories, suppliers, or products.

---

## 4. Objectives

- Design and implement a modular **Core Java 17** desktop application following **MVC, DAO, and Service** separation of concerns.
- Secure administrator access using database-stored **BCrypt** password hashes and guarded dashboard navigation.
- Maintain strict data consistency using MySQL foreign keys, `CHECK` constraints, `PreparedStatement` queries, and **atomic JDBC transactions** (`commit` / `rollback`).
- Provide real-time inventory visibility through a live KPI Dashboard with recent sales and low-stock alerts.
- Deliver complete CRUD workflows for Products, Categories, Suppliers, Stock Movements, Sales Billing (with native Java printing), and Reports (with CSV export).

---

## 5. Technologies Used

- **Language:** Java 17 (Core Java)
- **Frontend UI:** Java Swing (`JFrame`, `JPanel`, `JTable`, `JComboBox`, `JTabbedPane`, custom `RoundedButton` and `UITheme`)
- **Database:** MySQL 8.x (`InnoDB` engine, `utf8mb4`)
- **Database Driver:** MySQL Connector/J (`8.4.0`) via `java.sql.DriverManager` and `PreparedStatement`
- **Security:** `org.mindrot:jbcrypt` (`0.4`) for salted BCrypt password hashing
- **Build Tool:** Apache Maven (`maven-compiler-plugin`, `maven-jar-plugin`, `exec-maven-plugin`)
- **Reporting & Printing:** Built-in `java.awt.print.PrinterJob`, `JTable.print`, and Core Java `BufferedWriter` CSV exporter

---

## 6. Hardware Requirements

- **Processor:** Dual-core CPU (Intel Core i3 / AMD Ryzen 3 or higher)
- **Memory (RAM):** Minimum 4 GB (8 GB recommended)
- **Storage:** Minimum 500 MB free disk space for JDK, Maven dependencies, and MySQL database
- **Display:** 1280 × 720 resolution or higher recommended for multi-pane Swing tables
- **Peripherals:** Standard keyboard, mouse, and optional printer for physical invoices/reports

---

## 7. Software Requirements

- **Operating System:** Windows 10 / 11, macOS, or Linux
- **JDK:** Java Development Kit 17+
- **Build Tool:** Apache Maven 3.8+
- **Database Server:** MySQL Server 8.0+
- **IDE (Optional):** Antigravity IDE, IntelliJ IDEA, Eclipse, or VS Code

---

## 8. System Architecture

The application follows a four-tier **MVC + DAO + Service** architecture:

```text
+-------------------------------------------------------------------+
|                   Presentation Layer (ui/)                        |
|  LoginFrame, DashboardFrame, ProductFrame, CategoryFrame,         |
|  SupplierFrame, StockManagementFrame, SalesManagementFrame,       |
|  ReportsFrame, UITheme, RoundedButton                             |
+---------------------------------+---------------------------------+
                                  |
                                  v
+-------------------------------------------------------------------+
|                     Service Layer (service/)                      |
|  Business rules, input validation, invoice generation,            |
|  uniqueness checks, association guards                            |
+---------------------------------+---------------------------------+
                                  |
                                  v
+-------------------------------------------------------------------+
|                   Data Access Layer (dao/)                        |
|  PreparedStatement SQL queries, JDBC transactions,                |
|  ResultSet -> Model mapping                                       |
+---------------------------------+---------------------------------+
                                  |
                                  v
+-------------------------------------------------------------------+
|               Database & Utility Layer (database/, util/)         |
|  DBConnection (DriverManager + db.properties),                    |
|  DatabaseInitializer, PasswordUtil, CsvExporter, InvoicePrinter   |
+-------------------------------------------------------------------+
                                  |
                                  v
+-------------------------------------------------------------------+
|                      MySQL Database (inventory_db)                |
+-------------------------------------------------------------------+
```

---

## 9. Database Design

The schema in `database/inventory_db.sql` defines 8 relational tables using `InnoDB`:

1. **`users`**: `user_id` (PK), `username` (UNIQUE), `password` (BCrypt hash), `role`, `created_at`.
2. **`admin`**: `admin_id` (PK), `username` (UNIQUE), `password_hash`, `full_name`, `email` (UNIQUE), `created_at`, `updated_at`.
3. **`categories`**: `category_id` (PK), `category_name` (UNIQUE), `description`, `created_at`.
4. **`suppliers`**: `supplier_id` (PK), `supplier_name` (UNIQUE), `contact_person`, `phone`, `email` (UNIQUE), `address`, `created_at`.
5. **`products`**: `product_id` (PK), `sku` (UNIQUE), `product_name`, `description`, `category_id` (FK -> `categories`), `supplier_id` (FK -> `suppliers`), `unit_price`, `cost_price`, `quantity_in_stock`, `reorder_level`, `created_at`, `updated_at`.
6. **`sales`**: `sale_id` (PK), `invoice_number` (UNIQUE), `customer_name`, `customer_phone`, `admin_id` (FK -> `admin`), `total_amount`, `payment_method` (`Cash`, `Card`, `UPI`), `sale_date`.
7. **`sale_items`**: `sale_item_id` (PK), `sale_id` (FK -> `sales` `ON DELETE CASCADE`), `product_id` (FK -> `products` `ON DELETE RESTRICT`), `quantity`, `unit_price`, `subtotal`.
8. **`stock_transactions`**: `transaction_id` (PK), `product_id` (FK -> `products`), `transaction_type` (`IN`, `OUT`, `ADJUSTMENT`), `quantity`, `previous_stock`, `new_stock`, `remarks`, `admin_id` (FK -> `admin`), `transaction_date`.

---

## 10. Module Descriptions

1. **Authentication Module (`User`, `UserDAO`, `LoginFrame`):** Verifies user credentials against `users` using BCrypt, provisions the default admin on first run, prevents unauthorized access to `DashboardFrame`, and supports clean logout.
2. **Dashboard Module (`DashboardStats`, `DashboardDAO`, `DashboardService`, `DashboardFrame`):** Aggregates 6 live KPIs from MySQL asynchronously via `SwingWorker`, renders Quick Navigation buttons, Recent Sales, and Low Stock alerts.
3. **Product Management (`Product`, `ProductDAO`, `ProductService`, `ProductFrame`):** Manages catalog CRUD, auto-generates unique SKUs, loads Category & Supplier dropdowns dynamically, supports live search by ID/name and filtering by category.
4. **Category Management (`Category`, `CategoryDAO`, `CategoryService`, `CategoryFrame`):** Manages unique categories and blocks deletion if products are assigned.
5. **Supplier Management (`Supplier`, `SupplierDAO`, `SupplierService`, `SupplierFrame`):** Manages supplier registration with phone/email validation, search, and product-link deletion protection.
6. **Stock Management (`StockTransaction`, `StockDAO`, `StockService`, `StockManagementFrame`):** Executes atomic Stock In, Stock Out (no negative stock), and Stock Adjustment (mandatory remarks) operations with row-level `FOR UPDATE` locking and full audit history.
7. **Sales Management (`Sale`, `SaleItem`, `SaleDAO`, `SaleService`, `SalesManagementFrame`, `InvoicePrinter`):** Provides a complete POS billing workflow, cart management, atomic sale + stock deduction + stock-out history recording, Sales History search, and native Java printing.
8. **Reports & Export (`ReportDAO`, `ReportService`, `ReportsFrame`, `CsvExporter`):** Produces Product Inventory, Sales (with date-range filter), Stock Movement (with type filter), and Supplier reports with CSV export and printing.

---

## 11. System Features

- Dark-blue and white cohesive Swing UI (`UITheme`, `RoundedButton`).
- SQL injection protection via `PreparedStatement` across every DAO.
- Atomic multi-table JDBC transactions for stock updates and sales checkout.
- Non-destructive schema initialization (`CREATE TABLE IF NOT EXISTS`, `INSERT IGNORE`).
- Built-in printing (`PrinterJob`, `JTable.print`) and RFC-4180 CSV export without third-party dependencies.

---

## 12. Testing

Comprehensive functional and validation test scenarios cover:
- **Authentication:** Default admin provisioning, valid login navigation, invalid credential rejection, unauthenticated Dashboard guard, and logout flow.
- **Catalog CRUD:** Adding, updating, searching, filtering, and deletion constraints for Products, Categories, and Suppliers.
- **Stock & Sales Integrity:** Adding `100` units -> Stock In `50` (`150`) -> Stock Out `20` (`130`) -> Selling `10` (`120`), rejecting overselling beyond available stock, verifying `stock_transactions` and `sales`/`sale_items` persistence, and verifying Dashboard metric updates.
- **Reports:** Generating all 4 reports, applying date/type/keyword filters, exporting CSV files, and triggering print jobs.

*(Note: Actual execution requires JDK 17, Maven, and MySQL Server installed in the target runtime environment.)*

---

## 13. Advantages

- Zero external runtime/server dependencies beyond Java 17 and MySQL.
- Strong transactional consistency prevents phantom stock or partial sale writes.
- Modular MVC/DAO/Service code structure makes maintenance and unit testing straightforward.
- Built-in printing and CSV export eliminate external reporting libraries.

---

## 14. Limitations

- Designed as a single-location desktop application connecting to one MySQL database.
- Lacks multi-branch synchronization and role-based fine-grained access control UI for non-admin staff.
- Requires local installation of JDK 17 and MySQL Server on client machines (or a shared LAN MySQL host).

---

## 15. Future Enhancements

- Multi-role access control (Cashier, Warehouse Manager, Admin) with user management UI.
- Purchase orders, supplier invoicing, and barcode scanner support.
- Graphical analytics charts and automated low-stock email notifications.
- Automated JUnit 5 integration test suite.

---

## 16. Conclusion

The **Inventory Management System** delivers a complete, well-architected Core Java 17 desktop application backed by MySQL and JDBC. By combining clean Swing interfaces, strict input validation, BCrypt security, atomic transactions, invoice printing, and CSV reporting, the project fulfills all functional and architectural goals for a production-style college mini-project.
