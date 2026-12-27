package lk.ijse.AutoCareCenter.Util;

import lk.ijse.AutoCareCenter.model.ReceiptItemDTO;

import java.math.BigDecimal;
import java.util.List;

public record ReceiptData(
        String orderId,
        String customerName,
        List<ReceiptItemDTO> items,
        BigDecimal serviceCharge,
        BigDecimal discount,
        BigDecimal netTotal,
        BigDecimal loanBalance
) {
    public ReceiptData {
        items = List.copyOf(items);
    }
}
