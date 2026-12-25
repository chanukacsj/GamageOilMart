package lk.ijse.AutoCareCenter.Util;

import lk.ijse.AutoCareCenter.model.report.EndOfDaySummary;
import lk.ijse.AutoCareCenter.model.report.FinancialPeriod;
import lk.ijse.AutoCareCenter.model.report.PaymentOrderSummary;
import lk.ijse.AutoCareCenter.model.report.PaymentPeriodSummary;
import lk.ijse.AutoCareCenter.model.report.PaymentReportLine;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.regex.Pattern;

public final class PaymentReportCalculator {
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private static final Pattern SUSPECTED_ORDER_ID =
            Pattern.compile("^(?:TEST|DUMMY)(?:$|[-_ ]|\\d)", Pattern.CASE_INSENSITIVE);

    private PaymentReportCalculator() {
    }

    public static BigDecimal money(BigDecimal amount) {
        return FinancialMath.money(amount);
    }

    public static boolean isSuspectedTestOrder(String orderId) {
        return orderId != null && SUSPECTED_ORDER_ID.matcher(orderId.trim()).find();
    }

    public static List<PaymentOrderSummary> groupOrders(
            List<PaymentReportLine> lines,
            boolean includeSuspectedTestRecords
    ) {
        Map<String, List<PaymentReportLine>> grouped = new LinkedHashMap<>();
        for (PaymentReportLine line : lines) {
            grouped.computeIfAbsent(line.orderId(), ignored -> new ArrayList<>()).add(line);
        }

        List<PaymentOrderSummary> orders = new ArrayList<>();
        for (Map.Entry<String, List<PaymentReportLine>> entry : grouped.entrySet()) {
            String orderId = entry.getKey();
            boolean suspected = isSuspectedTestOrder(orderId);
            if (suspected && !includeSuspectedTestRecords) {
                continue;
            }

            List<PaymentReportLine> orderLines = entry.getValue();
            BigDecimal subtotal = ZERO;
            BigDecimal discount = ZERO;
            BigDecimal serviceCharge = ZERO;
            for (PaymentReportLine line : orderLines) {
                validateLine(line);
                subtotal = subtotal.add(money(line.grossTotal()));
                discount = discount.add(money(valueOrZero(line.discount())));
                serviceCharge = serviceCharge.max(money(valueOrZero(line.serviceCharge())));
            }

            List<String> methods = orderLines.stream()
                    .map(PaymentReportCalculator::normalizedPaymentMethod)
                    .distinct()
                    .toList();
            String paymentMethod = methods.size() == 1 ? methods.get(0) : "Mixed";
            BigDecimal netTotal = money(subtotal.subtract(discount).add(serviceCharge));
            orders.add(new PaymentOrderSummary(
                    orderId,
                    orderLines.get(0).date(),
                    paymentMethod,
                    orderLines.size(),
                    money(subtotal),
                    money(discount),
                    money(serviceCharge),
                    netTotal,
                    suspected,
                    List.copyOf(orderLines)
            ));
        }
        return List.copyOf(orders);
    }

    public static EndOfDaySummary summarize(
            LocalDate date,
            List<PaymentReportLine> lines,
            boolean includeSuspectedTestRecords
    ) {
        List<PaymentOrderSummary> orders = groupOrders(lines, includeSuspectedTestRecords);
        BigDecimal grossCharges = ZERO;
        BigDecimal discounts = ZERO;
        BigDecimal serviceCharges = ZERO;
        BigDecimal cogs = ZERO;
        int estimatedCostLineCount = 0;
        Map<String, BigDecimal> paymentBreakdown = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (PaymentOrderSummary order : orders) {
            grossCharges = grossCharges.add(order.subtotal());
            discounts = discounts.add(order.discount());
            serviceCharges = serviceCharges.add(order.serviceCharge());

            PaymentReportLine chargeLine = order.items().stream()
                    .filter(line -> valueOrZero(line.serviceCharge()).compareTo(BigDecimal.ZERO) > 0)
                    .max(Comparator.comparing(line -> valueOrZero(line.serviceCharge())))
                    .orElse(order.items().get(0));
            String chargeMethod = normalizedPaymentMethod(chargeLine);

            for (PaymentReportLine line : order.items()) {
                cogs = cogs.add(calculateLineCogs(line));
                if (!line.costSnapshotAvailable()) {
                    estimatedCostLineCount++;
                }
                BigDecimal netLine = money(
                        money(line.grossTotal()).subtract(money(valueOrZero(line.discount())))
                );
                String method = normalizedPaymentMethod(line);
                paymentBreakdown.merge(method, netLine, BigDecimal::add);
            }
            paymentBreakdown.merge(chargeMethod, order.serviceCharge(), BigDecimal::add);
        }

        BigDecimal netIncome = money(grossCharges.subtract(discounts).add(serviceCharges));
        BigDecimal roundedCogs = money(cogs);
        Map<String, BigDecimal> roundedBreakdown = new LinkedHashMap<>();
        paymentBreakdown.forEach((method, amount) -> roundedBreakdown.put(method, money(amount)));

        return new EndOfDaySummary(
                date,
                orders.size(),
                money(grossCharges),
                money(discounts),
                money(serviceCharges),
                netIncome,
                roundedCogs,
                money(netIncome.subtract(roundedCogs)),
                estimatedCostLineCount,
                BigDecimal.ZERO.setScale(2),
                BigDecimal.ZERO.setScale(2),
                Map.copyOf(roundedBreakdown),
                Map.of()
        );
    }

