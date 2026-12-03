/*
 * Projet : LocalRide
 * Fichier : Ride.java
 * Description : Modèle d'une course fictive transmis entre les activités
 * Responsable(s) :
 * - Oussama OULINI
 */
package ma.emsi.localride;

import android.content.Intent;

public final class Ride {
    public static final String EXTRA_DEPARTURE = "departure";
    public static final String EXTRA_DESTINATION = "destination";
    public static final String EXTRA_DISTANCE_KM = "distanceKm";
    public static final String EXTRA_PASSENGERS = "passengers";
    public static final String EXTRA_DATE = "date";
    public static final String EXTRA_TIME = "time";

    public final String departure;
    public final String destination;
    public final float distanceKm;
    public final int passengers;
    public final String date;
    public final String time;
    public final String vehicleType;
    public final String options;
    public final float proposedPrice;

    public Ride(String departure, String destination, float distanceKm, int passengers,
                String date, String time, String vehicleType, String options, float proposedPrice) {
        this.departure = departure;
        this.destination = destination;
        this.distanceKm = distanceKm;
        this.passengers = passengers;
        this.date = date;
        this.time = time;
        this.vehicleType = vehicleType;
        this.options = options;
        this.proposedPrice = proposedPrice;
    }

    public static Ride fromIntent(Intent intent) {
        return new Ride(
                intent.getStringExtra(EXTRA_DEPARTURE),
                intent.getStringExtra(EXTRA_DESTINATION),
                intent.getFloatExtra(EXTRA_DISTANCE_KM, 0f),
                intent.getIntExtra(EXTRA_PASSENGERS, 1),
                intent.getStringExtra(EXTRA_DATE),
                intent.getStringExtra(EXTRA_TIME),
                intent.getStringExtra(Constants.EXTRA_VEHICLE_TYPE),
                intent.getStringExtra(Constants.EXTRA_OPTIONS),
                intent.getFloatExtra(Constants.EXTRA_PASSENGER_PRICE, 0f));
    }

    public void putExtras(Intent intent) {
        intent.putExtra(EXTRA_DEPARTURE, departure);
        intent.putExtra(EXTRA_DESTINATION, destination);
        intent.putExtra(EXTRA_DISTANCE_KM, distanceKm);
        intent.putExtra(EXTRA_PASSENGERS, passengers);
        intent.putExtra(EXTRA_DATE, date);
        intent.putExtra(EXTRA_TIME, time);
        if (vehicleType != null) intent.putExtra(Constants.EXTRA_VEHICLE_TYPE, vehicleType);
        if (options != null) intent.putExtra(Constants.EXTRA_OPTIONS, options);
        intent.putExtra(Constants.EXTRA_PASSENGER_PRICE, proposedPrice);
        intent.putExtra(Constants.EXTRA_ROUTE, departure + " → " + destination);
    }
}
