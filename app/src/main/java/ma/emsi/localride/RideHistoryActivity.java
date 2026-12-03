/*
 * Projet : LocalRide
 * Fichier : RideHistoryActivity.java
 * Description : Historique des courses (Terminée / Annulée) avec détail dans un AlertDialog
 * Responsable(s) :
 * - Youness BOUSWIR
 */
package ma.emsi.localride;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class RideHistoryActivity extends AppCompatActivity {

    private static final float NO_RATING = 0f;
    private static final int UNKNOWN_DURATION = -1;

    private ListView lvRides;
    private TextView tvEmpty;
    private final List<RideItem> rides = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ride_history);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                navigateToHome();
            }
        });

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        lvRides = findViewById(R.id.lvRides);
        tvEmpty = findViewById(R.id.tvEmpty);

        loadRides();
        tvEmpty.setVisibility(rides.isEmpty() ? View.VISIBLE : View.GONE);

        lvRides.setAdapter(new ArrayAdapter<RideItem>(this, R.layout.item_ride_history, rides) {
            @NonNull
            @Override
            public View getView(int position, View convertView, @NonNull ViewGroup parent) {
                View row = convertView != null ? convertView
                        : LayoutInflater.from(getContext()).inflate(R.layout.item_ride_history, parent, false);
                bindRow(row, getItem(position));
                return row;
            }
        });
        lvRides.setOnItemClickListener((parent, view, position, id) -> showDetails(rides.get(position)));
    }

    /** Courses fictives, plus la course qui vient de se terminer si l'écran est ouvert depuis LiveTrackingActivity. */
    private void loadRides() {
        Intent intent = getIntent();
        if (intent.hasExtra(LiveTrackingActivity.EXTRA_GIVEN_RATING)) {
            String otherName = intent.getStringExtra(LiveTrackingActivity.EXTRA_OTHER_NAME);
            String destination = intent.getStringExtra(LiveTrackingActivity.EXTRA_DESTINATION);
            float price = intent.getFloatExtra(LiveTrackingActivity.EXTRA_FINAL_PRICE, 0f);
            float rating = intent.getFloatExtra(LiveTrackingActivity.EXTRA_GIVEN_RATING, NO_RATING);
            rides.add(new RideItem(
                    getString(R.string.history_route_to, destination),
                    otherName,
                    getString(R.string.history_today),
                    price, UNKNOWN_DURATION, false, rating));
        }

        rides.add(new RideItem("Guéliz → Jemaa el-Fna", "Yassine", "25/11/2026 19:10", 35f, 18, false, 4.5f));
        rides.add(new RideItem("Gare Marrakech → Majorelle", "Hamza", "23/11/2026 08:40", 55f, 28, false, 5f));
        rides.add(new RideItem("Menara → Palmeraie", "Karim", "20/11/2026 22:15", 90f, UNKNOWN_DURATION, true, NO_RATING));
    }

    private void bindRow(View row, RideItem ride) {
        ((TextView) row.findViewById(R.id.tvRideRoute)).setText(ride.route);
        String line = getString(R.string.history_item_line, ride.date, priceText(ride.price), statusText(ride));
        ((TextView) row.findViewById(R.id.tvRideDetail)).setText(line);
    }

    /** Affiche le détail de la course dans un AlertDialog. */
    private void showDetails(RideItem ride) {
        String duration = ride.durationMin == UNKNOWN_DURATION
                ? getString(R.string.history_duration_none)
                : getString(R.string.history_duration, ride.durationMin);
        String rating = ride.rating == NO_RATING
                ? getString(R.string.history_rating_none)
                : getString(R.string.profile_rating_value, ride.rating);

        String message = getString(R.string.history_dialog_message,
                ride.otherName, priceText(ride.price), duration, statusText(ride), rating);

        new AlertDialog.Builder(this)
                .setTitle(R.string.history_dialog_title)
                .setMessage(message)
                .setPositiveButton(R.string.ok, null)
                .show();
    }

    private String statusText(RideItem ride) {
        return getString(ride.cancelled ? R.string.history_status_cancelled : R.string.history_status_done);
    }

    private String priceText(float price) {
        return getString(R.string.price_format, formatPrice(price));
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) { // flèche retour de la Toolbar
            navigateToHome();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void navigateToHome() {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.putExtra(Constants.EXTRA_USERNAME, getIntent().getStringExtra(Constants.EXTRA_USERNAME));
        intent.putExtra(Constants.EXTRA_ROLE, getIntent().getStringExtra(Constants.EXTRA_ROLE));
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    /** 45.0 -> "45" ; 45.5 -> "45.5" */
    private String formatPrice(float price) {
        if (price == Math.floor(price)) {
            return String.format(Locale.US, "%d", (int) price);
        }
        return String.format(Locale.US, "%.1f", price);
    }

    /** Une course de l'historique (classe interne, indépendante du Ride.java de l'équipe). */
    private static class RideItem {
        final String route;
        final String otherName;
        final String date;
        final float price;
        final int durationMin;
        final boolean cancelled;
        final float rating;

        RideItem(String route, String otherName, String date, float price,
                 int durationMin, boolean cancelled, float rating) {
            this.route = route;
            this.otherName = otherName;
            this.date = date;
            this.price = price;
            this.durationMin = durationMin;
            this.cancelled = cancelled;
            this.rating = rating;
        }
    }
}