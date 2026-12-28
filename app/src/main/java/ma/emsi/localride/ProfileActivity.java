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
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.appcompat.widget.Toolbar;
import androidx.lifecycle.ViewModelProvider;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;

public class ProfileActivity extends AppCompatActivity {

    private static final String STATE_EDIT_MODE = "state_edit_mode";

    private TextView tvFullName, tvRole, tvRatingValue;
    private RatingBar ratingBar;
    private EditText etFirstName, etLastName, etPhone, etEmail, etPlate;
    private Button btnSave;
    private ProgressBar pbProfile;
    private SwitchCompat swVibration, swNotification;

    private UserProfile userProfile;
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

        // Nom et rôle reçus de l'écran précédent, affichés en attendant Firestore
        Intent intent = getIntent();
        username = intent.getStringExtra(Constants.EXTRA_USERNAME);
        role = intent.getStringExtra(Constants.EXTRA_ROLE);
        if (username == null || username.isEmpty()) username = getString(R.string.default_username);
        if (role == null) role = Constants.ROLE_PASSAGER;

        initViews();
        showIdentity();
        swVibration.setChecked(MockUserPreferences.isVibrationEnabled(this));
        swNotification.setChecked(MockUserPreferences.areNotificationsEnabled(this));
        initListeners();
        editMode = savedInstanceState != null && savedInstanceState.getBoolean(STATE_EDIT_MODE, false);

        userProfile = new ViewModelProvider(this).get(UserProfile.class);
        userProfile.getProfile().observe(this, this::showProfile);
        userProfile.getState().observe(this, this::showState);
        userProfile.load();
    }

    private void initViews() {
        tvFullName = findViewById(R.id.tvFullName);
        tvRole = findViewById(R.id.tvRole);
        tvRatingValue = findViewById(R.id.tvRatingValue);
        ratingBar = findViewById(R.id.ratingBar);
        etFirstName = findViewById(R.id.etFirstName);
        etLastName = findViewById(R.id.etLastName);
        etPhone = findViewById(R.id.etPhone);
        etEmail = findViewById(R.id.etEmail);
        etPlate = findViewById(R.id.etPlate);
        btnSave = findViewById(R.id.btnSave);
        pbProfile = findViewById(R.id.pbProfile);
        swVibration = findViewById(R.id.swVibration);
        swNotification = findViewById(R.id.swNotification);
    }

    private void showIdentity() {
        tvFullName.setText(username);
        tvRole.setText(isDriver() ? R.string.role_chauffeur : R.string.role_passager);
        etPlate.setVisibility(isDriver() ? View.VISIBLE : View.GONE);
    }

    /** Affiche le profil lu dans users/{uid}. */
    private void showProfile(DocumentSnapshot profile) {
        username = text(profile, "prenom") + " " + text(profile, "nom");
        if (profile.getString("role") != null) role = profile.getString("role");
        showIdentity();

        Double note = profile.getDouble("note");
        float rating = note == null ? 0f : note.floatValue();
        ratingBar.setRating(rating);
        tvRatingValue.setText(getString(R.string.profile_rating_value, rating));

        etEmail.setText(text(profile, "email"));
        etPlate.setText(text(profile, "plaque"));
        if (editMode) return; // après une rotation, la saisie en cours est restaurée
        etFirstName.setText(text(profile, "prenom"));
        etLastName.setText(text(profile, "nom"));
        etPhone.setText(text(profile, "telephone"));
    }

    private static String text(DocumentSnapshot profile, String field) {
        String value = profile.getString(field);
        return value == null ? "" : value;
    }

    private void showState(UserProfile.State state) {
        boolean busy = state == UserProfile.State.LOADING || state == UserProfile.State.SAVING;
        pbProfile.setVisibility(busy ? View.VISIBLE : View.GONE);
        updateFields(editMode && !busy);

        if (state == UserProfile.State.SAVED) {
            username = etFirstName.getText().toString().trim() + " " + etLastName.getText().toString().trim();
            Toast.makeText(this, R.string.profile_saved, Toast.LENGTH_SHORT).show();
            goToHome();
        } else if (state == UserProfile.State.ERROR_LOAD || state == UserProfile.State.ERROR_SAVE) {
            Toast.makeText(this, state == UserProfile.State.ERROR_LOAD
                    ? R.string.login_error_profile : R.string.profile_error_save, Toast.LENGTH_LONG).show();
            userProfile.errorShown();
        }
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
                startEditing();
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
                    FirebaseAuth.getInstance().signOut();
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    // ------------------------------------------------------------------ Édition

    /** Modification possible seulement si le profil est chargé ; sinon on relance sa lecture. */
    private void startEditing() {
        if (userProfile.getProfile().getValue() == null) {
            userProfile.load();
            return;
        }
        if (userProfile.getState().getValue() == UserProfile.State.SAVING) return;
        editMode = true;
        updateFields(true);
        etFirstName.requestFocus();
        Toast.makeText(this, R.string.profile_edit_enabled, Toast.LENGTH_SHORT).show();
    }

    /** L'e-mail (lié à Firebase Auth) et la plaque restent en lecture seule. */
    private void updateFields(boolean enabled) {
        etFirstName.setEnabled(enabled);
        etLastName.setEnabled(enabled);
        etPhone.setEnabled(enabled);
        btnSave.setEnabled(enabled);
    }

    private void saveProfile() {
        String firstName = etFirstName.getText().toString().trim();
        String lastName = etLastName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim().replace(" ", "");

        View firstInvalid = null;
        if (firstName.isEmpty()) {
            etFirstName.setError(getString(R.string.error_required));
            firstInvalid = etFirstName;
        }
        if (lastName.isEmpty()) {
            etLastName.setError(getString(R.string.error_required));
            if (firstInvalid == null) firstInvalid = etLastName;
        }
        if (!phone.matches("^(0|\\+212)[5-7][0-9]{8}$")) {
            etPhone.setError(getString(R.string.error_phone));
            if (firstInvalid == null) firstInvalid = etPhone;
        }
        if (firstInvalid != null) {
            firstInvalid.requestFocus();
            return;
        }
        userProfile.save(firstName, lastName, phone);
    }

    // ------------------------------------------------------------------ Navigation

    /** Retourne à l'accueil du passager ou à la liste des demandes du chauffeur, avec le nom mis à jour. */
    private void goToHome() {
        Class<?> destination = isDriver() ? DriverRequestsActivity.class : HomeActivity.class;
        Intent intent = new Intent(this, destination);
        intent.putExtra(Constants.EXTRA_USERNAME, username);
        intent.putExtra(Constants.EXTRA_ROLE, role);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        // La liste du chauffeur est conservée ; l'accueil du passager est recréé pour afficher le nouveau nom
        if (isDriver()) intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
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
    }
}
