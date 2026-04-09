package lk.ijse.AutoCareCenter.bo.custom;

import lk.ijse.AutoCareCenter.bo.SuperBO;
import lk.ijse.AutoCareCenter.model.CustomerDTO;

import java.util.List;

public interface CustomerBO extends SuperBO {
    boolean save(CustomerDTO dto) throws Exception;

    boolean update(CustomerDTO dto) throws Exception;

    boolean delete(String id) throws Exception;

    List<CustomerDTO> loadAll() throws Exception;

    String currentId() throws Exception;
}
