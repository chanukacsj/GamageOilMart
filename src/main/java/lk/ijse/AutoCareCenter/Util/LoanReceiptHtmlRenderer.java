
package lk.ijse.AutoCareCenter.Util;

import lk.ijse.AutoCareCenter.model.LoanReceiptData;
import lk.ijse.AutoCareCenter.model.LoanReceiptItemData;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class LoanReceiptHtmlRenderer {

    private static final String HTML_PATH =
            "/receipts/loan-receipt.html";

    private static final String CSS_PATH =
            "/receipts/loan-receipt.css";

    private static final DecimalFormat MONEY_FORMAT =
            new DecimalFormat("#,##0.00");

    public static String render(LoanReceiptData receipt) {

        Objects.requireNonNull(receipt, "Loan receipt cannot be null");

        String html = readResource(HTML_PATH);
        String css = readResource(CSS_PATH);

        String itemRows = renderItems(receipt.items());

        html = html.replace("{{RECEIPT_CSS}}", css);
        html = html.replace("{{LOAN_ID}}", escapeHtml(receipt.loanId()));
        html = html.replace("{{ORDER_ID}}", escapeHtml(receipt.orderId()));
        html = html.replace("{{CUSTOMER_NAME}}", escapeHtml(receipt.customerName()));
        html = html.replace("{{DATE}}", escapeHtml(receipt.printedAt()));

        html = html.replace("{{ITEM_ROWS}}", itemRows);

        html = html.replace("{{SERVICE_CHARGE}}", money(receipt.serviceCharge()));
        html = html.replace("{{DISCOUNT}}", money(receipt.discount()));
        html = html.replace("{{NET_TOTAL}}", money(receipt.netTotal()));
        html = html.replace("{{DOWN_PAYMENT}}", money(receipt.downPayment()));
        html = html.replace("{{LOAN_BALANCE}}", money(receipt.loanBalance()));

        return html;
    }

    private static String renderItems(List<LoanReceiptItemData> items) {

        if (items == null || items.isEmpty()) {
            return """
                    <tr>
                        <td colspan="4" style="text-align:center;">
                            No items available
                        </td>
                    </tr>
                    """;
        }

        return items.stream()
                .map(item -> """
                        <tr>
                            <td>%s</td>
                            <td>%s</td>
                            <td>%s</td>
                            <td>%s</td>
                        </tr>
                        """.formatted(
                        escapeHtml(item.description()),
                        item.quantity() == null ? "0" : item.quantity(),
                        money(item.unitPrice()),
                        money(item.total())
                ))
                .collect(Collectors.joining());
    }

    private static String money(java.math.BigDecimal amount) {
        return MONEY_FORMAT.format(amount == null
                ? java.math.BigDecimal.ZERO
                : amount);
    }

    private static String escapeHtml(String value) {
        if (value == null) {
            return "";
        }

        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private static String readResource(String path) {
        try (InputStream input = LoanReceiptHtmlRenderer.class
                .getResourceAsStream(path)) {

            if (input == null) {
                throw new IllegalStateException(
                        "Resource not found: " + path);
            }

            return new String(input.readAllBytes(),
                    StandardCharsets.UTF_8);

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Unable to read resource: " + path, e);
        }
    }
}
