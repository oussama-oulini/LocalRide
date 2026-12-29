/*
 * Projet : LocalRide
 * Fichier : LiveTrackingActivity.java
 * Description : Suivi en temps réel de la course (Firestore, carte OpenStreetMap, GPS), QR code, alerte « Je suis proche », annulation et notation
 * Responsable(s) :
 * - Youness BOUSWIR
 */
package ma.emsi.localride;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.HapticFeedbackConstants;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.GeoPoint;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.Locale;

public class LiveTrackingActivity extends AppCompatActivity {

    private static final String TAG = "LiveTrackingActivity";

    // Données reçues (NegotiationActivity ou DriverRequestsActivity)
    public static final String EXTRA_OTHER_NAME = "otherName";
    public static final String EXTRA_DESTINATION = "destination";
    public static final String EXTRA_FINAL_PRICE = "finalPrice";     // float
    public static final String EXTRA_DISTANCE_KM = "distanceKm";     // float
    public static final String EXTRA_MY_RATING = "myRating";         // float
    public static final String EXTRA_VIBRATION = "vibrationEnabled"; // boolean

    // Données renvoyées (RideHistoryActivity, HomeActivity, DriverRequestsActivity)
    public static final String EXTRA_GIVEN_RATING = "givenRating";   // float
    public static final String EXTRA_NEW_RATING = "newRating";       // float

    private static final String STATE_PROGRESS = "state_progress";
    private static final String STATE_NEARBY = "state_nearby";
    private static final String STATE_LOCATION_ASKED = "state_location_asked";

    private static final int TICK_MS = 1000;
    private static final int STEP_PERCENT = 5;
    private static final int PUBLISH_PERCENT = 10; // une écriture Firestore toutes les 2 secondes
    private static final float AVG_SPEED_KM_PER_MIN = 0.4f; // environ 24 km/h en ville
    private static final float CANCEL_PENALTY = 0.2f;
    private static final float DEFAULT_DISTANCE_KM = 5.2f;
    private static final float DEFAULT_PRICE = 45f;
    private static final float DEFAULT_RATING = 4.8f;
    private static final String DEFAULT_DESTINATION = "Jemaa el-Fna";

    private RideMapView rideMap;
    private TextView tvMapHint, tvStatus, tvOther, tvDestination, tvDestinationPin;
    private TextView tvDistance, tvDuration, tvPrice;
    private ProgressBar pbProgress;
    private Button btnNearby, btnEnd, btnCancel;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = this::tick;

    private String username, role, otherName, destination;
    private float distanceKm, finalPrice, myRating;
    private boolean isDriver, vibrationEnabled, nearbySent, running;
    private int progress;

    // Firestore (rideRef est null pour une course fictive : rien n'est alors lu ni enregistré)
    private String rideId;
    private DocumentReference rideRef;
    private ListenerRegistration rideListener;
    private DocumentSnapshot ride; // dernière version reçue
    private GeoPoint start, end;
    private Double myRealRating;   // null tant que le profil n'est pas lu
    private boolean resumed, busy, endPromptShown;
    private AlertDialog endDialog;

