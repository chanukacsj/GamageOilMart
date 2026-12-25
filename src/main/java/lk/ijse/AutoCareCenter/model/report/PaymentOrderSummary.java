package lk.ijse.AutoCareCenter.model.report;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PaymentOrderSummary(
        String orderId,
        LocalDate date,
        String paymentMethod,
        int itemCount,
        BigDecimal subtotal,
        BigDecimal discount,
        BigDecimal serviceCharge,
        BigDecimal netTotal,
        boolean suspectedTestRecord,
        List<PaymentReportLine> items
) {
}
