package lk.ijse.AutoCareCenter.bo.custom;

import lk.ijse.AutoCareCenter.bo.SuperBO;
import lk.ijse.AutoCareCenter.model.AgentCommissionDTO;

import java.sql.SQLException;
import java.util.List;

public interface AgentCommissionBO extends SuperBO {
    boolean saveCommission(AgentCommissionDTO dto) throws SQLException, ClassNotFoundException;

    List<AgentCommissionDTO> getAll() throws SQLException, ClassNotFoundException;

    double getTotalCommission(String agent) throws SQLException, ClassNotFoundException;

    boolean payCommission(String agent, double amountToPay) throws SQLException, ClassNotFoundException;

    double getTotalPaid(String agent);
}
