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

package com.openbravo.data.loader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class DatabaseUpgradePlanTest {

    private static final String PREFIX = "/com/openbravo/pos/scripts/SQLite";

    @Test
    public void release3860HasSelfMarkerScript() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.86.0", "3.86.0", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.86.0.sql"), scripts);
    }

    @Test
    public void release3861HasSelfMarkerScript() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.86.1", "3.86.1", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.86.1.sql"), scripts);
    }

    @Test
    public void release3861MigratesFrom3860InOrder() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.86.0", "3.86.1", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.86.0.sql"), scripts);
    }

    @Test
    public void release3862HasSelfMarkerScript() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.86.2", "3.86.2", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.86.2.sql"), scripts);
    }

    @Test
    public void release3862MigratesFrom3861InOrder() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.86.1", "3.86.2", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.86.1.sql"), scripts);
    }

    @Test
    public void release3863HasSelfMarkerScript() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.86.3", "3.86.3", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.86.3.sql"), scripts);
    }

    @Test
    public void release3863MigratesFrom3862InOrder() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.86.2", "3.86.3", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.86.2.sql"), scripts);
    }

    @Test
    public void release3864HasSelfMarkerScript() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.86.4", "3.86.4", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.86.4.sql"), scripts);
    }

    @Test
    public void release3864MigratesFrom3863InOrder() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.86.3", "3.86.4", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.86.3.sql"), scripts);
    }

    @Test
    public void release3870MigratesFrom3864InOrder() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.86.4", "3.87.0", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.86.4.sql"), scripts);
    }

    @Test
    public void release3870SelfVersionUsesMarker() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.87.0", "3.87.0", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.87.0.sql"), scripts);
    }

    @Test
    public void release3871MigratesFrom3870InOrder() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.87.0", "3.87.1", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.87.0.sql"), scripts);
    }

    @Test
    public void release3871SelfVersionUsesMarker() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.87.1", "3.87.1", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.87.1.sql"), scripts);
    }

    @Test
    public void release3920MigratesFrom3871InOrder() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.87.1", "3.92.0", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.87.1.sql",
                PREFIX + "-upgrade-3.87.2.sql",
                PREFIX + "-upgrade-3.91.1.sql"), scripts);
    }

    @Test
    public void release3920SelfVersionUsesMarker() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.92.0", "3.92.0", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.92.0.sql"), scripts);
    }

    @Test
    public void release3950MigratesFrom3940InOrder() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.94.0", "3.95.0", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.94.0.sql"), scripts);
    }

    @Test
    public void release3950SelfVersionUsesMarker() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.95.0", "3.95.0", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.95.0.sql"), scripts);
    }

    @Test
    public void release3950Includes3940ScriptFrom3930() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.93.0", "3.95.0", PREFIX);
        assertEquals(Arrays.asList(
                PREFIX + "-upgrade-3.93.0.sql",
                PREFIX + "-upgrade-3.94.0.sql"), scripts);
    }

    @Test
    public void release3960MigratesFrom3950InOrder() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.95.0", "3.96.0", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.95.0.sql"), scripts);
    }

    @Test
    public void release3960SelfVersionUsesMarker() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.96.0", "3.96.0", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.96.0.sql"), scripts);
    }

    @Test
    public void release3970MigratesFrom3960InOrder() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.96.0", "3.97.0", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.96.0.sql"), scripts);
    }

    @Test
    public void release3970SelfVersionUsesMarker() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.97.0", "3.97.0", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.97.0.sql"), scripts);
    }

    @Test
    public void release3960Includes3950ScriptFrom3940() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.94.0", "3.96.0", PREFIX);
        assertEquals(Arrays.asList(
                PREFIX + "-upgrade-3.94.0.sql",
                PREFIX + "-upgrade-3.95.0.sql"), scripts);
    }

    @Test
    public void newDatabaseUsesCreateScript() {
        List<String> scripts = DatabaseUpgradePlan.scripts(null, "3.92.0", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-create.sql"), scripts);
    }

    @Test
    public void singlePendingUpgradeKeepsOneScript() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.86.0", "3.86.1", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.86.0.sql"), scripts);
    }

    @Test
    public void skippedVersionsAreAppliedInOrder() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.86.0", "3.86.2", PREFIX);
        assertEquals(Arrays.asList(
                PREFIX + "-upgrade-3.86.0.sql",
                PREFIX + "-upgrade-3.86.1.sql"), scripts);
    }

    @Test
    public void longChainIsOrderedAndComplete() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.86.0", "3.92.0", PREFIX);
        assertTrue(scripts.get(0).endsWith("-upgrade-3.86.0.sql"));
        assertTrue(scripts.contains(PREFIX + "-upgrade-3.86.1.sql"));
        assertTrue(scripts.contains(PREFIX + "-upgrade-3.86.2.sql"));
        assertTrue(scripts.contains(PREFIX + "-upgrade-3.86.3.sql"));
        assertTrue(scripts.contains(PREFIX + "-upgrade-3.86.4.sql"));
        assertTrue(scripts.contains(PREFIX + "-upgrade-3.87.0.sql"));
        assertTrue(scripts.contains(PREFIX + "-upgrade-3.87.1.sql"));
        assertTrue(scripts.contains(PREFIX + "-upgrade-3.87.2.sql"));
        assertTrue(scripts.contains(PREFIX + "-upgrade-3.91.1.sql"));
        // 3.92.0 es la version objetivo (exclusive), no aparece en la lista
        for (int i = 1; i < scripts.size(); i++) {
            String previous = versionOf(scripts.get(i - 1));
            String current = versionOf(scripts.get(i));
            assertTrue(previous + " debe ir antes que " + current,
                    DatabaseUpgradePlan.compare(previous, current) < 0);
        }
    }

    @Test
    public void newerDatabaseDoesNotDowngrade() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.87.1", "3.86.4", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.87.1.sql"), scripts);
    }

    @Test
    public void versionComparisonHandlesPatchNumbers() {
        assertTrue(DatabaseUpgradePlan.compare("3.86.1", "3.86.0") > 0);
        assertTrue(DatabaseUpgradePlan.compare("3.87.0", "3.86.4") > 0);
        assertEquals(0, DatabaseUpgradePlan.compare("3.86", "3.86.0"));
    }

    private static String versionOf(String script) {
        int index = script.lastIndexOf("-upgrade-");
        return script.substring(index + "-upgrade-".length(), script.length() - ".sql".length());
    }
}
