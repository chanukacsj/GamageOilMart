package lk.ijse.AutoCareCenter.Util;

import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.design.JasperDesign;
import net.sf.jasperreports.engine.xml.JRXmlLoader;

import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ReportUtil {
    private static final Map<String, JasperReport> REPORT_CACHE = new ConcurrentHashMap<>();

    public static JasperReport getCompiledReport(String resourcePath) throws Exception {
        if (REPORT_CACHE.containsKey(resourcePath)) {
            return REPORT_CACHE.get(resourcePath);
        }

        synchronized (ReportUtil.class) {
            if (REPORT_CACHE.containsKey(resourcePath)) {
                return REPORT_CACHE.get(resourcePath);
            }

            try (InputStream reportStream = ReportUtil.class.getResourceAsStream(resourcePath)) {
                if (reportStream == null) {
                    throw new IllegalArgumentException("Report template not found: " + resourcePath);
                }
                JasperDesign jasperDesign = JRXmlLoader.load(reportStream);
                JasperReport compiledReport = JasperCompileManager.compileReport(jasperDesign);
                REPORT_CACHE.put(resourcePath, compiledReport);
                System.out.println("⚡ Report compiled and cached: " + resourcePath);
                return compiledReport;
            }
        }
    }
}
