/*
 * Projet : LocalRide
 * Fichier : MockRideDataTest.java
 * Description : Vérification des distances fictives et des offres des chauffeurs
 * Responsable(s) :
 * - Oussama OULINI
 */
package ma.emsi.localride;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class MockRideDataTest {

    @Test
    public void distancesAreSymmetricAndDestinationsExcludeDeparture() {
        assertEquals(3.8f,
                MockRideData.distanceBetween("Guéliz", "Jemaa el-Fna"), 0.001f);
        assertEquals(
                MockRideData.distanceBetween("Guéliz", "Jemaa el-Fna"),
                MockRideData.distanceBetween("Jemaa el-Fna", "Guéliz"), 0.001f);
        assertEquals(5, MockRideData.destinationsFrom("Guéliz").length);
    }

    @Test
    public void rejectsUnknownOrIdenticalLocations() {
        assertThrows(IllegalArgumentException.class,
                () -> MockRideData.distanceBetween("Unknown", "Guéliz"));
        assertThrows(IllegalArgumentException.class,
                () -> MockRideData.distanceBetween("Guéliz", "Guéliz"));
    }

    @Test
    public void offersNeverFallBelowPassengerPrice() {
        Ride ride = new Ride("Guéliz", "Jemaa el-Fna", 3.8f, 1,
                "01/12/2026", "18:00", "Taxi", "", 51f);

        List<Offer> offers = MockRideData.sampleOffers(ride);

        assertEquals(3, offers.size());
        for (Offer offer : offers) {
            assertTrue(offer.price >= ride.proposedPrice);
        }
    }
}
