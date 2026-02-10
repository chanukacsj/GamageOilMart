package lk.ijse.AutoCareCenter.dao.custom.Impl;

import lk.ijse.AutoCareCenter.dao.SqlUtil;
import lk.ijse.AutoCareCenter.dao.custom.AgentCommissionDAO;
import lk.ijse.AutoCareCenter.model.AgentCommissionDTO;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class AgentCommissionDAOImpl implements AgentCommissionDAO {

    @Override
    public boolean save(AgentCommissionDTO dto) throws SQLException, ClassNotFoundException {
        return SqlUtil.execute(
                "INSERT INTO agent_commission (id, order_id, agent_name, commission_rate, commission_amount, order_total, paid, created_date) " +
                        "VALUES (?,?,?,?,?,?,?,?)",
                dto.getId(),
                dto.getOrderId(),
                dto.getAgentName(),
                dto.getCommissionRate(),
                dto.getCommissionAmount(),
                dto.getOrderTotal(),
                dto.getPaidAmount(),
                dto.getCreatedDate()
        );
    }

    @Override
    public List<AgentCommissionDTO> getAll() throws SQLException, ClassNotFoundException {
        ResultSet rs = SqlUtil.execute("SELECT * FROM agent_commission");
        List<AgentCommissionDTO> list = new ArrayList<>();

        while (rs.next()) {
            list.add(new AgentCommissionDTO(
                    rs.getString("id"),
                    rs.getString("order_id"),
                    rs.getString("agent_name"),
                    rs.getDouble("commission_rate"),
                    rs.getDouble("commission_amount"),
                    rs.getDouble("order_total"),
                    rs.getDouble("paid"),
                    rs.getString("created_date")
            ));
        }
        return list;
    }

    @Override
    public double getTotalCommission(String agentName) throws SQLException, ClassNotFoundException {
        ResultSet rs = SqlUtil.execute(
                "SELECT SUM(commission_amount) AS total FROM agent_commission WHERE agent_name=?",
                agentName
        );

        if (rs.next()) {
            return rs.getDouble("total");
        }
        return 0;
    }

    @Override
    public boolean payCommission(String agentName, double amountToPay) throws SQLException, ClassNotFoundException {
        double remainingToPay = amountToPay;

        // Get all unpaid commissions for the agent
        ResultSet rs = SqlUtil.execute(
                "SELECT id, commission_amount, paid FROM agent_commission " +
                        "WHERE agent_name=? AND (commission_amount - paid) > 0 ORDER BY created_date ASC",
                agentName
        );

        while (rs.next() && remainingToPay > 0) {
            String id = rs.getString("id");
            double unpaid = rs.getDouble("commission_amount") - rs.getDouble("paid");

            double payNow = Math.min(remainingToPay, unpaid);

            boolean updated = SqlUtil.execute(
                    "UPDATE agent_commission SET paid = paid + ? WHERE id=?",
                    payNow,
                    id
            );

            if (!updated) return false;

            remainingToPay -= payNow;
        }

        return remainingToPay == 0;
    }

    @Override
    public double getTotalPaid(String agentName) {
        try {
            ResultSet rs = SqlUtil.execute(
                    "SELECT SUM(paid) AS totalPaid FROM agent_commission WHERE agent_name = ?",
                    agentName
            );

            if (rs.next()) {
                return rs.getDouble("totalPaid");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return 0;
    }


}
