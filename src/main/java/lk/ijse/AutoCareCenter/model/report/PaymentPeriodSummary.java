package lk.ijse.AutoCareCenter.model.report;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentPeriodSummary(
        LocalDate periodStart,
        BigDecimal grossSales,
        BigDecimal discounts,
        BigDecimal serviceCharges,
        BigDecimal netIncome,
        BigDecimal totalCogs,
        BigDecimal grossProfit,
        int estimatedCostLineCount
) {
}
