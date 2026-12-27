package lk.ijse.AutoCareCenter.model;

import java.math.BigDecimal;

public record ReceiptItemDTO(
        String description,
        String category,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal originalTotal,
        String discountType,
        BigDecimal discountValue,
        BigDecimal discountAmount
) {
}
