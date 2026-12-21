# ProvStock

**ProvStock** is a sales and inventory management system for **Prov&Tec**, an Ecuadorian company that sells electrical materials. It replaces the manual management of the business (paper sales slips, order forms, and basic spreadsheets) with a Java application that centralizes customers, products, suppliers, sales, and purchases, updates the stock automatically, controls access with three user roles, warns when a product reaches its minimum stock, and generates reports for the owner.

| | |
|---|---|
| **Team** | ByteWorks |
| **Members** | Andrés Pachacama, Carlos Parra, Matias Paucar |
| **University** | University of the Armed Forces – ESPE |
| **Course** | Object-Oriented Programming |
| **NRC** | 36862 |
| **Instructor** | Edison Lascano, PhD |
| **Current version** | 0.7.11 |

## Features

- **RF01 Access management:** login and logout, three fixed roles (salesperson, warehouse clerk, owner), permissions per role, user accounts, password change and reset (PBKDF2 hash with salt), lock of 15 minutes after 3 wrong passwords, and a required change of the initial passwords.
- **RF02 Customer management:** register, update, search, deactivate, and reactivate customers; ID card (cédula), RUC, and passport validation; default "Final Consumer" customer.
- **RF03 Product management:** products with price, stock, minimum stock, and warehouse location.
- **RF04 Sales management:** sales with automatic subtotal, VAT (15 %), and total; void sales; update the VAT rate.
- **RF05 Inventory management:** automatic stock updates, manual adjustments, and a record of every stock movement.
- **RF06 Suppliers and purchases:** suppliers, purchases that increase the stock and update the purchase cost (weighted average), and the history of purchases. The same invoice of a supplier can not be registered twice.
- **RF07 Sales history:** view and filter all sales, including voided ones.
- **RF08 Stock alerts:** products at or below their minimum stock.
- **RF09 Reports:** seven reports (sales, inventory, purchases, slow-moving products, sales by salesperson, frequent customers, profitability) in a table with totals, printed or saved as PDF with the logo, and exported to CSV.
- **Database (MongoDB Atlas):** the data is in the database `provstock` (13 collections, see [Database](#database)); the JSON files of the folder `data` are the backup. The connection data goes in `config.properties` (copy `config.example.properties` and write the user, the password and the host).
- **Graphical interface (Swing, NetBeans JFrame Forms):** 16 windows, all editable in the Design view of NetBeans: animated splash screen (3D cube of blocks), login, main window with 9 menus and 19 options by role (no navigation buttons; one work window at a time, and *Atrás* goes back) and a status bar with the stock alerts, and one window for every use case: products, customers, users, change password, register sale, sales history and void sale, inventory and stock adjustments, stock alerts, suppliers, register purchase, history of purchases, and reports (table, print / PDF, CSV). The console menus of version 0.7.0 are still available (`ProvStockApp`).

## Requirements

- Java 17 (JDK)
- Apache Maven 3.8 or later (or an IDE with Maven support, such as NetBeans or IntelliJ IDEA)

## How to Build and Run

```bash
# Compile
mvn clean compile

# Run the graphical interface (main class: ec.edu.espe.provstock.view.ProvStockSplashScreen)
mvn exec:java

# Run the console application
mvn exec:java -Dexec.mainClass=ec.edu.espe.provstock.view.ProvStockApp

# Or build an executable JAR (Gson and the MongoDB driver included) and run it
mvn clean package -DskipTests
java -jar target/ProvStock-0.7.11.jar
```

The first time the program runs, it creates the sample data. With `config.properties` the data is read from and saved in MongoDB Atlas, and the JSON files of the folder `data/` are kept as a backup; without it, the program asks to continue only with the JSON files. The CSV reports are saved in the folder `reports/` and the backup copies in `backups/`.

### Unit Tests

```bash
mvn test
```

The project has **196 JUnit 5 tests**. As requested by the instructor, **58 tests of the first versions fail on purpose**: their expected value was changed and they are marked with the comment `//this test fails on purpose`. The expected result is **138 passed and 58 failed**. For this reason, `mvn package` must be run with `-DskipTests`.

### Users

The first time that the program runs it creates three accounts: `owner` (owner, all the permissions), `vendedor` (salesperson) and `bodeguero` (warehouse clerk). Their initial passwords are not published here: the team gives them in person. An initial password works only for the first login, because the program asks for a new one before it opens the main window. After 3 wrong passwords the account is locked for 15 minutes, even if the program is opened again.

The user interface of the program is in Spanish.

## Database

Database `provstock` in MongoDB Atlas. The names are the same as the JSON files of the backup.

| Collection | Class of the model | Key (unique index) | Other indexes |
|---|---|---|---|
| `user` | User | `id` | `username` (unique) |
| `role` | Role | `id` | |
| `customer` | Customer | `id` | `identificationNumber` (unique) |
| `product` | Product | `id` | `code` (unique) |
| `supplier` | Supplier | `id` | `ruc` (unique) |
| `sale` | Sale | `number` | |
| `saleDetail` | SaleDetail | `id` | `saleNumber` |
| `purchase` | Purchase | `number` | `supplierRuc` + `supplierInvoiceNumber` (unique, only if there is an invoice) |
| `purchaseDetail` | PurchaseDetail | `id` | `purchaseNumber` |
| `stockMovement` | StockMovement | `id` | `productCode` |
| `settings` | Settings (one single document: the VAT rate) | | |
| `loginHistory` | LoginAttempt (one document per login attempt, SUCCESS or FAILED) | | `dateTime` |
| `counters` | none: it keeps the next number of each collection | `_id` | |

- Every operation is one **transaction**: a sale, its details, its stock movements and its products are saved together, or none of them is saved.
- The numbers of the new records come from `counters` (`$inc`), so two computers never get the same number.
- If a change can not be saved, it is undone in memory and the program does not say that it was made.

## Package Structure

```
src/main/java/ec/edu/espe/provstock/
├── model/         Domain classes, enums, reports and the interfaces Labeled and Report (32 files)
├── controller/    Business rules, one control class per module, and IdGenerator (9 files)
├── view/          16 JFrame Forms (.java + .form), their support classes, and the console menus (36 classes)
├── persistence/   FileManager, DataStore, MongoDbStore (MongoDB Atlas), JsonFileStore (JSON backup), DatabaseConfig, the repositories, BackupManager and CsvReportExporter (11 files)
└── utils/         IdentificationValidator, PasswordHasher, Money, Formats and CsvWriter (5 classes)
src/test/java/ec/edu/espe/provstock/   JUnit 5 tests (30 test classes, 196 tests)
```

| Package | Classes |
|---|---|
| `model` | Role, User, Customer, Product, ProductInfo, Supplier, Sale, SaleDetail, SaleFilter, SalesSummary, Purchase, PurchaseDetail, StockMovement, Settings, LoginAttempt, Period, the enums (Category, UnitOfMeasure, PaymentMethod, SaleStatus, MovementType, IdentificationType, RoleName) and Labeled, the interface Report and the reports that implement it (SalesReport, InventoryReport, PurchaseReport, SlowMovingProductsReport, SalesBySalespersonReport, FrequentCustomersReport, ProfitabilityReport) |
| `controller` | AccessManager, CustomerManager, ProductCatalog, SalesManager, Inventory, PurchasingManager, StockMonitor, ReportGenerator, IdGenerator (interface) |
| `view` | ProvStockSplashScreen, FrmLogin, FrmProvStock, FrmProducts, FrmSale, FrmNewCustomer, FrmReports, FrmChangePassword, FrmUsers, FrmCustomers, FrmInventory, FrmStockAlerts, FrmSuppliers, FrmPurchase, FrmPurchasesHistory, FrmSalesHistory (JFrame Forms), ReportTable, ReportTableBuilder, ReportPrinter, Cube3D, CubeIcon, SwingSupport, ProvStockApp, AppContext, MainMenu, ConsoleHelper, InputReader, TextFormat, SampleData, UserMenu, CustomerMenu, ProductMenu, SalesMenu, InventoryMenu, PurchaseMenu, ReportMenu |
| `persistence` | FileManager, DataStore, MongoDbStore, JsonFileStore, DatabaseConfig, MongoIdGenerator, ProductRepository, LoginHistoryRepository, StaleDataException, BackupManager, CsvReportExporter |
| `utils` | IdentificationValidator, PasswordHasher, Money, Formats, CsvWriter |

## Module Responsibilities

| Member | Modules | Classes |
|---|---|---|
| **Carlos Parra** | RF01–RF03: access and roles, customers, products | FrmLogin, FrmChangePassword, FrmUsers, FrmCustomers, FrmProducts, AccessManager, User, Role, CustomerManager, Customer, IdentificationValidator, ProductCatalog, Product, ProductInfo |
| **Matias Paucar** | RF04–RF06: sales, inventory, suppliers and purchases | FrmSale, FrmNewCustomer, void sale in FrmSalesHistory, FrmInventory, FrmSuppliers, FrmPurchase, FrmPurchasesHistory, SalesManager, Sale, SaleDetail, Inventory, StockMovement, PurchasingManager, Purchase, PurchaseDetail, Supplier |
| **Andrés Pachacama** | RF07–RF09: sales history, stock alerts, reports | FrmSalesHistory, FrmStockAlerts, FrmReports, ReportTable, ReportTableBuilder, ReportPrinter, StockMonitor, ReportGenerator, SalesReport, InventoryReport, PurchaseReport, SlowMovingProductsReport, CsvReportExporter, CsvWriter, `SalesManager.filterSales()` and SaleFilter |
| **Shared** | Application and persistence | ProvStockSplashScreen, FrmProvStock, SwingSupport, Cube3D, CubeIcon, MongoDB persistence, ProvStockApp and the menus (AppContext, MainMenu, ConsoleHelper, TextFormat, SampleData, UserMenu, CustomerMenu, ProductMenu, SalesMenu, InventoryMenu, PurchaseMenu, ReportMenu), InputReader, FileManager |

## Version History

The project follows [Semantic Versioning](https://semver.org/). The project documents (SRS, UML Design Specification, and others) use the internal version numbers ProvStock 1.2, 1.3, and 1.4, which are shown in parentheses. The details of each version are in [CHANGELOG.md](CHANGELOG.md).

| Version | Date | Team | Author | Description of Changes |
|---|---|---|---|---|
| 0.1.0 | 2026-10-16 | Team ByteWorks | Andrés Pachacama, Carlos Parra, Matias Paucar | Maven project structure (Java 17), MVC packages (model, controller, view, persistence, utils), and the domain model classes. |
| 0.2.0 | 2026-10-17 | Team ByteWorks | Carlos Parra | RF01–RF03: access management with three roles and permissions, customer management with identification validation, and product management with minimum stock and warehouse location. |
| 0.3.0 | 2026-10-20 | Team ByteWorks | Matias Paucar | RF04–RF06: sales with automatic subtotal, VAT, and total; void sales and VAT rate update; inventory with stock movements and adjustments; suppliers and purchases. |
| 0.4.0 | 2026-10-21 | Team ByteWorks | Andrés Pachacama | RF07–RF09: sales history with filters, stock alerts, and the sales, inventory, purchase, and slow-moving product reports. |
| 0.5.0 | 2026-10-22 | Team ByteWorks | Andrés Pachacama, Carlos Parra, Matias Paucar | Data persistence in CSV files (FileManager) and JUnit 5 unit tests (ProvStock 1.2). |
| 0.6.0 | 2026-10-25 | Team ByteWorks | Andrés Pachacama, Carlos Parra, Matias Paucar | Fixes and improvements: optional supplier invoice number, unit cost greater than 0, warehouse location column, stock alert counter in the main menu, customer search by ID or name, inventory filter, and new unit tests (ProvStock 1.3). |
| 0.7.0 | 2026-10-26 | Team ByteWorks | Andrés Pachacama, Carlos Parra, Matias Paucar | Data saved in JSON files, one per class, with Gson; reports exported to CSV instead of PDF; clean code: ProductInfo, SaleFilter, CsvReportExporter, console menu divided by module, and error messages that start with "Error:" (ProvStock 1.4). |
| 0.7.1 | 2026-12-02 | Team ByteWorks | Andrés Pachacama, Carlos Parra, Matias Paucar | First part of the graphical interface with Swing: splash screen, login (SHA-256 hash with salt, 3 attempts), main window with menus by role, and the CRUD of products (create, read all, find, update, and deactivate). |
| 0.7.2 | 2026-12-02 | Team ByteWorks | Andrés Pachacama, Carlos Parra, Matias Paucar | Connection to MongoDB Atlas (Java Sync Driver): the data is read from the database `provstock` and saved there, with the JSON files as backup; CRUD of products with `insertOne`, `find` and `updateOne`. |
| 0.7.11 | 2026-12-21 | Team ByteWorks | Andrés Pachacama | Corrections of the Unit 2 inspection, part 4 (class diagrams): interface Report for the seven reports, and the enumerations IdentificationType and RoleName. |
| 0.7.10 | 2026-12-21 | Team ByteWorks | Carlos Parra | Corrections of the Unit 2 inspection, part 3 (CRUD windows and menus): Reactivar, warnings of price and password, only finite numbers, readable disabled buttons and complete columns, 19 different options, and one work window at a time. |
| 0.7.9 | 2026-12-21 | Team ByteWorks | Matias Paucar | Corrections of the Unit 2 inspection, part 2 (purchases and costs): repeated invoices rejected, one line per unit cost, weighted average cost, cost saved in each sale line, and the window of the history of purchases. |
| 0.7.8 | 2026-12-21 | Team ByteWorks | Andrés Pachacama | Corrections of the Unit 2 inspection, part 1 (database and security): keys, indexes, transactions and numbers from the database; PBKDF2, lock saved in the database and required change of the initial passwords; no password in the installers. |
| 0.7.7 | 2026-12-05 | Team ByteWorks | Andrés Pachacama, Carlos Parra, Matias Paucar | Sales history and void sale as a JFrame Form; the main window has every option ready (15 windows in total); final documentation. |
| 0.7.6 | 2026-12-05 | Team ByteWorks | Andrés Pachacama, Carlos Parra, Matias Paucar | JFrame Forms for inventory (movements and adjustments), stock alerts with suggested purchase, suppliers and register purchase; stock alerts in the status bar. |
| 0.7.5 | 2026-12-05 | Team ByteWorks | Andrés Pachacama, Carlos Parra, Matias Paucar | JFrame Forms for change password, manage users and manage customers; one method to open the windows. |
| 0.7.4 | 2026-12-04 | Team ByteWorks | Andrés Pachacama, Carlos Parra, Matias Paucar | Reports as a JFrame Form: the seven reports in a table with totals, print / PDF with the logo on every page, and CSV; animated 3D cube (splash that builds itself step by step, Rubik twists, change into the login; logo of the login and cube of the main window that move). |
| 0.7.3 | 2026-12-03 | Team ByteWorks | Andrés Pachacama, Carlos Parra, Matias Paucar | Register sale as a JFrame Form (customer, products, VAT, payment method, stock movements) and new customer from the sale; main window with menus only; new visual style (stone gray, carbon black and signal orange; Space Grotesk, Inter and JetBrains Mono) and animated splash screen with a cube of blocks. |

Version 0.1.0 was built from the class diagram of homework 06 (October 14, 2026) and the Product Backlog (October 7, 2026).
