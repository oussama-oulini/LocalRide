/*
 * Projet : LocalRide
 * Fichier : ProfileActivity.java
 * Description : Consultation et modification du profil, note, préférences d'alerte et PopupMenu
 * Responsable(s) :
 * - Kharas Nouamane
 */
package ma.emsi.localride;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.appcompat.widget.Toolbar;

public class ProfileActivity extends AppCompatActivity {

    private static final String STATE_EDIT_MODE = "state_edit_mode";
    private static final String STATE_USERNAME = "state_username";

    // Données fictives (la base de données sera intégrée plus tard)
    private static final float FAKE_RATING = 4.8f;
    private static final String FAKE_PHONE = "0612345678";

    private TextView tvFullName, tvRole, tvRatingValue;
    private EditText etName, etPhone, etEmail;
    private Button btnSave;
    private SwitchCompat swVibration, swNotification;

    private String username;
    private String role;
    private boolean editMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // Données reçues de HomeActivity ou DriverRequestsActivity
        Intent intent = getIntent();
        username = intent.getStringExtra(Constants.EXTRA_USERNAME);
        role = intent.getStringExtra(Constants.EXTRA_ROLE);
        if (username == null || username.isEmpty()) username = getString(R.string.default_username);
        if (role == null) role = Constants.ROLE_PASSAGER;

        initViews();
        fillProfile();
        initListeners();

        if (savedInstanceState != null) { // rotation de l'écran
            username = savedInstanceState.getString(STATE_USERNAME, username);
            tvFullName.setText(username);
            setEditMode(savedInstanceState.getBoolean(STATE_EDIT_MODE, false));
        }
    }

    private void initViews() {
        tvFullName = findViewById(R.id.tvFullName);
        tvRole = findViewById(R.id.tvRole);
        tvRatingValue = findViewById(R.id.tvRatingValue);
        etName = findViewById(R.id.etName);
        etPhone = findViewById(R.id.etPhone);
        etEmail = findViewById(R.id.etEmail);
        btnSave = findViewById(R.id.btnSave);
        swVibration = findViewById(R.id.swVibration);
        swNotification = findViewById(R.id.swNotification);
    }

    /** Affiche les informations (fictives) de l'utilisateur. */
    private void fillProfile() {
        tvFullName.setText(username);
        tvRole.setText(isDriver() ? R.string.role_chauffeur : R.string.role_passager);

        float rating = MockUserPreferences.getRating(this, FAKE_RATING);
        RatingBar ratingBar = findViewById(R.id.ratingBar);
        ratingBar.setRating(rating);
        tvRatingValue.setText(getString(R.string.profile_rating_value, rating));

        etName.setText(username);
        etPhone.setText(FAKE_PHONE);
        String email = getIntent().getStringExtra(Constants.EXTRA_EMAIL);
        if (email == null || email.isEmpty()) {
            email = username.toLowerCase().replace(" ", ".") + "@localride.ma";
        }
        etEmail.setText(email);
        swVibration.setChecked(MockUserPreferences.isVibrationEnabled(this));
        swNotification.setChecked(MockUserPreferences.areNotificationsEnabled(this));
    }

    private void initListeners() {
        // PopupMenu : Modifier, Historique, Déconnexion
        ImageButton btnMore = findViewById(R.id.btnMore);
        btnMore.setOnClickListener(this::showPopupMenu);

        // Clic sur la photo ou sur le badge appareil photo
        View.OnClickListener photoListener = v ->
                Toast.makeText(this, R.string.profile_photo_soon, Toast.LENGTH_SHORT).show();
        ImageView ivAvatar = findViewById(R.id.ivAvatar);
        ImageView ivChangePhoto = findViewById(R.id.ivChangePhoto);
        ivAvatar.setOnClickListener(photoListener);
        ivChangePhoto.setOnClickListener(photoListener);

        btnSave.setOnClickListener(v -> saveProfile());

        // Préférences d'alerte (Switch)
        swVibration.setOnCheckedChangeListener((CompoundButton button, boolean isChecked) -> {
            MockUserPreferences.setVibrationEnabled(this, isChecked);
            showPreferenceToast(R.string.profile_vibration, isChecked);
        });
        swNotification.setOnCheckedChangeListener((CompoundButton button, boolean isChecked) -> {
            MockUserPreferences.setNotificationsEnabled(this, isChecked);
            showPreferenceToast(R.string.profile_notification, isChecked);
        });
    }

    private void showPreferenceToast(int labelRes, boolean enabled) {
        String label = getString(labelRes);
        int pattern = enabled ? R.string.profile_pref_on : R.string.profile_pref_off;
        Toast.makeText(this, getString(pattern, label), Toast.LENGTH_SHORT).show();
    }

    private boolean isDriver() {
        return Constants.ROLE_CHAUFFEUR.equals(role);
    }

    // ------------------------------------------------------------------ PopupMenu

    private void showPopupMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenuInflater().inflate(R.menu.menu_profile_popup, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_edit) {
                setEditMode(true);
                Toast.makeText(this, R.string.profile_edit_enabled, Toast.LENGTH_SHORT).show();
                return true;
            } else if (id == R.id.action_history) {
                Intent intent = new Intent(this, RideHistoryActivity.class);
                intent.putExtra(Constants.EXTRA_USERNAME, username);
                intent.putExtra(Constants.EXTRA_ROLE, role);
                startActivity(intent);
                return true;
            } else if (id == R.id.action_logout) {
                showLogoutDialog();
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.logout_title)
                .setMessage(R.string.logout_message)
                .setPositiveButton(R.string.menu_logout, (dialog, which) -> {
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // ------------------------------------------------------------------ Édition

    /** Active ou désactive la modification des champs et du bouton Enregistrer. */
    private void setEditMode(boolean enabled) {
        editMode = enabled;
        etName.setEnabled(enabled);
        etPhone.setEnabled(enabled);
        etEmail.setEnabled(enabled);
        btnSave.setEnabled(enabled);
        if (enabled) etName.requestFocus();
    }

    private void saveProfile() {
        String name = etName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim().replace(" ", "");
        String email = etEmail.getText().toString().trim();

        View firstInvalid = null;
        if (name.length() < 2) {
            etName.setError(getString(R.string.error_required));
            firstInvalid = etName;
        }
        if (!phone.matches("^(0|\\+212)[5-7][0-9]{8}$")) {
            etPhone.setError(getString(R.string.error_phone));
            if (firstInvalid == null) firstInvalid = etPhone;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.error_email));
            if (firstInvalid == null) firstInvalid = etEmail;
        }
        if (firstInvalid != null) {
            firstInvalid.requestFocus();
            return;
        }

        username = name;
        tvFullName.setText(username);
        setEditMode(false);
        Toast.makeText(this, R.string.profile_saved, Toast.LENGTH_SHORT).show();
        goToHome();
    }

    // ------------------------------------------------------------------ Navigation

    /** Retourne à l'accueil du passager ou à la liste des demandes du chauffeur, avec le nom mis à jour. */
    private void goToHome() {
        Class<?> destination = isDriver() ? DriverRequestsActivity.class : HomeActivity.class;
        Intent intent = new Intent(this, destination);
        intent.putExtra(Constants.EXTRA_USERNAME, username);
        intent.putExtra(Constants.EXTRA_ROLE, role);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) { // flèche retour de la Toolbar
            goToHome();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_EDIT_MODE, editMode);
        outState.putString(STATE_USERNAME, username);
    }
}
