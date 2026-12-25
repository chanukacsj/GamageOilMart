package lk.ijse.AutoCareCenter.dao.custom;

import lk.ijse.AutoCareCenter.dao.CurdDAO;
import lk.ijse.AutoCareCenter.dao.SuperDAO;
import lk.ijse.AutoCareCenter.model.LoanDTO;
import lk.ijse.AutoCareCenter.model.report.LoanFinancialActivity;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public interface LoanDAO extends SuperDAO {
    List<LoanDTO> getAll() throws Exception;
    LoanDTO get(String id) throws Exception;
    boolean updateBalance(String loanId, double newBalance) throws Exception;
    boolean save(LoanDTO dto) throws Exception;
    String currentId() throws SQLException, ClassNotFoundException;
    public double getRemainingLoan(String name, String phone) throws Exception ;
    LoanDTO getForUpdate(String loanId) throws Exception;
    List<LoanFinancialActivity> loadFinancialActivity() throws Exception;
    List<LoanFinancialActivity> loadFinancialActivity(
            LocalDate startInclusive,
            LocalDate endExclusive
    ) throws Exception;

    }
