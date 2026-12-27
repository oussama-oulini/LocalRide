/*
 * Projet : LocalRide
 * Fichier : OfferSender.java
 * Description : Lecture de la demande et envoi de l'offre du chauffeur dans Firestore ; survit à la rotation de l'écran
 * Responsable(s) :
 * - Kharas Nouamane
 */
package ma.emsi.localride;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.FirebaseFirestoreException.Code;

import java.util.HashMap;
import java.util.Map;

/** Offre enregistrée dans rideRequests/{requestId}/offers/{uid du chauffeur} : une seule par chauffeur. */
public class OfferSender extends ViewModel {

    public enum State { IDLE, SENDING, SENT, ERROR_LOAD, ERROR_CLOSED, ERROR_PRICE, ERROR_REFUSED, ERROR_NETWORK }

    private static final String TAG = "OfferSender";

    private final MutableLiveData<State> state = new MutableLiveData<>(State.IDLE);
    private final MutableLiveData<DocumentSnapshot> request = new MutableLiveData<>();
    private DocumentReference requestRef;
    private double sentPrice;

    public LiveData<State> getState() {
        return state;
    }

    public LiveData<DocumentSnapshot> getRequest() {
        return request;
    }

    public double getSentPrice() {
        return sentPrice;
    }

    /** L'erreur a été affichée : elle ne doit pas réapparaître après une rotation. */
    public void errorShown() {
        state.setValue(State.IDLE);
    }

    /** Lit la demande une seule fois, même si l'écran est recréé. */
    public void load(String requestId) {
        if (requestRef != null) return;
        requestRef = FirebaseFirestore.getInstance().collection("rideRequests").document(requestId);
        requestRef.get()
                .addOnSuccessListener(document -> {
                    if (isOpen(document)) request.setValue(document);
                    else state.setValue(State.ERROR_CLOSED);
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Demande illisible", e);
                    state.setValue(State.ERROR_LOAD);
                });
    }

    /** Relit la demande et le profil, puis envoie l'offre (ou remplace celle déjà envoyée). */
    public void send(double price) {
        if (state.getValue() == State.SENDING) return;
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            state.setValue(State.ERROR_REFUSED);
            return;
        }
        state.setValue(State.SENDING);
        sentPrice = price;

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference userRef = db.collection("users").document(user.getUid());
        DocumentReference offerRef = requestRef.collection("offers").document(user.getUid());
        db.runTransaction(transaction -> {
            DocumentSnapshot currentRequest = transaction.get(requestRef);
            DocumentSnapshot driver = transaction.get(userRef);

            if (!isOpen(currentRequest)) throw error("Demande fermée", Code.NOT_FOUND);
            Double passengerPrice = currentRequest.getDouble("prixPropose");
            if (passengerPrice == null || !OfferPrice.isAllowed(price, passengerPrice)) {
                throw error("Prix trop bas", Code.OUT_OF_RANGE);
            }
            if (!Constants.ROLE_CHAUFFEUR.equals(driver.getString("role"))) {
                throw error("Compte non chauffeur", Code.PERMISSION_DENIED);
            }

            transaction.set(offerRef, offerData(driver.getString("prenom") + " " + driver.getString("nom"),
                    driver.getDouble("note"), driver.getString("vehicule"), price));
            return null;
        }).addOnSuccessListener(result -> state.setValue(State.SENT)).addOnFailureListener(e -> {
            Log.w(TAG, "Offre non envoyée", e);
            state.setValue(sendError(e));
        });
    }

    private static boolean isOpen(DocumentSnapshot request) {
        return "ouverte".equals(request.getString("statut"));
    }

    private static FirebaseFirestoreException error(String message, Code code) {
        return new FirebaseFirestoreException(message, code);
    }

    private static State sendError(Exception e) {
        if (!(e instanceof FirebaseFirestoreException)) return State.ERROR_NETWORK;
        switch (((FirebaseFirestoreException) e).getCode()) {
            case NOT_FOUND:
                return State.ERROR_CLOSED;
            case OUT_OF_RANGE:
                return State.ERROR_PRICE;
            case PERMISSION_DENIED:
            case UNAUTHENTICATED:
                return State.ERROR_REFUSED;
            default:
                return State.ERROR_NETWORK;
        }
    }

    /** Champs de offers/{driverId}. Les profils créés avant l'ajout du champ n'ont pas de véhicule. */
    static Map<String, Object> offerData(String driverName, Double rating, String vehicle, double price) {
        Map<String, Object> data = new HashMap<>();
        data.put("driverNom", driverName);
        data.put("driverNote", rating);
        data.put("vehicule", vehicle == null ? "Non précisé" : vehicle);
        data.put("prix", price);
        data.put("statut", "envoyee");
        return data;
    }
}
