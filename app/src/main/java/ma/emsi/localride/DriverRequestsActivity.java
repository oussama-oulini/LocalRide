/*
 * Projet : LocalRide
 * Fichier : DriverRequestsActivity.java
 * Description : Demandes ouvertes des passagers en temps réel (Firestore), envoi d'offre et démarrage de la course acceptée
 * Responsable(s) :
 * - Youness BOUSWIR
 */
package ma.emsi.localride;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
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
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class DriverRequestsActivity extends AppCompatActivity {

    private static final String TAG = "DriverRequestsActivity";

    private ListView lvRequests;
    private TextView tvEmpty, tvAcceptedInfo;
    private View cardAccepted;
    private Button btnStart;

    private final List<RequestItem> requests = new ArrayList<>();
    private ArrayAdapter<RequestItem> adapter;
    private String username, role;

    // Firestore
    private ListenerRegistration requestsListener, ridesListener;
    private final Map<String, ListenerRegistration> offerListeners = new HashMap<>(); // clé : requestId
    private final Set<String> offeredIds = new HashSet<>(); // demandes où mon offre attend une réponse
    private DocumentSnapshot acceptedRide; // course à démarrer, null s'il n'y en a pas

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_driver_requests);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        readIntent(getIntent());
        initViews();
        initAdapter();
        initListeners();
    }

    private void readIntent(Intent intent) {
        username = intent.getStringExtra(Constants.EXTRA_USERNAME);
        role = intent.getStringExtra(Constants.EXTRA_ROLE);
        if (username == null || username.isEmpty()) username = getString(R.string.default_username);
        if (role == null) role = Constants.ROLE_CHAUFFEUR;
    }

    /** ProfileActivity et LiveTrackingActivity reviennent ici avec FLAG_ACTIVITY_SINGLE_TOP. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (intent.hasExtra(Constants.EXTRA_USERNAME)) readIntent(intent);
    }

    private void initViews() {
        lvRequests = findViewById(R.id.lvRequests);
        tvEmpty = findViewById(R.id.tvEmpty);
        cardAccepted = findViewById(R.id.cardAccepted);
        tvAcceptedInfo = findViewById(R.id.tvAcceptedInfo);
        btnStart = findViewById(R.id.btnStart);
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
    }

    private void bindRow(View row, RequestItem item) {
        ((TextView) row.findViewById(R.id.tvRequestRoute)).setText(item.route);
        String detail = getString(R.string.requests_item_line,
                item.vehicleType, priceText(item.passengerPrice), item.passengerRating);
        ((TextView) row.findViewById(R.id.tvRequestDetail)).setText(detail);
        row.findViewById(R.id.tvRequestBadge)
                .setVisibility(offeredIds.contains(item.requestId) ? View.VISIBLE : View.GONE);
    }

    private void initListeners() {
        lvRequests.setOnItemClickListener((parent, view, position, id) -> openOffer(requests.get(position)));
        btnStart.setOnClickListener(v -> startRide());
    }

    // ------------------------------------------------------------------ Lecture en temps réel

    @Override
    protected void onStart() {
        super.onStart();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) { // sans session, les règles Firestore refusent la lecture
            showEmptyMessage(R.string.requests_error);
            return;
        }
        String uid = user.getUid();
        if (requests.isEmpty()) showEmptyMessage(R.string.requests_loading);

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        requestsListener = db.collection("rideRequests").whereEqualTo("statut", "ouverte")
                .addSnapshotListener((snapshot, error) -> onRequestsChanged(uid, snapshot, error));
        ridesListener = db.collection("rides").whereEqualTo("driverId", uid).whereEqualTo("statut", "acceptee")
                .addSnapshotListener(this::onRidesChanged);
    }

    @Override
    protected void onStop() {
        super.onStop();
        removeFirestoreListeners();
    }

    private void removeFirestoreListeners() {
        if (requestsListener != null) requestsListener.remove();
        if (ridesListener != null) ridesListener.remove();
        for (ListenerRegistration listener : offerListeners.values()) listener.remove();
        requestsListener = null;
        ridesListener = null;
        offerListeners.clear();
    }

    private void onRequestsChanged(String uid, QuerySnapshot snapshot, FirebaseFirestoreException error) {
        if (error != null || snapshot == null) {
            Log.w(TAG, "Demandes illisibles", error);
            requests.clear();
            adapter.notifyDataSetChanged();
            showEmptyMessage(R.string.requests_error);
            return;
        }
        requests.clear();
        for (DocumentSnapshot document : snapshot.getDocuments()) requests.add(toItem(document));
        // Tri ici : avec le filtre sur le statut, orderBy demanderait un index composite
        Collections.sort(requests, (a, b) -> a.departureTime.compareTo(b.departureTime));

        updateOfferListeners(uid);
        adapter.notifyDataSetChanged();
        if (!requests.isEmpty()) {
            tvEmpty.setVisibility(View.GONE);
        } else { // une liste vide venant du cache signifie que l'appareil est hors ligne
            showEmptyMessage(snapshot.getMetadata().isFromCache() ? R.string.requests_error : R.string.requests_empty);
        }
    }

    /** Un écouteur par demande affichée : les règles n'autorisent que la lecture de sa propre offre. */
    private void updateOfferListeners(String uid) {
        Set<String> openIds = new HashSet<>();
        for (RequestItem item : requests) openIds.add(item.requestId);

        for (String requestId : new ArrayList<>(offerListeners.keySet())) {
            if (!openIds.contains(requestId)) offerListeners.remove(requestId).remove();
        }
        offeredIds.retainAll(openIds);

        for (String requestId : openIds) {
            if (offerListeners.containsKey(requestId)) continue;
            offerListeners.put(requestId, FirebaseFirestore.getInstance()
                    .collection("rideRequests").document(requestId).collection("offers").document(uid)
                    .addSnapshotListener((offer, error) -> onOfferChanged(requestId, offer, error)));
        }
    }

    private void onOfferChanged(String requestId, DocumentSnapshot offer, FirebaseFirestoreException error) {
        if (error != null || offer == null) {
            Log.w(TAG, "Offre illisible", error);
            return;
        }
        // Offre absente ou refusée : pas de badge, le chauffeur peut (re)proposer un prix
        boolean changed = "envoyee".equals(offer.getString("statut"))
                ? offeredIds.add(requestId) : offeredIds.remove(requestId);
        if (changed) adapter.notifyDataSetChanged();
    }

    /** Une course existe dès qu'un passager accepte mon offre (OfferDecision). */
    private void onRidesChanged(QuerySnapshot snapshot, FirebaseFirestoreException error) {
        if (error != null || snapshot == null) {
            Log.w(TAG, "Courses illisibles", error);
            return;
        }
        acceptedRide = null;
        for (DocumentSnapshot ride : snapshot.getDocuments()) { // la plus proche dans le temps d'abord
            if (acceptedRide == null || departureTime(ride).compareTo(departureTime(acceptedRide)) < 0) {
                acceptedRide = ride;
            }
        }
        updateAcceptedCard();
    }

    private RequestItem toItem(DocumentSnapshot request) {
        String options = null;
        if (request.get("options") instanceof List) {
            options = TextUtils.join(", ", (List<?>) request.get("options"));
        }
        if (options == null || options.isEmpty()) options = getString(R.string.offer_none_options);
        return new RequestItem(request.getId(),
                getString(R.string.vehicle_route_format, request.getString("depart"), request.getString("destination")),
                request.getString("typeVehicule"), options,
                number(request, "prixPropose"), number(request, "passengerNote"), departureTime(request));
    }

    private static float number(DocumentSnapshot document, String field) {
        Double value = document.getDouble(field);
        return value == null ? 0f : value.floatValue();
    }

    private static Timestamp departureTime(DocumentSnapshot document) {
        Timestamp time = document.getTimestamp("dateHeure");
        return time == null ? new Timestamp(0, 0) : time;
    }

    // ------------------------------------------------------------------ Affichage

    private void showEmptyMessage(@StringRes int message) {
        tvEmpty.setText(message);
        tvEmpty.setVisibility(View.VISIBLE);
    }

    private void updateAcceptedCard() {
        cardAccepted.setVisibility(acceptedRide != null ? View.VISIBLE : View.GONE);
        if (acceptedRide != null) {
            String route = getString(R.string.vehicle_route_format,
                    acceptedRide.getString("trajet.depart"), acceptedRide.getString("trajet.destination"));
            tvAcceptedInfo.setText(getString(R.string.requests_accepted_info,
                    route, priceText(number(acceptedRide, "prixFinal"))));
        }
    }

    // ------------------------------------------------------------------ Navigation

    /** Ouvre le détail de la demande pour envoyer une offre (CounterOfferActivity). */
    private void openOffer(RequestItem item) {
        Intent intent = new Intent(this, CounterOfferActivity.class);
        intent.putExtra(Constants.EXTRA_REQUEST_ID, item.requestId);
        intent.putExtra(Constants.EXTRA_ROUTE, item.route);
        intent.putExtra(Constants.EXTRA_VEHICLE_TYPE, item.vehicleType);
        intent.putExtra(Constants.EXTRA_OPTIONS, item.options);
        intent.putExtra(Constants.EXTRA_PASSENGER_PRICE, item.passengerPrice);
        intent.putExtra(Constants.EXTRA_PASSENGER_RATING, item.passengerRating);
        startActivity(intent);
    }

    /** Ouvre le suivi de la course créée quand le passager a accepté l'offre. */
    private void startRide() {
        if (acceptedRide == null) return;

        Intent intent = new Intent(this, LiveTrackingActivity.class);
        intent.putExtra(Constants.EXTRA_RIDE_ID, acceptedRide.getId());
        intent.putExtra(Constants.EXTRA_USERNAME, username);
        intent.putExtra(Constants.EXTRA_ROLE, role);
        // Affichés en attendant la première lecture de la course
        intent.putExtra(LiveTrackingActivity.EXTRA_OTHER_NAME, acceptedRide.getString("passengerNom"));
        intent.putExtra(LiveTrackingActivity.EXTRA_DESTINATION, acceptedRide.getString("trajet.destination"));
        intent.putExtra(LiveTrackingActivity.EXTRA_FINAL_PRICE, number(acceptedRide, "prixFinal"));
        intent.putExtra(LiveTrackingActivity.EXTRA_DISTANCE_KM, number(acceptedRide, "trajet.distanceKm"));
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
                .setPositiveButton(R.string.menu_logout, (dialog, which) -> logout())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void logout() {
        removeFirestoreListeners(); // avant signOut : sinon ils échouent faute d'autorisation
        FirebaseAuth.getInstance().signOut();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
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

    /** Une demande ouverte de rideRequests/{requestId}. */
    private static class RequestItem {
        final String requestId;
        final String route;
        final String vehicleType;
        final String options;
        final float passengerPrice;
        final float passengerRating;
        final Timestamp departureTime;

        RequestItem(String requestId, String route, String vehicleType, String options,
                    float passengerPrice, float passengerRating, Timestamp departureTime) {
            this.requestId = requestId;
            this.route = route;
            this.vehicleType = vehicleType;
            this.options = options;
            this.passengerPrice = passengerPrice;
            this.passengerRating = passengerRating;
            this.departureTime = departureTime;
        }
    }
}
