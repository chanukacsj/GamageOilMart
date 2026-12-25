package lk.ijse.AutoCareCenter.model.report;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LoanCollectionRecord(
        String transactionId,
        String loanId,
        String orderId,
        String customerName,
        String customerPhone,
        LocalDate paymentDate,
        String paymentMethod,
        BigDecimal amount
) {
    public String transactionType() {
        return "LOAN COLLECTION";
    }
}
