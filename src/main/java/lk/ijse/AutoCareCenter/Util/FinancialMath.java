package lk.ijse.AutoCareCenter.Util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Objects;

public final class FinancialMath {
    private static final BigDecimal ONE_THOUSAND = new BigDecimal("1000");

    private FinancialMath() {
    }

    public static BigDecimal money(BigDecimal amount) {
        return Objects.requireNonNull(amount, "amount").setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal decimal(double amount) {
        if (!Double.isFinite(amount)) {
            throw new IllegalArgumentException("Amount must be finite");
        }
        return BigDecimal.valueOf(amount);
    }

    public static int baseQuantity(String quantityText, String unit) {
        if (quantityText == null || quantityText.trim().isEmpty()) {
            throw new IllegalArgumentException("Quantity is required");
        }

        BigDecimal quantity;
        try {
            quantity = new BigDecimal(quantityText.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Quantity must be numeric", e);
        }
        if (quantity.signum() <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }

        String normalizedUnit = unit == null ? "" : unit.trim().toUpperCase(Locale.ROOT);
        BigDecimal baseQuantity;
        switch (normalizedUnit) {
            case "PCS":
            case "ML":
                baseQuantity = quantity;
                break;
            case "L":
                baseQuantity = quantity.multiply(ONE_THOUSAND);
                break;
            default:
                throw new IllegalArgumentException("Unsupported quantity unit: " + unit);
        }

        try {
            return baseQuantity.intValueExact();
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(
                    "Quantity must convert to a whole PCS or mL value within the supported range",
                    e
            );
        }
    }

    public static BigDecimal itemGrossTotal(int baseQuantity, BigDecimal unitPrice, boolean oil) {
        if (baseQuantity < 0) {
            throw new IllegalArgumentException("Quantity cannot be negative");
        }
        if (unitPrice == null || unitPrice.signum() < 0) {
            throw new IllegalArgumentException("Unit price cannot be negative or missing");
        }
        BigDecimal quantity = BigDecimal.valueOf(baseQuantity);
        if (oil) {
            quantity = quantity.divide(ONE_THOUSAND);
        }
        return money(Objects.requireNonNull(unitPrice, "unitPrice").multiply(quantity));
    }

    public static BigDecimal inventoryValue(
            BigDecimal unitCost,
            int quantity,
            String category
    ) {
        if (quantity < 0) {
            throw new IllegalArgumentException("Inventory quantity cannot be negative");
        }
        BigDecimal cost = Objects.requireNonNull(unitCost, "unitCost");
        if (cost.signum() < 0) {
            throw new IllegalArgumentException("Unit cost cannot be negative");
        }
        BigDecimal costQuantity = BigDecimal.valueOf(quantity);
        if (isOilCategory(category)) {
            costQuantity = costQuantity.divide(ONE_THOUSAND);
        }
        return cost.multiply(costQuantity);
    }

    public static boolean isOilCategory(String category) {
        return "oil".equalsIgnoreCase(category == null ? "" : category.trim());
    }
}
