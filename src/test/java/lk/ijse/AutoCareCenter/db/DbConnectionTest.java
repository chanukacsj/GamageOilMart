package lk.ijse.AutoCareCenter.db;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class DbConnectionTest {

    @Test
    public void releasesAutocommitConnectionBackToPool() throws SQLException {
        try (HikariDataSource dataSource = createDataSource(1)) {
            DbConnection dbConnection = new DbConnection(dataSource);
            Connection connection = dbConnection.getConnection();

            dbConnection.releaseConnectionIfAutoCommit(connection);

            assertTrue(connection.isClosed());
            assertEquals(0, dataSource.getHikariPoolMXBean().getActiveConnections());
            assertEquals(1, dataSource.getHikariPoolMXBean().getIdleConnections());
        }
    }

    @Test
    public void retainsConnectionWhileTransactionIsActive() throws SQLException {
        try (HikariDataSource dataSource = createDataSource(1)) {
            DbConnection dbConnection = new DbConnection(dataSource);
            Connection connection = dbConnection.getConnection();
            connection.setAutoCommit(false);

            dbConnection.releaseConnectionIfAutoCommit(connection);

            assertEquals(1, dataSource.getHikariPoolMXBean().getActiveConnections());
            assertEquals(0, dataSource.getHikariPoolMXBean().getIdleConnections());

            connection.rollback();
            connection.setAutoCommit(true);
            dbConnection.releaseConnection(connection);

            assertEquals(0, dataSource.getHikariPoolMXBean().getActiveConnections());
            assertEquals(1, dataSource.getHikariPoolMXBean().getIdleConnections());
        }
    }

    @Test
    public void repeatedAndConcurrentRequestsReturnConnectionsToPool() throws Exception {
        try (HikariDataSource dataSource = createDataSource(2)) {
            DbConnection dbConnection = new DbConnection(dataSource);
            ExecutorService executor = Executors.newFixedThreadPool(4);
            try {
                List<Future<?>> requests = new ArrayList<>();
                for (int i = 0; i < 4; i++) {
                    requests.add(executor.submit(() -> {
                        for (int request = 0; request < 25; request++) {
                            Connection connection;
                            try {
                                connection = dbConnection.getConnection();
                            } catch (SQLException e) {
                                throw new RuntimeException(e);
                            }
                            try (PreparedStatement statement = connection.prepareStatement("SELECT 1");
                                 ResultSet resultSet = statement.executeQuery()) {
                                assertTrue(resultSet.next());
                            } catch (SQLException e) {
                                throw new RuntimeException(e);
                            } finally {
                                try {
                                    dbConnection.releaseConnectionIfAutoCommit(connection);
                                } catch (SQLException e) {
                                    throw new RuntimeException(e);
                                }
                            }
                        }
                    }));
                }
                for (Future<?> request : requests) {
                    request.get();
                }
            } finally {
                executor.shutdownNow();
            }

            assertEquals(0, dataSource.getHikariPoolMXBean().getActiveConnections());
            assertEquals(0, dataSource.getHikariPoolMXBean().getThreadsAwaitingConnection());
            assertTrue(dataSource.getHikariPoolMXBean().getIdleConnections() > 0);
        }
    }

    @Test
    public void releasesConnectionAfterQueryException() throws SQLException {
        try (HikariDataSource dataSource = createDataSource(1)) {
            DbConnection dbConnection = new DbConnection(dataSource);
            Connection connection = dbConnection.getConnection();
            try (PreparedStatement statement =
                         connection.prepareStatement("SELECT * FROM missing_table")) {
                statement.executeQuery();
                fail("Expected the query to fail");
            } catch (SQLException expected) {
                // The lease must still be released from the finally block.
            } finally {
                dbConnection.releaseConnectionIfAutoCommit(connection);
            }

            assertEquals(0, dataSource.getHikariPoolMXBean().getActiveConnections());
            assertEquals(1, dataSource.getHikariPoolMXBean().getIdleConnections());
        }
    }

    private HikariDataSource createDataSource(int maxPoolSize) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:sqlite::memory:");
        config.setMaximumPoolSize(maxPoolSize);
        config.setMinimumIdle(0);
        config.setConnectionTimeout(1_000);
        return new HikariDataSource(config);
    }
}
