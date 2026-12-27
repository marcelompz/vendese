//    vendese - Touch Friendly Point Of Sale
//    Copyright (c) 2026 Marcelo Pesallaccia (@vendese)
//    Basado en uniCenta oPOS, por Jack Gerrard (GPL v3).

package com.openbravo.pos.forms;

import static org.junit.Assert.*;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.util.Map;
import java.util.Properties;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.openbravo.pos.util.SecureKeyStore;

/**
 * Phase 3 rebranding: prefer vendese.* files but read/copy legacy unicentaopos.* without deleting them.
 */
public class LegacyConfigMigrationTest {

    private String originalUserHome;
    private String originalKeystoreDir;
    private File tempHome;

    @Before
    public void setUp() throws Exception {
        originalUserHome = System.getProperty("user.home");
        originalKeystoreDir = System.getProperty("unicenta.keystore.dir");
        tempHome = Files.createTempDirectory("vendese-home").toFile();
        System.setProperty("user.home", tempHome.getAbsolutePath());
        System.setProperty("unicenta.keystore.dir", tempHome.getAbsolutePath());
        clearKeyStoreCache();
    }

    @After
    public void tearDown() throws Exception {
        clearKeyStoreCache();
        if (originalUserHome != null) {
            System.setProperty("user.home", originalUserHome);
        }
        if (originalKeystoreDir == null) {
            System.clearProperty("unicenta.keystore.dir");
        } else {
            System.setProperty("unicenta.keystore.dir", originalKeystoreDir);
        }
        deleteTree(tempHome);
    }

    private static void clearKeyStoreCache() throws Exception {
        Field f = SecureKeyStore.class.getDeclaredField("CACHE");
        f.setAccessible(true);
        ((Map) f.get(null)).clear();
    }

    private static void deleteTree(File file) {
        if (file == null || !file.exists()) return;
        File[] children = file.listFiles();
        if (children != null) {
            for (File c : children) deleteTree(c);
        }
        file.delete();
    }

    @Test
    public void defaultConfigPrefersVendeseProperties() {
        AppConfig config = new AppConfig(new String[0]);
        File expected = new File(tempHome, "vendese.properties");
        assertEquals(expected, config.getConfigFile());
    }

    @Test
    public void defaultConfigFallsBackToLegacyProperties() throws Exception {
        File legacy = new File(tempHome, "unicentaopos.properties");
        Properties p = new Properties();
        p.setProperty("machine.hostname", "legacy-host");
        FileOutputStream out = new FileOutputStream(legacy);
        p.store(out, "legacy");
        out.close();

        AppConfig config = new AppConfig(new String[0]);
        assertEquals(legacy, config.getConfigFile());
        config.load();
        assertEquals("legacy-host", config.getProperty("machine.hostname"));
    }

    @Test
    public void saveMigratesLegacyToPreferredWithoutDeletingLegacy() throws Exception {
        File legacy = new File(tempHome, "unicentaopos.properties");
        Properties p = new Properties();
        p.setProperty("machine.hostname", "legacy-host");
        FileOutputStream out = new FileOutputStream(legacy);
        p.store(out, "legacy");
        out.close();

        AppConfig config = new AppConfig(new String[0]);
        config.load();
        config.setProperty("machine.hostname", "new-host");
        config.save();

        File preferred = new File(tempHome, "vendese.properties");
        assertTrue("preferred properties must be created", preferred.isFile());
        assertTrue("legacy properties must NOT be deleted", legacy.isFile());
        assertEquals(preferred, config.getConfigFile());

        Properties saved = new Properties();
        java.io.FileInputStream in = new java.io.FileInputStream(preferred);
        saved.load(in);
        in.close();
        assertEquals("new-host", saved.getProperty("machine.hostname"));
    }

    @Test
    public void bothPresentPrefersVendeseProperties() throws Exception {
        File legacy = new File(tempHome, "unicentaopos.properties");
        File preferred = new File(tempHome, "vendese.properties");
        Properties lp = new Properties(); lp.setProperty("machine.hostname", "legacy"); 
        FileOutputStream lo = new FileOutputStream(legacy); lp.store(lo, "l"); lo.close();
        Properties pp = new Properties(); pp.setProperty("machine.hostname", "preferred");
        FileOutputStream po = new FileOutputStream(preferred); pp.store(po, "p"); po.close();

        AppConfig config = new AppConfig(new String[0]);
        assertEquals(preferred, config.getConfigFile());
        config.load();
        assertEquals("preferred", config.getProperty("machine.hostname"));
    }

    @Test
    public void defaultSqliteUsesLegacyDirectoryWhenItExists() throws Exception {
        File legacyDb = new File(tempHome, "unicentaopos-database.db");
        assertTrue(legacyDb.createNewFile());
        AppConfig config = new AppConfig(new String[0]);
        config.load();
        String url = config.getProperty("db.URL");
        assertTrue(url, url.contains("unicentaopos-database"));
        assertFalse(url.contains("vendese-database"));
    }

    @Test
    public void defaultSqliteUsesVendeseDirectoryForNewInstall() throws Exception {
        AppConfig config = new AppConfig(new String[0]);
        config.load();
        String url = config.getProperty("db.URL");
        assertTrue(url, url.contains("vendese-database"));
    }

    @Test
    public void secureKeyStoreCopiesLegacyKeyToPreferredWithoutDeleting() throws Exception {
        // simulate legacy key
        File legacy = new File(tempHome, ".unicentaopos.key");
        byte[] secret = new byte[] {1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16};
        java.io.FileOutputStream out = new java.io.FileOutputStream(legacy);
        out.write(secret); out.close();

        byte[] read = SecureKeyStore.get(".vendese.key", ".unicentaopos.key", 16);
        assertArrayEquals(secret, read);

        File preferred = new File(tempHome, ".vendese.key");
        assertTrue("preferred key must be created", preferred.isFile());
        assertTrue("legacy key must NOT be deleted", legacy.isFile());
        byte[] preferredBytes = new byte[16];
        java.io.FileInputStream in = new java.io.FileInputStream(preferred);
        assertEquals(16, in.read(preferredBytes));
        in.close();
        assertArrayEquals(secret, preferredBytes);
    }

    @Test
    public void secureKeyStorePrefersExistingPreferredKey() throws Exception {
        File preferred = new File(tempHome, ".vendese.key");
        File legacy = new File(tempHome, ".unicentaopos.key");
        byte[] prefSecret = new byte[16]; for (int i=0;i<16;i++) prefSecret[i]=(byte)(i+1);
        byte[] legSecret = new byte[16]; for (int i=0;i<16;i++) legSecret[i]=(byte)(i+50);
        FileOutputStream po = new FileOutputStream(preferred); po.write(prefSecret); po.close();
        FileOutputStream lo = new FileOutputStream(legacy); lo.write(legSecret); lo.close();

        byte[] read = SecureKeyStore.get(".vendese.key", ".unicentaopos.key", 16);
        assertArrayEquals(prefSecret, read);
        // legacy untouched
        byte[] legRead = new byte[16]; java.io.FileInputStream in = new java.io.FileInputStream(legacy); in.read(legRead); in.close();
        assertArrayEquals(legSecret, legRead);
    }

    @Test
    public void secureKeyStoreCreatesNewSecretInPreferred() throws Exception {
        byte[] read = SecureKeyStore.get(".vendese.key", ".unicentaopos.key", 16);
        assertNotNull(read);
        assertEquals(16, read.length);
        assertTrue(new File(tempHome, ".vendese.key").isFile());
        // no legacy created when none existed
        assertFalse(new File(tempHome, ".unicentaopos.key").exists());
    }
}
