package com.tiptip.andersaucy.tipcalculator;

import org.junit.Test;
import java.math.BigDecimal;
import static org.junit.Assert.assertEquals;

public class ReceiptParserTest {
    @Test public void parsesAndExpandsSampleReceipt() {
        ReceiptParser.Result result = ReceiptParser.parse(
                "2 Bud Light Pint $18.00\n2 Premium Whiskey $40.00\n" +
                "1 Passionfruit Margarita $15.00\n3 Casamigos Blanco $48.00\n" +
                "Subtotal $121.00\nTax $10.74\nTip $24.20\nTotal $155.94");
        assertEquals(8, result.items.size());
        assertEquals(new BigDecimal("121.00"), result.subtotal);
        assertEquals(new BigDecimal("10.74"), result.tax);
        assertEquals("9.00", result.items.get(0).price.toPlainString());
        assertEquals("16.00", result.items.get(7).price.toPlainString());
    }

    @Test public void toleratesNoisyPhotoOcr() {
        ReceiptParser.Result result = ReceiptParser.parse(
                "2 Bud Light Pint\ni $18.00 (\n2 Premium Whiskey $40.00\n" +
                "| Passionfruit Margarita $15.00\n3 Casamigos Blanco $48 00, F]\n" +
                "» Subtotal $121.00\n» Tax $10.74\nTip $24.20\nTotal $155.94");
        assertEquals(8, result.items.size());
        assertEquals(new BigDecimal("121.00"), result.subtotal);
        assertEquals(new BigDecimal("10.74"), result.tax);
    }

    @Test public void parsesTotalsWhenOcrPlacesAmountsOnTheNextLine() {
        ReceiptParser.Result result = ReceiptParser.parse(
                "Krush\n2 W 32nd St STE 402\nNew York, NY 10001\n" +
                "Server: Katie I\nOrdered: 7/31/26 9:29 PM\n" +
                "2 Bud Light Pint\n$18.00\nSUB TOTAL\n$18.00\nSales Tax\n$1.60");

        assertEquals(2, result.items.size());
        assertEquals(new BigDecimal("18.00"), result.subtotal);
        assertEquals(new BigDecimal("1.60"), result.tax);
    }
}
