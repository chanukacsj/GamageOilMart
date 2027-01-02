package lk.ijse.AutoCareCenter.db;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

public class DbConnection {
    private static volatile DbConnection dbConnection;
    private final HikariDataSource dataSource;
    private static final ThreadLocal<Connection> threadLocalConnection = new ThreadLocal<>();

    DbConnection(HikariDataSource dataSource) {
        this.dataSource = dataSource;
    }

    private DbConnection() throws SQLException {
        Properties props = new Properties();
        // 1. Prefer external configuration outside the application installation directory
        String appData = System.getenv("APPDATA");
        if (appData != null && !appData.isBlank()) {
            java.nio.file.Path externalConfig = java.nio.file.Paths.get(
                    appData, "GamageOilMart", "config", "application.properties");
            if (java.nio.file.Files.isRegularFile(externalConfig)) {
                try (InputStream extInput = java.nio.file.Files.newInputStream(externalConfig)) {
                    props.load(extInput);
                    System.out.println("✅ Loaded external database configuration: " + externalConfig);
                } catch (Exception e) {
                    System.err.println("⚠️ Warning: Could not load external config, falling back to bundled defaults.");
                }
            }
        }
        // 2. Fallback to bundled classpath application.properties
        if (props.isEmpty()) {
            try (InputStream input = getClass().getResourceAsStream("/application.properties")) {
                if (input != null) {
                    props.load(input);
                }
            } catch (Exception e) {
                System.err.println("⚠️ Warning: Could not load application.properties, using fallback defaults.");
            }
        }

        String url = props.getProperty("db.url", "jdbc:mysql://localhost:3306/gamageoilmart?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true");
        String username = props.getProperty("db.username", "root");
        String password = props.getProperty("db.password", "Ijse@123");
        int maxPoolSize = Integer.parseInt(props.getProperty("db.maximumPoolSize", "10"));
        int minIdle = Integer.parseInt(props.getProperty("db.minimumIdle", "2"));
        long connTimeout = Long.parseLong(props.getProperty("db.connectionTimeout", "30000"));

        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername(username);
        config.setPassword(password);
        config.setMaximumPoolSize(maxPoolSize);
        config.setMinimumIdle(minIdle);
        config.setConnectionTimeout(connTimeout);
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");

        this.dataSource = new HikariDataSource(config);
        System.out.println("✅ HikariCP Connection Pool Initialized for Gamage Oil Mart");

        initTablesAndIndexes();
    }

    public static DbConnection getInstance() throws SQLException {
        if (dbConnection == null) {
            synchronized (DbConnection.class) {
                if (dbConnection == null) {
                    dbConnection = new DbConnection();
                }
            }
        }
        return dbConnection;
    }

    public Connection getConnection() throws SQLException {
        Connection conn = threadLocalConnection.get();
        if (conn != null && conn.isClosed()) {
            threadLocalConnection.remove();
            conn = null;
        }
        if (conn == null) {
            conn = dataSource.getConnection();
            threadLocalConnection.set(conn);
        }
        return conn;
    }

    public void releaseConnectionIfAutoCommit(Connection connection) throws SQLException {
        if (connection != null && connection.getAutoCommit()) {
            releaseConnection(connection);
        }
    }

    public void releaseConnection(Connection connection) throws SQLException {
        if (connection == null) {
            return;
        }
        if (threadLocalConnection.get() == connection) {
            threadLocalConnection.remove();
        }
        connection.close();
    }

    public HikariDataSource getDataSource() {
        return dataSource;
    }

