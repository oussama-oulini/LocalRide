/*
 * Projet : LocalRide
 * Fichier : RegistrationTest.java
 * Description : Vérification des champs du profil créé à l'inscription
 * Responsable(s) :
 * - Kharas Nouamane
 */
package ma.emsi.localride;

import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class RegistrationTest {

    @Test
    public void passengerProfileHasTheExpectedFieldsAndNoVehicle() {
        Map<String, Object> profile = Registration.passengerProfile(
                "Salma", "Alaoui", "salma@localride.ma", "0612345678");

        assertEquals("Salma", profile.get("prenom"));
        assertEquals("Alaoui", profile.get("nom"));
        assertEquals("salma@localride.ma", profile.get("email"));
        assertEquals("0612345678", profile.get("telephone"));
        assertEquals("passager", profile.get("role"));
        assertEquals(5, profile.get("note"));
        assertEquals(0, profile.get("nbNotes"));
        assertFalse(profile.containsKey("plaque"));
        assertFalse(profile.containsKey("vehicule"));
    }

    @Test
    public void driverProfileAlsoHasVehicleAndPlate() {
        Map<String, Object> profile = Registration.driverProfile(
                "Karim", "Benali", "karim@localride.ma", "0612345678", "Confort", "12345-A-26");

        assertEquals("chauffeur", profile.get("role"));
        assertEquals("Confort", profile.get("vehicule"));
        assertEquals("12345-A-26", profile.get("plaque"));
        assertEquals(9, profile.size());
    }
}
