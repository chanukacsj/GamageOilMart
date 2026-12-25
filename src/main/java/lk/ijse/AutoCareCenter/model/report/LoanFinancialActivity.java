package lk.ijse.AutoCareCenter.model.report;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LoanFinancialActivity(
        LocalDate date,
        Type type,
        BigDecimal amount
) {
    public enum Type {
        SALE,
        DOWN_PAYMENT,
        INSTALLMENT_COLLECTION
    }
}
