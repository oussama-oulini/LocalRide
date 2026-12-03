/*
 * Projet : LocalRide
 * Fichier : MockAccountStoreTest.java
 * Description : Vérification de l’authentification et de l’inscription locale fictive
 * Responsable(s) :
 * - Safouane NAIM
 * - Nouamane KHARAS
 */
package ma.emsi.localride;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class MockAccountStoreTest {

    @Test
    public void authenticatesDemoAccountsWithoutCaseSensitiveEmail() {
        MockAccountStore.Account account = MockAccountStore.authenticate(
                "PASSAGER@LOCALRIDE.MA", "123456");

        assertNotNull(account);
        assertEquals(Constants.ROLE_PASSAGER, account.role);
    }

    @Test
    public void registrationMakesAccountUsableAndRejectsDuplicateEmail() {
        String email = "test-" + System.nanoTime() + "@localride.ma";

        assertTrue(MockAccountStore.register(email, "password123", "Test User", Constants.ROLE_PASSAGER));
        assertFalse(MockAccountStore.register(email.toUpperCase(), "other123", "Duplicate", Constants.ROLE_CHAUFFEUR));
        assertEquals("Test User", MockAccountStore.authenticate(email, "password123").username);
        assertNull(MockAccountStore.authenticate(email, "wrong-password"));
    }
}
