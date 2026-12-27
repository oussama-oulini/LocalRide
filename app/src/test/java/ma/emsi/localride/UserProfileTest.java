/*
 * Projet : LocalRide
 * Fichier : UserProfileTest.java
 * Description : Vérification des champs modifiables du profil
 * Responsable(s) :
 * - Kharas Nouamane
 */
package ma.emsi.localride;

import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;

public class UserProfileTest {

    @Test
    public void onlyNameAndPhoneAreModified() {
        Map<String, Object> changes = UserProfile.changes("Salma", "Alaoui", "0612345678");

        assertEquals(3, changes.size());
        assertEquals("Salma", changes.get("prenom"));
        assertEquals("Alaoui", changes.get("nom"));
        assertEquals("0612345678", changes.get("telephone"));
    }
}
