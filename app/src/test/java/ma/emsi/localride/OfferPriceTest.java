/*
 * Projet : LocalRide
 * Fichier : OfferPriceTest.java
 * Description : Vérification du prix et des champs d'une offre
 * Responsable(s) :
 * - Kharas Nouamane
 */
package ma.emsi.localride;

import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class OfferPriceTest {

    @Test
    public void parsesAndRoundsToOneDecimal() {
        assertEquals(Double.valueOf(45.3), OfferPrice.parse("45,29"));
        assertEquals(Double.valueOf(45), OfferPrice.parse(" 45 "));
    }

    @Test
    public void rejectsInvalidOrNonPositivePrices() {
        assertNull(OfferPrice.parse(""));
        assertNull(OfferPrice.parse("abc"));
        assertNull(OfferPrice.parse("0"));
        assertNull(OfferPrice.parse("-5"));
    }

    @Test
    public void offerIsNeverBelowPassengerPrice() {
        assertFalse(OfferPrice.isAllowed(44.9, 45));
        assertTrue(OfferPrice.isAllowed(45, 45));
        assertTrue(OfferPrice.isAllowed(50, 45));
    }

    @Test
    public void formatsWithoutUselessDecimal() {
        assertEquals("45", OfferPrice.format(45));
        assertEquals("45.5", OfferPrice.format(45.5));
    }

    @Test
    public void offerHasExactlyTheExpectedFields() {
        Map<String, Object> offer = OfferSender.offerData("Karim Benali", 4.8, "Confort", 50);

        assertEquals(5, offer.size());
        assertEquals("Karim Benali", offer.get("driverNom"));
        assertEquals(4.8, offer.get("driverNote"));
        assertEquals("Confort", offer.get("vehicule"));
        assertEquals(50.0, offer.get("prix"));
        assertEquals("envoyee", offer.get("statut"));
    }
}
