/*
 * Projet : LocalRide
 * Fichier : OfferTest.java
 * Description : Vérification du filtre et du tri des offres des chauffeurs
 * Responsable(s) :
 * - Oussama OULINI
 */
package ma.emsi.localride;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class OfferTest {

    @Test
    public void keepsOnlyOffersAwaitingAnswerSortedByPrice() {
        List<Offer> offers = Offer.awaitingAnswer(Arrays.asList(
                offer("a", 60f, "envoyee"),
                offer("b", 45f, "refusee"),
                offer("c", 50.5f, "envoyee"),
                offer("d", 40f, "acceptee"),
                offer("e", 30f, null)));

        assertEquals(2, offers.size());
        assertEquals("c", offers.get(0).driverId);
        assertEquals("a", offers.get(1).driverId);
    }

    @Test
    public void acceptsAnEmptyList() {
        assertTrue(Offer.awaitingAnswer(Collections.emptyList()).isEmpty());
    }

    private static Offer offer(String driverId, float price, String status) {
        return new Offer(driverId, "Chauffeur", 4.5f, "Dacia Logan", price, status);
    }
}
