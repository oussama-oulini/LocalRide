/*
 * Projet : LocalRide
 * Fichier : RidePosition.java
 * Description : Conversion entre la progression simulée (0 à 100) et la position du chauffeur enregistrée dans Firestore
 * Responsable(s) :
 * - Youness BOUSWIR
 */
package ma.emsi.localride;

import com.google.firebase.firestore.GeoPoint;

/** Le trajet simulé est une ligne droite entre le départ et la destination. */
public final class RidePosition {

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

    /** Progression de 0 à 100 : projection de la position sur le trajet. */
    public static int progressOf(GeoPoint start, GeoPoint end, GeoPoint position) {
        double latitude = end.getLatitude() - start.getLatitude();
        double longitude = end.getLongitude() - start.getLongitude();
        double ratio = ((position.getLatitude() - start.getLatitude()) * latitude
                + (position.getLongitude() - start.getLongitude()) * longitude)
                / (latitude * latitude + longitude * longitude);
        return (int) Math.round(Math.max(0, Math.min(1, ratio)) * 100);
    }
}
