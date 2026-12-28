/*
 * Projet : LocalRide
 * Fichier : MockRideDataTest.java
 * Description : Vérification des coordonnées et des distances fictives
 * Responsable(s) :
 * - Oussama OULINI
 */
package ma.emsi.localride;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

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
}
