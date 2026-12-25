package lk.ijse.AutoCareCenter.bo.custom.impl;

import lk.ijse.AutoCareCenter.bo.custom.PaymentBO;
import lk.ijse.AutoCareCenter.dao.DAOFactory;
import lk.ijse.AutoCareCenter.dao.custom.MaterialDetailDAO;
import lk.ijse.AutoCareCenter.dao.custom.LoanDAO;
import lk.ijse.AutoCareCenter.dao.custom.LoanPaymentDAO;
import lk.ijse.AutoCareCenter.dao.custom.PaymentDAO;
import lk.ijse.AutoCareCenter.entity.MaterialDetails;
import lk.ijse.AutoCareCenter.entity.Payment;
import lk.ijse.AutoCareCenter.model.MaterialDetailsDTO;
import lk.ijse.AutoCareCenter.model.PaymentDTO;
import lk.ijse.AutoCareCenter.model.report.EndOfDaySummary;
import lk.ijse.AutoCareCenter.model.report.LoanFinancialActivity;
import lk.ijse.AutoCareCenter.model.report.LoanCollectionRecord;
import lk.ijse.AutoCareCenter.model.report.LoanPeriodSummary;
import lk.ijse.AutoCareCenter.model.report.PaymentReportLine;
import lk.ijse.AutoCareCenter.Util.LoanReportCalculator;
import lk.ijse.AutoCareCenter.Util.PaymentReportCalculator;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PaymentBOImpl implements PaymentBO {
    PaymentDAO paymentDAO = (PaymentDAO) DAOFactory.getDaoFactory().getDAO(DAOFactory.DAOTypes.PAYMENT);
    private final LoanDAO loanDAO =
            (LoanDAO) DAOFactory.getDaoFactory().getDAO(DAOFactory.DAOTypes.LOAN);
    private final LoanPaymentDAO loanPaymentDAO =
            (LoanPaymentDAO) DAOFactory.getDaoFactory().getDAO(DAOFactory.DAOTypes.LOANPAYMENT);
    @Override
    public ArrayList<PaymentDTO> loadAll() throws SQLException, ClassNotFoundException {
        ArrayList<Payment> all = paymentDAO.loadAll();
        ArrayList<PaymentDTO> allPayment = new ArrayList<>();
        for (Payment m : all) {
            allPayment.add(new PaymentDTO(
                    m.getId(),
                    m.getOrderId(),
                    m.getCode(),
                    m.getQty(),
                    m.getUnitPrice(),
                    m.getService_charge(),
                    m.getTotal(),
                    m.getDescription(),
                    m.getDate(),
                    m.getDiscount(),
                    m.getDiscountType(),
                    m.getDiscountValue(),
                    m.getUnitCostAtSale()
            ));
        }
        return allPayment;
    }
    @Override
    public List<PaymentReportLine> loadReportLines() throws Exception {
        return paymentDAO.loadReportLines();
    }

    @Override
    public List<LoanFinancialActivity> loadLoanFinancialActivity() throws Exception {
        return loanDAO.loadFinancialActivity();
    }

    @Override
    public List<LoanCollectionRecord> loadLoanCollections() throws Exception {
        return loanPaymentDAO.loadAll();
    }

    @Override
    public List<LoanCollectionRecord> loadLoanCollections(LocalDate date) throws Exception {
        return loanPaymentDAO.loadByDate(date);
    }

    @Override
    public EndOfDaySummary getEndOfDaySummary(LocalDate date, boolean includeSuspectedTestRecords) throws Exception {
        List<PaymentReportLine> lines = paymentDAO.loadReportLines(date);
        EndOfDaySummary paymentSummary =
                PaymentReportCalculator.summarize(date, lines, includeSuspectedTestRecords);
        LoanPeriodSummary loanSummary = LoanReportCalculator.summarize(
                date,
                loanDAO.loadFinancialActivity(date, date.plusDays(1))
        );
        List<LoanCollectionRecord> loanCollections = loanPaymentDAO.loadByDate(date);
        return new EndOfDaySummary(
                paymentSummary.date(),
                paymentSummary.totalOrders(),
                paymentSummary.grossCharges(),
                paymentSummary.totalDiscounts(),
                paymentSummary.serviceCharges(),
                paymentSummary.netIncome(),
                paymentSummary.totalCogs(),
                paymentSummary.profit(),
                paymentSummary.estimatedCostLineCount(),
                loanSummary.loanSales(),
                loanSummary.totalCollections(),
                paymentSummary.paymentMethodBreakdown(),
                LoanReportCalculator.collectionMethodBreakdown(loanCollections)
        );
    }

    @Override
    public BigDecimal getDailyProfit() throws Exception {
        return paymentDAO.getDailyProfit();
    }

    @Override
    public BigDecimal getMonthlyProfit() throws Exception {
        return paymentDAO.getMonthlyProfit();
    }

    @Override
    public BigDecimal getYearlyProfit() throws Exception {
        return paymentDAO.getYearlyProfit();
    }

    @Override
    public BigDecimal getTotalStockCost() throws Exception {
        return paymentDAO.getTotalStockCost();
    }

}
