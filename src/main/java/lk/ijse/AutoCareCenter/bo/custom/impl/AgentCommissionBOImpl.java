package lk.ijse.AutoCareCenter.bo.custom.impl;

import lk.ijse.AutoCareCenter.bo.custom.AgentCommissionBO;
import lk.ijse.AutoCareCenter.dao.DAOFactory;
import lk.ijse.AutoCareCenter.dao.custom.AgentCommissionDAO;
import lk.ijse.AutoCareCenter.model.AgentCommissionDTO;

import java.sql.SQLException;
import java.util.List;

public class AgentCommissionBOImpl implements AgentCommissionBO {

    AgentCommissionDAO dao = (AgentCommissionDAO) DAOFactory.getDaoFactory().getDAO(DAOFactory.DAOTypes.AGENTCOMMISSION);

    @Override
    public boolean saveCommission(AgentCommissionDTO dto) throws SQLException, ClassNotFoundException {
       return dao.save(dto);

    }

    @Override
    public List<AgentCommissionDTO> getAll() throws SQLException, ClassNotFoundException {
        return dao.getAll();
    }

    @Override
    public double getTotalCommission(String agent) throws SQLException, ClassNotFoundException {
        return dao.getTotalCommission(agent);
    }

    @Override
    public boolean payCommission(String agent, double amountToPay) throws SQLException, ClassNotFoundException {
        return dao.payCommission(agent, amountToPay);
    }

    @Override
    public double getTotalPaid(String agentName) {
        return dao.getTotalPaid(agentName);
    }

}
