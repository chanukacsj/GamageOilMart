package lk.ijse.AutoCareCenter.dao.custom;

import lk.ijse.AutoCareCenter.dao.SuperDAO;
import lk.ijse.AutoCareCenter.model.AgentCommissionDTO;

import java.sql.SQLException;
import java.util.List;

public interface AgentCommissionDAO extends SuperDAO {
    boolean save(AgentCommissionDTO dto) throws SQLException, ClassNotFoundException;

    List<AgentCommissionDTO> getAll() throws SQLException, ClassNotFoundException;

    double getTotalCommission(String agent) throws SQLException, ClassNotFoundException;

    boolean payCommission(String agent, double amountToPay) throws SQLException, ClassNotFoundException;

    double getTotalPaid(String agentName);
}
