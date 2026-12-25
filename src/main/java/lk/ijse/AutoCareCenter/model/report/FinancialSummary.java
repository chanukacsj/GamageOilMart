package lk.ijse.AutoCareCenter.model.report;

import java.math.BigDecimal;

public record FinancialSummary(
        BigDecimal dailyNetIncome,
        BigDecimal monthlyNetIncome,
        BigDecimal yearlyNetIncome,
        BigDecimal dailyGrossProfit,
        BigDecimal monthlyGrossProfit,
        BigDecimal yearlyGrossProfit,
        String grossProfitError,
        LoanPeriodSummary dailyLoans,
        LoanPeriodSummary monthlyLoans,
        LoanPeriodSummary yearlyLoans
) {
}
