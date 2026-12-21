# Changelog

All notable changes to ProvStock are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project follows [Semantic Versioning](https://semver.org/). The internal version numbers used in the project documents (ProvStock 1.2, 1.3, and 1.4) are shown next to the matching versions.

## 0.7.11 – 2026-12-21 (Unit 2 inspection, part 4: class diagrams)

Author: Andrés Pachacama

### Added

- Interface `Report`: the seven reports implement it, and `CsvReportExporter` has one single method `export(Report)` instead of seven (class diagram 10). The CSV files are the same as before.
- Enumerations `IdentificationType` and `RoleName`: `Customer.identificationType` and `Role.name` are not a `String` any more, like the other fixed values (class diagram 7). The saved data does not change.
- `docs`: the class diagrams of the version 1.7 are in `U2Project/04UMLDiagram/01ClassDiagram`.

### Fixed

- The windows with tables opened very slowly with the 2,804 products of the client (about 50 seconds): the width of the columns was measured once per row, and now only once at the end (less than 1 second).
- If a table does not fit, the column of the name gives space so the price and the state are always visible. A cut value is shown complete with the mouse over it.
- `FrmChangePassword`: the subtitle of the first login was cut.

## 0.7.10 – 2026-12-21 (Unit 2 inspection, part 3: CRUD windows, menus and navigation)

Author: Carlos Parra

### Added

- Button *Reactivar* in products, customers, suppliers and users (and in the console). If the code, identification, RUC or username belongs to an inactive record, the message says it (CRUD 9.3).
- `FrmUsers`: field to confirm the password, and a warning that *Actualizar* does not change it (CRUD 9.6).
- `FrmProducts` asks before saving a sale price below the cost (business logic 9).
- Tests: `ReactivateTest` (8 tests).

### Changed

- The type of identification can not be edited in a registered customer (CRUD 9.4).
- The numbers only accept digits: "NaN" and "Infinity" are rejected, also in the model (CRUD 9.5).
- The message for a price of $0.00 says that it must be greater than 0 (business logic 10).
- The disabled buttons are dark gray on light gray, so *Guardar nuevo* can be read (mockup 7), and the columns of the tables grow with their titles and values (mockup 8). `FrmProducts` and `FrmInventory` are wider.
- `FrmProvStock`: one single option for the window of products, with Ctrl+P (menu 1 and 4). With *Historial de compras* there are 19 different options. The title, the white menu bar and the orange color of the selected menu are the ones of the design (menu 6).
- Only one work window is open at a time: another option of the menu closes it first, and asks if there is a sale or a purchase without confirming. The button *Cerrar* is now *Atrás* (navigation 8).

## 0.7.9 – 2026-12-21 (Unit 2 inspection, part 2: purchases and costs)

Author: Matias Paucar

### Added

- `FrmPurchasesHistory` (JFrame Form): history of purchases with filters by date, supplier and invoice, and the detail of each purchase. Menu *Compras > Historial de compras*; the console has the same option (CRUD table: the purchases could not be read on a screen).
- `SaleDetail.unitCost`: each sale line keeps the purchase cost of its day, and the profitability report uses it, so the profit of past sales does not change (installer 3). The old lines get the current cost of the product, because the one of their day was not saved.
- Tests: 8 new ones in `PurchaseTest`, `PurchasingManagerTest` and `ProfitabilityReportTest`.

### Changed

- `PurchasingManager` rejects an invoice number that the same supplier already has (CRUD error 11). The database has a unique index for it.
- `Purchase.addProduct()`: the same product with another unit cost goes in its own line; 1 unit at $1 and 2 at $10 are $21 (CRUD error 12). The test `testAddProductStrong1` expects the new rule.
- A purchase updates the purchase cost of its products with the weighted average, and the window warns if the sale price is now below the cost (business logic 8).

## 0.7.8 – 2026-12-21 (Unit 2 inspection, part 1: database and security)

Author: Andrés Pachacama

### Added

- `saleDetail` and `purchaseDetail` have their own key (`id`); the documents of older versions get one when the program connects (MongoDB 1).
- Unique indexes for the ids, numbers, usernames, codes, identifications and RUC, and indexes for the searches (MongoDB 3).
- `MongoIdGenerator` and the collection `counters`: the ids and the numbers of sales, purchases and movements come from the database, so two computers never repeat one (installer 2, CRUD 9.1). `IdGenerator` is the interface of the controllers.
- `Settings`: class of the collection `settings` (MongoDB 5). `LoginAttempt`: class of the collection `loginHistory`, now documented in the README (MongoDB 4).
- `PasswordHasher`: PBKDF2 with 210 000 rounds. The old hashes still work and change to PBKDF2 in the next login (installer 6).
- Lock of 15 minutes after 3 wrong passwords, saved with the user; opening the program again does not clear it, and the owner can unlock the account by resetting the password (installer 7).
- The initial passwords must be changed in the first login, also when the owner creates a user or resets a password (installer 4).
- `instalador/LEEME.txt`, without passwords.
- Tests: `PasswordHasherTest`, `LoginSecurityTest` and `FileManagerTest` (13 tests).

### Changed

- `FileManager.runAndSave()`: every change is one transaction of MongoDB. The details are written document by document, not deleted and inserted again (MongoDB 2, installer 5). The JSON backup is written after the database confirms.
- `SwingSupport.runAndSave()` returns false if the change was not saved, and the change is undone in memory: no window says "registrado" after an error (CRUD 9.2). The same in the console menus.
- A sale is rejected if another computer already sold that stock.
- `config.example.properties` only has placeholders for the user, the password and the host (MongoDB 6).
- The installers of Windows and MacOS do not include `config.properties`; it is given apart (installer 1).

**Important:** all the computers must use this version. The versions 0.7.7 and older can not check the new password hashes.

## 0.7.7 – 2026-12-05 (sales history, void sale; the graphical interface is complete)

Authors: Andrés Pachacama, Carlos Parra, Matias Paucar

### Added

- `FrmSalesHistory` (JFrame Form): UC-16 View sales history (RF07) and UC-09 Void sale (RF04). The owner filters by dates, salesperson, state and customer, sees the totals of the listed sales (the voided ones are not added: count, subtotal, VAT, total, average ticket and number of voided sales), the detail of each sale, and voids any sale with a reason; the products go back to the stock. A salesperson opens the same window from *Ventas > Anular venta* and sees only his or her own sales of today (OI-06). Menus *Ventas > Historial de ventas* (Ctrl+H) and *Ventas > Anular venta*.
- Tests: `RoleLabelTest` (3 tests, 1 of them fails on purpose). Total: 167 tests, 58 fail on purpose.

### Changed

- `FrmProvStock`: every option of the menus opens its window; there are no disabled options any more (the method `option` only checks the permission). The keyboard shortcuts include Ctrl+H.

## 0.7.6 – 2026-12-05 (inventory, stock alerts, suppliers and purchases)

Authors: Andrés Pachacama, Carlos Parra, Matias Paucar

### Added

- `FrmInventory` (JFrame Form): UC-12 View inventory and UC-13 Adjust stock (RF05). Stock, minimum, value and state of every active product, filters (text, category, only low stock), the movements of the selected product (kardex) and the manual adjustment with a reason (owner and warehouse clerk). Menu *Inventario > Consultar inventario* (Ctrl+I).
- `FrmStockAlerts` (JFrame Form): UC-18 Receive stock alerts (RF08): products at or below their minimum, the suggested quantity (2 × minimum − stock) and the estimated cost; *Registrar compra sugerida* opens the purchase window with those products. Menu *Inventario > Alertas de stock*.
- `FrmSuppliers` (JFrame Form): UC-14 Manage suppliers (RF06): register, find, update and deactivate; the RUC is checked and never changes. Menu *Compras > Gestionar proveedores*.
- `FrmPurchase` (JFrame Form): UC-15 Register purchase (RF06): supplier, optional invoice number, products with quantity and unit cost, total, confirm; the stock goes up (UC-11). Menu *Compras > Registrar compra*.

### Changed

- `FrmProvStock`: the status bar shows how many stock alerts there are (it is updated when the window gets the focus); a click opens the alerts. The keyboard shortcuts shown are the ones of the role.

## 0.7.5 – 2026-12-05 (users, customers and change password)

Authors: Andrés Pachacama, Carlos Parra, Matias Paucar

### Added

- `FrmChangePassword` (JFrame Form): UC-02, every user changes his or her own password (the current one must be right, at least 8 characters, the confirmation must be the same). Menu *ProvStock > Cambiar mi contraseña*.
- `FrmUsers` (JFrame Form): manage users (RF01, only the owner): create, update the name and the role, reset the password and deactivate. Nobody can deactivate his or her own account or change his or her own role. Menu *Usuarios > Gestionar usuarios*.
- `FrmCustomers` (JFrame Form): UC-05 Manage customers (RF02): register, find by identification or name, update the contact data and deactivate (only the owner). The Consumidor Final can not be changed. Menu *Clientes > Gestionar clientes*.

### Changed

- `FrmProvStock`: the windows are opened with one method (`openWindow`) that keeps one window of each kind; if it is already open, it comes to the front.
- `Role` implements `Labeled`, so the combo boxes show the role in Spanish.

## 0.7.4 – 2026-12-04 (reports: table, print and PDF; animated cube)

Authors: Andrés Pachacama, Carlos Parra, Matias Paucar

### Added

- `FrmReports` (JFrame Form): UC-19 Generate reports and UC-20 Export report (RF09), from the menu *Reportes > Generar reportes* (Ctrl+R; only the owner). The seven reports (sales, inventory, purchases by supplier, slow-moving products, sales by salesperson, frequent customers, profitability) are shown in a `JTable` with rows of totals, three key figures and a note; the inventory report does not use dates.
- `ReportTable` and `ReportTableBuilder`: turn the reports of the model (made by `ReportGenerator`) into the columns, rows and totals of the table. The reports still only give data (CC-15).
- `ReportPrinter`: prints the table with `JTable.getPrintable` and adds, on every page, a header with the logo (the cube), the name of the report, the period and the key figures, and a footer with the page number. Each page is drawn first on an image (216 dpi) and then printed, so the spaces of the fonts are not lost and there is always a margin of at least half an inch. With *Microsoft Print to PDF* the report is saved as a PDF file.
- *Exportar CSV* in the window, with the same `CsvReportExporter` of the console.
- `Cube3D`: the cube of blocks drawn in 3D with Java2D only: every block is rotated in 3D and projected (isometric view); a layer can turn 90 degrees like a Rubik's cube. Logo of 5 x 5 x 5 blocks ("core"): orange on a black base, with a corner of 2 x 2 x 2 blocks cut out that shows a core of petrol green blocks.
- `CubeIcon`: the cube as the icon of a `JLabel`; with `animate()` a layer turns and turns back every few seconds, a light crosses it, and it turns when the mouse passes over it.
- Tests: `ReportTableBuilderTest` (6 tests, 2 of them fail on purpose).

### Changed

- `ProvStockSplashScreen`: the cube falls layer by layer and each layer is a real step of the loading (MongoDB Atlas, data, JSON backup, backup copy); two Rubik twists "solve" the cube (the carved corner and its green core go back to their place); a light crosses it and the name of ProvStock is written letter by letter and stays about 2.6 seconds; then the window changes its size into the login and the cube flies to the logo of the login.
- `FrmLogin`: the logo is the animated cube; new methods for the change from the splash (`getContentBoundsOnScreen`, `getLogoCenterOnScreen`, `getHeaderHeight`).
- `FrmProvStock`: the cube of 3 x 3 x 3 blocks moves like a Rubik's cube; *Generar reportes* is enabled.

### Removed

- `CubeDrawing` and `LogoIcon` (replaced by `Cube3D` and `CubeIcon`).

## 0.7.3 – 2026-12-03 (business logic: register sale; menus; new visual style)

Authors: Andrés Pachacama, Carlos Parra, Matias Paucar

### Added

- `FrmSale` (JFrame Form): UC-08 Register sale. 1) customer: Consumidor Final, search by cédula/RUC, or a new customer in the middle of the sale; 2) products: search, quantity, stock check, whole quantities for UNIT, ROLL and BOX, the same product adds its quantities; 3) detail with subtotal, VAT (BigDecimal, HALF_UP) and total; 4) payment method and confirmation: the stock goes down (one stock movement per product) and low stock is warned. Saved in MongoDB (`sale`, `saleDetail`, `stockMovement`) and in the JSON backup.
- `FrmNewCustomer` (JFrame Form): registers a customer from the sale (UC-08 alternative flow 2a); the customer is chosen for the sale.
- `CubeDrawing`: draws the logo, an isometric cube of orange blocks. `LogoIcon` uses it.
- Fonts inside the program (`src/main/resources/fonts`, SIL Open Font License): Space Grotesk (titles), Inter (menus, forms, tables) and JetBrains Mono (codes, quantities and prices).
- `SalesManager.getNextSaleNumber()`, shown in the title of the sale.

