package lk.ijse.AutoCareCenter.dao;

import org.junit.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SqlUtilTest {

    @Test
    public void selectResultCanBeReadAfterSourceConnectionCloses() throws SQLException {
        ResultSet resultSet;
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            SqlUtil.execute(connection, "CREATE TABLE test_value (value TEXT)");
            SqlUtil.execute(connection, "INSERT INTO test_value (value) VALUES (?)", "detached");
            resultSet = (ResultSet) SqlUtil.execute(connection, "SELECT value FROM test_value");
        }

        try (resultSet) {
            assertTrue(resultSet.next());
            assertEquals("detached", resultSet.getString("value"));
            assertFalse(resultSet.next());
        }
    }

    @Test
    public void preservesExplicitSqlAliasInCachedRowSet() throws SQLException {
        ResultSet resultSet;
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:");
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE report_order (date DATE)");
            statement.executeUpdate("INSERT INTO report_order (date) VALUES ('2026-12-22')");
            resultSet = (ResultSet) SqlUtil.execute(
                    connection,
                    "SELECT date AS PAYMENT_REPORT_DATE FROM report_order"
            );
        }

        try (resultSet) {
            assertEquals("PAYMENT_REPORT_DATE", resultSet.getMetaData().getColumnLabel(1));
            assertTrue(resultSet.next());
            assertEquals("2026-12-22", resultSet.getString("PAYMENT_REPORT_DATE"));
        }
    }

    @Test(expected = SQLException.class)
    public void closesQueryResourcesWhenExecutionFails() throws SQLException {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:")) {
            SqlUtil.execute(connection, "SELECT missing_column FROM missing_table");
        }
    }
}