    // Position du chauffeur
    private DriverLocation driverLocation; // null pour le passager et pour une course fictive
    private GeoPoint driverPosition;       // vraie position (GPS du chauffeur, ou reçue par le passager)
    private boolean gpsActive, gpsUnavailable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_live_tracking);
        Log.d(TAG, "onCreate");

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        readIntent();
        initViews();
        fillDetails();
        initListeners();
        // Se branche seul sur le bouton et le cycle de vie ; masque le bouton si rideId est null
        new VehicleVerification(this, findViewById(R.id.btnVerifyVehicle), rideId, isDriver);

        if (savedInstanceState != null) { // rotation de l'écran
            progress = savedInstanceState.getInt(STATE_PROGRESS, 0);
            nearbySent = savedInstanceState.getBoolean(STATE_NEARBY, false);
        }
        if (rideRef != null && isDriver) createDriverLocation(savedInstanceState);
        updateProgressUi();
    }

    private void readIntent() {
        Intent intent = getIntent();
        username = intent.getStringExtra(Constants.EXTRA_USERNAME);
        role = intent.getStringExtra(Constants.EXTRA_ROLE);
        isDriver = Constants.ROLE_CHAUFFEUR.equals(role);
        rideId = intent.getStringExtra(Constants.EXTRA_RIDE_ID);
        if (rideId != null) rideRef = FirebaseFirestore.getInstance().collection("rides").document(rideId);

        otherName = intent.getStringExtra(EXTRA_OTHER_NAME);
        if (otherName == null || otherName.isEmpty()) otherName = getString(R.string.default_username);
        destination = intent.getStringExtra(EXTRA_DESTINATION);
        if (destination == null || destination.isEmpty()) destination = DEFAULT_DESTINATION;

        distanceKm = intent.getFloatExtra(EXTRA_DISTANCE_KM, DEFAULT_DISTANCE_KM);
        finalPrice = intent.getFloatExtra(EXTRA_FINAL_PRICE, DEFAULT_PRICE);
        myRating = intent.getFloatExtra(EXTRA_MY_RATING,
                MockUserPreferences.getRating(this, DEFAULT_RATING));
        vibrationEnabled = intent.getBooleanExtra(EXTRA_VIBRATION,
                MockUserPreferences.isVibrationEnabled(this));
    }

    private void initViews() {
        rideMap = findViewById(R.id.rideMap);
        findViewById(R.id.flMap).setClipToOutline(true); // coins arrondis
        tvMapHint = findViewById(R.id.tvMapHint);
        tvStatus = findViewById(R.id.tvStatus);
        tvOther = findViewById(R.id.tvOther);
        tvDestination = findViewById(R.id.tvDestination);
        tvDestinationPin = findViewById(R.id.tvDestinationPin);
        tvDistance = findViewById(R.id.tvDistance);
        tvDuration = findViewById(R.id.tvDuration);
        tvPrice = findViewById(R.id.tvPrice);
        pbProgress = findViewById(R.id.pbProgress);
        btnNearby = findViewById(R.id.btnNearby);
        btnEnd = findViewById(R.id.btnEnd);
        btnCancel = findViewById(R.id.btnCancel);
    }

    /** Affiche les informations de la course ; le bouton « Je suis proche » est réservé au chauffeur. */
    private void fillDetails() {
        tvOther.setText(getString(isDriver ? R.string.tracking_passenger_name : R.string.tracking_driver_name, otherName));
        tvDestination.setText(getString(R.string.tracking_destination, destination));
        tvDestinationPin.setText(destination);
        tvPrice.setText(getString(R.string.price_format, formatPrice(finalPrice)));
        btnNearby.setVisibility(isDriver ? View.VISIBLE : View.GONE);
    }

    private void initListeners() {
        btnNearby.setOnClickListener(v -> sendNearbyAlert());
        btnEnd.setOnClickListener(v -> showEndDialog());
        btnCancel.setOnClickListener(v -> showCancelDialog());
    }

    // ------------------------------------------------------------------ Course en temps réel

    private void onRideChanged(DocumentSnapshot snapshot, FirebaseFirestoreException error) {
        if (isFinishing()) return;
        if (error != null || snapshot == null || !snapshot.exists()) {
            Log.w(TAG, "Course illisible", error);
            showMessage(R.string.tracking_error_load);
            return;
        }
        boolean firstRead = ride == null;
        ride = snapshot;
        showRide();
        if (firstRead) loadMyRating();
        readDriverState(firstRead);
        updateProgressUi();
        handleStatus();
    }

    private void showRide() {
        String name = ride.getString(isDriver ? "passengerNom" : "driverNom");
        if (name != null) otherName = name;
        String place = ride.getString("trajet.destination");
        if (place != null) destination = place;
        Double price = ride.getDouble("prixFinal");
        if (price != null) finalPrice = price.floatValue();
        Double distance = ride.getDouble("trajet.distanceKm");
        if (distance != null) distanceKm = distance.floatValue();
        start = ride.getGeoPoint("trajet.coordonnees.depart");
        end = ride.getGeoPoint("trajet.coordonnees.destination");
        if (RidePosition.isKnown(start, end)) rideMap.showRoute(start, end);
        fillDetails();
    }

    /** Position et alerte envoyées par le chauffeur ; lui-même reprend ainsi sa course où il l'avait laissée. */
    private void readDriverState(boolean firstRead) {
        GeoPoint position = ride.getGeoPoint("positionChauffeur");
        if (position != null && !isDriver) {
            followDriver(position);
        } else if (position != null && firstRead && RidePosition.isKnown(start, end)) {
            progress = Math.max(progress, RidePosition.progressOf(start, end, position));
        }
        if (Boolean.TRUE.equals(ride.getBoolean("chauffeurProche")) && !nearbySent) {
            nearbySent = true;
            if (!isDriver && !firstRead) {
                if (vibrationEnabled) tvStatus.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                showMessage(R.string.tracking_nearby_received);
            }
        }
    }

    /** Nouvelle position réelle : la distance restante en dépend si le trajet est connu. */
    private void followDriver(GeoPoint position) {
        driverPosition = position;
        if (!RidePosition.isKnown(start, end)) return;
        boolean wasArrived = isArrived();
        progress = RidePosition.progressOf(start, end, position);
        if (!wasArrived && isArrived()) showMessage(R.string.tracking_arrived);
    }

    /** L'autre participant peut terminer ou annuler la course pendant que cet écran est ouvert. */
    private void handleStatus() {
        if (busy || ride == null || !isListening()) return; // ma propre action est en cours : son résultat décide de la suite
        String status = ride.getString("statut");
        if (RideClosing.STATUS_CANCELLED.equals(status)) {
            showMessage(R.string.tracking_cancelled);
            openHome(null);
        } else if (RideClosing.STATUS_FINISHED.equals(status)) {
            stopTicker();
            if (driverLocation != null) driverLocation.disable();
            Double givenRating = ride.getDouble(RideClosing.ratingField(isDriver));
            if (givenRating != null) {
                openHistory(givenRating.floatValue());
            } else if (!endPromptShown) { // il me reste à noter l'autre participant
                endPromptShown = true;
                if (endDialog == null || !endDialog.isShowing()) showEndDialog();
            }
        } else {
            if (driverLocation != null) driverLocation.enable();
            if (resumed) startTicker();
        }
    }

    /** Ma note actuelle, affichée avant une annulation. */
    private void loadMyRating() {
        String myId = ride.getString(isDriver ? "driverId" : "passengerId");
        if (myId == null) return;
        FirebaseFirestore.getInstance().collection("users").document(myId).get()
                .addOnSuccessListener(this, profile -> myRealRating = profile.getDouble("note"))
                .addOnFailureListener(this, e -> Log.w(TAG, "Note illisible", e));
    }

    /** Vrai entre onStart et onStop. */
    private boolean isListening() {
        return rideListener != null;
    }

    private boolean isOpen() {
        return ride != null && RideClosing.STATUS_ACCEPTED.equals(ride.getString("statut"));
    }

    private void publishPosition() {
        if (rideRef == null || !isDriver || gpsActive || !RidePosition.isKnown(start, end)) return;
        if (progress % PUBLISH_PERCENT == 0 || isArrived()) sendPosition(RidePosition.at(start, end, progress));
    }

    private void sendPosition(GeoPoint position) {
        rideRef.update("positionChauffeur", position)
                .addOnFailureListener(e -> Log.w(TAG, "Position non envoyée", e));
    }

    private void showMessage(@StringRes int message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    // ------------------------------------------------------------------ GPS du chauffeur

    private void createDriverLocation(Bundle state) {
        boolean asked = state != null && state.getBoolean(STATE_LOCATION_ASKED, false);
        driverLocation = new DriverLocation(this, asked, new DriverLocation.Listener() {
            @Override
            public void onLocation(GeoPoint position) {
                if (isFinishing() || !isOpen()) return;
                gpsActive = true;
                if (RidePosition.isKnown(start, end)) stopTicker(); // la vraie position remplace la simulation
                followDriver(position);
                if (!busy) sendPosition(position);
                updateProgressUi();
            }

            @Override
            public void onUnavailable() {
                gpsUnavailable = true;
                updateMap();
                if (resumed) startTicker();
            }
        });
    }

    /** Position à afficher : réelle si possible, sinon simulée sur le trajet, sinon null. */
    private GeoPoint shownPosition() {
        if (driverPosition != null) return driverPosition;
        boolean simulated = isDriver && gpsUnavailable && RidePosition.isKnown(start, end);
        return simulated ? RidePosition.at(start, end, progress) : null;
    }

    private void updateMap() {
        rideMap.showDriver(shownPosition());
        tvMapHint.setText(mapHint());
    }

    @StringRes
    private int mapHint() {
        if (rideRef == null) return R.string.map_hint_simulated;
        if (!isDriver) return driverPosition != null ? R.string.map_hint_driver : R.string.map_hint_waiting;
        if (gpsActive) return R.string.map_hint_gps;
        if (!gpsUnavailable) return R.string.map_hint_searching;
        return RidePosition.isKnown(start, end) ? R.string.map_hint_unavailable : R.string.map_hint_no_position;
    }

    // ------------------------------------------------------------------ Simulation (course fictive ou sans GPS)

    /** Sans coordonnées, chacun simule la distance ; sinon seul un chauffeur sans GPS simule sa position. */
    private boolean isSimulatedHere() {
        if (rideRef == null) return true;
        if (!isOpen() || busy) return false;
        return !RidePosition.isKnown(start, end) || (isDriver && gpsUnavailable && !gpsActive);
    }

    private boolean isArrived() {
        return progress >= 100;
    }

    private void tick() {
        progress = Math.min(100, progress + STEP_PERCENT);
        updateProgressUi();
        publishPosition();
        if (isArrived()) {
            running = false;
            showMessage(R.string.tracking_arrived);
        } else {
            handler.postDelayed(ticker, TICK_MS);
        }
    }

    private void startTicker() {
        if (!running && !isArrived() && isSimulatedHere()) {
            running = true;
            handler.postDelayed(ticker, TICK_MS);
        }
    }

    private void stopTicker() {
        running = false;
        handler.removeCallbacks(ticker);
    }

    private void updateProgressUi() {
        float remainingKm = distanceKm * (100 - progress) / 100f;
        int minutes = isArrived() ? 0 : Math.max(1, Math.round(remainingKm / AVG_SPEED_KM_PER_MIN));

        tvDistance.setText(getString(R.string.tracking_distance, String.format(Locale.US, "%.1f", remainingKm)));
        tvDuration.setText(getString(R.string.tracking_duration, minutes));
        pbProgress.setProgress(progress);
        tvStatus.setText(getString(statusLabel()));
        updateButtons();
        updateMap();
    }

    private int statusLabel() {
        if (isArrived()) return R.string.tracking_status_arrived;
        return nearbySent ? R.string.tracking_status_nearby : R.string.tracking_status_on_way;
    }

    private void updateButtons() {
        boolean ready = rideRef == null || (ride != null && !busy);
        boolean open = rideRef == null || isOpen();
        btnNearby.setEnabled(ready && open && !nearbySent && !isArrived());
        btnEnd.setEnabled(ready);
        btnCancel.setEnabled(ready);
        btnCancel.setVisibility(isArrived() || (ride != null && !open) ? View.GONE : View.VISIBLE);
    }

    // ------------------------------------------------------------------ Actions

    /** « Je suis proche » : retour haptique si la préférence vibration est activée. */
    private void sendNearbyAlert() {
        nearbySent = true;
        if (vibrationEnabled) {
            btnNearby.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        }
        if (rideRef != null) {
            rideRef.update("chauffeurProche", true)
                    .addOnFailureListener(e -> Log.w(TAG, "Alerte non envoyée", e));
        }
        Toast.makeText(this, R.string.tracking_nearby_sent, Toast.LENGTH_SHORT).show();
        updateProgressUi();
    }

    private void showCancelDialog() {
        float rating = myRealRating != null ? myRealRating.floatValue() : myRating;
        float newRating = Math.max(0f, rating - CANCEL_PENALTY);
        String message = rideRef != null && myRealRating == null
                ? getString(R.string.tracking_cancel_message_unknown)
                : getString(R.string.tracking_cancel_message, rating, newRating);
        new AlertDialog.Builder(this)
                .setTitle(R.string.tracking_cancel_title)
                .setMessage(message)
                .setPositiveButton(R.string.tracking_cancel_confirm, (dialog, which) -> cancelRide(newRating))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void cancelRide(float newRating) {
        if (rideRef == null) {
            openHome(newRating);
            return;
        }
        if (busy) return;
        setBusy(true);
        RideClosing.cancel(rideId, isDriver)
                .addOnSuccessListener(saved -> {
                    if (isListening()) openHome(saved == null ? null : saved.floatValue());
                    else busy = false; // au retour, handleStatus verra la course annulée
                })
                .addOnFailureListener(this::showClosingError);
    }

    private void setBusy(boolean isBusy) {
        busy = isBusy;
        if (busy) stopTicker();
        updateButtons();
    }

    private void showClosingError(Exception e) {
        Log.w(TAG, "Course non fermée", e);
        if (isDestroyed()) return;
        showMessage(RideClosing.isClosedError(e) ? R.string.tracking_error_closed : R.string.tracking_error_save);
        setBusy(false);
        handleStatus(); // l'autre participant a pu fermer la course entre-temps
    }

    /** Accueil du passager ou liste du chauffeur ; newRating est null si ma note n'a pas changé. */
    private void openHome(Float newRating) {
        stopTicker();
        Intent intent = new Intent(this, isDriver ? DriverRequestsActivity.class : HomeActivity.class);
        intent.putExtra(Constants.EXTRA_USERNAME, username);
        intent.putExtra(Constants.EXTRA_ROLE, role);
        if (newRating != null) {
            MockUserPreferences.setRating(this, newRating);
            intent.putExtra(EXTRA_NEW_RATING, newRating.floatValue());
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    /** Fin de course : l'utilisateur doit donner au moins une étoile à l'autre partie. */
    private void showEndDialog() {
        RatingBar ratingBar = new RatingBar(this);
        ratingBar.setNumStars(5);
        ratingBar.setStepSize(1f);
        int pad = Math.round(16 * getResources().getDisplayMetrics().density);
        ratingBar.setPadding(pad, pad, pad, pad);

        AlertDialog dialog = endDialog = new AlertDialog.Builder(this)
                .setTitle(R.string.tracking_end_title)
                .setMessage(getString(R.string.tracking_end_message, otherName))
                .setView(ratingBar)
                .setPositiveButton(R.string.confirm, (d, which) -> endRide(ratingBar.getRating()))
                .setNegativeButton(R.string.cancel, null)
                .create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
        ratingBar.setOnRatingBarChangeListener((bar, rating, fromUser) ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(rating > 0));
    }

    private void endRide(float givenRating) {
        if (rideRef == null) {
            openHistory(givenRating);
            return;
        }
        if (busy) return;
        setBusy(true);
        RideClosing.finish(rideId, isDriver, givenRating)
                .addOnSuccessListener(result -> {
                    if (isListening()) openHistory(givenRating);
                    else busy = false; // au retour, handleStatus verra la course terminée
                })
                .addOnFailureListener(this::showClosingError);
    }

    private void openHistory(float givenRating) {
        stopTicker();
        Intent intent = new Intent(this, RideHistoryActivity.class);
        intent.putExtra(Constants.EXTRA_USERNAME, username);
        intent.putExtra(Constants.EXTRA_ROLE, role);
        intent.putExtra(EXTRA_OTHER_NAME, otherName);
        intent.putExtra(EXTRA_DESTINATION, destination);
        intent.putExtra(EXTRA_FINAL_PRICE, finalPrice);
        intent.putExtra(EXTRA_GIVEN_RATING, givenRating);
        startActivity(intent);
        finish();
    }

    // ------------------------------------------------------------------ Cycle de vie

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, "onStart");
        if (rideRef != null) rideListener = rideRef.addSnapshotListener(this::onRideChanged);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume");
        resumed = true;
        rideMap.onResume();
        startTicker();
    }

    @Override
    protected void onPause() {
        resumed = false;
        rideMap.onPause();
        stopTicker();
        super.onPause();
        Log.d(TAG, "onPause");
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (rideListener != null) rideListener.remove();
        rideListener = null;
        Log.d(TAG, "onStop");
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(ticker);
        if (endDialog != null) endDialog.dismiss();
        super.onDestroy();
        Log.d(TAG, "onDestroy");
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_PROGRESS, progress);
        outState.putBoolean(STATE_NEARBY, nearbySent);
        if (driverLocation != null) outState.putBoolean(STATE_LOCATION_ASKED, driverLocation.wasAsked());
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) { // flèche retour de la Toolbar
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /** 45.0 -> "45" ; 45.5 -> "45.5" */
    private String formatPrice(float price) {
        if (price == Math.floor(price)) {
            return String.format(Locale.US, "%d", (int) price);
        }
        return String.format(Locale.US, "%.1f", price);
    }
}