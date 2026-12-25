package lk.ijse.AutoCareCenter.Util;

import lk.ijse.AutoCareCenter.model.report.FinancialSummary;
import lk.ijse.AutoCareCenter.model.report.LoanFinancialActivity;
import lk.ijse.AutoCareCenter.model.report.PaymentReportLine;
import org.junit.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class FinancialSummaryCalculatorTest {

    @Test
    public void summarizesIncomeProfitAndLoansInSeparateDateRanges() {
        LocalDate today = LocalDate.of(2026, 12, 24);
        List<PaymentReportLine> payments = List.of(
                payment(today, "100.00", "10.00", "5.00", "30.00"),
                payment(today.minusDays(2), "200.00", "0.00", "0.00", "50.00"),
                payment(today.minusYears(1), "80.00", "0.00", "0.00", "20.00"),
                payment(today.plusDays(1), "900.00", "0.00", "0.00", "100.00")
        );
        List<LoanFinancialActivity> loans = List.of(
                loan(today, LoanFinancialActivity.Type.SALE, "500.00"),
                loan(today, LoanFinancialActivity.Type.DOWN_PAYMENT, "100.00"),
                loan(today, LoanFinancialActivity.Type.INSTALLMENT_COLLECTION, "30.00"),
                loan(today.minusDays(2), LoanFinancialActivity.Type.SALE, "700.00"),
                loan(today.minusDays(2), LoanFinancialActivity.Type.INSTALLMENT_COLLECTION, "50.00"),
                loan(today.plusDays(1), LoanFinancialActivity.Type.SALE, "2000.00")
        );

        FinancialSummary summary = FinancialSummaryCalculator.summarize(payments, loans, today);

        assertMoney("95.00", summary.dailyNetIncome());
        assertMoney("295.00", summary.monthlyNetIncome());
        assertMoney("295.00", summary.yearlyNetIncome());
        assertMoney("65.00", summary.dailyGrossProfit());
        assertMoney("215.00", summary.monthlyGrossProfit());
        assertMoney("215.00", summary.yearlyGrossProfit());
        assertMoney("500.00", summary.dailyLoans().loanSales());
        assertMoney("1200.00", summary.monthlyLoans().loanSales());
        assertMoney("1200.00", summary.yearlyLoans().loanSales());
        assertMoney("130.00", summary.dailyLoans().totalCollections());
        assertMoney("180.00", summary.monthlyLoans().totalCollections());
        assertMoney("180.00", summary.yearlyLoans().totalCollections());
    }

    private static PaymentReportLine payment(
            LocalDate date,
            String gross,
            String discount,
            String charge,
            String cost
    ) {
        return new PaymentReportLine(
                date,
                "O-" + date,
                "CASH",
                "ITEM",
                "Item",
                1,
                "PCS",
                new BigDecimal(gross),
                new BigDecimal(gross),
                new BigDecimal(discount),
                null,
                null,
                new BigDecimal(charge),
                new BigDecimal(cost),
                true
        );
    }

    private static LoanFinancialActivity loan(
            LocalDate date,
            LoanFinancialActivity.Type type,
            String amount
    ) {
        return new LoanFinancialActivity(date, type, new BigDecimal(amount));
    }

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(
                "Expected " + expected + " but was " + actual,
                0,
                new BigDecimal(expected).compareTo(actual)
        );
    }
}
