/*
 * Projet : LocalRide
 * Fichier : Offer.java
 * Description : Modèle d'une offre fictive envoyée par un chauffeur
 * Responsable(s) :
 * - Oussama OULINI
 */
package ma.emsi.localride;

import androidx.annotation.DrawableRes;

public final class Offer {
    public final String driverName;
    public final float rating;
    public final String vehicleType;
    public final float price;
    @DrawableRes public final int photoRes;

    public Offer(String driverName, float rating, String vehicleType, float price, @DrawableRes int photoRes) {
        this.driverName = driverName;
        this.rating = rating;
        this.vehicleType = vehicleType;
        this.price = price;
        this.photoRes = photoRes;
    }
}
