package lk.ijse.AutoCareCenter.Util;

import lk.ijse.AutoCareCenter.model.report.FinancialSummary;
import lk.ijse.AutoCareCenter.model.report.LoanFinancialActivity;
import lk.ijse.AutoCareCenter.model.report.PaymentReportLine;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class FinancialSummaryCalculator {
    private FinancialSummaryCalculator() {
    }

    public static FinancialSummary summarize(
            List<PaymentReportLine> paymentLines,
            List<LoanFinancialActivity> loanActivities,
            LocalDate today
    ) {
        LocalDate tomorrow = today.plusDays(1);
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate yearStart = today.withDayOfYear(1);

        BigDecimal dailyProfit = null;
        BigDecimal monthlyProfit = null;
        BigDecimal yearlyProfit = null;
        String profitError = null;
        try {
            dailyProfit = PaymentReportCalculator.profitBetween(paymentLines, today, tomorrow);
            monthlyProfit = PaymentReportCalculator.profitBetween(paymentLines, monthStart, tomorrow);
            yearlyProfit = PaymentReportCalculator.profitBetween(paymentLines, yearStart, tomorrow);
        } catch (RuntimeException e) {
            profitError = e.getMessage();
        }

        return new FinancialSummary(
                PaymentReportCalculator.incomeBetween(paymentLines, today, tomorrow),
                PaymentReportCalculator.incomeBetween(paymentLines, monthStart, tomorrow),
                PaymentReportCalculator.incomeBetween(paymentLines, yearStart, tomorrow),
                dailyProfit,
                monthlyProfit,
                yearlyProfit,
                profitError,
                LoanReportCalculator.summarizeBetween(loanActivities, today, tomorrow),
                LoanReportCalculator.summarizeBetween(loanActivities, monthStart, tomorrow),
                LoanReportCalculator.summarizeBetween(loanActivities, yearStart, tomorrow)
        );
    }
}
