package lk.ijse.AutoCareCenter.dao.custom;

import lk.ijse.AutoCareCenter.dao.CurdDAO;
import lk.ijse.AutoCareCenter.entity.Payment;
import lk.ijse.AutoCareCenter.model.report.PaymentReportLine;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface PaymentDAO extends CurdDAO<Payment> {
    List<PaymentReportLine> loadReportLines() throws Exception;

    List<PaymentReportLine> loadReportLines(LocalDate date) throws Exception;

    BigDecimal getDailyProfit() throws Exception;

    BigDecimal getMonthlyProfit() throws Exception;

    BigDecimal getYearlyProfit() throws Exception;

    BigDecimal getTotalStockCost() throws Exception;
}
