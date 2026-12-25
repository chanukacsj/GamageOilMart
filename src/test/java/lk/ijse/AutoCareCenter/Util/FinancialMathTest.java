package lk.ijse.AutoCareCenter.Util;

import org.junit.Test;

import java.math.BigDecimal;

import static org.junit.Assert.assertEquals;

public class FinancialMathTest {
    @Test
    public void convertsWholeAndLiterQuantitiesToPersistedBaseUnits() {
        assertEquals(3, FinancialMath.baseQuantity("3.000", "PCS"));
        assertEquals(1250, FinancialMath.baseQuantity("1250", "mL"));
        assertEquals(1250, FinancialMath.baseQuantity("1.250", "L"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsFractionalPiecesInsteadOfPricingMoreThanPersistedQuantity() {
        FinancialMath.baseQuantity("1.5", "PCS");
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsLiterFractionsThatCannotBePersistedAsWholeMilliliters() {
        FinancialMath.baseQuantity("1.0005", "L");
    }

    @Test
    public void pricesAndValuesOilUsingLitersFromIntegerMilliliterQuantities() {
        assertEquals(
                new BigDecimal("7500.00"),
                FinancialMath.itemGrossTotal(1500, new BigDecimal("5000.00"), true)
        );
        assertEquals(
                new BigDecimal("3375.000"),
                FinancialMath.inventoryValue(new BigDecimal("1350.00"), 2500, "Oil")
        );
        assertEquals(
                new BigDecimal("2700.00"),
                FinancialMath.inventoryValue(new BigDecimal("900.00"), 3, "Battery")
        );
    }

    @Test
    public void preservesSubCentOilCostsUntilTheInventoryTotalIsRounded() {
        BigDecimal twoHalfCentItems = FinancialMath.inventoryValue(
                new BigDecimal("0.01"), 500, "Oil"
        ).add(FinancialMath.inventoryValue(new BigDecimal("0.01"), 500, "Oil"));

        assertEquals(new BigDecimal("0.01"), FinancialMath.money(twoHalfCentItems));
    }

    @Test
    public void roundsCurrencyHalfUp() {
        assertEquals(new BigDecimal("1.01"), FinancialMath.money(new BigDecimal("1.005")));
    }
}
