package lk.ijse.AutoCareCenter.model;

import java.math.BigDecimal;
import java.util.List;

public record LoanReceiptData(
        String loanId,
        String orderId,
        String customerName,
        String printedAt,
        List<LoanReceiptItemData> items,
        BigDecimal serviceCharge,
        BigDecimal discount,
        BigDecimal netTotal,
        BigDecimal downPayment,
        BigDecimal loanBalance
) {
    public LoanReceiptData {
        items = List.copyOf(items);
    }
}