    public static List<PaymentPeriodSummary> summarizeByPeriod(
            List<PaymentReportLine> lines,
            FinancialPeriod period
    ) {
        Objects.requireNonNull(period, "period");
        Map<LocalDate, PeriodAccumulator> totals = new TreeMap<>();
        for (PaymentOrderSummary order : groupOrders(lines, true)) {
            LocalDate periodStart = period.start(order.date());
            PeriodAccumulator accumulator = totals.computeIfAbsent(
                    periodStart,
                    ignored -> new PeriodAccumulator()
            );
            accumulator.grossSales = accumulator.grossSales.add(order.subtotal());
            accumulator.discounts = accumulator.discounts.add(order.discount());
            accumulator.serviceCharges = accumulator.serviceCharges.add(order.serviceCharge());
            accumulator.netIncome = accumulator.netIncome.add(order.netTotal());

            for (PaymentReportLine line : order.items()) {
                accumulator.totalCogs = accumulator.totalCogs.add(calculateLineCogs(line));
                if (!line.costSnapshotAvailable()) {
                    accumulator.estimatedCostLineCount++;
                }
            }
        }

        List<PaymentPeriodSummary> summaries = new ArrayList<>();
        totals.forEach((start, accumulator) -> {
            BigDecimal netIncome = money(accumulator.netIncome);
            BigDecimal cogs = money(accumulator.totalCogs);
            summaries.add(new PaymentPeriodSummary(
                    start,
                    money(accumulator.grossSales),
                    money(accumulator.discounts),
                    money(accumulator.serviceCharges),
                    netIncome,
                    cogs,
                    money(netIncome.subtract(cogs)),
                    accumulator.estimatedCostLineCount
            ));
        });
        return List.copyOf(summaries);
    }

    public static BigDecimal profitBetween(
            List<PaymentReportLine> lines,
            LocalDate startInclusive,
            LocalDate endExclusive
    ) {
        return summarize(startInclusive, linesBetween(lines, startInclusive, endExclusive), true).profit();
    }

    public static BigDecimal incomeBetween(
            List<PaymentReportLine> lines,
            LocalDate startInclusive,
            LocalDate endExclusive
    ) {
        return groupOrders(linesBetween(lines, startInclusive, endExclusive), true).stream()
                .map(PaymentOrderSummary::netTotal)
                .reduce(ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal calculateLineCogs(PaymentReportLine line) {
        if (line.unitCost() == null) {
            throw new IllegalStateException(
                    "Cannot calculate COGS: cost is unavailable for item " + line.code()
            );
        }
        return FinancialMath.inventoryValue(line.unitCost(), line.quantity(), line.category());
    }

    private static void validateLine(PaymentReportLine line) {
        Objects.requireNonNull(line.date(), "Payment date is missing for order " + line.orderId());
        Objects.requireNonNull(line.grossTotal(), "Gross total is missing for order " + line.orderId());
        BigDecimal gross = money(line.grossTotal());
        BigDecimal discount = money(valueOrZero(line.discount()));
        if (discount.signum() < 0 || discount.compareTo(gross) > 0) {
            throw new IllegalStateException(
                    "Invalid discount amount for order " + line.orderId() + ", item " + line.code()
            );
        }

        if (valueOrZero(line.serviceCharge()).signum() < 0) {
            throw new IllegalStateException("Negative service charge for order " + line.orderId());
        }
    }

    private static List<PaymentReportLine> linesBetween(
            List<PaymentReportLine> lines,
            LocalDate startInclusive,
            LocalDate endExclusive
    ) {
        return lines.stream()
                .filter(line -> !line.date().isBefore(startInclusive) && line.date().isBefore(endExclusive))
                .toList();
    }

    private static String normalizedPaymentMethod(PaymentReportLine line) {
        return normalizedPaymentMethod(line.paymentMethod());
    }

    private static String normalizedPaymentMethod(String method) {
        if (method == null || method.isBlank()) {
            return "Other";
        }
        return method.trim().toUpperCase(Locale.ROOT);
    }

    private static BigDecimal valueOrZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static final class PeriodAccumulator {
        private BigDecimal grossSales = BigDecimal.ZERO;
        private BigDecimal discounts = BigDecimal.ZERO;
        private BigDecimal serviceCharges = BigDecimal.ZERO;
        private BigDecimal netIncome = BigDecimal.ZERO;
        private BigDecimal totalCogs = BigDecimal.ZERO;
        private int estimatedCostLineCount;
    }
}
