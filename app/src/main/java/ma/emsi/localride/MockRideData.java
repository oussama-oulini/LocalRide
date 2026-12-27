/*
 * Projet : LocalRide
 * Fichier : MockRideData.java
 * Description : Lieux, coordonnées, distances et offres fictives de Marrakech
 * Responsable(s) :
 * - Oussama OULINI
 */
package ma.emsi.localride;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class MockRideData {
    public static final String DEFAULT_DEPARTURE = "Guéliz";

    private static final String[] LOCATIONS = {
            "Guéliz",
            "Jemaa el-Fna",
            "Gare Marrakech",
            "Menara Mall",
            "Marrakech Medina",
            "Aéroport Marrakech"
    };

    /** Latitude et longitude approximatives, dans le même ordre que LOCATIONS. */
    private static final double[][] COORDINATES = {
            {31.6340, -8.0100},
            {31.6258, -7.9891},
            {31.6306, -8.0169},
            {31.6050, -8.0100},
            {31.6295, -7.9811},
            {31.6069, -8.0363}
    };

    private static final float[][] DISTANCES_KM = {
            {0f, 3.8f, 1.8f, 3.1f, 4.2f, 5.3f},
            {3.8f, 0f, 4.5f, 4.2f, 1.2f, 6.5f},
            {1.8f, 4.5f, 0f, 2.8f, 4.8f, 4.2f},
            {3.1f, 4.2f, 2.8f, 0f, 4.6f, 3.4f},
            {4.2f, 1.2f, 4.8f, 4.6f, 0f, 7.0f},
            {5.3f, 6.5f, 4.2f, 3.4f, 7.0f, 0f}
    };

    private MockRideData() { }

    public static String[] destinationsFrom(String departure) {
        int departureIndex = indexOfLocation(departure);
        String[] destinations = new String[LOCATIONS.length - 1];
        int outputIndex = 0;
        for (int i = 0; i < LOCATIONS.length; i++) {
            if (i != departureIndex) destinations[outputIndex++] = LOCATIONS[i];
        }
        return destinations;
    }

    public static float distanceBetween(String departure, String destination) {
        int departureIndex = indexOfLocation(departure);
        int destinationIndex = indexOfLocation(destination);
        if (departureIndex == destinationIndex) {
            throw new IllegalArgumentException("Departure and destination must differ.");
        }
        return DISTANCES_KM[departureIndex][destinationIndex];
    }

    public static double latitudeOf(String location) {
        return COORDINATES[indexOfLocation(location)][0];
    }

    public static double longitudeOf(String location) {
        return COORDINATES[indexOfLocation(location)][1];
    }

    public static List<Offer> sampleOffers(Ride ride) {
        if (ride == null || ride.proposedPrice < 0f) {
            throw new IllegalArgumentException("A ride with a non-negative proposed price is required.");
        }
        String vehicleType = ride.vehicleType == null
                ? "Économique"
                : ride.vehicleType;
        float price = ride.proposedPrice;
        List<Offer> offers = new ArrayList<>();
        offers.add(new Offer("Youssef El Amrani", 4.8f, vehicleType, price, R.drawable.ic_person));
        offers.add(new Offer("Amine Benali", 4.6f, vehicleType, price + 5f, R.drawable.ic_person));
        offers.add(new Offer("Karim Mansouri", 4.9f, vehicleType, price + 8f, R.drawable.ic_person));
        return Collections.unmodifiableList(offers);
    }

    private static int indexOfLocation(String location) {
        if (location != null) {
            for (int i = 0; i < LOCATIONS.length; i++) {
                if (LOCATIONS[i].equals(location)) return i;
            }
        }
        throw new IllegalArgumentException("Unknown Marrakech location: " + location);
    }
}
