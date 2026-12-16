package com.openbravo.pos.forms;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class AdminPasswordPromptTest {

    private static AppUser user(String role, String password) {
        return new AppUser("0", "Administrator", password, null, role, null);
    }

    @Test
    public void administratorWithoutPasswordMustBePrompted() {
        assertTrue(AdminPasswordPrompt.requiresAdministratorPassword(user("0", null)));
        assertTrue(AdminPasswordPrompt.requiresAdministratorPassword(user("0", "")));
        assertTrue(AdminPasswordPrompt.requiresAdministratorPassword(user("0", "empty:")));
    }

    @Test
    public void administratorWithPasswordIsNotPrompted() {
        assertFalse(AdminPasswordPrompt.requiresAdministratorPassword(user("0", "pbkdf2$600000$00$00")));
        assertFalse(AdminPasswordPrompt.requiresAdministratorPassword(user("0", "sha1:ABCD")));
    }

    @Test
    public void otherRolesAreNotPrompted() {
        assertFalse(AdminPasswordPrompt.requiresAdministratorPassword(user("1", null)));
        assertFalse(AdminPasswordPrompt.requiresAdministratorPassword(user("2", "empty:")));
    }
}
