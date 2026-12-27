package com.openbravo.pos;

import static org.junit.Assert.assertTrue;

import com.openbravo.pos.forms.AppLocal;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.junit.Test;

/**
 * Upgrade scripts must exist for every supported engine.
 *
 * <p>Historical scripts (pre 3.83) are not in parity: engines were added at
 * different times and HSQLDB keeps legacy {@code -updater-} files. Parity is
 * enforced from the current three-component line (3.83.0+) onward, where all
 * five engines carry the same set, plus the previous-version script that
 * {@code JRootApp} executes when updating an existing database.</p>
 */
public class UpgradeScriptsTest {

    private static final String SCRIPTS_DIR = "src-pos/com/openbravo/pos/scripts";

    private static final String[] ENGINES = {"MySQL", "PostgreSQL", "Oracle", "HSQLDB"};

    /** Todos los motores soportados (SQLite es el motor por defecto desde 3.87.1;
     * no tiene historial 3.83.x-3.85.x, queda fuera de la paridad de upgrade). */
    private static final String[] ALL_ENGINES = {
            "MySQL", "PostgreSQL", "Oracle", "HSQLDB", "SQLite"
    };

    /** Primera versión de la línea donde paridad entre motores es exigida. */
    private static final int[] PARITY_FROM = {3, 83, 0};

    @Test
    public void createScriptsExistForAllEngines() {
        List<String> missing = new ArrayList<String>();
        for (String engine : ALL_ENGINES) {
            if (!new File(SCRIPTS_DIR, engine + "-create.sql").isFile()) {
                missing.add(engine + "-create.sql");
            }
        }
        assertTrue("Falta *-create.sql: " + missing, missing.isEmpty());
    }

    @Test
    public void modernUpgradeVersionsAreInParityAcrossEngines() {
        // SQLite es el motor por defecto desde 3.87.1 y no comparte el historial 3.83.x-3.85.x
        // de los otros motores; la paridad se exige entre los motores soportados.
        Map<String, TreeSet<String>> versionsByEngine = new LinkedHashMap<String, TreeSet<String>>();
        for (String engine : ENGINES) {
            versionsByEngine.put(engine, modernUpgradeVersions(engine));
        }
        TreeSet<String> reference = versionsByEngine.get(ENGINES[0]);
        List<String> mismatches = new ArrayList<String>();
        for (Map.Entry<String, TreeSet<String>> entry : versionsByEngine.entrySet()) {
            if (!entry.getValue().equals(reference)) {
                mismatches.add(entry.getKey() + "=" + entry.getValue());
            }
        }
        assertTrue("Versiones *-upgrade-* (3.83.0+) sin paridad entre motores. MySQL=" + reference
                + " | Diferencias: " + mismatches, mismatches.isEmpty());
    }

    @Test
    public void previousVersionUpgradeExistsForCurrentAppVersion() {
        List<String> candidates = previousVersionCandidates(AppLocal.APP_VERSION);
        boolean covered = false;
        for (String candidate : candidates) {
            boolean allEngines = true;
            for (String engine : ALL_ENGINES) {
                if (!new File(SCRIPTS_DIR, engine + "-upgrade-" + candidate + ".sql").isFile()) {
                    allEngines = false;
                    break;
                }
            }
            if (allEngines) {
                covered = true;
                break;
            }
        }
        assertTrue("Ningun candidato de version anterior cubre los motores soportados para APP_VERSION="
                + AppLocal.APP_VERSION + " (candidatos=" + candidates + ")",
                covered);
    }

    private static TreeSet<String> modernUpgradeVersions(String engine) {
        TreeSet<String> versions = new TreeSet<String>();
        File[] files = new File(SCRIPTS_DIR).listFiles();
        if (files == null) {
            return versions;
        }
        String prefix = engine + "-upgrade-";
        for (File file : files) {
            String name = file.getName();
            if (name.startsWith(prefix) && name.endsWith(".sql")) {
                String version = name.substring(prefix.length(), name.length() - 4);
                if (isModernVersion(version)) {
                    versions.add(version);
                }
            }
        }
        return versions;
    }

    private static boolean isModernVersion(String version) {
        int[] parts = parseVersion(version);
        if (parts == null || parts.length != 3) {
            return false;
        }
        for (int i = 0; i < parts.length; i++) {
            if (parts[i] != PARITY_FROM[i]) {
                return parts[i] > PARITY_FROM[i];
            }
        }
        return true;
    }

    private static List<String> previousVersionCandidates(String version) {
        List<String> candidates = new ArrayList<String>();
        int[] parts = parseVersion(version);
        if (parts == null || parts.length != 3) {
            return candidates;
        }
        if (parts[2] > 0) {
            candidates.add(parts[0] + "." + parts[1] + "." + (parts[2] - 1));
        } else {
            // Historical naming: 3.83.0 upgrades from "3.82"; also accept "3.82.0".
            candidates.add(parts[0] + "." + (parts[1] - 1));
            candidates.add(parts[0] + "." + (parts[1] - 1) + ".0");
        }
        return candidates;
    }

    private static int[] parseVersion(String version) {
        String[] tokens = version.split("\\.");
        int[] parts = new int[tokens.length];
        for (int i = 0; i < tokens.length; i++) {
            try {
                parts[i] = Integer.parseInt(tokens[i]);
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        return parts;
    }
}
