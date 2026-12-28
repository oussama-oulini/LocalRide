/*
 * Projet : LocalRide
 * Fichier : RideClosing.java
 * Description : Fin de course avec notation, ou annulation avec pénalité (transactions Firestore)
 * Responsable(s) :
 * - Youness BOUSWIR
 */
package ma.emsi.localride;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;

/**
 * Statuts de rides/{rideId} : acceptee, puis terminee ou annulee.
 * Une transaction relit les données puis écrit tout, ou rien ; elle échoue tout de suite sans Internet.
 */
public final class RideClosing {

    public static final String STATUS_ACCEPTED = "acceptee";
    public static final String STATUS_FINISHED = "terminee";
    public static final String STATUS_CANCELLED = "annulee";

    static final double CANCEL_PENALTY = 0.2;

    private RideClosing() { }

    /** Champ de la note donnée par l'utilisateur : noteDuChauffeur est donnée par le chauffeur. */
    public static String ratingField(boolean isDriver) {
        return isDriver ? "noteDuChauffeur" : "noteDuPassager";
    }

    /** Termine la course et note l'autre participant. Chacun ne note qu'une fois. */
    public static Task<Void> finish(String rideId, boolean isDriver, float givenRating) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference rideRef = db.collection("rides").document(rideId);

        return db.runTransaction(transaction -> {
            // 1. Lectures (toujours avant les écritures)
            DocumentSnapshot ride = transaction.get(rideRef);
            String status = ride.getString("statut");
            if (!STATUS_ACCEPTED.equals(status) && !STATUS_FINISHED.equals(status)) throw closed();
            if (ride.get(ratingField(isDriver)) != null) return null; // déjà noté

            DocumentReference otherRef = db.collection("users")
                    .document(ride.getString(isDriver ? "passengerId" : "driverId"));
            DocumentSnapshot other = transaction.get(otherRef);
            Double rating = other.getDouble("note");
            Long count = other.getLong("nbNotes");

            // 2. Écritures
            transaction.update(rideRef, "statut", STATUS_FINISHED, ratingField(isDriver), givenRating);
            if (count != null) { // les règles refusent la note d'un profil sans nbNotes
                transaction.update(otherRef,
                        "note", newAverage(rating == null ? 0 : rating, count, givenRating), "nbNotes", count + 1);
            }
            return null;
        });
    }

    /** Annule la course et retire 0,2 étoile à celui qui annule. Résultat : sa nouvelle note, ou null si inconnue. */
    public static Task<Double> cancel(String rideId, boolean isDriver) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference rideRef = db.collection("rides").document(rideId);

        return db.runTransaction(transaction -> {
            DocumentSnapshot ride = transaction.get(rideRef);
            if (!STATUS_ACCEPTED.equals(ride.getString("statut"))) throw closed();
            DocumentReference myRef = db.collection("users")
                    .document(ride.getString(isDriver ? "driverId" : "passengerId"));
            Double rating = transaction.get(myRef).getDouble("note");

            transaction.update(rideRef, "statut", STATUS_CANCELLED);
            if (rating == null) return null;
            double newRating = afterCancel(rating);
            transaction.update(myRef, "note", newRating);
            return newRating;
        });
    }

    /** Vrai si l'échec vient d'une course déjà terminée ou annulée. */
    public static boolean isClosedError(Exception e) {
        return e instanceof FirebaseFirestoreException
                && ((FirebaseFirestoreException) e).getCode() == FirebaseFirestoreException.Code.FAILED_PRECONDITION;
    }

    private static FirebaseFirestoreException closed() {
        return new FirebaseFirestoreException("Course déjà fermée", FirebaseFirestoreException.Code.FAILED_PRECONDITION);
    }

    /** Moyenne après une note de plus. */
    static double newAverage(double average, long count, double givenRating) {
        return (average * count + givenRating) / (count + 1);
    }

    static double afterCancel(double rating) {
        return Math.max(0, rating - CANCEL_PENALTY);
    }
}
