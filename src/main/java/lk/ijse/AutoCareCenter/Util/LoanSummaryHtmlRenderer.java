
package lk.ijse.AutoCareCenter.Util;

import lk.ijse.AutoCareCenter.model.LoanSummaryData;
import lk.ijse.AutoCareCenter.model.LoanSummaryRowData;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public class LoanSummaryHtmlRenderer {

    private static final String HTML_PATH =
            "/receipts/loan-summary.html";

    private static final String CSS_PATH =
            "/receipts/loan-summary.css";

    private static final DecimalFormat MONEY_FORMAT =
            new DecimalFormat("#,##0.00");

    public static String render(LoanSummaryData summary) {

        Objects.requireNonNull(summary, "Loan summary cannot be null");

        String html = readResource(HTML_PATH);
        String css = readResource(CSS_PATH);

        String loanRows = renderLoans(summary.loans());

        html = html.replace("{{RECEIPT_CSS}}", css);
        html = html.replace("{{CUSTOMER_NAME}}",
                escapeHtml(summary.customerName()));
        html = html.replace("{{CUSTOMER_PHONE}}",
                escapeHtml(summary.customerPhone()));
        html = html.replace("{{PRINTED_DATE}}",
                escapeHtml(summary.printedDate()));

        html = html.replace("{{LOAN_ROWS}}", loanRows);

        html = html.replace("{{GRAND_TOTAL_REMAINING}}",
                money(summary.grandTotalRemaining()));

        return html;
    }

    private static String renderLoans(List<LoanSummaryRowData> loans) {

        if (loans == null || loans.isEmpty()) {
            return """
                    <tr>
                        <td colspan="4" style="text-align:center;">
                            No loan records available
                        </td>
                    </tr>
                    """;
        }

        return loans.stream()
                .map(loan -> """
                        <tr>
                            <td>%s</td>
                            <td>%s</td>
                            <td>%s</td>
                            <td>%s</td>
                        </tr>
                        """.formatted(
                        escapeHtml(loan.loanId()),
                        money(loan.total()),
                        money(loan.remaining()),
                        escapeHtml(loan.nextDue() == null
                                || loan.nextDue().isBlank()
                                ? "-"
                                : loan.nextDue())
                ))
                .collect(Collectors.joining());
    }

    private static String money(BigDecimal amount) {
        return MONEY_FORMAT.format(amount == null
                ? BigDecimal.ZERO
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
        try (InputStream input = LoanSummaryHtmlRenderer.class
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
