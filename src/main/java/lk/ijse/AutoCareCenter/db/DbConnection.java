package lk.ijse.AutoCareCenter.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DbConnection {
    private static DbConnection dbConnection;
    private Connection connection;

    private DbConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
        }

        // MySQL connection parameters
        String url = "jdbc:mysql://localhost:3306/gamageoilmart?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true";
        String username = "root";
        String password = "Ijse@123"; // Change this to your MySQL password

        connection = DriverManager.getConnection(url, username, password);
        System.out.println("✅ Connected to MySQL: gamageoilmart");

        // ✅ Auto-create users table
        String usersTable = "CREATE TABLE IF NOT EXISTS users (" +
                "username VARCHAR(50) PRIMARY KEY, " +
                "password VARCHAR(255) NOT NULL)";
        connection.prepareStatement(usersTable).executeUpdate();

        // ✅ Auto-create suppliers table
        String supplierTable = "CREATE TABLE IF NOT EXISTS suppliers (" +
                "supId VARCHAR(50) PRIMARY KEY, " +
                "supName VARCHAR(100) NOT NULL, " +
                "contact VARCHAR(20) NOT NULL, " +
                "address VARCHAR(255) NOT NULL)";
        connection.prepareStatement(supplierTable).executeUpdate();

        // ✅ Auto-create material_details table
        String materialDetailTable =
                "CREATE TABLE IF NOT EXISTS material_details (" +
                        "code VARCHAR(50) PRIMARY KEY, " +
                        "supId VARCHAR(50) NOT NULL, " +
                        "description VARCHAR(255) NOT NULL, " +
                        "category VARCHAR(100) NOT NULL, " +
                        "brand VARCHAR(100), " +
                        "unitCost DOUBLE NOT NULL, " +        // stock price
                        "wholesalePrice DOUBLE NOT NULL, " +  // thoga price
                        "unitPrice DOUBLE NOT NULL, " +       // retail (sillara) price
                        "qtyOnHand INT NOT NULL, " +
                        "addedDate TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                        "status VARCHAR(20) DEFAULT 'Active', " +
                        "barcode VARCHAR(100) UNIQUE, " +
                        "FOREIGN KEY (supId) REFERENCES suppliers(supId)" +
                        ")";

        connection.prepareStatement(materialDetailTable).executeUpdate();

        // ✅ Orders table
        String ordersTable = "CREATE TABLE IF NOT EXISTS orders (" +
                "orderId VARCHAR(50) PRIMARY KEY, " +
                "date DATE NOT NULL)";
        connection.prepareStatement(ordersTable).executeUpdate();

        // ✅ Order Details table
        String orderDetailsTable = "CREATE TABLE IF NOT EXISTS order_details (" +
                "orderId VARCHAR(50) NOT NULL, " +
                "code VARCHAR(50) NOT NULL, " +
                "qty INT NOT NULL, " +
                "unitPrice DOUBLE NOT NULL, " +
                "service_charge DOUBLE NOT NULL, " +
                "total DOUBLE NOT NULL, " +
                "discount DOUBLE DEFAULT 0, " +
                "FOREIGN KEY (orderId) REFERENCES orders(orderId), " +
                "FOREIGN KEY (code) REFERENCES material_details(code))";

        connection.prepareStatement(orderDetailsTable).executeUpdate();

        // ✅ Payment table
        String paymentTable = "CREATE TABLE IF NOT EXISTS payment (" +
                "id VARCHAR(50) PRIMARY KEY, " +
                "orderId VARCHAR(50) NOT NULL, " +
                "code VARCHAR(50) NOT NULL, " +
                "qty INT NOT NULL, " +
                "unitPrice DOUBLE NOT NULL, " +
                "service_charge DOUBLE NOT NULL, " +
                "total DOUBLE NOT NULL, " +
                "description VARCHAR(255), " +
                "date DATE," +
                "discount DOUBLE DEFAULT 0, " +
                "FOREIGN KEY (orderId) REFERENCES orders(orderId), " +
                "FOREIGN KEY (code) REFERENCES material_details(code))";

        connection.prepareStatement(paymentTable).executeUpdate();

        // ✅ Loan table
        String loanTable = "CREATE TABLE IF NOT EXISTS loan (" +
                "loanId VARCHAR(50) PRIMARY KEY, " +
                "orderId VARCHAR(50) NOT NULL, " +
                "customerName VARCHAR(100) NOT NULL, " +
                "phone VARCHAR(20) NOT NULL, " +
                "total DOUBLE NOT NULL, " +
                "paid DOUBLE NOT NULL, " +
                "remaining DOUBLE NOT NULL, " +
                "nextDue DATE, " +
                "status VARCHAR(20), " +
                "date DATE)";
        connection.prepareStatement(loanTable).executeUpdate();

        // ✅ Loan Payment table
        String loanPaymentTable = "CREATE TABLE IF NOT EXISTS loan_payment (" +
                "paymentId VARCHAR(50) PRIMARY KEY, " +
                "loanId VARCHAR(50) NOT NULL, " +
                "amount DOUBLE NOT NULL, " +
                "date DATE NOT NULL, " +
                "FOREIGN KEY (loanId) REFERENCES loan(loanId))";
        connection.prepareStatement(loanPaymentTable).executeUpdate();

        // ✅ Cheque Payment table
        String chequePaymentTable =
                "CREATE TABLE IF NOT EXISTS cheque_payment (" +
                        "chequeId VARCHAR(50) PRIMARY KEY, " +
                        "paymentId VARCHAR(50) NOT NULL, " +
                        "customerName VARCHAR(100) NOT NULL, " +
                        "customerPhone VARCHAR(20) NOT NULL, " +
                        "chequeNo VARCHAR(50) NOT NULL, " +
                        "bankName VARCHAR(100) NOT NULL, " +
                        "branch VARCHAR(100) NOT NULL, " +
                        "chequeDate DATE NOT NULL, " +
                        "amount DOUBLE NOT NULL, " +
                        "status VARCHAR(20) DEFAULT 'PENDING', " +
                        "FOREIGN KEY (paymentId) REFERENCES payment(id))";
        connection.prepareStatement(chequePaymentTable).executeUpdate();

        // ✅ Loan Item table
        String loanItemTable = "CREATE TABLE IF NOT EXISTS loan_item (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "loanId VARCHAR(50) NOT NULL, " +
                "itemName VARCHAR(255) NOT NULL, " +
                "qty INT NOT NULL, " +
                "FOREIGN KEY (loanId) REFERENCES loan(loanId)" +
                ")";
        connection.prepareStatement(loanItemTable).executeUpdate();

        String agentCommissionTable =
                "CREATE TABLE IF NOT EXISTS agent_commission (" +
                        "id VARCHAR(50) PRIMARY KEY, " +
                        "order_id VARCHAR(50), " +
                        "agent_name VARCHAR(100), " +
                        "commission_rate DOUBLE, " +
                        "commission_amount DOUBLE, " +
                        "order_total DOUBLE, " +
                        "paid DOUBLE DEFAULT 0, " +
                        "created_date DATE, " +
                        "FOREIGN KEY(order_id) REFERENCES orders(orderId)" +
                        ")";

        connection.prepareStatement(agentCommissionTable).executeUpdate();

        String customerTable = "CREATE TABLE IF NOT EXISTS customer (" +
                "id VARCHAR(50) PRIMARY KEY, " +
                "name VARCHAR(100) NOT NULL, " +
                "phone VARCHAR(20) NOT NULL, " +
                "address VARCHAR(255) NOT NULL" +
                ")";
        connection.prepareStatement(customerTable).executeUpdate();


        System.out.println("✅ Tables created (if not exists)");
    }


    public static DbConnection getInstance() throws SQLException {
        if (dbConnection == null) {
            dbConnection = new DbConnection();
        }
        return dbConnection;
    }

    public Connection getConnection() {
        return connection;
    }
}
