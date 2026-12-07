package lk.ijse.AutoCareCenter.Util;

import javax.print.*;
import javax.print.attribute.HashPrintRequestAttributeSet;

public class CashDrawerUtil {
    public static void openDrawer() {

        try {
            String printerName = "XP-80C";

            PrintService[] services =
                    PrintServiceLookup.lookupPrintServices(null, null);

            PrintService selectedPrinter = null;

            for (PrintService service : services) {
                if (service.getName().equalsIgnoreCase(printerName)) {
                    selectedPrinter = service;
                    break;
                }
            }

            if (selectedPrinter == null) {
                System.out.println("Printer not found!");
                return;
            }

            byte[] command = {
                    0x1B, 0x70, 0x00, 0x19, (byte) 0xFA
            };

            DocPrintJob job = selectedPrinter.createPrintJob();

            Doc doc = new SimpleDoc(
                    command,
                    DocFlavor.BYTE_ARRAY.AUTOSENSE,
                    null
            );

            job.print(doc, new HashPrintRequestAttributeSet());

            System.out.println("Cash Drawer command sent!");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
