package lk.ijse.AutoCareCenter.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
public class AgentCommissionDTO {

    private String id;
    private String orderId;
    private String agentName;
    private double commissionRate;
    private double commissionAmount;
    private double orderTotal;
    private double paidAmount;
    private String createdDate;

    public AgentCommissionDTO(String id, String text, String text1, double rate, double amount, double total, String string) {
        this.id = id;
        this.orderId = text;
        this.agentName = text1;
        this.commissionRate = rate;
        this.commissionAmount = amount;
        this.orderTotal = total;
        this.createdDate = string;
    }
}
