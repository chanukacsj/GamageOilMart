package lk.ijse.AutoCareCenter.dao.custom.Impl;

import lk.ijse.AutoCareCenter.dao.SqlUtil;
import lk.ijse.AutoCareCenter.dao.custom.LoanDAO;
import lk.ijse.AutoCareCenter.db.DbConnection;
import lk.ijse.AutoCareCenter.Util.FinancialMath;
import lk.ijse.AutoCareCenter.Util.LoanReportCalculator;
import lk.ijse.AutoCareCenter.model.LoanDTO;
import lk.ijse.AutoCareCenter.model.report.LoanFinancialActivity;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class LoanDAOImpl implements LoanDAO {

    @Override
    public List<LoanDTO> getAll() throws Exception {
        ResultSet rs = SqlUtil.execute("SELECT * FROM loan");

        List<LoanDTO> list = new ArrayList<>();

        while (rs.next()) {
            list.add(new LoanDTO(
                    rs.getString("loanId"),
                    rs.getString("orderId"),
                    rs.getString("customerName"),
                    rs.getString("phone"),
                    rs.getDouble("total"),
                    rs.getDouble("paid"),
                    rs.getDouble("remaining"),
                    rs.getString("nextDue"),
                    rs.getString("status"),
                    rs.getString("date")

            ));
        }
        return list;
    }

    @Override
    public LoanDTO get(String id) throws Exception {
        ResultSet rs = SqlUtil.execute("SELECT * FROM loan WHERE loanId=?", id);

        if (rs.next()) {
            return new LoanDTO(
                    rs.getString("loanId"),
                    rs.getString("orderId"),
                    rs.getString("customerName"),
                    rs.getString("phone"),
                    rs.getDouble("total"),
                    rs.getDouble("paid"),
                    rs.getDouble("remaining"),
                    rs.getString("nextDue"),
                    rs.getString("status"),
                    rs.getString("date")

            );
        }
        return null;
    }

    @Override
    public LoanDTO getForUpdate(String loanId) throws Exception {
        ResultSet rs = SqlUtil.execute(
                "SELECT * FROM loan WHERE loanId=? FOR UPDATE",
                loanId
        );
        if (rs.next()) {
            return new LoanDTO(
                    rs.getString("loanId"),
                    rs.getString("orderId"),
                    rs.getString("customerName"),
                    rs.getString("phone"),
                    rs.getDouble("total"),
                    rs.getDouble("paid"),
                    rs.getDouble("remaining"),
                    rs.getString("nextDue"),
                    rs.getString("status"),
                    rs.getString("date")
            );
        }
        return null;
    }

    @Override
    public boolean updateBalance(String loanId, double newBalance) throws Exception {
        return SqlUtil.execute(
                "UPDATE loan SET remaining=?, paid=(total-?), status=? WHERE loanId=?",
                newBalance,
                newBalance,
                (newBalance == 0 ? "PAID" : "ONGOING"),
                loanId
        );
    }
    @Override
    public boolean save(LoanDTO dto) throws Exception {
        System.out.println("save loan "+dto);
        return SqlUtil.execute(
                "INSERT INTO loan (loanId, orderId, customerName, phone, total, paid, remaining, nextDue, status, date) " +
                        "VALUES (?,?,?,?,?,?,?,?,?,?)",
                dto.getLoanId(),
                dto.getOrderId(),
                dto.getCustomerName(),
                dto.getPhone(),
                dto.getTotal(),
                dto.getPaid(),
                dto.getRemaining(),
                dto.getNextDue(),
                dto.getStatus(),
                dto.getDate()
        );
    }

    @Override
    public String currentId() throws SQLException, ClassNotFoundException {
        ResultSet rs = SqlUtil.execute(
                "SELECT loanId FROM loan ORDER BY CAST(SUBSTR(loanId, 2) AS SIGNED) DESC LIMIT 1"
        );

        if (rs.next()) {
            return rs.getString("loanId");
        }
        return null;
    }
    public double getRemainingLoan(String name, String phone) throws Exception {

        String sql = "SELECT SUM(remaining) FROM loan WHERE customerName=? AND phone=?";

        Connection connection = DbConnection.getInstance().getConnection();
        try (PreparedStatement stm = connection.prepareStatement(sql)) {
            stm.setString(1, name);
            stm.setString(2, phone);

            try (ResultSet rs = stm.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble(1);
                }
            }
            return 0;
        } finally {
            DbConnection.getInstance().releaseConnectionIfAutoCommit(connection);
        }
    }

    @Override
    public List<LoanFinancialActivity> loadFinancialActivity() throws Exception {
        return queryFinancialActivity(null, null);
    }

    @Override
    public List<LoanFinancialActivity> loadFinancialActivity(
            LocalDate startInclusive,
            LocalDate endExclusive
    ) throws Exception {
        if (startInclusive == null || endExclusive == null || !startInclusive.isBefore(endExclusive)) {
            throw new IllegalArgumentException("A valid half-open loan report date range is required");
        }
        return queryFinancialActivity(startInclusive, endExclusive);
    }

    private List<LoanFinancialActivity> queryFinancialActivity(
            LocalDate startInclusive,
            LocalDate endExclusive
    ) throws Exception {
        List<LoanFinancialActivity> activities = new ArrayList<>();
        String loanDateFilter = startInclusive == null ? "" : " WHERE l.date >= ? AND l.date < ?";
        String loanSql =
                "SELECT l.date AS activity_date, l.total, l.paid, " +
                        "COALESCE(collections.installment_total, 0) AS installment_total " +
                        "FROM loan l LEFT JOIN (" +
                        "SELECT loanId, SUM(amount) AS installment_total FROM loan_payment GROUP BY loanId" +
                        ") collections ON collections.loanId = l.loanId" + loanDateFilter;
        Object[] loanParameters = startInclusive == null
                ? new Object[0]
                : new Object[]{Date.valueOf(startInclusive), Date.valueOf(endExclusive)};

        try (ResultSet rs = (ResultSet) SqlUtil.execute(loanSql, loanParameters)) {
            while (rs.next()) {
                Date activityDate = rs.getDate("activity_date");
                if (activityDate == null) {
                    throw new SQLException("Loan sale has no date");
                }
                activities.add(new LoanFinancialActivity(
                        activityDate.toLocalDate(),
                        LoanFinancialActivity.Type.SALE,
                        FinancialMath.money(rs.getBigDecimal("total"))
                ));
                activities.add(new LoanFinancialActivity(
                        activityDate.toLocalDate(),
                        LoanFinancialActivity.Type.DOWN_PAYMENT,
                        LoanReportCalculator.initialDownPayment(
                                rs.getBigDecimal("total"),
                                rs.getBigDecimal("paid"),
                                rs.getBigDecimal("installment_total")
                        )
                ));
            }
        }

        String collectionDateFilter = startInclusive == null ? "" : " WHERE date >= ? AND date < ?";
        String collectionSql =
                "SELECT date AS activity_date, amount FROM loan_payment" + collectionDateFilter;
        Object[] collectionParameters = startInclusive == null
                ? new Object[0]
                : new Object[]{Date.valueOf(startInclusive), Date.valueOf(endExclusive)};
        try (ResultSet rs = (ResultSet) SqlUtil.execute(collectionSql, collectionParameters)) {
            while (rs.next()) {
                Date activityDate = rs.getDate("activity_date");
                if (activityDate == null) {
                    throw new SQLException("Loan collection has no date");
                }
                activities.add(new LoanFinancialActivity(
                        activityDate.toLocalDate(),
                        LoanFinancialActivity.Type.INSTALLMENT_COLLECTION,
                        rs.getBigDecimal("amount")
                ));
            }
        }
        return List.copyOf(activities);
    }

}
