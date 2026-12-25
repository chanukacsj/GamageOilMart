package lk.ijse.AutoCareCenter.Util;

import net.sf.jasperreports.engine.JasperReport;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class ReceiptReportLayoutTest {

    @Test
    public void receiptCompilesForEightyMillimeterPaperAndPrintableWidth() throws Exception {
        JasperReport report = ReportUtil.getCompiledReport("/Reports/newOne.jrxml");

        assertEquals(227, report.getPageWidth());
        assertEquals(842, report.getPageHeight());
        assertEquals(204, report.getColumnWidth());
        assertEquals(11, report.getLeftMargin());
        assertEquals(12, report.getRightMargin());
    }
}
