package lk.ijse.AutoCareCenter.dao.custom;

import lk.ijse.AutoCareCenter.dao.SuperDAO;
import lk.ijse.AutoCareCenter.model.LoanPaymentDTO;
import lk.ijse.AutoCareCenter.model.report.LoanCollectionRecord;

import java.time.LocalDate;
import java.util.List;

public interface LoanPaymentDAO extends SuperDAO {
    boolean save(LoanPaymentDTO dto) throws Exception;
    LoanPaymentDTO findById(String paymentId) throws Exception;
    List<LoanCollectionRecord> loadAll() throws Exception;
    List<LoanCollectionRecord> loadByDate(LocalDate date) throws Exception;
}