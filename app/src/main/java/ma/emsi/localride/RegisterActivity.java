/*
 * Projet : LocalRide
 * Fichier : RegisterActivity.java
 * Description : Inscription d'un nouvel utilisateur (passager ou chauffeur) avec validation des champs
 * Responsable(s) :
 * - Kharas Nouamane
 */
package ma.emsi.localride;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.lifecycle.ViewModelProvider;

import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    private EditText etLastName, etFirstName, etEmail, etPhone, etPassword, etConfirmPassword;
    private EditText etSeats, etPlate;
    private RadioGroup rgRole;
    private LinearLayout layoutDriver;
    private Spinner spVehicleType;
    private CheckBox cbTerms, cbShowPasswords;
    private Button btnRegister;
    private TextView tvGoLogin;
    private ProgressBar pbRegister;

    private Registration registration;

    /** Actif pendant l'inscription : quitter l'écran laisserait un compte sans profil. */
    private final OnBackPressedCallback blockBack = new OnBackPressedCallback(false) {
        @Override
        public void handleOnBackPressed() { }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        // Toolbar avec bouton retour
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        initViews();
        initVehicleSpinner();
        initListeners();
        updateDriverSection();

        getOnBackPressedDispatcher().addCallback(this, blockBack);
        registration = new ViewModelProvider(this).get(Registration.class);
        registration.getState().observe(this, this::showState);
    }

    private void initViews() {
        etLastName = findViewById(R.id.etLastName);
        etFirstName = findViewById(R.id.etFirstName);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        rgRole = findViewById(R.id.rgRole);
        layoutDriver = findViewById(R.id.layoutDriver);
        spVehicleType = findViewById(R.id.spVehicleType);
        etSeats = findViewById(R.id.etSeats);
        etPlate = findViewById(R.id.etPlate);
        cbTerms = findViewById(R.id.cbTerms);
        cbShowPasswords = findViewById(R.id.cbShowPasswords);
        btnRegister = findViewById(R.id.btnRegister);
        tvGoLogin = findViewById(R.id.tvGoLogin);
        pbRegister = findViewById(R.id.pbRegister);
    }

    /** Remplit le Spinner avec les types de véhicule (ArrayAdapter sur un tableau de ressources). */
    private void initVehicleSpinner() {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.vehicle_types, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spVehicleType.setAdapter(adapter);
    }

    private void initListeners() {
        // Affiche ou masque la section "véhicule" selon le rôle choisi
        rgRole.setOnCheckedChangeListener((group, checkedId) -> updateDriverSection());

        btnRegister.setOnClickListener(v -> attemptRegister());
        cbShowPasswords.setOnCheckedChangeListener((button, isChecked) -> {
            PasswordVisibility.setVisible(etPassword, isChecked);
            PasswordVisibility.setVisible(etConfirmPassword, isChecked);
        });

        // Retour à l'écran de connexion
        tvGoLogin.setOnClickListener(v -> finish());
    }

    private boolean isDriverSelected() {
        return rgRole.getCheckedRadioButtonId() == R.id.rbChauffeur;
    }

    private void updateDriverSection() {
        layoutDriver.setVisibility(isDriverSelected() ? View.VISIBLE : View.GONE);
    }

    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        updateDriverSection(); // après rotation de l'écran
    }

    /** Valide le formulaire puis crée le compte et le profil dans Firebase. */
    private void attemptRegister() {
        String lastName = etLastName.getText().toString().trim();
        String firstName = etFirstName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String phone = etPhone.getText().toString().trim().replace(" ", "");
        String password = etPassword.getText().toString();
        String confirm = etConfirmPassword.getText().toString();

        View firstInvalid = null;

        if (lastName.isEmpty()) {
            etLastName.setError(getString(R.string.error_required));
            firstInvalid = etLastName;
        }
        if (firstName.isEmpty()) {
            etFirstName.setError(getString(R.string.error_required));
            if (firstInvalid == null) firstInvalid = etFirstName;
        }
        if (email.isEmpty()) {
            etEmail.setError(getString(R.string.error_required));
            if (firstInvalid == null) firstInvalid = etEmail;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.error_email));
            if (firstInvalid == null) firstInvalid = etEmail;
        }
        if (phone.isEmpty()) {
            etPhone.setError(getString(R.string.error_required));
            if (firstInvalid == null) firstInvalid = etPhone;
        } else if (!phone.matches("^(0|\\+212)[5-7][0-9]{8}$")) {
            etPhone.setError(getString(R.string.error_phone));
            if (firstInvalid == null) firstInvalid = etPhone;
        }
        if (password.isEmpty()) {
            etPassword.setError(getString(R.string.error_required));
            if (firstInvalid == null) firstInvalid = etPassword;
        } else if (password.length() < 6) {
            etPassword.setError(getString(R.string.error_password_length));
            if (firstInvalid == null) firstInvalid = etPassword;
        }
        if (!confirm.equals(password)) {
            etConfirmPassword.setError(getString(R.string.error_password_match));
            if (firstInvalid == null) firstInvalid = etConfirmPassword;
        }

        // Champs propres au chauffeur
        if (isDriverSelected()) {
            String seats = etSeats.getText().toString().trim();
            String plate = etPlate.getText().toString().trim();
            if (!seats.matches("[1-8]")) {
                etSeats.setError(getString(R.string.error_seats));
                if (firstInvalid == null) firstInvalid = etSeats;
            }
            if (plate.isEmpty()) {
                etPlate.setError(getString(R.string.error_required));
                if (firstInvalid == null) firstInvalid = etPlate;
            }
        }

        if (firstInvalid != null) {
            firstInvalid.requestFocus();
            return;
        }

        if (!cbTerms.isChecked()) {
            Toast.makeText(this, R.string.error_terms, Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> profile = isDriverSelected()
                ? Registration.driverProfile(firstName, lastName, email, phone,
                        spVehicleType.getSelectedItem().toString(), etPlate.getText().toString().trim())
                : Registration.passengerProfile(firstName, lastName, email, phone);
        registration.register(email, password, profile);
    }

    // ------------------------------------------------------------------ Résultat de l'inscription

    private void showState(Registration.State state) {
        setLoading(state == Registration.State.LOADING);
        switch (state) {
            case IDLE:
            case LOADING:
                return;
            case SUCCESS:
                openLogin();
                return;
            case ERROR_EMAIL_EXISTS:
                showFieldError(etEmail, R.string.error_email_exists);
                break;
            case ERROR_EMAIL:
                showFieldError(etEmail, R.string.error_email);
                break;
            case ERROR_PASSWORD:
                showFieldError(etPassword, R.string.error_password_weak);
                break;
            case ERROR_NETWORK:
                showMessage(R.string.login_error_network);
                break;
            case ERROR_TOO_MANY:
                showMessage(R.string.login_error_too_many);
                break;
            case ERROR_PROFILE:
                showMessage(R.string.register_error_profile);
                break;
            default:
                showMessage(R.string.register_error_generic);
                break;
        }
        registration.errorShown();
    }

    private void showFieldError(EditText field, @StringRes int message) {
        field.setError(getString(message));
        field.requestFocus();
    }

    private void showMessage(@StringRes int message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    /** Affiche la progression et bloque l'e-mail, les boutons et le retour pendant un appel à Firebase. */
    private void setLoading(boolean loading) {
        pbRegister.setVisibility(loading ? View.VISIBLE : View.GONE);
        etEmail.setEnabled(!loading); // relu par openLogin
        btnRegister.setEnabled(!loading);
        tvGoLogin.setEnabled(!loading);
        blockBack.setEnabled(loading);
    }

    /** Retour à l'écran de connexion avec l'e-mail du nouveau compte. */
    private void openLogin() {
        showMessage(R.string.register_success);
        Intent intent = new Intent(this, LoginActivity.class);
        intent.putExtra(Constants.EXTRA_EMAIL, etEmail.getText().toString().trim());
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) { // flèche retour de la Toolbar
            if (!blockBack.isEnabled()) finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
