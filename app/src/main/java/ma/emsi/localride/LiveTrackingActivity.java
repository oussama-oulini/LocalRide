/*
 * Projet : LocalRide
 * Fichier : LiveTrackingActivity.java
 * Description : Suivi GPS simulé de la course, alerte « Je suis proche », annulation et fin de course avec notation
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
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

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

    private static final int TICK_MS = 1000;
    private static final int STEP_PERCENT = 5;
    private static final float AVG_SPEED_KM_PER_MIN = 0.4f; // environ 24 km/h en ville
    private static final float CANCEL_PENALTY = 0.2f;
    private static final float DEFAULT_DISTANCE_KM = 5.2f;
    private static final float DEFAULT_PRICE = 45f;
    private static final float DEFAULT_RATING = 4.8f;
    private static final String DEFAULT_DESTINATION = "Jemaa el-Fna";
    private static final float MARKER_MARGIN_DP = 16f;

    private FrameLayout flMap;
    private ImageView ivCarMarker;
    private TextView tvStatus, tvOther, tvDestination, tvDestinationPin;
    private TextView tvDistance, tvDuration, tvPrice;
    private ProgressBar pbProgress;
    private Button btnNearby, btnEnd, btnCancel;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = this::tick;

    private String username, role, otherName, destination;
    private float distanceKm, finalPrice, myRating;
    private boolean isDriver, vibrationEnabled, nearbySent, running;
    private int progress;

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

        if (savedInstanceState != null) { // rotation de l'écran
            progress = savedInstanceState.getInt(STATE_PROGRESS, 0);
            nearbySent = savedInstanceState.getBoolean(STATE_NEARBY, false);
        }
        updateProgressUi();
    }

    private void readIntent() {
        Intent intent = getIntent();
        username = intent.getStringExtra(Constants.EXTRA_USERNAME);
        role = intent.getStringExtra(Constants.EXTRA_ROLE);
        isDriver = Constants.ROLE_CHAUFFEUR.equals(role);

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
        flMap = findViewById(R.id.flMap);
        ivCarMarker = findViewById(R.id.ivCarMarker);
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

    // ------------------------------------------------------------------ Simulation GPS

    private boolean isArrived() {
        return progress >= 100;
    }

    private void tick() {
        progress = Math.min(100, progress + STEP_PERCENT);
        updateProgressUi();
        if (isArrived()) {
            running = false;
            Toast.makeText(this, R.string.tracking_arrived, Toast.LENGTH_LONG).show();
        } else {
            handler.postDelayed(ticker, TICK_MS);
        }
    }

    private void startTicker() {
        if (!running && !isArrived()) {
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
        moveMarker();
    }

    private int statusLabel() {
        if (isArrived()) return R.string.tracking_status_arrived;
        return nearbySent ? R.string.tracking_status_nearby : R.string.tracking_status_on_way;
    }

    private void updateButtons() {
        btnNearby.setEnabled(!nearbySent && !isArrived());
        btnCancel.setVisibility(isArrived() ? View.GONE : View.VISIBLE);
    }

    /** Déplace le marqueur sur la carte simulée selon la progression. */
    private void moveMarker() {
        flMap.post(() -> {
            float margin = MARKER_MARGIN_DP * getResources().getDisplayMetrics().density;
            float travel = flMap.getWidth() - ivCarMarker.getWidth() - 2 * margin;
            ivCarMarker.setTranslationX(Math.max(0f, travel) * progress / 100f);
        });
    }

    // ------------------------------------------------------------------ Actions

    /** « Je suis proche » : retour haptique si la préférence vibration est activée. */
    private void sendNearbyAlert() {
        nearbySent = true;
        if (vibrationEnabled) {
            btnNearby.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        }
        Toast.makeText(this, R.string.tracking_nearby_sent, Toast.LENGTH_SHORT).show();
        updateProgressUi();
    }

    private void showCancelDialog() {
        float newRating = Math.max(0f, myRating - CANCEL_PENALTY);
        new AlertDialog.Builder(this)
                .setTitle(R.string.tracking_cancel_title)
                .setMessage(getString(R.string.tracking_cancel_message, myRating, newRating))
                .setPositiveButton(R.string.tracking_cancel_confirm, (dialog, which) -> cancelRide(newRating))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void cancelRide(float newRating) {
        stopTicker();
        MockUserPreferences.setRating(this, newRating);
        Intent intent = new Intent(this, isDriver ? DriverRequestsActivity.class : HomeActivity.class);
        intent.putExtra(Constants.EXTRA_USERNAME, username);
        intent.putExtra(Constants.EXTRA_ROLE, role);
        intent.putExtra(EXTRA_NEW_RATING, newRating);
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

        AlertDialog dialog = new AlertDialog.Builder(this)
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
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, "onResume");
        startTicker();
    }

    @Override
    protected void onPause() {
        stopTicker();
        super.onPause();
        Log.d(TAG, "onPause");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, "onStop");
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(ticker);
        super.onDestroy();
        Log.d(TAG, "onDestroy");
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_PROGRESS, progress);
        outState.putBoolean(STATE_NEARBY, nearbySent);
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