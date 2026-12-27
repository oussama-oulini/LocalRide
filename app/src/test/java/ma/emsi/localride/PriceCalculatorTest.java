/*
 * Projet : LocalRide
 * Fichier : PriceCalculatorTest.java
 * Description : Vérification du calcul du prix et des limites de 70 % à 150 %
 * Responsable(s) :
 * - Safouane NAIM
 */
package ma.emsi.localride;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PriceCalculatorTest {

    private final Vehicle economy = new Vehicle("Économique", "", 4, 0, 7f, 3.5f, 15f);

    @Test
    public void referencePriceUsesDistance() {
        // 7 + 3,8 × 3,5 = 20,3
        assertEquals(20, PriceCalculator.referencePrice(economy, 3.8f, 1, 0));
    }

    @Test
    public void shortTripCostsTheMinimum() {
        assertEquals(15, PriceCalculator.referencePrice(economy, 0.5f, 1, 0));
    }

    @Test
    public void passengersAndOptionsAreAdded() {
        // 20,3 + 2 passagers × 3 + climatisation 5 + siège enfant 10
        assertEquals(41, PriceCalculator.referencePrice(economy, 3.8f, 3,
                PriceCalculator.AIR_CONDITIONING + PriceCalculator.CHILD_SEAT));
    }

    @Test
    public void proposedPriceFollowsThePercentage() {
        assertEquals(100, PriceCalculator.proposedPrice(100, 100));
        assertEquals(70, PriceCalculator.proposedPrice(100, 70));
        assertEquals(150, PriceCalculator.proposedPrice(100, 150));
    }

    @Test
    public void proposedPriceNeverLeavesTheLimits() {
        for (int reference = 10; reference <= 500; reference++) {
            for (int percent = 0; percent <= 200; percent++) {
                int price = PriceCalculator.proposedPrice(reference, percent);
                assertTrue(price * 100 >= reference * 70);
                assertTrue(price * 100 <= reference * 150);
            }
        }
    }
}
