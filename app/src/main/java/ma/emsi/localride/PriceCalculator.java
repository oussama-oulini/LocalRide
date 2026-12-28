/*
 * Projet : LocalRide
 * Fichier : PriceCalculator.java
 * Description : Calcul du prix de référence et du prix proposé, limité entre 70 % et 150 %
 * Responsable(s) :
 * - Safouane NAIM
 */
package ma.emsi.localride;

/** Calculs sans interface graphique, en dirhams entiers. Les tarifs et limites sont modifiables ici. */
public final class PriceCalculator {

    // Limites du prix proposé, en % du prix de référence (aussi vérifiées dans firestore.rules)
    public static final int MIN_PERCENT = 70;
    public static final int MAX_PERCENT = 150;

    // Suppléments (MAD)
    public static final int AIR_CONDITIONING = 5;
    public static final int LUGGAGE = 5;
    public static final int CHILD_SEAT = 10;
    public static final int PETS = 10;
    /** Par passager au-delà du premier. */
    public static final int EXTRA_PASSENGER = 3;

    private PriceCalculator() { }

    /** max(minimum, prise en charge + km × prix/km) + passagers supplémentaires + options. */
    public static int referencePrice(Vehicle vehicle, float distanceKm, int passengers, int optionsTotal) {
        float trip = Math.max(vehicle.minFare, vehicle.baseFare + distanceKm * vehicle.pricePerKm);
        return Math.round(trip + (passengers - 1) * EXTRA_PASSENGER + optionsTotal);
    }

    /** Prix de référence × pourcentage. L'arrondi au dirham ne fait jamais sortir des limites. */
    public static int proposedPrice(int referencePrice, int percent) {
        int min = (referencePrice * MIN_PERCENT + 99) / 100; // arrondi au-dessus
        int max = referencePrice * MAX_PERCENT / 100;        // arrondi en dessous
        int price = Math.round(referencePrice * percent / 100f);
        return Math.max(min, Math.min(max, price));
    }
}
