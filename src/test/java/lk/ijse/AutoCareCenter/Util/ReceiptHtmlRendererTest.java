package lk.ijse.AutoCareCenter.Util;

import lk.ijse.AutoCareCenter.model.ReceiptItemDTO;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ReceiptHtmlRendererTest {

    @Test
    public void rendersAllSupportedSampleItemCounts() {
        for (int itemCount : List.of(1, 20, 50, 100)) {
            List<ReceiptItemDTO> items = new ArrayList<>();
            for (int i = 1; i <= itemCount; i++) {
                items.add(item(
                        "Sample item " + i,
                        "PARTS",
                        1,
                        "1.00",
                        "1.00",
                        null,
                        null,
                        null
                ));
            }

            String html = ReceiptHtmlRenderer.render(receipt(items, "Customer"));

            assertEquals(
                    itemCount,
                    occurrences(html, "class=\"item-description\"")
            );
            assertTrue(html.contains("Sample item " + itemCount));
        }
    }

    @Test
    public void rendersEveryItemAndEscapesDynamicText() {
        List<ReceiptItemDTO> items = new ArrayList<>();
        for (int i = 1; i <= 100; i++) {
            items.add(item("Item " + i, "PCS", i, "12.50", "25.00", null, null, null));
        }
        items.set(0, item("<Oil & \"Parts\">", "PCS", 1, "12.50", "25.00", null, null, null));

        String html = ReceiptHtmlRenderer.render(receipt(items, null));

        assertTrue(html.contains("&lt;Oil &amp; &quot;Parts&quot;&gt;"));
        assertTrue(html.contains("Item 100"));
        assertTrue(html.contains("Guest Customer"));
        assertFalse(html.contains("<Oil & \"Parts\">"));
    }

    @Test
    public void rendersOilAndPieceQuantitiesAndOptionalDiscountDetails() {
        List<ReceiptItemDTO> items = List.of(
                item("Oil", "OIL", 1250, "100.00", "125.00",
                        "Percentage (%)", "10", "12.50"),
                item("Half litre", "OIL", 500, "50.00", "25.00", null, null, null),
                item("Below litre", "OIL", 999, "50.00", "49.95", null, null, null),
                item("Exact litre", "OIL", 1000, "100.00", "100.00", null, null, null),
                item("Filter", "PARTS", 2, "50.00", "100.00",
                        "Fixed Amount (Rs.)", "5.00", "5.00"),
                item("Legacy item", "PARTS", 1, "20.00", "20.00", null, null, null)
        );

        String html = ReceiptHtmlRenderer.render(receipt(items, "Customer <A>"));

        assertTrue(html.contains("1.25 L"));
        assertTrue(html.contains("500 ML"));
        assertTrue(html.contains("999 ML"));
        assertTrue(html.contains("1 L"));
        assertTrue(html.contains("2 PCS"));
        assertTrue(html.contains("Discount (10%)"));
        assertTrue(html.contains("Discount (Fixed Rs. 5.00)"));
        assertTrue(html.contains("Final Amount"));
        assertTrue(html.contains("Customer &lt;A&gt;"));
        assertEquals(1, occurrences(html, "Legacy item"));
    }

    @Test
    public void formatsLargeCurrencyValuesAndLegacyNullDiscounts() {
        ReceiptItemDTO item = item(
                "Large purchase",
                "PARTS",
                1,
                "1500000",
                "10000000",
                null,
                null,
                null
        );

        String html = ReceiptHtmlRenderer.render(new ReceiptData(
                "O-100",
                "",
                List.of(item),
                new BigDecimal("250000.00"),
                BigDecimal.ZERO,
                new BigDecimal("10000000"),
                new BigDecimal("99999.99")
        ));

        assertTrue(html.contains("1,500,000.00"));
        assertTrue(html.contains("10,000,000.00"));
        assertTrue(html.contains("250,000.00"));
        assertTrue(html.contains("99,999.99"));
        assertTrue(html.contains("Guest Customer"));
        assertFalse(html.contains("Discount (Legacy)"));
    }

    private static ReceiptData receipt(List<ReceiptItemDTO> items, String customer) {
        return new ReceiptData(
                "O-1",
                customer,
                items,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                BigDecimal.ZERO
        );
    }

    private static ReceiptItemDTO item(
            String description,
            String category,
            Integer quantity,
            String unitPrice,
            String total,
            String discountType,
            String discountValue,
            String discountAmount
    ) {
        return new ReceiptItemDTO(
                description,
                category,
                quantity,
                new BigDecimal(unitPrice),
                new BigDecimal(total),
                discountType,
                discountValue == null ? null : new BigDecimal(discountValue),
                discountAmount == null ? null : new BigDecimal(discountAmount)
        );
    }

    private static int occurrences(String text, String value) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(value, index)) >= 0) {
            count++;
            index += value.length();
        }
        return count;
    }
}