### Changed

- New visual style "Braun / Teenage Engineering": stone gray `#EAEAEA`, white `#FFFFFF`, technical gray `#C4C4C4`, carbon black `#111111` and signal orange `#EA580C`; green `#15803D`, ocher `#CA8A04` and red `#B91C1C` for the state of the stock; petrol green `#0F766E` for the database. Flat buttons (`SwingSupport.applyStyle`).
- `ProvStockSplashScreen`: the cube builds itself block by block while the data is loaded; no progress bar and no button; after at least 5 seconds the login opens by itself.
- `FrmProvStock`: only menus (no shortcut buttons), with the same organization as the console: ProvStock, Productos, Clientes, Ventas, Inventario, Compras, Reportes, Usuarios and Ayuda. Each role sees only its options; the options whose window is not ready yet are shown disabled. Keyboard shortcuts Ctrl+N (register sale), Ctrl+P (products), Ctrl+Q (exit). Status bar with the user, the role and the database. *Actualizar tasa de IVA* and *Crear copia de seguridad* work from the menu.
- `SalesManager.registerSale()`: the number of the sale is given after the stock is taken out, so a sale that could not be registered never keeps a number.

## 0.7.2 – 2026-12-02 (connection to MongoDB Atlas)

Authors: Andrés Pachacama, Carlos Parra, Matias Paucar

