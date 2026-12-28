/*
 * Projet : LocalRide
 * Fichier : RidePositionTest.java
 * Description : Tests de la conversion entre progression et position du chauffeur
 * Responsable(s) :
 * - Youness BOUSWIR
 */
package ma.emsi.localride;

import com.google.firebase.firestore.GeoPoint;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class RidePositionTest {

    private static final GeoPoint GUELIZ = new GeoPoint(31.6347, -8.0089);
    private static final GeoPoint MEDINA = new GeoPoint(31.6258, -7.9891);

    @Test
    public void progressSurvivesConversionToPosition() {
        for (int progress = 0; progress <= 100; progress += 5) {
            GeoPoint position = RidePosition.at(GUELIZ, MEDINA, progress);
            assertEquals(progress, RidePosition.progressOf(GUELIZ, MEDINA, position));
        }
    }

    @Test
    public void driverFartherThanTheStartHasNoProgress() {
        assertEquals(0, RidePosition.progressOf(GUELIZ, MEDINA, new GeoPoint(31.65, -8.05)));
        assertEquals(0, RidePosition.progressOf(GUELIZ, MEDINA, new GeoPoint(31.60, -7.90)));
    }

    @Test
    public void driverArrivesWithinFiftyMeters() {
        assertEquals(100, RidePosition.progressOf(GUELIZ, MEDINA, new GeoPoint(31.6261, -7.9891))); // 33 m
        assertEquals(97, RidePosition.progressOf(GUELIZ, MEDINA, new GeoPoint(31.6264, -7.9891)));  // 67 m
    }

    @Test
    public void distanceIsInMeters() {
        assertEquals(111195, RidePosition.distanceMeters(new GeoPoint(31, -8), new GeoPoint(32, -8)), 1);
    }

    @Test
    public void routeNeedsTwoDifferentPoints() {
        assertTrue(RidePosition.isKnown(GUELIZ, MEDINA));
        assertFalse(RidePosition.isKnown(null, MEDINA));
        assertFalse(RidePosition.isKnown(GUELIZ, null));
        assertFalse(RidePosition.isKnown(GUELIZ, GUELIZ));
    }
}
