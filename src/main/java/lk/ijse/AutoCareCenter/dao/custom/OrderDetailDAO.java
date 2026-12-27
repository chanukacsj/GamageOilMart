package lk.ijse.AutoCareCenter.dao.custom;

import lk.ijse.AutoCareCenter.dao.CurdDAO;
import lk.ijse.AutoCareCenter.entity.OrderDetails;
import lk.ijse.AutoCareCenter.model.OrderDetailsDTO;
import lk.ijse.AutoCareCenter.model.ReceiptItemDTO;

import java.sql.SQLException;
import java.util.List;

public interface OrderDetailDAO extends CurdDAO<OrderDetails> {
        List<ReceiptItemDTO> loadReceiptItems(String orderId) throws SQLException, ClassNotFoundException;

}
