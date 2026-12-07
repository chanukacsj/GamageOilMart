# Gamage Oil Mart – Point of Sale (POS) Management System

A desktop-based Point of Sale (POS) and inventory management application developed using **Java, JavaFX, and MySQL** for an automotive parts and lubricants retail business.

The system is designed to streamline daily business operations, including sales processing, inventory management, payment handling, customer loan tracking, and receipt generation.

## Key Features

### Sales & Billing
- Process customer orders and generate bills.
- Support cash and cheque payment methods.
- Calculate discounts, service charges, and balances.
- Generate printable receipts using JasperReports.
- Support barcode scanning for faster product selection.

### Inventory Management
- Manage oils, tyres, batteries, filters, spare parts, and other automotive products.
- Add, update, search, and manage product information.
- Track available stock quantities.
- Manage supplier information.

### Customer & Loan Management
- Manage customer information.
- Record credit sales and customer loans.
- Track outstanding balances and loan payments.
- Generate loan-related reports and receipts.

### User Management
- Administrator and cashier roles.
- Login and authentication functionality.
- Role-based access to system features.

### Reporting
- Generate sales receipts using JasperReports.
- Print customer bills using a thermal receipt printer.
- Generate loan-related reports.

## Technologies Used

| Technology | Purpose |
|---|---|
| Java | Application development |
| JavaFX | Desktop user interface |
| MySQL | Relational database |
| JDBC | Database connectivity |
| HikariCP | Database connection pooling |
| JasperReports | Receipt and report generation |
| Maven | Dependency management and build automation |
| ZXing | Barcode processing |

## System Modules

- Dashboard
- Product and Inventory Management
- Sales and Order Management
- Payment Management
- Customer Management
- Loan Management
- Supplier Management
- User Authentication and Role Management
- Receipt and Report Generation

## Project Structure

The application follows a layered structure to separate the user interface, business logic, and database operations.

Main components include:

- **Controllers:** Handle JavaFX user interactions.
- **Business Logic:** Process application operations.
- **Data Access:** Manage database operations.
- **Models and DTOs:** Represent and transfer application data.
- **FXML and CSS:** Define and style the user interface.
- **Reports:** Generate printable receipts and reports.

## Requirements

- Java JDK 17 or later
- MySQL Server
- Apache Maven
- JavaFX dependencies
- Compatible receipt printer (optional)

## Installation

1. Clone the repository:

```bash
git clone https://github.com/chanukacsj/GamageOilMart.git
```

2. Open the project in IntelliJ IDEA or another Java IDE.

3. Install and configure MySQL Server.

4. Create the required database and import the project database schema.

5. Configure the database connection using your local settings.

6. Install Maven dependencies:

```bash
mvn clean install
```

7. Run the JavaFX application using the project's configured launcher.

**Note:** Database configuration and application packaging may require additional environment-specific setup.

## Security

Database passwords, API keys, private customer information, and production data are not intended to be included in this public repository.

Use environment-specific configuration for sensitive information.

## Developer

**Chanuka Sri Jeewantha**

Software Engineering Diploma Graduate | Full-Stack Developer

- GitHub: https://github.com/chanukacsj
- LinkedIn: https://www.linkedin.com/in/chanuka-sri-jeewantha/

## Project Status

Developed as a practical desktop POS solution for an automotive retail business.

## License

All rights reserved. No license has been granted for redistribution or commercial use.
