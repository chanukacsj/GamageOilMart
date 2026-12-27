package lk.ijse.AutoCareCenter.dao.custom.Impl;

import lk.ijse.AutoCareCenter.dao.SqlUtil;
import lk.ijse.AutoCareCenter.dao.custom.OrderDetailDAO;
import lk.ijse.AutoCareCenter.entity.OrderDetails;
import lk.ijse.AutoCareCenter.model.OrderDetailsDTO;
import lk.ijse.AutoCareCenter.model.OrdersDTO;
import lk.ijse.AutoCareCenter.model.ReceiptItemDTO;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class OrderDetailsDAOImpl implements OrderDetailDAO {

    public boolean save(OrderDetails details) throws SQLException, ClassNotFoundException {
        return SqlUtil.execute(
                "INSERT INTO order_details (orderId, code, qty, unitPrice, service_charge, total, discount, discount_type, discount_value) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                details.getOrderId(),
                details.getCode(),
                details.getQty(),
                details.getUnitPrice(),
                details.getService_charge(),
                details.getTotal(),
                details.getDiscount(),
                details.getDiscountType(),
                details.getDiscountValue()
        );
    }



    @Override
    public ArrayList<OrderDetails> loadAll() throws SQLException, ClassNotFoundException {
        ArrayList<OrderDetails> all = new ArrayList<>();
        ResultSet rst = SqlUtil.execute("SELECT * FROM order_details");
        while (rst.next()) {
            all.add(new OrderDetails(
                    rst.getString("orderId"),
                    rst.getString("code"),
                    rst.getInt("qty"),
                    rst.getDouble("unitPrice"),
                    rst.getDouble("service_charge"),
                    rst.getDouble("total"),
                    rst.getDouble("discount"),
                    rst.getString("discount_type"),
                    rst.getDouble("discount_value")
            ));
        }
        return all;
    }

    @Override
    public boolean delete(String id) throws SQLException, ClassNotFoundException {
        return false;
    }

    @Override
    public boolean update(OrderDetails DTO) throws SQLException, ClassNotFoundException {
        return false;
    }

    @Override
    public OrderDetails searchById(String id) throws SQLException, ClassNotFoundException {
        return null;
    }

    @Override
    public List<String> getIds() throws SQLException, ClassNotFoundException {
        return null;
    }

    @Override
    public int getMaterialCount() throws SQLException, ClassNotFoundException {
        return 0;
    }

    @Override
    public String currentId() throws SQLException, ClassNotFoundException {
        return null;
    }
    @Override
    public List<ReceiptItemDTO> loadReceiptItems(String orderId)
            throws SQLException, ClassNotFoundException {
        List<ReceiptItemDTO> items = new ArrayList<>();
        String sql = """
                SELECT
                    md.description AS description,
                    md.category AS category,
                    od.qty AS qty,
                    od.unitPrice AS unitPrice,
                    od.total AS total,
                    od.discount_type AS discount_type,
                    od.discount_value AS discount_value,
                    od.discount AS discount
                FROM order_details od
                INNER JOIN material_details md ON od.code = md.code
                WHERE od.orderId = ?
                """;

        try (ResultSet rst = SqlUtil.execute(sql, orderId)) {
            while (rst.next()) {
                int quantityValue = rst.getInt("qty");
                Integer quantity = rst.wasNull() ? null : quantityValue;
                BigDecimal discountValue = rst.getBigDecimal("discount_value");
                BigDecimal discountAmount = rst.getBigDecimal("discount");

                items.add(new ReceiptItemDTO(
                        rst.getString("description"),
                        rst.getString("category"),
                        quantity,
                        rst.getBigDecimal("unitPrice"),
                        rst.getBigDecimal("total"),
                        rst.getString("discount_type"),
                        discountValue,
                        discountAmount
                ));
            }
        }

        return items;
    }

}
