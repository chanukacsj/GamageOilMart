package lk.ijse.AutoCareCenter.Util;

import lk.ijse.AutoCareCenter.model.LoanPaymentDTO;

import java.math.BigDecimal;
import java.util.Objects;

public final class LoanPaymentCalculator {
    private LoanPaymentCalculator() {
    }

    public static BigDecimal remainingAfterPayment(BigDecimal remaining, BigDecimal payment) {
        BigDecimal balance = FinancialMath.money(Objects.requireNonNull(remaining, "remaining"));
        BigDecimal amount = FinancialMath.money(Objects.requireNonNull(payment, "payment"));
        if (balance.signum() < 0 || amount.signum() <= 0 || amount.compareTo(balance) > 0) {
            throw new IllegalArgumentException("Payment must be positive and cannot exceed the remaining balance");
        }
        return FinancialMath.money(balance.subtract(amount));
    }

    public static boolean isSameRequest(LoanPaymentDTO existing, LoanPaymentDTO requested) {
        return existing != null
                && requested != null
                && Objects.equals(existing.getPaymentId(), requested.getPaymentId())
                && Objects.equals(existing.getLoanId(), requested.getLoanId())
                && FinancialMath.money(FinancialMath.decimal(existing.getAmount()))
                        .compareTo(FinancialMath.money(FinancialMath.decimal(requested.getAmount()))) == 0
                && Objects.equals(existing.getDate(), requested.getDate())
                && Objects.equals(existing.getOrderId(), requested.getOrderId())
                && Objects.equals(existing.getCustomerName(), requested.getCustomerName())
                && Objects.equals(existing.getCustomerPhone(), requested.getCustomerPhone())
                && normalizeMethod(existing.getPaymentMethod()).equals(normalizeMethod(requested.getPaymentMethod()));
    }

    private static String normalizeMethod(String method) {
        return method == null ? "" : method.trim().toUpperCase(java.util.Locale.ROOT);
    }
}
