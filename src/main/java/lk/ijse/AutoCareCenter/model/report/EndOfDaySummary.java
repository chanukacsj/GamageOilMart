package lk.ijse.AutoCareCenter.model.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public record EndOfDaySummary(
        LocalDate date,
        int totalOrders,
        BigDecimal grossCharges,
        BigDecimal totalDiscounts,
        BigDecimal serviceCharges,
        BigDecimal netIncome,
        BigDecimal totalCogs,
        BigDecimal profit,
        int estimatedCostLineCount,
        BigDecimal loanSales,
        BigDecimal loanCollections,
        Map<String, BigDecimal> paymentMethodBreakdown,
        Map<String, BigDecimal> loanCollectionMethodBreakdown
) {
}
