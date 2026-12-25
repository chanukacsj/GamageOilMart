package lk.ijse.AutoCareCenter.model.report;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentReportLine(
        LocalDate date,
        String orderId,
        String paymentMethod,
        String code,
        String description,
        int quantity,
        String category,
        BigDecimal unitPrice,
        BigDecimal grossTotal,
        BigDecimal discount,
        String discountType,
        BigDecimal discountValue,
        BigDecimal serviceCharge,
        BigDecimal unitCost,
        boolean costSnapshotAvailable
) {
}
