package lk.ijse.AutoCareCenter.dao;

import lk.ijse.AutoCareCenter.db.DbConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class SqlUtil {
    @SuppressWarnings("unchecked")
    public static <T> T execute(String sql, Object... args) throws SQLException, ClassNotFoundException {
        Connection connection = DbConnection.getInstance().getConnection();
        String trimmedSql = sql.trim().toUpperCase();

        if (trimmedSql.startsWith("SELECT") || trimmedSql.startsWith("SHOW")) {
            PreparedStatement pstm = connection.prepareStatement(sql);
            for (int i = 0; i < args.length; i++) {
                pstm.setObject((i + 1), args[i]);
            }
            pstm.closeOnCompletion();
            return (T) pstm.executeQuery();
        } else {
            try (PreparedStatement pstm = connection.prepareStatement(sql)) {
                for (int i = 0; i < args.length; i++) {
                    pstm.setObject((i + 1), args[i]);
                }
                return (T) Boolean.valueOf(pstm.executeUpdate() > 0);
            }
        }
    }
}