### Added

- The program connects directly to the **MongoDB Atlas** database `provstock` (Java Sync Driver 5.14.0): one collection per class of the model, with the same names as the JSON files (user, role, customer, product, supplier, sale, saleDetail, purchase, purchaseDetail, stockMovement, settings).
- `persistence/DataStore`: interface of the places where the data is saved, with two implementations: `MongoDbStore` (the database) and `JsonFileStore` (the JSON files of the folder `data`).
- `persistence/MongoDbStore`: connects with the connection string, checks it with `ping`, reads each collection, and only writes the documents that changed (upsert by `id`, or by `number` for sales and purchases).
- `persistence/ProductRepository`: CRUD of Product directly on the collection `product`: Create = `insertOne`, Read all / Find = `find` with filters (code, name, description or brand without caring about capital letters, category, active), Update = `updateOne` with `$set`, Delete = `updateOne` with `active = false` (logical delete).
- `persistence/DatabaseConfig`: reads `config.properties` (connection string and database name). The file has the password, so it is in `.gitignore`; `config.example.properties` shows how to fill it.
- The splash screen shows "Conectando a MongoDB Atlas..."; if there is no connection, the user can continue with the JSON files.

### Changed

- `FileManager` reads and writes through a `DataStore`: with the database connected, it reads from MongoDB and every save writes the JSON files first (backup) and then the database.
- `FrmProducts` uses `ProductRepository` for the CRUD when the database is connected.
- `ProvStockApp` (console) also connects to the database.
- The main window and "Acerca de" show where the data is.

