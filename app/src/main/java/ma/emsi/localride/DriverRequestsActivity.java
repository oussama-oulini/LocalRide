/*
 * Projet : LocalRide
 * Fichier : DriverRequestsActivity.java
 * Description : Liste des demandes publiées par les passagers, envoi d'offre et démarrage de la course (simulé)
 * Responsable(s) :
 * - Youness BOUSWIR
 */
package ma.emsi.localride;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DriverRequestsActivity extends AppCompatActivity {

    private static final String STATE_SELECTED = "state_selected";
    private static final String STATE_ACCEPTED = "state_accepted";
    private static final String STATE_OFFERED = "state_offered";
    private static final String STATE_OFFER_PRICES = "state_offer_prices";
    private static final int NONE = -1;

    private ListView lvRequests;
    private TextView tvEmpty, tvAcceptedInfo;
    private View cardAccepted;
    private Button btnStart;

    private final List<RequestItem> requests = new ArrayList<>();
    private ArrayAdapter<RequestItem> adapter;
    private String username, role;
    private int selected = NONE;   // demande dont le détail est ouvert
    private int accepted = NONE;   // demande acceptée (simulé) prête à démarrer

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_driver_requests);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        Intent intent = getIntent();
        username = intent.getStringExtra(Constants.EXTRA_USERNAME);
        role = intent.getStringExtra(Constants.EXTRA_ROLE);
        if (username == null || username.isEmpty()) username = getString(R.string.default_username);
        if (role == null) role = Constants.ROLE_CHAUFFEUR;

        initViews();
        loadRequests();
        if (savedInstanceState != null) restoreState(savedInstanceState);

        initAdapter();
        initListeners();
        handleOfferFromIntent(getIntent());
        updateAcceptedCard();
    }

    private void initViews() {
        lvRequests = findViewById(R.id.lvRequests);
        tvEmpty = findViewById(R.id.tvEmpty);
        cardAccepted = findViewById(R.id.cardAccepted);
        tvAcceptedInfo = findViewById(R.id.tvAcceptedInfo);
        btnStart = findViewById(R.id.btnStart);
    }

    /** Demandes fictives publiées par des passagers de Marrakech. */
    private void loadRequests() {
        String[] vehicles = getResources().getStringArray(R.array.vehicle_types);
        String none = getString(R.string.offer_none_options);
        String ac = getString(R.string.requests_option_ac);
        String luggage = getString(R.string.requests_option_luggage);

        requests.add(new RequestItem("Guéliz → Jemaa el-Fna", "Jemaa el-Fna", vehicles[1], none, 40f, 4.6f, "Yassine", 4.1f));
        requests.add(new RequestItem("Hivernage → Palmeraie", "Palmeraie", vehicles[2], ac, 85f, 4.9f, "Salma", 14.5f));
        requests.add(new RequestItem("Gare Marrakech → Majorelle", "Majorelle", vehicles[3], luggage, 60f, 4.2f, "Hamza", 6.8f));
        requests.add(new RequestItem("Menara → Medina", "Medina", vehicles[0], none, 25f, 4.7f, "Karim", 3.2f));
    }

    private void initAdapter() {
        adapter = new ArrayAdapter<RequestItem>(this, R.layout.item_driver_request, requests) {
            @NonNull
            @Override
            public View getView(int position, View convertView, @NonNull ViewGroup parent) {
                View row = convertView != null ? convertView
                        : LayoutInflater.from(getContext()).inflate(R.layout.item_driver_request, parent, false);
                bindRow(row, getItem(position));
                return row;
            }
        };
        lvRequests.setAdapter(adapter);
        tvEmpty.setVisibility(requests.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void bindRow(View row, RequestItem item) {
        ((TextView) row.findViewById(R.id.tvRequestRoute)).setText(item.route);
        String detail = getString(R.string.requests_item_line,
                item.vehicleType, priceText(item.passengerPrice), item.passengerRating);
        ((TextView) row.findViewById(R.id.tvRequestDetail)).setText(detail);
        row.findViewById(R.id.tvRequestBadge).setVisibility(item.offered ? View.VISIBLE : View.GONE);
    }

    private void initListeners() {
        lvRequests.setOnItemClickListener((parent, view, position, id) -> openOffer(position));
        btnStart.setOnClickListener(v -> startRide());
    }

    /** Ouvre le détail de la demande pour envoyer une offre (CounterOfferActivity). */
    private void openOffer(int position) {
        selected = position;
        RequestItem item = requests.get(position);

        Intent intent = new Intent(this, CounterOfferActivity.class);
        intent.putExtra(Constants.EXTRA_ROUTE, item.route);
        intent.putExtra(Constants.EXTRA_VEHICLE_TYPE, item.vehicleType);
        intent.putExtra(Constants.EXTRA_OPTIONS, item.options);
        intent.putExtra(Constants.EXTRA_PASSENGER_PRICE, item.passengerPrice);
        intent.putExtra(Constants.EXTRA_PASSENGER_RATING, item.passengerRating);
        startActivity(intent);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleOfferFromIntent(intent);
    }

    /** Reçoit le prix de l'offre envoyée ; l'offre est considérée comme acceptée (simulé). */
    private void handleOfferFromIntent(Intent intent) {
        if (!intent.hasExtra(Constants.EXTRA_OFFER_PRICE)) return;
        float price = intent.getFloatExtra(Constants.EXTRA_OFFER_PRICE, 0f);
        intent.removeExtra(Constants.EXTRA_OFFER_PRICE);
        if (selected == NONE) return;

        RequestItem item = requests.get(selected);
        item.offered = true;
        item.offerPrice = price;
        accepted = selected;
        adapter.notifyDataSetChanged();
        updateAcceptedCard();
    }

    private void updateAcceptedCard() {
        boolean hasAccepted = accepted != NONE;
        cardAccepted.setVisibility(hasAccepted ? View.VISIBLE : View.GONE);
        if (hasAccepted) {
            RequestItem item = requests.get(accepted);
            tvAcceptedInfo.setText(getString(R.string.requests_accepted_info, item.route, priceText(item.offerPrice)));
        }
    }

    /** Démarre la course (simulée) avec la demande acceptée. */
    private void startRide() {
        if (accepted == NONE) return;
        RequestItem item = requests.get(accepted);

        Intent intent = new Intent(this, LiveTrackingActivity.class);
        intent.putExtra(Constants.EXTRA_USERNAME, username);
        intent.putExtra(Constants.EXTRA_ROLE, role);
        intent.putExtra(LiveTrackingActivity.EXTRA_OTHER_NAME, item.passengerName);
        intent.putExtra(LiveTrackingActivity.EXTRA_DESTINATION, item.destination);
        intent.putExtra(LiveTrackingActivity.EXTRA_FINAL_PRICE, item.offerPrice);
        intent.putExtra(LiveTrackingActivity.EXTRA_DISTANCE_KM, item.distanceKm);
        startActivity(intent);
    }

    // ------------------------------------------------------------------ Menu d'options

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_driver_requests, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_profile) {
            Intent intent = new Intent(this, ProfileActivity.class);
            intent.putExtra(Constants.EXTRA_USERNAME, username);
            intent.putExtra(Constants.EXTRA_ROLE, role);
            startActivity(intent);
            return true;
        } else if (id == R.id.action_logout) {
            showLogoutDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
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

    // ------------------------------------------------------------------ Rotation de l'écran

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_SELECTED, selected);
        outState.putInt(STATE_ACCEPTED, accepted);

        boolean[] offered = new boolean[requests.size()];
        float[] prices = new float[requests.size()];
        for (int i = 0; i < requests.size(); i++) {
            offered[i] = requests.get(i).offered;
            prices[i] = requests.get(i).offerPrice;
        }
        outState.putBooleanArray(STATE_OFFERED, offered);
        outState.putFloatArray(STATE_OFFER_PRICES, prices);
    }

    private void restoreState(@NonNull Bundle state) {
        selected = state.getInt(STATE_SELECTED, NONE);
        accepted = state.getInt(STATE_ACCEPTED, NONE);

        boolean[] offered = state.getBooleanArray(STATE_OFFERED);
        float[] prices = state.getFloatArray(STATE_OFFER_PRICES);
        if (offered != null && prices != null && offered.length == requests.size()) {
            for (int i = 0; i < requests.size(); i++) {
                requests.get(i).offered = offered[i];
                requests.get(i).offerPrice = prices[i];
            }
        }
    }

    private String priceText(float price) {
        return getString(R.string.price_format, formatPrice(price));
    }

    /** 45.0 -> "45" ; 45.5 -> "45.5" */
    private String formatPrice(float price) {
        if (price == Math.floor(price)) {
            return String.format(Locale.US, "%d", (int) price);
        }
        return String.format(Locale.US, "%.1f", price);
    }

    /** Une demande publiée par un passager (classe interne, indépendante du Ride.java de l'équipe). */
    private static class RequestItem {
        final String route;
        final String destination;
        final String vehicleType;
        final String options;
        final float passengerPrice;
        final float passengerRating;
        final String passengerName;
        final float distanceKm;
        boolean offered;
        float offerPrice;

        RequestItem(String route, String destination, String vehicleType, String options,
                    float passengerPrice, float passengerRating, String passengerName, float distanceKm) {
            this.route = route;
            this.destination = destination;
            this.vehicleType = vehicleType;
            this.options = options;
            this.passengerPrice = passengerPrice;
            this.passengerRating = passengerRating;
            this.passengerName = passengerName;
            this.distanceKm = distanceKm;
        }
    }
}