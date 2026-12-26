package lk.ijse.AutoCareCenter.Util;

import lk.ijse.AutoCareCenter.model.ReceiptItemDTO;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

public final class ReceiptHtmlRenderer {
    private static final String HTML_TEMPLATE = readResource("/receipts/receipt.html");
    private static final String RECEIPT_CSS = readResource("/receipts/receipt.css");

    private ReceiptHtmlRenderer() {
    }

    public static String render(ReceiptData receipt) {
        Objects.requireNonNull(receipt, "receipt");
        String customerName = receipt.customerName() == null
                || receipt.customerName().isBlank()
                ? "Guest Customer"
                : receipt.customerName();
        String itemRows = receipt.items().stream()
                .map(ReceiptHtmlRenderer::renderItem)
                .collect(Collectors.joining());

        return HTML_TEMPLATE
                .replace("{{RECEIPT_CSS}}", RECEIPT_CSS)
                .replace("{{ORDER_ID}}", escape(orEmpty(receipt.orderId())))
                .replace("{{CUSTOMER_NAME}}", escape(customerName))
                .replace("{{ITEM_ROWS}}", itemRows)
                .replace("{{SERVICE_CHARGE}}", formatMoney(receipt.serviceCharge()))
                .replace("{{DISCOUNT}}", formatMoney(receipt.discount()))
                .replace("{{NET_TOTAL}}", formatMoney(receipt.netTotal()))
                .replace("{{LOAN_BALANCE}}", formatMoney(receipt.loanBalance()));
    }

    static String formatQuantity(Integer quantity, String category) {
        if (quantity == null) {
            return "";
        }
        if ("OIL".equalsIgnoreCase(category == null ? "" : category.trim())) {
            if (quantity >= 1000) {
                DecimalFormat format = new DecimalFormat(
                        "0.###",
                        DecimalFormatSymbols.getInstance(Locale.US)
                );
                return format.format(quantity / 1000.0) + " L";
            }
            return quantity + " ML";
        }
        return quantity + " PCS";
    }

    private static String renderItem(ReceiptItemDTO item) {
        BigDecimal discountAmount = zeroIfNull(item.discountAmount());
        String rows = new StringBuilder()
                .append("<tr class=\"item-description\"><td colspan=\"4\">")
                .append(escape(orEmpty(item.description())))
                .append("</td></tr>")
                .append("<tr class=\"item-values\"><td></td><td class=\"quantity\">")
                .append(escape(formatQuantity(item.quantity(), item.category())))
                .append("</td><td class=\"money\">")
                .append(formatMoney(item.unitPrice()))
                .append("</td><td class=\"money\">")
                .append(formatMoney(item.originalTotal()))
                .append("</td></tr>")
                .toString();

        if (discountAmount.signum() <= 0) {
            return rows;
        }

        String discountLabel = "Discount (" + discountDescription(item, discountAmount) + ")";
        BigDecimal finalAmount = zeroIfNull(item.originalTotal()).subtract(discountAmount);
        return rows
                + detailRow(discountLabel, "-" + formatMoney(discountAmount))
                + detailRow("Final Amount", formatMoney(finalAmount));
    }

    private static String detailRow(String label, String amount) {
        return "<tr class=\"item-detail\"><td colspan=\"3\">"
                + escape(label)
                + "</td><td class=\"money\">"
                + amount
                + "</td></tr>";
    }

    private static String discountDescription(ReceiptItemDTO item, BigDecimal discountAmount) {
        if ("Percentage (%)".equals(item.discountType())) {
            return item.discountValue() == null
                    ? "Percentage"
                    : formatPercentage(item.discountValue()) + "%";
        }
        if ("Fixed Amount (Rs.)".equals(item.discountType())) {
            BigDecimal fixedValue = item.discountValue() == null
                    ? discountAmount
                    : item.discountValue();
            return "Fixed Rs. " + formatMoney(fixedValue);
        }
        return "Legacy";
    }

    private static String formatPercentage(BigDecimal value) {
        DecimalFormat format = new DecimalFormat(
                "0.##",
                DecimalFormatSymbols.getInstance(Locale.US)
        );
        return format.format(value);
    }

    private static String formatMoney(BigDecimal value) {
        NumberFormat format = NumberFormat.getNumberInstance(Locale.US);
        format.setGroupingUsed(true);
        format.setMinimumFractionDigits(2);
        format.setMaximumFractionDigits(2);
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format.format(zeroIfNull(value).setScale(2, RoundingMode.HALF_UP));
    }

    private static BigDecimal zeroIfNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static String escape(String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private static String orEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String readResource(String path) {
        try (InputStream stream = ReceiptHtmlRenderer.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IllegalStateException("Receipt resource not found: " + path);
            }
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to read receipt resource: " + path, e);
        }
    }
}
