package lk.ijse.AutoCareCenter.model.tm;

import javafx.scene.control.Button;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@NoArgsConstructor
@AllArgsConstructor
@Data
public class OrdersTm {
    private String code;
    private String description;
    private int qty;
    private double unitPrice;
    private double total;
    private String discountType = "Percentage (%)";
    private double discountValue;
    private double discountAmount;
    private double finalTotal;
    private boolean bulkDiscountApplied;
    private boolean individualDiscountOverride;
    private Button btnRemove;

    public OrdersTm(String code, String description, int qty, double unitPrice, double total, Button btnRemove) {
        this.code = code;
        this.description = description;
        this.qty = qty;
        this.unitPrice = unitPrice;
        this.total = total;
        this.btnRemove = btnRemove;
        this.finalTotal = total;
    }

    public OrdersTm(String code, String itemName, int qty) {
        this.code = code;
        this.description = itemName;
        this.qty = qty;
    }


}
