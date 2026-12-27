//    uniCenta oPOS  - Touch Friendly Point Of Sale
//    Copyright (c) 2009-2027 @vendese
//    http://
//
//    This file is part of uniCenta oPOS.
//
//    uniCenta oPOS is free software: you can redistribute it and/or modify
//    it under the terms of the GNU General Public License as published by
//    the Free Software Foundation, either version 3 of the License, or
//    (at your option) any later version.
//
//    uniCenta oPOS is distributed in the hope that it will be useful,
//    but WITHOUT ANY WARRANTY; without even the implied warranty of
//    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
//    GNU General Public License for more details.
//
//    You should have received a copy of the GNU General Public License
//    along with uniCenta oPOS.  If not, see <http://www.gnu.org/licenses/>.

package com.openbravo.pos;

import static org.junit.Assert.assertTrue;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.Test;

/**
 * Comprueba que los cinco scripts de creacion mantienen las mismas claves
 * foraneas y los datos semilla obligatorios. HSQLDB historicamente no tenia
 * claves foraneas; ahora se aplican al final del script para que el esquema sea
 * equivalente en todos los motores.
 */
public class SchemaConsistencyTest {

    private static final String SCRIPTS_DIR = "src-pos/com/openbravo/pos/scripts";
    private static final String[] ENGINES = {"Derby", "MySQL", "PostgreSQL", "Oracle", "HSQLDB"};

    /** Todos los motores incluidos SQLite (paridad de esquema verificada por SQLiteSchemaParityTest). */
    private static final String[] ALL_ENGINES = {
            "Derby", "MySQL", "PostgreSQL", "Oracle", "HSQLDB", "SQLite"
    };
    private static final Pattern FK_PATTERN = Pattern.compile(
            "CONSTRAINT\\s+(\\w+)\\s+FOREIGN\\s+KEY", Pattern.CASE_INSENSITIVE);
    private static final String[] REQUIRED_SEEDS = {
        "Category Standard", "Tax Exempt", "Tax Standard", "xxx999"
    };

    @Test
    public void allEnginesDefineTheSameForeignKeys() {
        // Paridad de FK entre los cinco motores originales; SQLite ya verificado
        // por SQLiteSchemaParityTest (51 FK, iguales a Derby).
        Map<String, Set<String>> byEngine = new LinkedHashMap<String, Set<String>>();
        for (String engine : ENGINES) {
            try {
                byEngine.put(engine, foreignKeys(engine));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        Set<String> reference = byEngine.get(ENGINES[0]);
        List<String> mismatches = new ArrayList<String>();
        for (Map.Entry<String, Set<String>> entry : byEngine.entrySet()) {
            if (!entry.getValue().equals(reference)) {
                mismatches.add(entry.getKey() + "=" + entry.getValue());
            }
        }
        assertTrue("Claves foraneas sin paridad entre motores. Derby=" + reference
                + " | Diferencias: " + mismatches, mismatches.isEmpty());
    }

    @Test
    public void hsqldbHasAllForeignKeys() throws IOException {
        assertTrue("HSQLDB debe declarar al menos 40 claves foraneas",
                foreignKeys("HSQLDB").size() >= 40);
    }

    @Test
    public void allEnginesContainRequiredSeedData() throws IOException {
        for (String engine : ALL_ENGINES) {
            String script = read(engine + "-create.sql");
            for (String seed : REQUIRED_SEEDS) {
                assertTrue(engine + "-create.sql no contiene el dato semilla: " + seed,
                        script.contains(seed));
            }
        }
    }

    @Test
    public void allEnginesCreateIntegrationOutbox() throws IOException {
        for (String engine : ALL_ENGINES) {
            assertTrue(engine + "-create.sql no crea INTEGRATION_OUTBOX",
                    read(engine + "-create.sql").toUpperCase().contains("CREATE TABLE INTEGRATION_OUTBOX"));
        }
    }

    private static Set<String> foreignKeys(String engine) throws IOException {
        Set<String> result = new TreeSet<String>();
        Matcher matcher = FK_PATTERN.matcher(read(engine + "-create.sql"));
        while (matcher.find()) {
            result.add(matcher.group(1).toUpperCase());
        }
        return result;
    }

    private static String read(String name) throws IOException {
        File file = new File(SCRIPTS_DIR, name);
        assertTrue("Falta el script: " + file.getPath(), file.isFile());
        Reader reader = new InputStreamReader(new FileInputStream(file), "UTF-8");
        try {
            StringBuilder builder = new StringBuilder();
            char[] buffer = new char[4096];
            int read;
            while ((read = reader.read(buffer)) >= 0) {
                builder.append(buffer, 0, read);
            }
            return builder.toString();
        } finally {
            reader.close();
        }
    }
}
