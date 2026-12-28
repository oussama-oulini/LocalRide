/*
 * Projet : LocalRide
 * Fichier : RideClosingTest.java
 * Description : Tests du calcul des notes en fin de course et après une annulation
 * Responsable(s) :
 * - Youness BOUSWIR
 */
package ma.emsi.localride;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class RideClosingTest {

    @Test
    public void firstRatingReplacesTheInitialOne() {
        assertEquals(3, RideClosing.newAverage(5, 0, 3), 0.001);
    }

    @Test
    public void averageCountsEveryRating() {
        assertEquals(4.25, RideClosing.newAverage(4, 3, 5), 0.001);
    }

    @Test
    public void cancellingCostsTwoTenthsButNeverGoesBelowZero() {
        assertEquals(4.6, RideClosing.afterCancel(4.8), 0.001);
        assertEquals(0, RideClosing.afterCancel(0.1), 0.001);
    }

    @Test
    public void eachParticipantHasTheirOwnRatingField() {
        assertEquals("noteDuChauffeur", RideClosing.ratingField(true));
        assertEquals("noteDuPassager", RideClosing.ratingField(false));
    }
}
