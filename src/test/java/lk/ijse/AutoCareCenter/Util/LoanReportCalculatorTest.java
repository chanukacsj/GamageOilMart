package lk.ijse.AutoCareCenter.Util;

import lk.ijse.AutoCareCenter.model.report.FinancialPeriod;
import lk.ijse.AutoCareCenter.model.report.LoanFinancialActivity;
import lk.ijse.AutoCareCenter.model.report.LoanCollectionRecord;
import lk.ijse.AutoCareCenter.model.report.LoanPeriodSummary;
import org.junit.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class LoanReportCalculatorTest {
    @Test
    public void derivesInitialDownPaymentWithoutCountingInstallmentsAsNewSales() {
        assertEquals(
                new BigDecimal("150.00"),
                LoanReportCalculator.initialDownPayment(
                        new BigDecimal("1000.00"),
                        new BigDecimal("500.00"),
                        new BigDecimal("350.00")
                )
        );
    }

    @Test(expected = IllegalStateException.class)
    public void rejectsInstallmentTotalsGreaterThanCumulativePaid() {
        LoanReportCalculator.initialDownPayment(
                new BigDecimal("100.00"),
                new BigDecimal("100.00"),
                new BigDecimal("100.01")
        );
    }

    @Test
    public void reportsLoanSalesAndCollectionsSeparatelyByPeriod() {
        List<LoanFinancialActivity> activity = List.of(
                activity("2026-02-14", LoanFinancialActivity.Type.SALE, "2000.00"),
                activity("2026-02-14", LoanFinancialActivity.Type.DOWN_PAYMENT, "200.00"),
                activity("2026-02-20", LoanFinancialActivity.Type.INSTALLMENT_COLLECTION, "100.00"),
                activity("2026-03-02", LoanFinancialActivity.Type.INSTALLMENT_COLLECTION, "50.00")
        );

        List<LoanPeriodSummary> monthly =
                LoanReportCalculator.summarizeByPeriod(activity, FinancialPeriod.MONTHLY);

        assertEquals(new BigDecimal("2000.00"), monthly.get(0).loanSales());
        assertEquals(new BigDecimal("200.00"), monthly.get(0).downPayments());
        assertEquals(new BigDecimal("100.00"), monthly.get(0).installmentCollections());
        assertEquals(new BigDecimal("300.00"), monthly.get(0).totalCollections());
        assertEquals(new BigDecimal("0.00"), monthly.get(1).loanSales());
        assertEquals(new BigDecimal("50.00"), monthly.get(1).installmentCollections());
    }

    @Test
    public void selectedDateIncludesOnlySalesAndReceiptsOnThatDate() {
        List<LoanFinancialActivity> activity = List.of(
                activity("2026-02-14", LoanFinancialActivity.Type.SALE, "1000.00"),
                activity("2026-02-14", LoanFinancialActivity.Type.DOWN_PAYMENT, "100.00"),
                activity("2026-02-15", LoanFinancialActivity.Type.INSTALLMENT_COLLECTION, "50.00")
        );

        LoanPeriodSummary summary = LoanReportCalculator.summarize(
                LocalDate.of(2026, 2, 15),
                activity
        );

        assertEquals(new BigDecimal("0.00"), summary.loanSales());
        assertEquals(new BigDecimal("0.00"), summary.downPayments());
        assertEquals(new BigDecimal("50.00"), summary.installmentCollections());
    }

    @Test
    public void aggregatesRecordedLoanCollectionsByPaymentMethodSeparately() {
        Map<String, BigDecimal> totals = LoanReportCalculator.collectionMethodBreakdown(List.of(
                collection("LP-1", "CASH", "125.00"),
                collection("LP-2", "CASH", "75.00"),
                collection("LP-3", "CARD", "50.00")
        ));

        assertEquals(new BigDecimal("200.00"), totals.get("CASH"));
        assertEquals(new BigDecimal("50.00"), totals.get("CARD"));
    }

    private LoanFinancialActivity activity(
            String date,
            LoanFinancialActivity.Type type,
            String amount
    ) {
        return new LoanFinancialActivity(
                LocalDate.parse(date),
                type,
                new BigDecimal(amount)
        );
    }

    private LoanCollectionRecord collection(String id, String method, String amount) {
        return new LoanCollectionRecord(
                id,
                "L1",
                "O1",
                "Customer",
                "0770000000",
                LocalDate.of(2026, 2, 14),
                method,
                new BigDecimal(amount)
        );
    }
}
