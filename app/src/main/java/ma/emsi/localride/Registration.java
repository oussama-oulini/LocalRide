/*
 * Projet : LocalRide
 * Fichier : Registration.java
 * Description : Création du compte Firebase et du profil users/{uid} ; survit à la rotation de l'écran
 * Responsable(s) :
 * - Kharas Nouamane
 */
package ma.emsi.localride;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

/** Inscription en deux temps : compte Firebase Authentication, puis document Firestore. */
public class Registration extends ViewModel {

    public enum State {
        IDLE, LOADING, SUCCESS,
        ERROR_EMAIL_EXISTS, ERROR_EMAIL, ERROR_PASSWORD, ERROR_NETWORK, ERROR_TOO_MANY, ERROR_PROFILE, ERROR_GENERIC
    }

    private static final String TAG = "Registration";

    private final MutableLiveData<State> state = new MutableLiveData<>(State.IDLE);
    /** Compte créé ici mais resté sans profil : à supprimer avant un nouvel essai. */
    private FirebaseUser incomplete;

    public LiveData<State> getState() {
        return state;
    }

    /** L'erreur a été affichée : elle ne doit pas réapparaître après une rotation. */
    public void errorShown() {
        state.setValue(State.IDLE);
    }

    public void register(String email, String password, Map<String, Object> profile) {
        if (state.getValue() == State.LOADING) return;
        state.setValue(State.LOADING);

        if (incomplete == null) {
            createAccount(email, password, profile);
            return;
        }
        incomplete.delete()
                .addOnSuccessListener(result -> {
                    incomplete = null;
                    createAccount(email, password, profile);
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Compte incomplet non supprimé", e);
                    state.setValue(accountError(e));
                });
    }

    private void createAccount(String email, String password, Map<String, Object> profile) {
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> createProfile(result.getUser(), profile))
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Compte non créé", e);
                    state.setValue(accountError(e));
                });
    }

    /** Une transaction échoue sans Internet, alors qu'un simple set() attendrait la connexion. */
    private void createProfile(FirebaseUser user, Map<String, Object> profile) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        DocumentReference userRef = db.collection("users").document(user.getUid());
        db.runTransaction(transaction -> transaction.set(userRef, profile))
                .addOnSuccessListener(result -> state.setValue(State.SUCCESS))
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Profil non créé", e);
                    removeIncompleteAccount(user);
                });
    }

    /** Sans profil, la connexion est impossible : on libère l'adresse e-mail. */
    private void removeIncompleteAccount(FirebaseUser user) {
        incomplete = user;
        user.delete().addOnCompleteListener(task -> {
            if (task.isSuccessful()) incomplete = null;
            else Log.w(TAG, "Compte incomplet non supprimé", task.getException());
            state.setValue(State.ERROR_PROFILE);
        });
    }

    private static State accountError(@NonNull Exception e) {
        if (e instanceof FirebaseAuthUserCollisionException) return State.ERROR_EMAIL_EXISTS;
        // Sous-classe de FirebaseAuthInvalidCredentialsException : à tester avant elle
        if (e instanceof FirebaseAuthWeakPasswordException) return State.ERROR_PASSWORD;
        if (e instanceof FirebaseAuthInvalidCredentialsException) return State.ERROR_EMAIL;
        if (e instanceof FirebaseNetworkException) return State.ERROR_NETWORK;
        if (e instanceof FirebaseTooManyRequestsException) return State.ERROR_TOO_MANY;
        return State.ERROR_GENERIC;
    }

    // ------------------------------------------------------------------ Champs de users/{uid}

    public static Map<String, Object> passengerProfile(String firstName, String lastName, String email, String phone) {
        return profile(firstName, lastName, email, phone, Constants.ROLE_PASSAGER);
    }

    public static Map<String, Object> driverProfile(String firstName, String lastName, String email, String phone,
                                                    String vehicle, String plate) {
        Map<String, Object> data = profile(firstName, lastName, email, phone, Constants.ROLE_CHAUFFEUR);
        data.put("vehicule", vehicle); // repris dans les offres du chauffeur
        data.put("plaque", plate);     // reprise à la création de la course
        return data;
    }

    private static Map<String, Object> profile(String firstName, String lastName, String email, String phone,
                                               String role) {
        Map<String, Object> data = new HashMap<>();
        data.put("prenom", firstName);
        data.put("nom", lastName);
        data.put("email", email);
        data.put("telephone", phone);
        data.put("role", role);
        data.put("note", 5);
        data.put("nbNotes", 0);
        return data;
    }
}
