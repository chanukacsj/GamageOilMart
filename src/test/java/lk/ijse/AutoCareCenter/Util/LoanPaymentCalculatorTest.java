package lk.ijse.AutoCareCenter.Util;

import lk.ijse.AutoCareCenter.model.LoanPaymentDTO;
import org.junit.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LoanPaymentCalculatorTest {
    @Test
    public void supportsPartialAndFullPaymentsWithoutNegativeBalance() {
        BigDecimal remaining = LoanPaymentCalculator.remainingAfterPayment(
                new BigDecimal("1000.00"),
                new BigDecimal("250.00")
        );
        assertEquals(new BigDecimal("750.00"), remaining);

        remaining = LoanPaymentCalculator.remainingAfterPayment(
                remaining,
                new BigDecimal("750.00")
        );
        assertEquals(new BigDecimal("0.00"), remaining);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsPaymentGreaterThanRemainingBalance() {
        LoanPaymentCalculator.remainingAfterPayment(
                new BigDecimal("100.00"),
                new BigDecimal("100.01")
        );
    }

    @Test
    public void recognizesAnExactRetryButNotADifferentPaymentAsTheSameRequest() {
        LoanPaymentDTO recorded = payment("LP-1", 125.00);
        assertTrue(LoanPaymentCalculator.isSameRequest(recorded, payment("LP-1", 125.00)));
        assertFalse(LoanPaymentCalculator.isSameRequest(recorded, payment("LP-1", 100.00)));
        assertFalse(LoanPaymentCalculator.isSameRequest(recorded, payment("LP-2", 125.00)));
    }

    private LoanPaymentDTO payment(String id, double amount) {
        return new LoanPaymentDTO(
                id,
                "L1",
                amount,
                LocalDate.of(2026, 12, 23),
                "O1",
                "Customer",
                "0770000000",
                "CASH"
        );
    }
}
