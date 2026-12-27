package lk.ijse.AutoCareCenter.model;

import java.math.BigDecimal;

public record LoanReceiptItemData(
        String description,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal total
) {
}