package lk.ijse.AutoCareCenter.Util;

import lk.ijse.AutoCareCenter.model.report.EndOfDaySummary;
import lk.ijse.AutoCareCenter.model.report.FinancialPeriod;
import lk.ijse.AutoCareCenter.model.report.PaymentPeriodSummary;
import lk.ijse.AutoCareCenter.model.report.PaymentReportLine;
import org.junit.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PaymentReportCalculatorTest {
    private static final LocalDate DATE = LocalDate.of(2026, 2, 14);

    @Test
    public void summarizesOrdersWithLineDiscountsAndOneOrderCharge() {
        List<PaymentReportLine> lines = List.of(
                line("O-1", "CASH", "BAT-1", "Battery", 1, "2000.00",
                        "200.00", "50.00", "1000.00"),
                line("O-1", "CASH", "FIL-1", "Filter", 1, "3000.00",
                        "0.00", "50.00", "2000.00")
        );

        EndOfDaySummary summary = PaymentReportCalculator.summarize(DATE, lines, true);

        assertEquals(1, summary.totalOrders());
        assertEquals(2, PaymentReportCalculator.groupOrders(lines, true).get(0).itemCount());
        assertEquals(new BigDecimal("5000.00"), summary.grossCharges());
        assertEquals(new BigDecimal("200.00"), summary.totalDiscounts());
        assertEquals(new BigDecimal("50.00"), summary.serviceCharges());
        assertEquals(new BigDecimal("4850.00"), summary.netIncome());
        assertEquals(new BigDecimal("3000.00"), summary.totalCogs());
        assertEquals(new BigDecimal("1850.00"), summary.profit());
        assertEquals(new BigDecimal("4850.00"), summary.paymentMethodBreakdown().get("CASH"));
        assertEquals(2, summary.estimatedCostLineCount());
    }

    @Test
    public void convertsOilMillilitersAndRoundsCogsAfterAggregation() {
        PaymentReportLine oil = line(
                "O-2", "CARD", "OIL-1", "Oil", 1500, "5000.00",
                "0.00", "0.00", "2500.00"
        );
        PaymentReportLine pieces = line(
                "O-3", "CASH", "BAT-2", "Battery", 3, "1500.00",
                "0.00", "0.00", "125.335"
        );

        assertEquals(new BigDecimal("3750.000"), PaymentReportCalculator.calculateLineCogs(oil));
        assertEquals(new BigDecimal("376.005"), PaymentReportCalculator.calculateLineCogs(pieces));
        assertEquals(
                new BigDecimal("376.01"),
                PaymentReportCalculator.summarize(DATE, List.of(pieces), true).totalCogs()
        );
    }

    @Test
    public void usesPersistedPercentageAndFixedDiscountAmountsOnlyOnce() {
        PaymentReportLine percentage = new PaymentReportLine(
                DATE, "O-5", "CASH", "BAT-4", "Battery", 1, "Battery",
                new BigDecimal("1000.00"), new BigDecimal("1000.00"),
                new BigDecimal("100.00"), "Percentage (%)", new BigDecimal("10.00"),
                BigDecimal.ZERO, new BigDecimal("500.00"), true
        );
        PaymentReportLine fixed = new PaymentReportLine(
                DATE, "O-5", "CASH", "FIL-2", "Filter", 1, "Filter",
                new BigDecimal("1000.00"), new BigDecimal("1000.00"),
                new BigDecimal("125.00"), "Fixed Amount (Rs.)", new BigDecimal("125.00"),
                BigDecimal.ZERO, new BigDecimal("400.00"), true
        );

        EndOfDaySummary summary = PaymentReportCalculator.summarize(
                DATE, List.of(percentage, fixed), true);

        assertEquals(new BigDecimal("225.00"), summary.totalDiscounts());
        assertEquals(new BigDecimal("1775.00"), summary.netIncome());
        assertEquals(0, summary.estimatedCostLineCount());
    }

    @Test
    public void separatesNetIncomeByPaymentMethodWithoutRepeatingCharges() {
        EndOfDaySummary summary = PaymentReportCalculator.summarize(
                DATE,
                List.of(
                        line("O-7", "CASH", "BAT-6", "Battery", 1, "1000.00",
                                "0.00", "25.00", "500.00"),
                        line("O-8", "CARD", "FIL-3", "Filter", 1, "700.00",
                                "50.00", "0.00", "300.00")
                ),
                true
        );

        assertEquals(new BigDecimal("1025.00"), summary.paymentMethodBreakdown().get("CASH"));
        assertEquals(new BigDecimal("650.00"), summary.paymentMethodBreakdown().get("CARD"));
        assertEquals(new BigDecimal("1675.00"), summary.netIncome());
    }

    @Test
    public void treatsNullLegacyDiscountFieldsAsNoDiscount() {
        PaymentReportLine legacy = new PaymentReportLine(
                DATE, "O-9", "CASH", "BAT-7", "Battery", 1, "Battery",
                new BigDecimal("750.00"), new BigDecimal("750.00"),
                null, null, null, null, new BigDecimal("500.00"), false
        );

        EndOfDaySummary summary = PaymentReportCalculator.summarize(
                DATE, List.of(legacy), true);

        assertEquals(new BigDecimal("0.00"), summary.totalDiscounts());
        assertEquals(new BigDecimal("750.00"), summary.netIncome());
    }

    @Test
    public void preservesARealLossAfterDiscountsAndCharges() {
        EndOfDaySummary summary = PaymentReportCalculator.summarize(
                DATE,
                List.of(line("O-6", "CASH", "BAT-5", "Battery", 1, "100.00",
                        "10.00", "5.00", "100.00")),
                true
        );

        assertEquals(new BigDecimal("95.00"), summary.netIncome());
        assertEquals(new BigDecimal("100.00"), summary.totalCogs());
        assertEquals(new BigDecimal("-5.00"), summary.profit());
    }

    @Test
    public void dailyMonthlyAndYearlyPaymentTotalsReconcileWithSameFormula() {
        List<PaymentReportLine> lines = List.of(
                lineOn("2026-02-14", "O-10", "CASH", "BAT-10", "Battery", 1,
                        "100.00", "10.00", "5.00", "50.00"),
                lineOn("2026-02-15", "O-11", "CARD", "FIL-10", "Filter", 1,
                        "200.00", "0.00", "10.00", "100.00"),
                lineOn("2026-03-01", "O-12", "CASH", "OIL-10", "Oil", 1000,
                        "1000.00", "100.00", "0.00", "300.00")
        );

        List<PaymentPeriodSummary> daily =
                PaymentReportCalculator.summarizeByPeriod(lines, FinancialPeriod.DAILY);
        List<PaymentPeriodSummary> monthly =
                PaymentReportCalculator.summarizeByPeriod(lines, FinancialPeriod.MONTHLY);
        List<PaymentPeriodSummary> yearly =
                PaymentReportCalculator.summarizeByPeriod(lines, FinancialPeriod.YEARLY);

        assertEquals(3, daily.size());
        assertEquals(new BigDecimal("300.00"), monthly.get(0).grossSales());
        assertEquals(new BigDecimal("10.00"), monthly.get(0).discounts());
        assertEquals(new BigDecimal("15.00"), monthly.get(0).serviceCharges());
        assertEquals(new BigDecimal("305.00"), monthly.get(0).netIncome());
        assertEquals(new BigDecimal("155.00"), monthly.get(0).grossProfit());
        assertEquals(new BigDecimal("1205.00"), yearly.get(0).netIncome());
        assertEquals(new BigDecimal("755.00"), yearly.get(0).grossProfit());
        assertEquals(
                new BigDecimal("45.00"),
                PaymentReportCalculator.profitBetween(
                        lines,
                        LocalDate.of(2026, 2, 14),
                        LocalDate.of(2026, 2, 15)
                )
        );
    }

    @Test
    public void currentPeriodRangeExcludesFutureDatedLines() {
        List<PaymentReportLine> lines = List.of(
                lineOn(DATE.toString(), "O-13", "CASH", "BAT-13", "Battery", 1,
                        "100.00", "10.00", "5.00", "50.00"),
                lineOn(DATE.plusDays(1).toString(), "O-14", "CARD", "FIL-14", "Filter", 1,
                        "1000.00", "0.00", "0.00", "100.00")
        );

        assertEquals(
                new BigDecimal("95.00"),
                PaymentReportCalculator.incomeBetween(lines, DATE, DATE.plusDays(1))
        );
        assertEquals(
                new BigDecimal("45.00"),
                PaymentReportCalculator.profitBetween(lines, DATE, DATE.plusDays(1))
        );
    }

    @Test
    public void onlyExcludesConservativelyFlaggedOrdersWhenRequested() {
        List<PaymentReportLine> lines = List.of(
                line("TEST123", "CASH", "BAT-1", "Battery", 1, "100.00",
                        "0.00", "0.00", "50.00"),
                line("CONTEST123", "CASH", "BAT-2", "Battery", 1, "100.00",
                        "0.00", "0.00", "50.00")
        );

        assertTrue(PaymentReportCalculator.isSuspectedTestOrder("DUMMY_2026"));
        assertFalse(PaymentReportCalculator.isSuspectedTestOrder("CONTEST123"));
        assertEquals(2, PaymentReportCalculator.groupOrders(lines, true).size());
        assertEquals(1, PaymentReportCalculator.groupOrders(lines, false).size());
    }

    @Test(expected = IllegalStateException.class)
    public void rejectsDiscountAmountsGreaterThanTheOriginalLineTotal() {
        PaymentReportCalculator.summarize(
                DATE,
                List.of(line("O-4", "CASH", "BAT-3", "Battery", 1, "100.00",
                        "100.01", "0.00", "50.00")),
                true
        );
    }

    private PaymentReportLine line(
            String orderId,
            String method,
            String code,
            String category,
            int quantity,
            String gross,
            String discount,
            String charge,
            String unitCost
    ) {
        return new PaymentReportLine(
                DATE,
                orderId,
                method,
                code,
                category + " item",
                quantity,
                category,
                new BigDecimal("1000.00"),
                new BigDecimal(gross),
                new BigDecimal(discount),
                null,
                null,
                new BigDecimal(charge),
                new BigDecimal(unitCost),
                false
        );
    }

    private PaymentReportLine lineOn(
            String date,
            String orderId,
            String method,
            String code,
            String category,
            int quantity,
            String gross,
            String discount,
            String charge,
            String unitCost
    ) {
        PaymentReportLine line = line(
                orderId, method, code, category, quantity, gross, discount, charge, unitCost
        );
        return new PaymentReportLine(
                LocalDate.parse(date),
                line.orderId(),
                line.paymentMethod(),
                line.code(),
                line.description(),
                line.quantity(),
                line.category(),
                line.unitPrice(),
                line.grossTotal(),
                line.discount(),
                line.discountType(),
                line.discountValue(),
                line.serviceCharge(),
                line.unitCost(),
                line.costSnapshotAvailable()
        );
    }
}
