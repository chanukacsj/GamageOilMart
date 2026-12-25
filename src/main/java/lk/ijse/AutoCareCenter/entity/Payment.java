package lk.ijse.AutoCareCenter.entity;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class Payment {
    private String id;
    private String OrderId;
    private String code;
    private int qty;
    private double unitPrice;
    private double service_charge;
    private double Total;
    private String description;
    private String date;
    private double discount;
    private String discountType;
    private double discountValue;
    private BigDecimal unitCostAtSale;
}
