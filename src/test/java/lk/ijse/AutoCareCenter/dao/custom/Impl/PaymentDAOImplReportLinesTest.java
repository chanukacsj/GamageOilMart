package lk.ijse.AutoCareCenter.dao.custom.Impl;

import lk.ijse.AutoCareCenter.Util.PaymentReportCalculator;
import lk.ijse.AutoCareCenter.model.report.PaymentReportLine;
import org.junit.Test;

import javax.sql.rowset.CachedRowSet;
import javax.sql.rowset.RowSetProvider;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PaymentDAOImplReportLinesTest {

    @Test
    public void reportQueryMapsDateAndEverySelectedFieldForDashboard() throws Exception {
        List<PaymentReportLine> lines;
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:");
             Statement statement = connection.createStatement()) {
            statement.executeUpdate(
                    "CREATE TABLE orders (orderId TEXT PRIMARY KEY, date DATE)"
            );
            statement.executeUpdate(
                    "CREATE TABLE payment (" +
                            "id TEXT, orderId TEXT, description TEXT, code TEXT, qty INTEGER, " +
                            "unitPrice DECIMAL(12,2), total DECIMAL(12,2), discount DECIMAL(12,2), " +
                            "discount_type TEXT, discount_value DECIMAL(12,2), " +
                            "service_charge DECIMAL(12,2), unit_cost_at_sale DECIMAL(12,2))"
            );
            statement.executeUpdate(
                    "CREATE TABLE material_details (" +
                            "code TEXT, description TEXT, category TEXT, unitCost DECIMAL(12,2))"
            );
            statement.executeUpdate(
                    "INSERT INTO orders VALUES ('O-1001', '2026-12-22')"
            );
            statement.executeUpdate(
                    "INSERT INTO payment VALUES " +
                            "('P-1001', 'O-1001', 'CASH', 'ITEM-1', 2, 60.00, 120.00, 5.00, " +
                            "'PERCENTAGE', 5.00, 2.00, 20.00)"
            );
            statement.executeUpdate(
                    "INSERT INTO material_details VALUES ('ITEM-1', 'Engine Oil', 'Oil', 18.00)"
            );
            statement.executeUpdate(
                    "INSERT INTO orders VALUES ('O-1002', '2026-12-22')"
            );
            statement.executeUpdate(
                    "INSERT INTO payment VALUES " +
                            "('P-1002', 'O-1002', 'CARD', 'ITEM-2', 1, 30.00, 30.00, NULL, " +
                            "NULL, NULL, 0.00, NULL)"
            );
            statement.executeUpdate(
                    "INSERT INTO material_details VALUES ('ITEM-2', 'Filter', 'PCS', 18.00)"
            );

            try (ResultSet queryResult = statement.executeQuery(
                    PaymentDAOImpl.reportLinesSql(null)
            )) {
                CachedRowSet cachedRows = RowSetProvider.newFactory().createCachedRowSet();
                try {
                    cachedRows.populate(queryResult);
                    assertEquals("PAYMENT_REPORT_DATE",
                            cachedRows.getMetaData().getColumnLabel(1));
                    // SQLite exposes DATE-affinity values as text; production MySQL returns JDBC DATE.
                    while (cachedRows.next()) {
                        cachedRows.updateDate(
                                "PAYMENT_REPORT_DATE",
                                Date.valueOf("2026-12-22")
                        );
                        cachedRows.updateRow();
                    }
                    cachedRows.beforeFirst();
                    lines = PaymentDAOImpl.readReportLines(cachedRows);
                } finally {
                    cachedRows.close();
                }
            }
        }

        assertEquals(2, lines.size());
        PaymentReportLine line = lines.get(0);
        assertEquals(LocalDate.of(2026, 12, 22), line.date());
        assertEquals("O-1001", line.orderId());
        assertEquals("CASH", line.paymentMethod());
        assertEquals("ITEM-1", line.code());
        assertEquals("Engine Oil", line.description());
        assertEquals(2, line.quantity());
        assertEquals("Oil", line.category());
        assertMoney("60.00", line.unitPrice());
        assertMoney("120.00", line.grossTotal());
        assertMoney("5.00", line.discount());
        assertEquals("PERCENTAGE", line.discountType());
        assertMoney("5.00", line.discountValue());
        assertMoney("2.00", line.serviceCharge());
        assertMoney("20.00", line.unitCost());
        assertTrue(line.costSnapshotAvailable());
        PaymentReportLine legacyLine = lines.get(1);
        assertEquals("O-1002", legacyLine.orderId());
        assertEquals("CARD", legacyLine.paymentMethod());
        assertMoney("18.00", legacyLine.unitCost());
        assertFalse(legacyLine.costSnapshotAvailable());
        assertMoney("117.00", PaymentReportCalculator.incomeBetween(
                List.of(line),
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2027, 1, 1)
        ));
        assertMoney("147.00", PaymentReportCalculator.incomeBetween(
                lines,
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2027, 1, 1)
        ));
    }

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }
}