## 0.7.1 – 2026-12-02 (graphical interface: splash, login and CRUD of products)

Authors: Andrés Pachacama, Carlos Parra, Matias Paucar

### Added

- First part of the graphical interface with Swing (Nimbus look and feel), in the package `view`. The four windows are **JFrame Forms of the NetBeans GUI Builder** (each one has its `.form` file), so their design can be changed in the Design view. The program now starts with `ProvStockSplashScreen`.
- `ProvStockSplashScreen`: loads the JSON files in the background (`SwingWorker`) with a progress bar (sample data on the first run, automatic backup) and opens the login with the button CONTINUAR.
- `FrmLogin`: login with `JPasswordField`, "Mostrar contraseña" and 3 attempts. The password is checked with the SHA-256 hash and salt saved in `user.json`; it is never saved in plain text.
- `FrmProvStock`: main window with the menu ProvStock (About, Log out, Exit) and the menu Productos, shown according to the permissions of the role.
- `FrmProducts`: CRUD of Product. Create (Guardar nuevo), Read all (table and Mostrar todos), Find (by code, name or brand, and by category), Update (Actualizar), and Delete (Desactivar: the product stays in `product.json` with `active = false`). The salesperson can only search.
- Support classes: `SwingSupport` (colors, messages, combo boxes, tables, conversion of the typed text) and `LogoIcon`.

