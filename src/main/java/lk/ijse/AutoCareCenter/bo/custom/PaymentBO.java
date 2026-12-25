package lk.ijse.AutoCareCenter.bo.custom;

import lk.ijse.AutoCareCenter.bo.SuperBO;
import lk.ijse.AutoCareCenter.model.PaymentDTO;
import lk.ijse.AutoCareCenter.model.report.EndOfDaySummary;
import lk.ijse.AutoCareCenter.model.report.LoanFinancialActivity;
import lk.ijse.AutoCareCenter.model.report.LoanCollectionRecord;
import lk.ijse.AutoCareCenter.model.report.PaymentReportLine;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public interface PaymentBO extends SuperBO {
    public ArrayList<PaymentDTO> loadAll() throws SQLException, ClassNotFoundException;

    List<PaymentReportLine> loadReportLines() throws Exception;

    List<LoanFinancialActivity> loadLoanFinancialActivity() throws Exception;

    List<LoanCollectionRecord> loadLoanCollections() throws Exception;

    List<LoanCollectionRecord> loadLoanCollections(LocalDate date) throws Exception;

    EndOfDaySummary getEndOfDaySummary(LocalDate date, boolean includeSuspectedTestRecords) throws Exception;

    BigDecimal getDailyProfit() throws Exception;

    BigDecimal getMonthlyProfit() throws Exception;

    BigDecimal getYearlyProfit() throws Exception;

    BigDecimal getTotalStockCost() throws Exception;
}


