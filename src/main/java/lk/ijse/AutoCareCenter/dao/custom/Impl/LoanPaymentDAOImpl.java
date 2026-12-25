package lk.ijse.AutoCareCenter.dao.custom.Impl;

import lk.ijse.AutoCareCenter.dao.SqlUtil;
import lk.ijse.AutoCareCenter.dao.custom.LoanPaymentDAO;
import lk.ijse.AutoCareCenter.model.LoanPaymentDTO;
import lk.ijse.AutoCareCenter.model.report.LoanCollectionRecord;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class LoanPaymentDAOImpl implements LoanPaymentDAO {
    @Override
    public boolean save(LoanPaymentDTO dto) throws Exception {
        return SqlUtil.execute(
                "INSERT INTO loan_payment " +
                        "(paymentId, loanId, amount, date, orderId, customerName, customerPhone, paymentMethod) " +
                        "VALUES (?,?,?,?,?,?,?,?)",
                dto.getPaymentId(),
                dto.getLoanId(),
                dto.getAmount(),
                dto.getDate(),
                dto.getOrderId(),
                dto.getCustomerName(),
                dto.getCustomerPhone(),
                dto.getPaymentMethod()
        );
    }

    @Override
    public LoanPaymentDTO findById(String paymentId) throws Exception {
        String sql =
                "SELECT paymentId, loanId, amount, date, orderId, customerName, customerPhone, paymentMethod " +
                        "FROM loan_payment WHERE paymentId=?";
        try (ResultSet rs = (ResultSet) SqlUtil.execute(sql, paymentId)) {
            if (!rs.next()) {
                return null;
            }
            Date paymentDate = rs.getDate("date");
            if (paymentDate == null) {
                throw new SQLException("Loan collection has no payment date");
            }
            return new LoanPaymentDTO(
                    rs.getString("paymentId"),
                    rs.getString("loanId"),
                    rs.getDouble("amount"),
                    paymentDate.toLocalDate(),
                    rs.getString("orderId"),
                    rs.getString("customerName"),
                    rs.getString("customerPhone"),
                    rs.getString("paymentMethod")
            );
        }
    }

    @Override
    public List<LoanCollectionRecord> loadAll() throws Exception {
        return queryCollections(null);
    }

    @Override
    public List<LoanCollectionRecord> loadByDate(LocalDate date) throws Exception {
        if (date == null) {
            throw new IllegalArgumentException("Collection date is required");
        }
        return queryCollections(date);
    }

    private List<LoanCollectionRecord> queryCollections(LocalDate date) throws Exception {
        String sql =
                "SELECT lp.paymentId AS transaction_id, lp.loanId, " +
                        "COALESCE(lp.orderId, l.orderId) AS order_id, " +
                        "COALESCE(lp.customerName, l.customerName) AS customer_name, " +
                        "COALESCE(lp.customerPhone, l.phone) AS customer_phone, " +
                        "lp.date AS payment_date, lp.paymentMethod AS payment_method, lp.amount " +
                        "FROM loan_payment lp JOIN loan l ON l.loanId = lp.loanId " +
                        (date == null ? "" : "WHERE lp.date = ? ") +
                        "ORDER BY lp.date DESC, lp.paymentId";
        ResultSet rows = date == null
                ? (ResultSet) SqlUtil.execute(sql)
                : (ResultSet) SqlUtil.execute(sql, Date.valueOf(date));
        List<LoanCollectionRecord> collections = new ArrayList<>();
        try (ResultSet rs = rows) {
            while (rs.next()) {
                Date paymentDate = rs.getDate("payment_date");
                if (paymentDate == null) {
                    throw new SQLException(
                            "Loan collection has no payment date: " + rs.getString("transaction_id")
                    );
                }
                String method = rs.getString("payment_method");
                collections.add(new LoanCollectionRecord(
                        rs.getString("transaction_id"),
                        rs.getString("loanId"),
                        rs.getString("order_id"),
                        rs.getString("customer_name"),
                        rs.getString("customer_phone"),
                        paymentDate.toLocalDate(),
                        method == null || method.isBlank() ? "UNKNOWN" : method,
                        rs.getBigDecimal("amount")
                ));
            }
        }
        return List.copyOf(collections);
    }
}
