/*
 * Projet : LocalRide
 * Fichier : RidePosition.java
 * Description : Conversion entre la progression (0 à 100) et la position du chauffeur enregistrée dans Firestore
 * Responsable(s) :
 * - Youness BOUSWIR
 */
package ma.emsi.localride;

import com.google.firebase.firestore.GeoPoint;

/** Le trajet est représenté par une ligne droite entre le départ et la destination. */
public final class RidePosition {

    private static final double EARTH_RADIUS_M = 6371000;
    private static final double ARRIVED_M = 50; // précision courante d'un GPS en ville

    private RidePosition() { }

    /** Vrai si les deux points sont connus et différents. */
    public static boolean isKnown(GeoPoint start, GeoPoint end) {
        return start != null && end != null && !start.equals(end);
    }

    /** Position du chauffeur pour une progression de 0 à 100. */
    public static GeoPoint at(GeoPoint start, GeoPoint end, int progress) {
        double ratio = progress / 100.0;
        return new GeoPoint(
                start.getLatitude() + (end.getLatitude() - start.getLatitude()) * ratio,
                start.getLongitude() + (end.getLongitude() - start.getLongitude()) * ratio);
    }

    /** Progression de 0 à 100 selon la distance restante ; 0 si le chauffeur est plus loin que le départ. */
    public static int progressOf(GeoPoint start, GeoPoint end, GeoPoint position) {
        double remaining = distanceMeters(position, end);
        if (remaining <= ARRIVED_M) return 100;
        double ratio = 1 - remaining / distanceMeters(start, end);
        return (int) Math.min(99, Math.round(Math.max(0, ratio) * 100)); // 100 seulement à l'arrivée
    }

    /** Distance à vol d'oiseau (formule de haversine). */
    static double distanceMeters(GeoPoint a, GeoPoint b) {
        double latitude = Math.toRadians(b.getLatitude() - a.getLatitude()) / 2;
        double longitude = Math.toRadians(b.getLongitude() - a.getLongitude()) / 2;
        double h = Math.sin(latitude) * Math.sin(latitude)
                + Math.cos(Math.toRadians(a.getLatitude())) * Math.cos(Math.toRadians(b.getLatitude()))
                * Math.sin(longitude) * Math.sin(longitude);
        return 2 * EARTH_RADIUS_M * Math.asin(Math.min(1, Math.sqrt(h)));
    }
}
