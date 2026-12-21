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

    private static final String PREFIX = "/com/openbravo/pos/scripts/Derby";

    @Test
    public void release3850MigratesFrom38311InOrder() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.83.11", "3.85.0", PREFIX);
        assertEquals(Arrays.asList(
                PREFIX + "-upgrade-3.83.11.sql",
                PREFIX + "-upgrade-3.84.0.sql"), scripts);
    }

    @Test
    public void release3850HasSelfMarkerScript() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.85.0", "3.85.0", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.85.0.sql"), scripts);
    }

    @Test
    public void release3860MigratesFrom3850InOrder() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.85.0", "3.86.0", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.85.0.sql"), scripts);
    }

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
    public void newDatabaseUsesCreateScript() {
        List<String> scripts = DatabaseUpgradePlan.scripts(null, "3.83.11", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-create.sql"), scripts);
    }

    @Test
    public void singlePendingUpgradeKeepsOneScript() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.83.10", "3.83.11", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.83.10.sql"), scripts);
    }

    @Test
    public void skippedVersionsAreAppliedInOrder() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.83.9", "3.83.11", PREFIX);
        assertEquals(Arrays.asList(
                PREFIX + "-upgrade-3.83.9.sql",
                PREFIX + "-upgrade-3.83.10.sql"), scripts);
    }

    @Test
    public void longChainIsOrderedAndComplete() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.82", "3.83.11", PREFIX);
        assertTrue(scripts.get(0).endsWith("-upgrade-3.82.sql"));
        assertTrue(scripts.contains(PREFIX + "-upgrade-3.83.0.sql"));
        assertTrue(scripts.contains(PREFIX + "-upgrade-3.83.10.sql"));
        for (int i = 1; i < scripts.size(); i++) {
            String previous = versionOf(scripts.get(i - 1));
            String current = versionOf(scripts.get(i));
            assertTrue(previous + " debe ir antes que " + current,
                    DatabaseUpgradePlan.compare(previous, current) < 0);
        }
    }

    @Test
    public void legacyVersionsKeepSingleScript() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.60", "3.83.11", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.60.sql"), scripts);
    }

    @Test
    public void newerDatabaseDoesNotDowngrade() {
        List<String> scripts = DatabaseUpgradePlan.scripts("3.84.0", "3.83.11", PREFIX);
        assertEquals(Arrays.asList(PREFIX + "-upgrade-3.84.0.sql"), scripts);
    }

    @Test
    public void versionComparisonHandlesPatchNumbers() {
        assertTrue(DatabaseUpgradePlan.compare("3.83.10", "3.83.9") > 0);
        assertTrue(DatabaseUpgradePlan.compare("3.83.0", "3.82") > 0);
        assertEquals(0, DatabaseUpgradePlan.compare("3.83", "3.83.0"));
    }

    private static String versionOf(String script) {
        int index = script.lastIndexOf("-upgrade-");
        return script.substring(index + "-upgrade-".length(), script.length() - ".sql".length());
    }
}
