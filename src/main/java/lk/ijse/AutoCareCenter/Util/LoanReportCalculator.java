package lk.ijse.AutoCareCenter.Util;

import lk.ijse.AutoCareCenter.model.report.FinancialPeriod;
import lk.ijse.AutoCareCenter.model.report.LoanFinancialActivity;
import lk.ijse.AutoCareCenter.model.report.LoanCollectionRecord;
import lk.ijse.AutoCareCenter.model.report.LoanPeriodSummary;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public final class LoanReportCalculator {
    private LoanReportCalculator() {
    }

    public static LoanPeriodSummary summarize(
            LocalDate date,
            List<LoanFinancialActivity> activities
    ) {
        Objects.requireNonNull(date, "date");
        BigDecimal sales = BigDecimal.ZERO;
        BigDecimal downPayments = BigDecimal.ZERO;
        BigDecimal installmentCollections = BigDecimal.ZERO;

        for (LoanFinancialActivity activity : activities) {
            validate(activity);
            if (!date.equals(activity.date())) {
                continue;
            }
            switch (activity.type()) {
                case SALE:
                    sales = sales.add(FinancialMath.money(activity.amount()));
                    break;
                case DOWN_PAYMENT:
                    downPayments = downPayments.add(FinancialMath.money(activity.amount()));
                    break;
                case INSTALLMENT_COLLECTION:
                    installmentCollections = installmentCollections.add(FinancialMath.money(activity.amount()));
                    break;
                default:
                    throw new IllegalStateException("Unsupported loan activity type: " + activity.type());
            }
        }

        return new LoanPeriodSummary(
                FinancialPeriod.DAILY.start(date),
                FinancialMath.money(sales),
                FinancialMath.money(downPayments),
                FinancialMath.money(installmentCollections)
        );
    }

    public static BigDecimal initialDownPayment(
            BigDecimal loanTotal,
            BigDecimal cumulativePaid,
            BigDecimal recordedInstallments
    ) {
        BigDecimal total = FinancialMath.money(Objects.requireNonNull(loanTotal, "loanTotal"));
        BigDecimal paid = FinancialMath.money(Objects.requireNonNull(cumulativePaid, "cumulativePaid"));
        BigDecimal installments = FinancialMath.money(
                Objects.requireNonNull(recordedInstallments, "recordedInstallments")
        );
        if (total.signum() < 0 || paid.signum() < 0 || installments.signum() < 0
                || paid.compareTo(total) > 0) {
            throw new IllegalStateException("Loan payment totals are outside the valid range");
        }
        BigDecimal initialPayment = FinancialMath.money(paid.subtract(installments));
        if (initialPayment.signum() < 0 || initialPayment.compareTo(total) > 0) {
            throw new IllegalStateException(
                    "Recorded installments are inconsistent with the loan's paid amount"
            );
        }
        return initialPayment;
    }

    public static Map<String, BigDecimal> collectionMethodBreakdown(
            List<LoanCollectionRecord> collections
    ) {
        Map<String, BigDecimal> totals = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (LoanCollectionRecord collection : collections) {
            Objects.requireNonNull(collection, "collection");
            Objects.requireNonNull(collection.amount(), "collection amount");
            if (FinancialMath.money(collection.amount()).signum() < 0) {
                throw new IllegalStateException("Loan collection amount cannot be negative");
            }
            String method = collection.paymentMethod() == null || collection.paymentMethod().isBlank()
                    ? "UNKNOWN"
                    : collection.paymentMethod().trim().toUpperCase(java.util.Locale.ROOT);
            totals.merge(method, collection.amount(), BigDecimal::add);
        }
        Map<String, BigDecimal> roundedTotals = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        totals.forEach((method, amount) -> roundedTotals.put(method, FinancialMath.money(amount)));
        return Map.copyOf(roundedTotals);
    }

    public static LoanPeriodSummary summarizeBetween(
            List<LoanFinancialActivity> activities,
            LocalDate startInclusive,
            LocalDate endExclusive
    ) {
        Objects.requireNonNull(startInclusive, "startInclusive");
        Objects.requireNonNull(endExclusive, "endExclusive");
        if (!startInclusive.isBefore(endExclusive)) {
            throw new IllegalArgumentException("A valid half-open loan report date range is required");
        }

        BigDecimal sales = BigDecimal.ZERO;
        BigDecimal downPayments = BigDecimal.ZERO;
        BigDecimal installmentCollections = BigDecimal.ZERO;
        for (LoanFinancialActivity activity : activities) {
            validate(activity);
            if (activity.date().isBefore(startInclusive) || !activity.date().isBefore(endExclusive)) {
                continue;
            }
            switch (activity.type()) {
                case SALE:
                    sales = sales.add(FinancialMath.money(activity.amount()));
                    break;
                case DOWN_PAYMENT:
                    downPayments = downPayments.add(FinancialMath.money(activity.amount()));
                    break;
                case INSTALLMENT_COLLECTION:
                    installmentCollections =
                            installmentCollections.add(FinancialMath.money(activity.amount()));
                    break;
                default:
                    throw new IllegalStateException("Unsupported loan activity type: " + activity.type());
            }
        }

        return new LoanPeriodSummary(
                startInclusive,
                FinancialMath.money(sales),
                FinancialMath.money(downPayments),
                FinancialMath.money(installmentCollections)
        );
    }

    public static List<LoanPeriodSummary> summarizeByPeriod(
            List<LoanFinancialActivity> activities,
            FinancialPeriod period
    ) {
        Objects.requireNonNull(period, "period");
        Map<LocalDate, LoanAccumulator> totals = new TreeMap<>();
        for (LoanFinancialActivity activity : activities) {
            validate(activity);
            LocalDate periodStart = period.start(activity.date());
            LoanAccumulator accumulator = totals.computeIfAbsent(
                    periodStart,
                    ignored -> new LoanAccumulator()
            );
            switch (activity.type()) {
                case SALE:
                    accumulator.sales = accumulator.sales.add(FinancialMath.money(activity.amount()));
                    break;
                case DOWN_PAYMENT:
                    accumulator.downPayments = accumulator.downPayments.add(FinancialMath.money(activity.amount()));
                    break;
                case INSTALLMENT_COLLECTION:
                    accumulator.installmentCollections =
                            accumulator.installmentCollections.add(FinancialMath.money(activity.amount()));
                    break;
                default:
                    throw new IllegalStateException("Unsupported loan activity type: " + activity.type());
            }
        }

        List<LoanPeriodSummary> summaries = new ArrayList<>();
        totals.forEach((start, accumulator) -> summaries.add(new LoanPeriodSummary(
                start,
                FinancialMath.money(accumulator.sales),
                FinancialMath.money(accumulator.downPayments),
                FinancialMath.money(accumulator.installmentCollections)
        )));
        return List.copyOf(summaries);
    }

    private static void validate(LoanFinancialActivity activity) {
        Objects.requireNonNull(activity, "activity");
        Objects.requireNonNull(activity.date(), "Loan activity date is required");
        Objects.requireNonNull(activity.type(), "Loan activity type is required");
        Objects.requireNonNull(activity.amount(), "Loan activity amount is required");
        if (FinancialMath.money(activity.amount()).signum() < 0) {
            throw new IllegalStateException("Loan activity amount cannot be negative");
        }
    }

    private static final class LoanAccumulator {
        private BigDecimal sales = BigDecimal.ZERO;
        private BigDecimal downPayments = BigDecimal.ZERO;
        private BigDecimal installmentCollections = BigDecimal.ZERO;
    }
}
