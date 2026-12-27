package lk.ijse.AutoCareCenter.model;

import java.math.BigDecimal;
import java.util.List;

public record LoanSummaryData(
        String customerName,
        String customerPhone,
        String printedDate,
        List<LoanSummaryRowData> loans,
        BigDecimal grandTotalRemaining
) {
    public LoanSummaryData {
        loans = List.copyOf(loans);
    }
}