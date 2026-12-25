package lk.ijse.AutoCareCenter.bo.custom.impl;

import lk.ijse.AutoCareCenter.bo.custom.LoanBO;
import lk.ijse.AutoCareCenter.Util.FinancialMath;
import lk.ijse.AutoCareCenter.Util.LoanPaymentCalculator;
import lk.ijse.AutoCareCenter.dao.DAOFactory;
import lk.ijse.AutoCareCenter.dao.custom.*;
import lk.ijse.AutoCareCenter.db.DbConnection;
import lk.ijse.AutoCareCenter.entity.MaterialDetails;
import lk.ijse.AutoCareCenter.model.LoanDTO;
import lk.ijse.AutoCareCenter.model.LoanItemDTO;
import lk.ijse.AutoCareCenter.model.LoanPaymentDTO;

import java.sql.Connection;
import java.sql.SQLException;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.List;

public class LoanBOImpl implements LoanBO {

    private final LoanDAO loanDAO =
            (LoanDAO) DAOFactory.getDaoFactory().getDAO(DAOFactory.DAOTypes.LOAN);

    private final LoanItemDAO loanItemDAO =
            (LoanItemDAO) DAOFactory.getDaoFactory().getDAO(DAOFactory.DAOTypes.LOANITEM);

    private final LoanPaymentDAO loanPaymentDAO =
            (LoanPaymentDAO) DAOFactory.getDaoFactory().getDAO(DAOFactory.DAOTypes.LOANPAYMENT);

    private final MaterialDAO materialDAO =
            (MaterialDAO) DAOFactory.getDaoFactory().getDAO(DAOFactory.DAOTypes.MATERIAL);

    // ------------------ Load ------------------

    @Override
    public List<LoanDTO> getAllLoans() throws Exception {
        return loanDAO.getAll();
    }

    // ------------------ Save Loan + Items + Stock ------------------


    @Override
    public boolean save(LoanDTO dto) throws Exception {

        Connection con = DbConnection.getInstance().getConnection();
        try {
            con.setAutoCommit(false);

            // 1️⃣ Save Loan Header
            boolean loanSaved = loanDAO.save(dto);
            if (!loanSaved) {
                con.rollback();
                return false;
            }

            // 2️⃣ Save Loan Items + Update Material Stock
            List<LoanItemDTO> items = dto.getItems();
            for (LoanItemDTO item : items) {

                // Save loan item
                boolean itemSaved = loanItemDAO.save(item);
                if (!itemSaved) {
                    System.out.println("Error saving loan item");
                    con.rollback();
                    return false;
                }

                // Reduce stock
                boolean stockUpdated = materialDAO.updateQty(item.getCode(), item.getQty());
                if (!stockUpdated) {
                    System.out.println("Error updating stock");
                    con.rollback();
                    return false;
                }
            }

            // 3️⃣ Commit if everything is successful
            con.commit();
            return true;

        } catch (Exception e) {
            con.rollback();
            throw e;
        } finally {
            try {
                con.setAutoCommit(true);
            } finally {
                DbConnection.getInstance().releaseConnection(con);
            }
        }
    }


    // ------------------ Pay Loan ------------------

    @Override
    public boolean payLoan(LoanPaymentDTO dto) throws Exception {
        if (dto == null) {
            throw new IllegalArgumentException("Loan payment is required");
        }
        if (dto.getPaymentId() == null || dto.getPaymentId().isBlank()) {
            throw new IllegalArgumentException("Loan payment transaction ID is required");
        }
        if (dto.getDate() == null) {
            throw new IllegalArgumentException("Loan payment date is required");
        }
        String paymentMethod = dto.getPaymentMethod() == null
                ? ""
                : dto.getPaymentMethod().trim().toUpperCase(Locale.ROOT);
        if (!List.of("CASH", "CARD", "CHEQUE").contains(paymentMethod)) {
            throw new IllegalArgumentException("Choose Cash, Card or Cheque as the payment method");
        }
        BigDecimal amount = FinancialMath.money(FinancialMath.decimal(dto.getAmount()));
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Loan payment amount must be greater than zero");
        }

        Connection con = DbConnection.getInstance().getConnection();
        boolean originalAutoCommit = con.getAutoCommit();
        try {
            con.setAutoCommit(false);
            LoanDTO loan = loanDAO.getForUpdate(dto.getLoanId());
            if (loan == null) {
                throw new IllegalArgumentException("Loan was not found");
            }

            LoanPaymentDTO recordedPayment = new LoanPaymentDTO(
                    dto.getPaymentId(),
                    dto.getLoanId(),
                    amount.doubleValue(),
                    dto.getDate(),
                    loan.getOrderId(),
                    loan.getCustomerName(),
                    loan.getPhone(),
                    paymentMethod
            );
            LoanPaymentDTO existingPayment = loanPaymentDAO.findById(dto.getPaymentId());
            if (existingPayment != null) {
                if (LoanPaymentCalculator.isSameRequest(existingPayment, recordedPayment)) {
                    con.commit();
                    return true;
                }
                throw new IllegalStateException("This payment transaction ID was already used");
            }

            BigDecimal remaining = FinancialMath.money(FinancialMath.decimal(loan.getRemaining()));
            BigDecimal newBalance = LoanPaymentCalculator.remainingAfterPayment(remaining, amount);

            boolean updated = loanDAO.updateBalance(dto.getLoanId(), newBalance.doubleValue());
            boolean saved = updated && loanPaymentDAO.save(recordedPayment);
            if (!saved) {
                con.rollback();
                return false;
            }

            con.commit();
            return true;
        } catch (Exception e) {
            try {
                con.rollback();
            } catch (SQLException rollbackError) {
                e.addSuppressed(rollbackError);
            }
            throw e;
        } finally {
            try {
                con.setAutoCommit(originalAutoCommit);
            } finally {
                if (originalAutoCommit) {
                    DbConnection.getInstance().releaseConnection(con);
                }
            }
        }
    }

    // ------------------ ID ------------------

    @Override
    public String currentId() throws SQLException, ClassNotFoundException {
        return loanDAO.currentId();
    }

    @Override
    public List<LoanItemDTO> getLoanItems(String loanId) throws SQLException, ClassNotFoundException {
        return loanItemDAO.getLoanItems(loanId);
    }

    @Override
    public double getRemainingLoan(String name, String phone) throws Exception {
        return loanDAO.getRemainingLoan(name,phone);
    }
}
