/*
 * Projet : LocalRide
 * Fichier : UserProfile.java
 * Description : Lecture et modification de users/{uid} dans Firestore ; survit à la rotation de l'écran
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

import java.util.HashMap;
import java.util.Map;

public class UserProfile extends ViewModel {

    public enum State { IDLE, LOADING, SAVING, SAVED, ERROR_LOAD, ERROR_SAVE }

    private static final String TAG = "UserProfile";

    private final MutableLiveData<State> state = new MutableLiveData<>(State.IDLE);
    private final MutableLiveData<DocumentSnapshot> profile = new MutableLiveData<>();

    public LiveData<State> getState() {
        return state;
    }

    public LiveData<DocumentSnapshot> getProfile() {
        return profile;
    }

    /** L'erreur a été affichée : elle ne doit pas réapparaître après une rotation. */
    public void errorShown() {
        state.setValue(State.IDLE);
    }

    /** Lit le profil s'il n'est pas déjà chargé ou en cours de chargement. */
    public void load() {
        if (profile.getValue() != null || state.getValue() == State.LOADING) return;
        DocumentReference userRef = currentUserRef();
        if (userRef == null) {
            state.setValue(State.ERROR_LOAD);
            return;
        }
        state.setValue(State.LOADING);
        userRef.get()
                .addOnSuccessListener(document -> {
                    if (document.exists()) profile.setValue(document);
                    state.setValue(document.exists() ? State.IDLE : State.ERROR_LOAD);
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Profil illisible", e);
                    state.setValue(State.ERROR_LOAD);
                });
    }

    /** Une transaction échoue sans Internet, alors qu'un simple update() attendrait la connexion. */
    public void save(String firstName, String lastName, String phone) {
        if (state.getValue() == State.SAVING) return;
        DocumentReference userRef = currentUserRef();
        if (userRef == null) {
            state.setValue(State.ERROR_SAVE);
            return;
        }
        state.setValue(State.SAVING);
        FirebaseFirestore.getInstance()
                .runTransaction(transaction -> transaction.update(userRef, changes(firstName, lastName, phone)))
                .addOnSuccessListener(result -> state.setValue(State.SAVED))
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Profil non enregistré", e);
                    state.setValue(State.ERROR_SAVE);
                });
    }

    private static DocumentReference currentUserRef() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user == null ? null
                : FirebaseFirestore.getInstance().collection("users").document(user.getUid());
    }

    /** Seuls champs modifiables ici : l'e-mail dépend de Firebase Auth et le rôle est figé par les règles. */
    static Map<String, Object> changes(String firstName, String lastName, String phone) {
        Map<String, Object> data = new HashMap<>();
        data.put("prenom", firstName);
        data.put("nom", lastName);
        data.put("telephone", phone);
        return data;
    }
}
