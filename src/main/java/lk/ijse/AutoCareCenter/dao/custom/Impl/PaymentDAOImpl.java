package lk.ijse.AutoCareCenter.dao.custom.Impl;

import lk.ijse.AutoCareCenter.dao.SqlUtil;
import lk.ijse.AutoCareCenter.dao.custom.PaymentDAO;
import lk.ijse.AutoCareCenter.entity.Payment;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PaymentDAOImpl implements PaymentDAO {

    @Override
    public ArrayList<Payment> loadAll()
            throws SQLException, ClassNotFoundException {

        ArrayList<Payment> all = new ArrayList<>();

        String sql =
                "SELECT p.*, " +
                        "md.description AS materialDescription " +
                        "FROM payment p " +
                        "LEFT JOIN material_details md ON p.code = md.code";

        try (ResultSet resultSet = SqlUtil.execute(sql)) {

            while (resultSet.next()) {

                String materialDescription =
                        resultSet.getString("materialDescription");

                if (materialDescription == null) {
                    materialDescription = resultSet.getString("code");
                }

                all.add(new Payment(
                        resultSet.getString("id"),
                        resultSet.getString("orderId"),
                        resultSet.getString("code"),
                        resultSet.getInt("qty"),
                        resultSet.getDouble("unitPrice"),
                        resultSet.getDouble("service_charge"),
                        resultSet.getDouble("total"),
                        materialDescription,
                        resultSet.getString("date"),
                        resultSet.getDouble("discount")
                ));
            }
        }

        return all;
    }


    @Override
    public boolean save(Payment DTO) throws SQLException, ClassNotFoundException {
        return SqlUtil.execute(
                "INSERT INTO payment (id,orderId,code,qty,unitPrice,service_charge,total,description,date,discount) VALUES (?,?,?,?,?,?,?,?,?,?)",
                DTO.getId(),
                DTO.getOrderId(),
                DTO.getCode(),
                DTO.getQty(),
                DTO.getUnitPrice(),
                DTO.getService_charge(),
                DTO.getTotal(),
                DTO.getDescription(),
                DTO.getDate(),
                DTO.getDiscount()
        );
    }

    @Override
    public boolean delete(String id) throws SQLException, ClassNotFoundException {
        return false;
    }

    @Override
    public boolean update(Payment DTO) throws SQLException, ClassNotFoundException {
        return false;
    }

    @Override
    public Payment searchById(String id) throws SQLException, ClassNotFoundException {
        return null;
    }

    @Override
    public List<String> getIds() throws SQLException, ClassNotFoundException {
        return List.of();
    }

    @Override
    public int getMaterialCount() throws SQLException, ClassNotFoundException {
        return 0;
    }

    @Override
    public String currentId() throws SQLException, ClassNotFoundException {
        return "";
    }


    @Override
    public double getDailyProfit() throws Exception {
        return calculateProfit(
                "DATE(p.date) = CURDATE()"
        );
    }

    @Override
    public double getMonthlyProfit() throws Exception {
        return calculateProfit(
                "p.date >= DATE_FORMAT(CURDATE(), '%Y-%m-01') " +
                        "AND p.date < DATE_FORMAT(CURDATE() + INTERVAL 1 MONTH, '%Y-%m-01')"
        );
    }

    @Override
    public double getYearlyProfit() throws Exception {
        return calculateProfit(
                "YEAR(p.date) = YEAR(CURDATE())"
        );
    }

    private double calculateProfit(String dateCondition)
            throws Exception {

        String sql =
                "SELECT COALESCE(SUM(" +
                        "COALESCE(p.total, 0) " +
                        "+ COALESCE(p.service_charge, 0) " +
                        "- COALESCE(p.discount, 0) " +
                        "- (COALESCE(md.unitCost, 0) * " +
                        "CASE " +
                        "WHEN LOWER(TRIM(md.category)) = 'oil' " +
                        "THEN p.qty / 1000.0 " +
                        "ELSE p.qty " +
                        "END) " +
                        "), 0) AS profit " +
                        "FROM payment p " +
                        "JOIN material_details md ON p.code = md.code " +
                        "WHERE " + dateCondition;

        try (ResultSet rs = SqlUtil.execute(sql)) {
            return rs.next()
                    ? rs.getDouble("profit")
                    : 0.0;
        }
    }
}
