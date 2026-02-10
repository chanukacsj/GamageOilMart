package lk.ijse.AutoCareCenter.model.tm;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data

public class AgentCommissionTm {
    private String id;
    private String orderId;
    private String agentName;
    private double commissionRate;
    private double commissionAmount;
    private double orderTotal;
    private double paidAmount;
    private double remaining;
    private String createdDate;

    public AgentCommissionTm(String id, String orderId, String agentName,
                             double commissionRate, double commissionAmount,
                             double orderTotal, double paidAmount,
                             String createdDate) {
        this.id = id;
        this.orderId = orderId;
        this.agentName = agentName;
        this.commissionRate = commissionRate;
        this.commissionAmount = commissionAmount;
        this.orderTotal = orderTotal;
        this.paidAmount = paidAmount;
        this.remaining = commissionAmount - paidAmount;
        this.createdDate = createdDate;
    }

}
