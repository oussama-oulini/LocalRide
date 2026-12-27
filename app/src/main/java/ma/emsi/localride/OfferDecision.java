/*
 * Projet : LocalRide
 * Fichier : OfferDecision.java
 * Description : Réponse du passager à une offre : refus, ou acceptation avec création de la course (transactions Firestore)
 * Responsable(s) :
 * - Safouane NAIM
 */
package ma.emsi.localride;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.util.HashMap;
import java.util.Map;

/**
 * Une transaction relit les données puis écrit tout, ou rien.
 * Deux offres ne peuvent donc pas être acceptées pour la même demande.
 */
public final class OfferDecision {

    private OfferDecision() { }

    /** Accepte l'offre au prix affiché et crée la course. Résultat : l'identifiant de la course (rideId). */
    public static Task<String> accept(String requestId, String driverId, double displayedPrice) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference requestRef = db.collection("rideRequests").document(requestId);
        DocumentReference offerRef = requestRef.collection("offers").document(driverId);
        DocumentReference rideRef = db.collection("rides").document(); // identifiant généré

        return db.runTransaction(transaction -> {
            // 1. Lectures (toujours avant les écritures)
            DocumentSnapshot request = transaction.get(requestRef);
            DocumentSnapshot offer = transaction.get(offerRef);
            checkAvailable(request, offer);
            Double price = offer.getDouble("prix");
            if (price == null || price != displayedPrice) throw unavailable(); // prix modifié entre-temps

            String passengerId = request.getString("passengerId");
            DocumentSnapshot passenger = transaction.get(db.collection("users").document(passengerId));
            DocumentSnapshot driver = transaction.get(db.collection("users").document(driverId));

            // 2. Écritures
            transaction.update(requestRef, "statut", "acceptee");
            transaction.update(offerRef, "statut", "acceptee");
            transaction.set(rideRef, rideData(requestId, driverId, request, offer, passenger, driver));
            return rideRef.getId();
        });
    }

    /** Refuse l'offre ; la demande reste ouverte aux autres chauffeurs. */
    public static Task<Void> refuse(String requestId, String driverId) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference requestRef = db.collection("rideRequests").document(requestId);
        DocumentReference offerRef = requestRef.collection("offers").document(driverId);

        return db.runTransaction(transaction -> {
            checkAvailable(transaction.get(requestRef), transaction.get(offerRef));
            transaction.update(offerRef, "statut", "refusee");
            return null;
        });
    }

    /** Vrai si le passager peut encore répondre à l'offre. */
    public static boolean isAvailable(DocumentSnapshot request, DocumentSnapshot offer) {
        return "ouverte".equals(request.getString("statut")) && "envoyee".equals(offer.getString("statut"));
    }

    private static void checkAvailable(DocumentSnapshot request, DocumentSnapshot offer)
            throws FirebaseFirestoreException {
        if (!isAvailable(request, offer)) throw unavailable();
    }

    private static FirebaseFirestoreException unavailable() {
        return new FirebaseFirestoreException("Offre indisponible", FirebaseFirestoreException.Code.NOT_FOUND);
    }

    /** Champs de rides/{rideId}, selon la section 5 de la fiche de conception. */
    private static Map<String, Object> rideData(String requestId, String driverId, DocumentSnapshot request,
                                                DocumentSnapshot offer, DocumentSnapshot passenger,
                                                DocumentSnapshot driver) {
        Map<String, Object> trip = new HashMap<>();
        trip.put("depart", request.get("depart"));
        trip.put("destination", request.get("destination"));
        trip.put("coordonnees", request.get("coordonnees"));
        trip.put("distanceKm", request.get("distanceKm"));

        Map<String, Object> data = new HashMap<>();
        data.put("requestId", requestId);
        data.put("passengerId", request.get("passengerId"));
        data.put("passengerNom", request.get("passengerNom"));
        data.put("passengerTelephone", passenger.get("telephone"));
        data.put("driverId", driverId);
        data.put("driverNom", offer.get("driverNom"));
        data.put("driverTelephone", driver.get("telephone"));
        data.put("plaque", driver.get("plaque"));
        data.put("trajet", trip);
        data.put("dateHeure", request.get("dateHeure"));
        data.put("prixFinal", offer.get("prix"));
        data.put("statut", "acceptee");
        // Remplis pendant et après la course (LiveTrackingActivity)
        data.put("positionChauffeur", null);
        data.put("chauffeurProche", false);
        data.put("vehiculeVerifie", false);
        data.put("noteDuPassager", null);
        data.put("noteDuChauffeur", null);
        return data;
    }
}
