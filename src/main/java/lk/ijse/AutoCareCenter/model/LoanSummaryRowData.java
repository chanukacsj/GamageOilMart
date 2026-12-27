package lk.ijse.AutoCareCenter.model;

import java.math.BigDecimal;

public record LoanSummaryRowData(
        String loanId,
        String orderId,
        BigDecimal total,
        BigDecimal remaining,
        String nextDue
) {
}