### Changed

- `pom.xml`: version 0.7.1 and main class `ProvStockSplashScreen`. The console application (`ProvStockApp`) still works.

## 0.7.0 – 2026-10-26 (ProvStock 1.4)

Authors: Andrés Pachacama, Carlos Parra, Matias Paucar

### Added

- JSON database with one file per class in the folder `data/`: `role.json`, `user.json`, `customer.json`, `product.json`, `supplier.json`, `sale.json`, `saleDetail.json`, `purchase.json`, `purchaseDetail.json`, `stockMovement.json`, and `settings.json`, written and read with the Gson library (dependency `com.google.code.gson:gson:2.11.0`).
- `CsvWriter` (utils): writes the reports as CSV files separated by semicolons, which open directly in Excel.
- `CsvReportExporter` (persistence): exports the four reports to the folder `reports/`, so the report classes only calculate their data (Single Responsibility Principle).
- `ProductInfo` (model): argument object that groups the data passed to the constructor of `Product` and to `Product.update()`.
- `SaleFilter` (model): argument object with the criteria of `SalesManager.filterSales()` (dates, salesperson, customer, and status).
- `Role.getPermissions()` and `AccessManager.restoreRoles()`, so the roles and their permissions are saved in `role.json`.
- One menu class per module in the package `view` (`UserMenu`, `CustomerMenu`, `ProductMenu`, `SalesMenu`, `InventoryMenu`, `PurchaseMenu`, `ReportMenu`) and the support classes `AppContext`, `MainMenu`, `ConsoleHelper`, `TextFormat`, and `SampleData`.
- `ConsoleHelper.runSafely()`: every menu option runs inside it; errors are shown as `Error: <message>` and the data is saved after every option.
- `README.md`, `CHANGELOG.md`, and `.gitignore`.

### Changed

- `FileManager` saves and loads JSON files instead of CSV files. The stock is not saved; it is rebuilt from `stockMovement.json`.
- `ReportGenerator` reads the JSON files again before each report, and the reports are exported to CSV instead of PDF (`exportToPdf()` replaced; `SimplePdfWriter` removed).
- `ProvStockApp`, which had more than 1,000 lines and all the menus, now only starts the application and registers the options of the main menu.
- The constructor of `Product` (11 parameters) and `Product.update()` receive a `ProductInfo`; `SalesManager.filterSales()` receives a `SaleFilter`.
- The `find...()` methods throw `NoSuchElementException` instead of returning `null`, and the `register...()` methods return `void` and throw an exception instead of returning `false`; new `isRegistered()` methods.
- The permission check is done in one place: `AccessManager.requirePermission()` is public and used by every control class.
- Every error message shown to the user starts with `Error:`.
- All the collections are declared as `List` and created as `ArrayList`.
- Project version in `pom.xml` set to `0.7.0`; the Maven Shade plugin builds `target/ProvStock-0.7.0.jar` with Gson included.
- The unit tests were updated to the new methods. There are still 103 tests: 67 pass and 36 fail on purpose.