    private void initTablesAndIndexes() {
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {

            // 1. Users table
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS users (" +
                    "username VARCHAR(50) PRIMARY KEY, " +
                    "password VARCHAR(255) NOT NULL, " +
                    "role VARCHAR(20) NOT NULL DEFAULT 'CASHIER')");
            // Add role column to OLD databases
            try {
                stmt.executeUpdate(
                        "ALTER TABLE users " +
                                "ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'CASHIER'"
                );

                System.out.println("✅ Role column added to users table.");

            } catch (SQLException e) {

                // Error 1060 = Duplicate column name
                if (e.getErrorCode() == 1060) {
                    System.out.println("✅ Role column already exists.");
                } else {
                    throw e;
                }
            }

            // 2. Suppliers table
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS suppliers (" +
                    "supId VARCHAR(50) PRIMARY KEY, " +
                    "supName VARCHAR(100) NOT NULL, " +
                    "contact VARCHAR(20) NOT NULL, " +
                    "address VARCHAR(255) NOT NULL)");

            // 3. Material Details table
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS material_details (" +
                    "code VARCHAR(50) PRIMARY KEY, " +
                    "supId VARCHAR(50) NOT NULL, " +
                    "description VARCHAR(255) NOT NULL, " +
                    "category VARCHAR(100) NOT NULL, " +
                    "brand VARCHAR(100), " +
                    "unitCost DOUBLE NOT NULL, " +
                    "wholesalePrice DOUBLE NOT NULL, " +
                    "unitPrice DOUBLE NOT NULL, " +
                    "qtyOnHand INT NOT NULL, " +
                    "addedDate TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "status VARCHAR(20) DEFAULT 'Active', " +
                    "barcode VARCHAR(100) UNIQUE, " +
                    "FOREIGN KEY (supId) REFERENCES suppliers(supId))");

            // 4. Orders table
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS orders (" +
                    "orderId VARCHAR(50) PRIMARY KEY, " +
                    "date DATE NOT NULL)");

            // 5. Order Details table
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS order_details (" +
                    "orderId VARCHAR(50) NOT NULL, " +
                    "code VARCHAR(50) NOT NULL, " +
                    "qty INT NOT NULL, " +
                    "unitPrice DOUBLE NOT NULL, " +
                    "service_charge DOUBLE NOT NULL, " +
                    "total DOUBLE NOT NULL, " +
                    "discount DOUBLE DEFAULT 0, " +
                    "FOREIGN KEY (orderId) REFERENCES orders(orderId), " +
                    "FOREIGN KEY (code) REFERENCES material_details(code))");
            addColumnIfMissing(stmt, "order_details", "discount_type",
                    "VARCHAR(30) DEFAULT NULL");
            addColumnIfMissing(stmt, "order_details", "discount_value",
                    "DOUBLE DEFAULT NULL");

            // 6. Payment table
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS payment (" +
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
                    "unit_cost_at_sale DECIMAL(18,6) DEFAULT NULL, " +
                    "FOREIGN KEY (orderId) REFERENCES orders(orderId), " +
                    "FOREIGN KEY (code) REFERENCES material_details(code))");
            addColumnIfMissing(stmt, "payment", "discount_type",
                    "VARCHAR(30) DEFAULT NULL");
            addColumnIfMissing(stmt, "payment", "discount_value",
                    "DOUBLE DEFAULT NULL");
            addColumnIfMissing(stmt, "payment", "unit_cost_at_sale",
                    "DECIMAL(18,6) DEFAULT NULL");

            // 7. Loan table
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS loan (" +
                    "loanId VARCHAR(50) PRIMARY KEY, " +
                    "orderId VARCHAR(50) NOT NULL, " +
                    "customerName VARCHAR(100) NOT NULL, " +
                    "phone VARCHAR(20) NOT NULL, " +
                    "total DOUBLE NOT NULL, " +
                    "paid DOUBLE NOT NULL, " +
                    "remaining DOUBLE NOT NULL, " +
                    "nextDue DATE, " +
                    "status VARCHAR(20), " +
                    "date DATE)");

            // 8. Loan Payment table
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS loan_payment (" +
                    "paymentId VARCHAR(50) PRIMARY KEY, " +
                    "loanId VARCHAR(50) NOT NULL, " +
                    "amount DOUBLE NOT NULL, " +
                    "date DATE NOT NULL, " +
                    "FOREIGN KEY (loanId) REFERENCES loan(loanId))");

            // 9. Cheque Payment table
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS cheque_payment (" +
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
                    "FOREIGN KEY (paymentId) REFERENCES payment(id))");

            // 10. Loan Item table
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS loan_item (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "loanId VARCHAR(50) NOT NULL, " +
                    "itemName VARCHAR(255) NOT NULL, " +
                    "qty INT NOT NULL, " +
                    "FOREIGN KEY (loanId) REFERENCES loan(loanId))");

            // 11. Agent Commission table
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS agent_commission (" +
                    "id VARCHAR(50) PRIMARY KEY, " +
                    "order_id VARCHAR(50), " +
                    "agent_name VARCHAR(100), " +
                    "commission_rate DOUBLE, " +
                    "commission_amount DOUBLE, " +
                    "order_total DOUBLE, " +
                    "paid DOUBLE DEFAULT 0, " +
                    "created_date DATE, " +
                    "FOREIGN KEY(order_id) REFERENCES orders(orderId))");

            // 12. Customer table
            stmt.executeUpdate("CREATE TABLE IF NOT EXISTS customer (" +
                    "id VARCHAR(50) PRIMARY KEY, " +
                    "name VARCHAR(100) NOT NULL, " +
                    "phone VARCHAR(20) NOT NULL, " +
                    "address VARCHAR(255) NOT NULL)");

            // Create Indexes for High Performance Querying
            createIndexSafely(stmt, "idx_material_barcode", "material_details", "barcode");
            createIndexSafely(stmt, "idx_orders_date", "orders", "date");
            createIndexSafely(stmt, "idx_payment_date", "payment", "date");
            createIndexSafely(stmt, "idx_loan_customer", "loan", "customerName, phone");

            System.out.println("✅ Database tables and indexes verified successfully.");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void addColumnIfMissing(Statement stmt, String tableName, String columnName, String definition)
            throws SQLException {
        try {
            stmt.executeUpdate("ALTER TABLE " + tableName + " ADD COLUMN " + columnName + " " + definition);
        } catch (SQLException e) {
            if (e.getErrorCode() != 1060) {
                throw e;
            }
        }
    }

    private void createIndexSafely(Statement stmt, String indexName, String tableName, String columns) {
        try {
            stmt.executeUpdate("CREATE INDEX " + indexName + " ON " + tableName + "(" + columns + ")");
        } catch (SQLException e) {
            // Index already exists or cannot be created, suppress error
        }
    }
}
