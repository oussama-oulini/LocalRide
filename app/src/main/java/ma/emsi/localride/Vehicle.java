/*
 * Projet : LocalRide
 * Fichier : Vehicle.java
 * Description : Modèle de véhicule et de son barème fictif
 * Responsable(s) :
 * - Oussama OULINI
 */
package ma.emsi.localride;

import androidx.annotation.DrawableRes;

public final class Vehicle {
    public final String name;
    public final String description;
    public final int seats;
    @DrawableRes public final int iconRes;
    public final float baseFare;
    public final float pricePerKm;
    public final float minFare;
    public float referencePrice;

    public Vehicle(String name, String description, int seats, @DrawableRes int iconRes,
                   float baseFare, float pricePerKm, float minFare) {
        this.name = name;
        this.description = description;
        this.seats = seats;
        this.iconRes = iconRes;
        this.baseFare = baseFare;
        this.pricePerKm = pricePerKm;
        this.minFare = minFare;
    }
}
