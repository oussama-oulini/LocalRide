/*
 * Projet : LocalRide
 * Fichier : LoginActivity.java
 * Description : Écran de connexion (activité de lancement) avec comptes simulés passager et chauffeur
 * Responsable(s) :
 * - Safouane NAIM
 */
package ma.emsi.localride;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    /** Compte fictif (la base de données sera intégrée plus tard). */
    private static final class MockAccount {
        final String email;
        final String password;
        final String username;
        final String role;

        MockAccount(String email, String password, String username, String role) {
            this.email = email;
            this.password = password;
            this.username = username;
            this.role = role;
        }
    }

    // Comptes de démonstration : un par rôle
    private static final MockAccount[] MOCK_ACCOUNTS = {
            new MockAccount("passager@localride.ma", "123456", "Yassine Alaoui", Constants.ROLE_PASSAGER),
            new MockAccount("chauffeur@localride.ma", "123456", "Karim Benali", Constants.ROLE_CHAUFFEUR)
    };

    private EditText etEmail, etPassword;
    private Button btnLogin, btnGoRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        initViews();
        initListeners();

        if (savedInstanceState == null) { // on ne remplace pas la saisie après une rotation d'écran
            prefillEmail(getIntent());
        }
    }

    /** RegisterActivity revient ici avec FLAG_ACTIVITY_SINGLE_TOP : l'Intent arrive dans onNewIntent. */
    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        prefillEmail(intent);
    }

    private void initViews() {
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnGoRegister = findViewById(R.id.btnGoRegister);
    }

    private void initListeners() {
        btnLogin.setOnClickListener(v -> attemptLogin());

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

    /** Valide les champs puis vérifie les identifiants parmi les comptes simulés. */
    private void attemptLogin() {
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

        MockAccount account = findAccount(email, password);
        if (account == null) {
            etPassword.setText("");
            etPassword.requestFocus();
            Toast.makeText(this, R.string.login_error_credentials, Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, getString(R.string.login_welcome, account.username), Toast.LENGTH_SHORT).show();
        goToHome(account);
    }

    private MockAccount findAccount(String email, String password) {
        for (MockAccount account : MOCK_ACCOUNTS) {
            if (account.email.equalsIgnoreCase(email) && account.password.equals(password)) {
                return account;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ Navigation

    /** Ouvre l'accueil du passager ou la liste des demandes du chauffeur selon le rôle du compte. */
    private void goToHome(MockAccount account) {
        boolean isDriver = Constants.ROLE_CHAUFFEUR.equals(account.role);
        Class<?> destination = isDriver ? DriverRequestsActivity.class : HomeActivity.class;

        Intent intent = new Intent(this, destination);
        intent.putExtra(Constants.EXTRA_USERNAME, account.username);
        intent.putExtra(Constants.EXTRA_ROLE, account.role);
        intent.putExtra(Constants.EXTRA_EMAIL, account.email);
        startActivity(intent);
        finish(); // le bouton retour ne revient pas à l'écran de connexion
    }
}
