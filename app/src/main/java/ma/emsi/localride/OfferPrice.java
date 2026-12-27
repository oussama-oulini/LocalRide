/*
 * Projet : LocalRide
 * Fichier : OfferPrice.java
 * Description : Lecture, arrondi, contrôle et affichage du prix d'une offre
 * Responsable(s) :
 * - Kharas Nouamane
 */
package ma.emsi.localride;

import java.util.Locale;

public final class OfferPrice {

    private OfferPrice() { }

    /** Convertit une saisie en prix arrondi à 0,1 MAD ; null si ce n'est pas un nombre positif. */
    public static Double parse(String text) {
        try {
            double value = Math.round(Double.parseDouble(text.trim().replace(',', '.')) * 10) / 10.0;
            return value > 0 ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Même règle que firestore.rules : jamais sous le prix du passager. */
    public static boolean isAllowed(double price, double passengerPrice) {
        return price >= passengerPrice;
    }

    /** 45.0 -> "45" ; 45.5 -> "45.5" */
    public static String format(double price) {
        return price == Math.rint(price)
                ? String.format(Locale.US, "%.0f", price)
                : String.format(Locale.US, "%.1f", price);
    }
}
