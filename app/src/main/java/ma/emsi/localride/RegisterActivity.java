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
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

public class RegisterActivity extends AppCompatActivity {

    private EditText etLastName, etFirstName, etEmail, etPhone, etPassword, etConfirmPassword;
    private EditText etSeats, etPlate;
    private RadioGroup rgRole;
    private LinearLayout layoutDriver;
    private Spinner spVehicleType;
    private CheckBox cbTerms, cbShowPasswords;
    private Button btnRegister;
    private TextView tvGoLogin;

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

    /** Valide le formulaire ; en cas de succès, retourne à LoginActivity avec l'e-mail du compte créé. */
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

        String role = isDriverSelected() ? Constants.ROLE_CHAUFFEUR : Constants.ROLE_PASSAGER;
        if (!MockAccountStore.register(email, password, firstName + " " + lastName, role)) {
            etEmail.setError(getString(R.string.error_email_exists));
            etEmail.requestFocus();
            return;
        }

        // Succès : retour à l'écran de connexion avec l'e-mail du nouveau compte
        Toast.makeText(this, R.string.register_success, Toast.LENGTH_LONG).show();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.putExtra(Constants.EXTRA_EMAIL, email);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) { // flèche retour de la Toolbar
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