## 0.6.0 – 2026-10-25 (ProvStock 1.3)

Authors: Andrés Pachacama, Carlos Parra, Matias Paucar

### Added

- Customers can be searched by identification number or by name (UC-05).
- The inventory can be filtered by code, name, or category (UC-12).
- The main menu shows the number of active stock alerts to the roles that receive them (UC-01, UC-18).
- The product list and the stock alerts show the location of each product in the warehouse (UC-06, UC-18).
- Unit tests `PurchaseTest.testValidateGood2`, `PurchaseTest.testAddProductBad2`, and `PurchaseDetailTest.testValidateBad2` (103 tests in total).

### Changed

- As requested by the instructor, 36 of the 103 tests (35 %) fail on purpose: their expected value was changed and they are marked with the comment `//this test fails on purpose`. With the correct expected values, all the tests pass.
- `PurchaseTest.testValidateBad1` now checks a purchase without products, because a purchase without an invoice number is valid.

### Fixed

- The supplier invoice number is optional when a purchase is registered (UC-15).
- The unit cost of a purchase must be greater than 0 (BR-02).

## 0.5.0 – 2026-10-22 (ProvStock 1.2)

Authors: Andrés Pachacama, Carlos Parra, Matias Paucar

### Added

- `FileManager` (persistence): saves the data in CSV files after every operation and loads it again when the program starts; the first time, sample data is created.
- `restore...()` methods in the control classes and in `Sale` and `Purchase`, so the saved objects are loaded without repeating the registration validations.
- The stock is rebuilt from the saved stock movements.
- JUnit 5 unit tests for the model, controller, and utils classes.

## 0.4.0 – 2026-10-21

Author: Andrés Pachacama

### Added

- Sales history: all sales, including voided ones, filtered by dates, salesperson, customer, and status (`SalesManager.filterSales()`).
- `StockMonitor`: calculates the products whose stock is at or below their minimum stock; the alerts are not saved and disappear when the product is restocked.
- `ReportGenerator` and the reports `SalesReport`, `InventoryReport`, `PurchaseReport`, and `SlowMovingProductsReport`, exported to PDF with `SimplePdfWriter`.
- `ProvStockApp`: console application with the main menu, which shows only the options allowed for the role of the user.

## 0.3.0 – 2026-10-20

Author: Matias Paucar

### Added

- `SalesManager`: registers sales with automatic subtotal, VAT (15 %), and total; Final Consumer by default; voids sales with a reason; updates the VAT rate.
- `Inventory`: the only class that changes the stock; records a `StockMovement` for every sale, void, purchase, and manual adjustment.
- `PurchasingManager`: registers, updates, searches, and deactivates suppliers (validated RUC) and registers purchases that increase the stock.

## 0.2.0 – 2026-10-17

Author: Carlos Parra

### Added

- `AccessManager`: login and logout, three fixed roles (salesperson, warehouse clerk, owner) with their permissions, user accounts, and password change and reset; passwords are stored as a SHA-256 hash with a salt.
- `CustomerManager`: registers, updates, searches, and deactivates customers; the Final Consumer customer cannot be deactivated.
- `IdentificationValidator`: validates ID card (cédula, module 10), RUC, passport, e-mail, and phone number.
- `ProductCatalog`: registers, updates, searches, and deactivates products with price, minimum stock, and warehouse location.

## 0.1.0 – 2026-10-16

Authors: Andrés Pachacama, Carlos Parra, Matias Paucar

### Added

- Maven project for Java 17 (`ec.edu.espe:ProvStock`) with JUnit 5.
- Packages `model`, `controller`, `view`, `persistence`, and `utils`.
- Domain model classes: `Role`, `User`, `Customer`, `Product`, `Supplier`, `Sale`, `SaleDetail`, `Purchase`, `PurchaseDetail`, and `StockMovement`.
- `InputReader` for reading and validating the console input.
