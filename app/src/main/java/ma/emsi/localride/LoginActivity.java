/*
 * Projet : LocalRide
 * Fichier : LoginActivity.java
 * Description : Connexion Firebase (activité de lancement), session persistante et redirection selon le rôle
 * Responsable(s) :
 * - Safouane NAIM
 */
package ma.emsi.localride;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";

    private EditText etEmail, etPassword;
    private CheckBox cbShowPassword;
    private Button btnLogin, btnGoRegister;
    private ProgressBar pbLogin;

    private FirebaseAuth auth;
    private boolean loading;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        auth = FirebaseAuth.getInstance();

        initViews();
        initListeners();
        if (savedInstanceState == null) { // on ne remplace pas la saisie après une rotation d'écran
            // La session n'est reprise qu'au lancement de l'application. Si un autre écran
            // ouvre LoginActivity, c'est une déconnexion : on ferme la session.
            if (!Intent.ACTION_MAIN.equals(getIntent().getAction())) auth.signOut();
            prefillEmail(getIntent());
        }
    }

    /** RegisterActivity revient ici avec FLAG_ACTIVITY_SINGLE_TOP : l'Intent arrive dans onNewIntent. */
    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        auth.signOut(); // Firebase connecte le compte dès sa création : l'utilisateur doit saisir son mot de passe
        prefillEmail(intent);
    }

    /** Session déjà ouverte : on va directement à l'écran du rôle. */
    @Override
    protected void onResume() {
        super.onResume();
        if (!loading && auth.getCurrentUser() != null) loadProfile();
    }

    /** Les écouteurs liés à l'activité sont retirés par Firebase dans onStop : on réactive le formulaire. */
    @Override
    protected void onStop() {
        super.onStop();
        setLoading(false);
    }

    private void initViews() {
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        cbShowPassword = findViewById(R.id.cbShowPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnGoRegister = findViewById(R.id.btnGoRegister);
        pbLogin = findViewById(R.id.pbLogin);
    }

    private void initListeners() {
        btnLogin.setOnClickListener(v -> attemptLogin());
        cbShowPassword.setOnCheckedChangeListener(
                (button, isChecked) -> PasswordVisibility.setVisible(etPassword, isChecked));

        // Touche « OK » du clavier sur le mot de passe = connexion
        etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });

        btnGoRegister.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
    }

    /** Pré-remplit l'e-mail reçu de RegisterActivity et place le curseur sur le mot de passe. */
    private void prefillEmail(Intent intent) {
        String email = intent.getStringExtra(Constants.EXTRA_EMAIL);
        if (email != null && !email.isEmpty()) {
            etEmail.setText(email);
            etEmail.setError(null);
            etPassword.setText("");
            etPassword.requestFocus();
        }
    }

    /** Affiche la progression et bloque le formulaire pendant un appel à Firebase. */
    private void setLoading(boolean isLoading) {
        loading = isLoading;
        pbLogin.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        etEmail.setEnabled(!isLoading);
        etPassword.setEnabled(!isLoading);
        btnLogin.setEnabled(!isLoading);
        btnGoRegister.setEnabled(!isLoading);
    }

    // ------------------------------------------------------------------ Connexion

    /** Valide les champs puis connecte l'utilisateur avec Firebase Authentication. */
    private void attemptLogin() {
        if (loading) return;
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        View firstInvalid = null;

        if (email.isEmpty()) {
            etEmail.setError(getString(R.string.error_required));
            firstInvalid = etEmail;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.error_email));
            firstInvalid = etEmail;
        }

        if (password.isEmpty()) {
            etPassword.setError(getString(R.string.error_required));
            if (firstInvalid == null) firstInvalid = etPassword;
        } else if (password.length() < 6) {
            etPassword.setError(getString(R.string.error_password_length));
            if (firstInvalid == null) firstInvalid = etPassword;
        }

        if (firstInvalid != null) {
            firstInvalid.requestFocus();
            return;
        }

        setLoading(true);
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(this, result -> loadProfile())
                .addOnFailureListener(this, e -> {
                    Log.w(TAG, "Connexion refusée", e);
                    etPassword.setText("");
                    showError(loginErrorMessage(e));
                });
    }

    @StringRes
    private static int loginErrorMessage(Exception e) {
        if (e instanceof FirebaseAuthInvalidCredentialsException || e instanceof FirebaseAuthInvalidUserException) {
            return R.string.login_error_credentials;
        }
        if (e instanceof FirebaseNetworkException) return R.string.login_error_network;
        if (e instanceof FirebaseTooManyRequestsException) return R.string.login_error_too_many;
        return R.string.login_error_generic;
    }

    /** Lit users/{uid} dans Firestore pour connaître le nom et le rôle. */
    private void loadProfile() {
        setLoading(true);
        FirebaseFirestore.getInstance().collection("users").document(auth.getCurrentUser().getUid()).get()
                .addOnSuccessListener(this, this::openRoleScreen)
                .addOnFailureListener(this, e -> { // la session est gardée : nouvel essai au prochain affichage
                    Log.w(TAG, "Profil illisible", e);
                    showError(R.string.login_error_profile);
                });
    }

    private void showError(@StringRes int message) {
        setLoading(false);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    // ------------------------------------------------------------------ Navigation

    /** Ouvre l'accueil du passager ou la liste des demandes du chauffeur selon le rôle du profil. */
    private void openRoleScreen(DocumentSnapshot profile) {
        String role = profile.getString("role");
        Class<?> destination;
        if (Constants.ROLE_CHAUFFEUR.equals(role)) {
            destination = DriverRequestsActivity.class;
        } else if (Constants.ROLE_PASSAGER.equals(role)) {
            destination = HomeActivity.class;
        } else { // compte sans profil ou rôle inconnu
            auth.signOut();
            showError(R.string.login_error_no_profile);
            return;
        }

        String username = profile.getString("prenom") + " " + profile.getString("nom");
        Toast.makeText(this, getString(R.string.login_welcome, username), Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(this, destination);
        intent.putExtra(Constants.EXTRA_USERNAME, username);
        intent.putExtra(Constants.EXTRA_ROLE, role);
        startActivity(intent);
        finish(); // le bouton retour ne revient pas à l'écran de connexion
    }
}
