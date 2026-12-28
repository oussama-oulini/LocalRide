/*
 * Projet : LocalRide
 * Fichier : HomeActivity.java
 * Description : Tableau de bord du passager et navigation vers ses courses
 * Responsable(s) :
 * - Oussama OULINI
 */
package ma.emsi.localride;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.firebase.auth.FirebaseAuth;

public class HomeActivity extends AppCompatActivity {

    private String username;
    private String role;
    private String email;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        Intent incoming = getIntent();
        username = incoming.getStringExtra(Constants.EXTRA_USERNAME);
        role = incoming.getStringExtra(Constants.EXTRA_ROLE);
        email = incoming.getStringExtra(Constants.EXTRA_EMAIL);
        if (username == null || username.isEmpty()) username = getString(R.string.default_username);
        if (role == null) role = Constants.ROLE_PASSAGER;

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        ((TextView) findViewById(R.id.tvGreeting))
                .setText(getString(R.string.home_greeting, username));
        ((TextView) findViewById(R.id.tvRole)).setText(
                Constants.ROLE_CHAUFFEUR.equals(role) ? R.string.role_chauffeur : R.string.role_passager);

        findViewById(R.id.btnCommandRide).setOnClickListener(v -> openRideRequest());
        findViewById(R.id.btnRideHistory).setOnClickListener(v -> openRideHistory());
        findViewById(R.id.btnProfile).setOnClickListener(v -> openProfile());
        ImageButton btnMore = findViewById(R.id.btnMore);
        btnMore.setOnClickListener(this::showOptions);
    }

    private void openRideRequest() {
        Intent intent = userIntent(RideRequestActivity.class);
        startActivity(intent);
    }

    private void openRideHistory() {
        startActivity(userIntent(RideHistoryActivity.class));
    }

    private void openProfile() {
        startActivity(userIntent(ProfileActivity.class));
    }

    private Intent userIntent(Class<?> activity) {
        Intent intent = new Intent(this, activity);
        intent.putExtra(Constants.EXTRA_USERNAME, username);
        intent.putExtra(Constants.EXTRA_ROLE, role);
        intent.putExtra(Constants.EXTRA_EMAIL, email);
        return intent;
    }

    private void showOptions(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenuInflater().inflate(R.menu.menu_home, popup.getMenu());
        popup.setOnMenuItemClickListener(this::onHomeMenuItemSelected);
        popup.show();
    }

    private boolean onHomeMenuItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_profile) {
            openProfile();
            return true;
        }
        if (item.getItemId() == R.id.action_history) {
            openRideHistory();
            return true;
        }
        if (item.getItemId() == R.id.action_logout) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.logout_title)
                    .setMessage(R.string.home_logout_confirm)
                    .setPositiveButton(R.string.home_menu_logout, (dialog, which) -> {
                        FirebaseAuth.getInstance().signOut();
                        Intent intent = new Intent(this, LoginActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .show();
            return true;
        }
        return false;
    }
}
