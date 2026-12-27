/*
 * Projet : LocalRide
 * Fichier : MockRideDataTest.java
 * Description : Vérification des coordonnées, des distances fictives et des offres des chauffeurs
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
    public void everyLocationHasCoordinatesInMarrakech() {
        assertInMarrakech(MockRideData.DEFAULT_DEPARTURE);
        for (String destination : MockRideData.destinationsFrom(MockRideData.DEFAULT_DEPARTURE)) {
            assertInMarrakech(destination);
        }
        assertEquals(31.6069, MockRideData.latitudeOf("Aéroport Marrakech"), 0.00001);
        assertEquals(-8.0363, MockRideData.longitudeOf("Aéroport Marrakech"), 0.00001);
        assertThrows(IllegalArgumentException.class, () -> MockRideData.latitudeOf("Unknown"));
    }

    private static void assertInMarrakech(String location) {
        assertEquals(location, 31.62, MockRideData.latitudeOf(location), 0.05);
        assertEquals(location, -8.01, MockRideData.longitudeOf(location), 0.05);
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
