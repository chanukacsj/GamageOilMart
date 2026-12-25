package lk.ijse.AutoCareCenter.dao.custom.Impl;

import lk.ijse.AutoCareCenter.dao.SqlUtil;
import lk.ijse.AutoCareCenter.dao.custom.PaymentDAO;
import lk.ijse.AutoCareCenter.entity.Payment;
import lk.ijse.AutoCareCenter.Util.FinancialMath;
import lk.ijse.AutoCareCenter.model.report.PaymentReportLine;
import lk.ijse.AutoCareCenter.Util.PaymentReportCalculator;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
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
                        resultSet.getDouble("discount"),
                        resultSet.getString("discount_type"),
                        resultSet.getDouble("discount_value"),
                        resultSet.getBigDecimal("unit_cost_at_sale")
                ));
            }
        }

        return all;
    }

    @Override
    public List<PaymentReportLine> loadReportLines() throws Exception {
        return queryReportLines(null);
    }

    @Override
    public List<PaymentReportLine> loadReportLines(LocalDate date) throws Exception {
        if (date == null) {
            throw new IllegalArgumentException("Report date is required");
        }
        return queryReportLines("o.date = ?", Date.valueOf(date));
    }

    private List<PaymentReportLine> queryReportLines(String dateCondition, Object... parameters)
            throws Exception {
        String sql = reportLinesSql(dateCondition);
        ResultSet reportRows = dateCondition == null
                ? (ResultSet) SqlUtil.execute(sql)
                : (ResultSet) SqlUtil.execute(sql, (Object[]) parameters);
        try (ResultSet rs = reportRows) {
            return readReportLines(rs);
        }
    }

    static String reportLinesSql(String dateCondition) {
        return "SELECT o.date AS PAYMENT_REPORT_DATE, " +
                "p.orderId AS ORDER_ID, p.description AS PAYMENT_METHOD, " +
                "p.code AS ITEM_CODE, md.description AS ITEM_DESCRIPTION, " +
                "p.qty AS ITEM_QUANTITY, md.category AS ITEM_CATEGORY, " +
                "p.unitPrice AS UNIT_PRICE, p.total AS GROSS_TOTAL, " +
                "p.discount AS DISCOUNT_AMOUNT, p.discount_type AS DISCOUNT_TYPE, " +
                "p.discount_value AS DISCOUNT_VALUE, p.service_charge AS SERVICE_CHARGE, " +
                "md.unitCost AS CURRENT_UNIT_COST, " +
                "p.unit_cost_at_sale AS UNIT_COST_AT_SALE " +
                "FROM payment p " +
                "JOIN orders o ON o.orderId = p.orderId " +
                "LEFT JOIN material_details md ON md.code = p.code " +
                (dateCondition == null ? "" : "WHERE " + dateCondition + " ") +
                "ORDER BY o.date DESC, p.orderId, p.id";
    }

    static List<PaymentReportLine> readReportLines(ResultSet rs) throws SQLException {
        List<PaymentReportLine> lines = new ArrayList<>();
        while (rs.next()) {
            Date paymentDate = rs.getDate("PAYMENT_REPORT_DATE");
            String orderId = rs.getString("ORDER_ID");
            if (paymentDate == null) {
                throw new SQLException("Payment record has no date for order " + orderId);
            }

            String code = rs.getString("ITEM_CODE");
            String description = rs.getString("ITEM_DESCRIPTION");
            if (description == null || description.isBlank()) {
                description = code;
            }
            BigDecimal saleUnitCost = rs.getBigDecimal("UNIT_COST_AT_SALE");
            BigDecimal unitCost = saleUnitCost == null
                    ? rs.getBigDecimal("CURRENT_UNIT_COST")
                    : saleUnitCost;

            lines.add(new PaymentReportLine(
                    paymentDate.toLocalDate(),
                    orderId,
                    rs.getString("PAYMENT_METHOD"),
                    code,
                    description,
                    rs.getInt("ITEM_QUANTITY"),
                    rs.getString("ITEM_CATEGORY"),
                    rs.getBigDecimal("UNIT_PRICE"),
                    rs.getBigDecimal("GROSS_TOTAL"),
                    rs.getBigDecimal("DISCOUNT_AMOUNT"),
                    rs.getString("DISCOUNT_TYPE"),
                    rs.getBigDecimal("DISCOUNT_VALUE"),
                    rs.getBigDecimal("SERVICE_CHARGE"),
                    unitCost,
                    saleUnitCost != null
            ));
        }
        return List.copyOf(lines);
    }

    @Override
    public boolean save(Payment DTO) throws SQLException, ClassNotFoundException {
        return SqlUtil.execute(
                "INSERT INTO payment (id,orderId,code,qty,unitPrice,service_charge,total,description,date,discount,discount_type,discount_value,unit_cost_at_sale) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                DTO.getId(),
                DTO.getOrderId(),
                DTO.getCode(),
                DTO.getQty(),
                DTO.getUnitPrice(),
                DTO.getService_charge(),
                DTO.getTotal(),
                DTO.getDescription(),
                DTO.getDate(),
                DTO.getDiscount(),
                DTO.getDiscountType(),
                DTO.getDiscountValue(),
                DTO.getUnitCostAtSale()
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
    public BigDecimal getDailyProfit() throws Exception {
        LocalDate today = LocalDate.now();
        return calculateProfit(today, today.plusDays(1));
    }

    @Override
    public BigDecimal getMonthlyProfit() throws Exception {
        LocalDate today = LocalDate.now();
        return calculateProfit(today.withDayOfMonth(1), today.plusDays(1));
    }

    @Override
    public BigDecimal getYearlyProfit() throws Exception {
        LocalDate today = LocalDate.now();
        return calculateProfit(today.withDayOfYear(1), today.plusDays(1));
    }

    private BigDecimal calculateProfit(LocalDate startInclusive, LocalDate endExclusive)
            throws Exception {
        String condition =
                "o.date >= ? AND o.date < ?";
        List<PaymentReportLine> lines = queryReportLines(
                condition,
                Date.valueOf(startInclusive),
                Date.valueOf(endExclusive)
        );
        return PaymentReportCalculator.summarize(startInclusive, lines, true).profit();
    }

    @Override
    public BigDecimal getTotalStockCost() throws Exception {
        String sql = "SELECT unitCost, qtyOnHand, category FROM material_details WHERE status = 'Active'";
        BigDecimal total = BigDecimal.ZERO;
        try (ResultSet rs = (ResultSet) SqlUtil.execute(sql)) {
            while (rs.next()) {
                BigDecimal unitCost = rs.getBigDecimal("unitCost");
                if (unitCost == null) {
                    throw new SQLException("Active inventory item has no unit cost");
                }
                total = total.add(FinancialMath.inventoryValue(
                        unitCost,
                        rs.getInt("qtyOnHand"),
                        rs.getString("category")
                ));
            }
        }
        return PaymentReportCalculator.money(total);
    }
}
