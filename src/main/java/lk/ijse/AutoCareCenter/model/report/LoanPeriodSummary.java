package lk.ijse.AutoCareCenter.model.report;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LoanPeriodSummary(
        LocalDate periodStart,
        BigDecimal loanSales,
        BigDecimal downPayments,
        BigDecimal installmentCollections
) {
    public BigDecimal totalCollections() {
        return downPayments.add(installmentCollections);
    }
}
