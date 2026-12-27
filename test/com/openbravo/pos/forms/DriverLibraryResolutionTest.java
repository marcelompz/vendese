//    vendese - Touch Friendly Point Of Sale
//    Copyright (c) 2026 Marcelo Pesallaccia (@vendese)
//    Basado en uniCenta oPOS, por Jack Gerrard (GPL v3).
//
//    This file is part of vendese and is distributed under the terms of the
//    GNU General Public License as published by the Free Software Foundation,
//    either version 3 of the License, or (at your option) any later version.

package com.openbravo.pos.forms;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * Verifies that a db.driverlib inherited from a previous installation is
 * resolved to the JAR bundled in the application directory, so reinstalling or
 * moving the POS does not break the database connection. Loading keeps being
 * restricted to the application directory.
 */
public class DriverLibraryResolutionTest {

    private final Map<String, String> values = new HashMap<String, String>();
    private final AppProperties props = new AppProperties() {
        @Override
        public File getConfigFile() {
            return null;
        }

        @Override
        public String getHost() {
            return "localhost";
        }

        @Override
        public String getProperty(String sKey) {
            return values.get(sKey);
        }
    };

    private String previousDirname;
    private File appDir;
    private File legacyDir;

    @Before
    public void setUp() throws IOException {
        previousDirname = System.getProperty("dirname.path");
        appDir = createDir("vendese-app");
        legacyDir = createDir("unicenta-legacy");
        System.setProperty("dirname.path", appDir.getAbsolutePath());
    }

    @After
    public void tearDown() {
        if (previousDirname == null) {
            System.clearProperty("dirname.path");
        } else {
            System.setProperty("dirname.path", previousDirname);
        }
        delete(appDir);
        delete(legacyDir);
    }

    @Test
    public void missingLegacyPathIsReplacedByTheBundledLibrary() throws Exception {
        File bundled = bundle("sqlite-jdbc-3.45.0.0.jar");
        values.put("db.driverlib", new File(new File(legacyDir, "lib"), "sqlite-jdbc-3.45.0.0.jar").getAbsolutePath());

        String resolved = AppViewConnection.resolveBundledDriverLibrary(
                values.get("db.driverlib"), props);

        assertEquals(bundled.getAbsolutePath(), resolved);
        assertTrue(resolved.startsWith(appDir.getPath() + File.separator));
    }

    @Test
    public void existingLegacyPathOutsideTheApplicationIsReplaced() throws Exception {
        File bundled = bundle("sqlite-jdbc-3.45.0.0.jar");
        File legacy = new File(new File(legacyDir, "lib"), "sqlite-jdbc-3.45.0.0.jar");
        assertTrue(legacy.getParentFile().mkdirs());
        assertTrue(legacy.createNewFile());
        values.put("db.driverlib", legacy.getAbsolutePath());

        String resolved = AppViewConnection.resolveBundledDriverLibrary(
                values.get("db.driverlib"), props);

        assertEquals(bundled.getAbsolutePath(), resolved);
    }

    @Test
    public void libraryInsideTheApplicationIsKeptUntouched() throws Exception {
        File bundled = bundle("mariadb-java-client-3.5.3.jar");
        values.put("db.driverlib", bundled.getAbsolutePath());

        String resolved = AppViewConnection.resolveBundledDriverLibrary(
                values.get("db.driverlib"), props);

        assertEquals(values.get("db.driverlib"), resolved);
    }

    @Test
    public void externalPathIsKeptWhenExplicitlyAllowed() throws Exception {
        bundle("sqlite-jdbc-3.45.0.0.jar");
        File legacy = new File(new File(legacyDir, "lib"), "sqlite-jdbc-3.45.0.0.jar");
        values.put("db.driverlib", legacy.getAbsolutePath());
        values.put("db.driverlib.allowexternal", "true");

        String resolved = AppViewConnection.resolveBundledDriverLibrary(
                values.get("db.driverlib"), props);

        assertEquals(values.get("db.driverlib"), resolved);
    }

    @Test
    public void unknownDriverIsLeftForValidationToReport() throws Exception {
        values.put("db.driverlib", new File(legacyDir, "custom-driver-1.0.jar").getAbsolutePath());

        String resolved = AppViewConnection.resolveBundledDriverLibrary(
                values.get("db.driverlib"), props);

        assertEquals(values.get("db.driverlib"), resolved);
    }

    @Test
    public void legacyMySqlDriverLibIsRemappedToTheBundledModernJar() throws Exception {
        File modern = bundle("mysql-connector-j-8.4.0.jar");
        values.put("db.driverlib",
                new File(appDir, "lib/mysql-connector-java-5.1.26-bin.jar").getAbsolutePath());

        String resolved = AppViewConnection.resolveBundledDriverLibrary(
                values.get("db.driverlib"), props);

        assertEquals(modern.getAbsolutePath(), resolved);
    }

    @Test
    public void legacyPostgreSqlDriverLibIsRemappedToTheBundledModernJar() throws Exception {
        File modern = bundle("postgresql-42.7.7.jar");
        values.put("db.driverlib",
                new File(legacyDir, "postgresql-9.2-1003.jdbc4.jar").getAbsolutePath());

        String resolved = AppViewConnection.resolveBundledDriverLibrary(
                values.get("db.driverlib"), props);

        assertEquals(modern.getAbsolutePath(), resolved);
    }

    @Test
    public void emptyConfigurationIsReturnedAsIs() {
        assertNull(AppViewConnection.resolveBundledDriverLibrary(null, props));
        values.put("db.driverlib", "  ");
        assertEquals("  ", AppViewConnection.resolveBundledDriverLibrary("  ", props));
    }

    private File bundle(String name) throws IOException {
        File lib = new File(appDir, "lib");
        if (!lib.isDirectory() && !lib.mkdirs()) {
            throw new IOException("cannot create " + lib);
        }
        File jar = new File(lib, name);
        if (!jar.isFile() && !jar.createNewFile()) {
            throw new IOException("cannot create " + jar);
        }
        return jar;
    }

    private static File createDir(String prefix) throws IOException {
        File dir = File.createTempFile(prefix, "");
        if (!dir.delete() || !dir.mkdirs()) {
            throw new IOException("cannot create temporary directory " + dir);
        }
        return dir.getCanonicalFile();
    }

    private static void delete(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                delete(child);
            }
        }
        file.delete();
    }
}
