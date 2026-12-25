package lk.ijse.AutoCareCenter.dao;

import lk.ijse.AutoCareCenter.db.DbConnection;

import javax.sql.RowSetMetaData;
import javax.sql.rowset.CachedRowSet;
import javax.sql.rowset.RowSetProvider;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SqlUtil {
    @SuppressWarnings("unchecked")
    public static <T> T execute(String sql, Object... args) throws SQLException, ClassNotFoundException {
        DbConnection dbConnection = DbConnection.getInstance();
        Connection connection = dbConnection.getConnection();
        try {
            return execute(connection, sql, args);
        } finally {
            dbConnection.releaseConnectionIfAutoCommit(connection);
        }
    }

    @SuppressWarnings("unchecked")
    static <T> T execute(Connection connection, String sql, Object... args) throws SQLException {
        String trimmedSql = sql.trim().toUpperCase();

        if (trimmedSql.startsWith("SELECT") || trimmedSql.startsWith("SHOW")) {
            CachedRowSet cachedRowSet = RowSetProvider.newFactory().createCachedRowSet();
            try (PreparedStatement pstm = connection.prepareStatement(sql)) {
                setParameters(pstm, args);
                try (ResultSet resultSet = pstm.executeQuery()) {
                    List<String> columnLabels = columnLabels(resultSet.getMetaData());
                    cachedRowSet.populate(resultSet);
                    applyColumnLabels(
                            (RowSetMetaData) cachedRowSet.getMetaData(),
                            columnLabels
                    );
                }
                return (T) cachedRowSet;
            } catch (SQLException e) {
                cachedRowSet.close();
                throw e;
            }
        }

        try (PreparedStatement pstm = connection.prepareStatement(sql)) {
            setParameters(pstm, args);
            return (T) Boolean.valueOf(pstm.executeUpdate() > 0);
        }
    }

    private static void setParameters(PreparedStatement pstm, Object[] args) throws SQLException {
        for (int i = 0; i < args.length; i++) {
            pstm.setObject(i + 1, args[i]);
        }
    }

    private static List<String> columnLabels(ResultSetMetaData metadata) throws SQLException {
        List<String> labels = new ArrayList<>(metadata.getColumnCount());
        for (int column = 1; column <= metadata.getColumnCount(); column++) {
            String label = metadata.getColumnLabel(column);
            if (label == null || label.isBlank()) {
                label = metadata.getColumnName(column);
            }
            labels.add(label);
        }
        return labels;
    }

    private static void applyColumnLabels(RowSetMetaData metadata, List<String> labels)
            throws SQLException {
        for (int column = 1; column <= labels.size(); column++) {
            String label = labels.get(column - 1);
            metadata.setColumnName(column, label);
            metadata.setColumnLabel(column, label);
        }
    }
}
