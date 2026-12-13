package com.openbravo.pos;

import static org.junit.Assert.assertTrue;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

/**
 * Executable line budget for the Fase 4 refactoring.
 *
 * <p>The allowlist can only shrink: an entry must be removed once the file is
 * at or below {@link #MAX_LINES}. The third-party Jasper viewer is the only
 * permanent exception and is still capped to prevent accidental growth.</p>
 */
public class ArchitectureBudgetTest {

    private static final int MAX_LINES = 800;

    private static final String[] SOURCE_ROOTS = {"src-pos", "src-data", "src-beans"};

    /** Third-party code kept as-is (only capped against growth). */
    private static final Map<String, Integer> PERMANENT_ALLOWLIST = new LinkedHashMap<String, Integer>();

    /** Files above the budget at the time the plan was written (shrink-only). */
    private static final Map<String, Integer> ALLOWLIST = new LinkedHashMap<String, Integer>();

    static {
        PERMANENT_ALLOWLIST.put("src-pos/com/openbravo/pos/util/JRViewer300.java", 2302);

        ALLOWLIST.put("src-pos/com/openbravo/pos/sales/JPanelTicket.java", 2660);
        ALLOWLIST.put("src-pos/com/openbravo/pos/config/JPanelConfigPeripheral.java", 2164);
        ALLOWLIST.put("src-pos/com/openbravo/pos/forms/DataLogicSales.java", 1818);
        ALLOWLIST.put("src-pos/com/openbravo/pos/inventory/ProductsEditor.java", 1609);
        ALLOWLIST.put("src-pos/com/openbravo/pos/imports/JPanelCSVImport.java", 1589);
        ALLOWLIST.put("src-pos/com/openbravo/pos/promotion/PromoEditor.java", 1540);
        ALLOWLIST.put("src-pos/com/openbravo/pos/migrate/JPaneldbMigrate.java", 1339);
        ALLOWLIST.put("src-pos/com/openbravo/pos/customers/CustomersView.java", 1212);
        ALLOWLIST.put("src-pos/com/openbravo/pos/panels/PaymentsModel.java", 1082);
        ALLOWLIST.put("src-pos/com/openbravo/pos/forms/JRootApp.java", 1019);
        ALLOWLIST.put("src-pos/com/openbravo/pos/payment/JPaymentSelect.java", 906);
        ALLOWLIST.put("src-pos/com/openbravo/pos/panels/JPanelCloseMoney.java", 863);
        ALLOWLIST.put("src-pos/com/openbravo/pos/ticket/TicketInfo.java", 857);
        ALLOWLIST.put("src-pos/com/openbravo/pos/sales/restaurant/JTicketsBagRestaurantMap.java", 845);
        ALLOWLIST.put("src-pos/com/openbravo/pos/inventory/StockManagement.java", 834);
    }

    @Test
    public void noClassOutsideTheAllowlistExceedsTheBudget() throws IOException {
        List<String> offenders = new ArrayList<String>();
        for (String path : allJavaSources()) {
            Integer cap = capFor(path);
            int lines = countLines(new File(path));
            if (cap == null) {
                if (lines > MAX_LINES) {
                    offenders.add(path + " (" + lines + " lineas)");
                }
            }
        }
        assertTrue("Clases fuera del presupuesto de " + MAX_LINES + " lineas: " + offenders,
                offenders.isEmpty());
    }

    @Test
    public void allowlistedFilesDoNotGrow() throws IOException {
        for (Map.Entry<String, Integer> entry : ALLOWLIST.entrySet()) {
            assertDoesNotGrow(entry.getKey(), entry.getValue());
        }
        for (Map.Entry<String, Integer> entry : PERMANENT_ALLOWLIST.entrySet()) {
            assertDoesNotGrow(entry.getKey(), entry.getValue());
        }
    }

    @Test
    public void allowlistEntriesAreRemovedOnceTheFileFitsTheBudget() throws IOException {
        List<String> stale = new ArrayList<String>();
        for (Map.Entry<String, Integer> entry : ALLOWLIST.entrySet()) {
            if (countLines(new File(entry.getKey())) <= MAX_LINES) {
                stale.add(entry.getKey());
            }
        }
        assertTrue("Quitar de la allowlist (ya cabe en " + MAX_LINES + " lineas): " + stale,
                stale.isEmpty());
    }

    @Test
    public void sourceTreeIsFound() {
        File root = new File("src-pos");
        assertTrue("Ejecutar los tests desde la raiz del proyecto (user.dir="
                + System.getProperty("user.dir") + ")", root.isDirectory());
    }

    private static void assertDoesNotGrow(String path, int cap) throws IOException {
        File file = new File(path);
        assertTrue("Falta el archivo de la allowlist: " + path, file.isFile());
        int lines = countLines(file);
        assertTrue(path + " crecio a " + lines + " lineas (tope " + cap + ")",
                lines <= cap);
    }

    private static Integer capFor(String path) {
        Integer cap = ALLOWLIST.get(path);
        return cap == null ? PERMANENT_ALLOWLIST.get(path) : cap;
    }

    private static List<String> allJavaSources() {
        List<String> result = new ArrayList<String>();
        for (String root : SOURCE_ROOTS) {
            collect(new File(root), result);
        }
        return result;
    }

    private static void collect(File file, List<String> result) {
        File[] children = file.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            if (child.isDirectory()) {
                collect(child, result);
            } else if (child.getName().endsWith(".java")) {
                result.add(child.getPath().replace('\\', '/'));
            }
        }
    }

    private static int countLines(File file) throws IOException {
        BufferedReader reader = new BufferedReader(new FileReader(file));
        try {
            int lines = 0;
            while (reader.readLine() != null) {
                lines++;
            }
            return lines;
        } finally {
            reader.close();
        }
    }
}
