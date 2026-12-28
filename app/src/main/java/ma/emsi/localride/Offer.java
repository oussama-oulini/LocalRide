/*
 * Projet : LocalRide
 * Fichier : Offer.java
 * Description : Offre d'un chauffeur lue dans rideRequests/{requestId}/offers/{driverId}
 * Responsable(s) :
 * - Oussama OULINI
 */
package ma.emsi.localride;

import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public final class Offer {
    public final String driverId;
    public final String driverName;
    public final float rating;
    public final String vehicle;
    public final float price;
    public final String status;

    public Offer(String driverId, String driverName, float rating, String vehicle, float price, String status) {
        this.driverId = driverId;
        this.driverName = driverName;
        this.rating = rating;
        this.vehicle = vehicle;
        this.price = price;
        this.status = status;
    }

    /** L'identifiant du document est l'uid du chauffeur. */
    public static Offer fromDocument(DocumentSnapshot document) {
        return new Offer(document.getId(), document.getString("driverNom"), number(document, "driverNote"),
                document.getString("vehicule"), number(document, "prix"), document.getString("statut"));
    }

    /** Offres qui attendent une réponse du passager, de la moins chère à la plus chère. */
    public static List<Offer> awaitingAnswer(List<Offer> offers) {
        List<Offer> waiting = new ArrayList<>();
        for (Offer offer : offers) {
            if ("envoyee".equals(offer.status)) waiting.add(offer);
        }
        waiting.sort((first, second) -> Float.compare(first.price, second.price));
        return waiting;
    }

    private static float number(DocumentSnapshot document, String field) {
        Double value = document.getDouble(field);
        return value == null ? 0f : value.floatValue();
    }
}
