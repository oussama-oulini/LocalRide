/*
 * Projet : LocalRide
 * Fichier : NegotiationActivity.java
 * Description : Détail de l'offre d'un chauffeur en temps réel, acceptation (AlertDialog) ou refus par le passager
 * Responsable(s) :
 * - Safouane NAIM
 */
package ma.emsi.localride;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class NegotiationActivity extends AppCompatActivity {

    private static final String TAG = "NegotiationActivity";

    // PROVISOIRE : données fictives envoyées par DriverOffersActivity (voir showDemoOffer)
    public static final String EXTRA_DRIVER_NAME = "driverName";
    public static final String EXTRA_DRIVER_RATING = "driverRating";   // float
    public static final String EXTRA_DRIVER_PHOTO = "driverPhoto";     // int (ressource drawable)
    public static final String EXTRA_FINAL_PRICE = "finalPrice";       // float

    private ImageView ivDriverPhoto;
    private TextView tvDriverName, tvDriverRating, tvVehicle, tvOfferPrice, tvPriceCompare;
    private TextView tvRoute, tvDateTime, tvDistance, tvOptions;
    private TableRow rowDistance;
    private RatingBar ratingDriver;
    private Button btnAccept, btnRefuse;
    private ProgressBar pbNegotiation;

    // Firestore
    private String requestId, driverId;
    private DocumentReference requestRef;
    private ListenerRegistration requestListener, offerListener;
    private DocumentSnapshot request, offer; // dernières versions reçues

    // Offre affichée
    private String driverName, vehicle, departure, destination;
    private float offerPrice, distanceKm;

    private boolean busy, started, unavailableShown;
    private String acceptedRideId; // course créée pendant que l'écran était en arrière-plan

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_negotiation);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        initViews();
        btnAccept.setOnClickListener(v -> showAcceptDialog());
        btnRefuse.setOnClickListener(v -> refuseOffer());

        requestId = getIntent().getStringExtra(Constants.EXTRA_REQUEST_ID);
        driverId = getIntent().getStringExtra(Constants.EXTRA_DRIVER_ID);
        if (isDemo()) {
            showDemoOffer();
        } else {
            requestRef = FirebaseFirestore.getInstance().collection("rideRequests").document(requestId);
            loadDriverPhoto();
            updateButtons();
        }
    }

    private void initViews() {
        ivDriverPhoto = findViewById(R.id.ivDriverPhoto);
        tvDriverName = findViewById(R.id.tvDriverName);
        ratingDriver = findViewById(R.id.ratingDriver);
        tvDriverRating = findViewById(R.id.tvDriverRating);
        tvVehicle = findViewById(R.id.tvVehicle);
        tvOfferPrice = findViewById(R.id.tvOfferPrice);
        tvPriceCompare = findViewById(R.id.tvPriceCompare);
        tvRoute = findViewById(R.id.tvRoute);
        tvDateTime = findViewById(R.id.tvDateTime);
        tvDistance = findViewById(R.id.tvDistance);
        rowDistance = findViewById(R.id.rowDistance);
        tvOptions = findViewById(R.id.tvOptions);
        btnAccept = findViewById(R.id.btnAccept);
        btnRefuse = findViewById(R.id.btnRefuse);
        pbNegotiation = findViewById(R.id.pbNegotiation);
    }

    // ------------------------------------------------------------------ Lecture en temps réel

    @Override
    protected void onStart() {
        super.onStart();
        started = true;
        if (acceptedRideId != null) {
            openTracking(acceptedRideId);
        } else if (!isDemo()) {
            requestListener = requestRef.addSnapshotListener((snapshot, error) -> {
                request = snapshot;
                onDataChanged(snapshot, error);
            });
            offerListener = requestRef.collection("offers").document(driverId).addSnapshotListener((snapshot, error) -> {
                offer = snapshot;
                onDataChanged(snapshot, error);
            });
        }
    }

    /** Les écouteurs sont retirés dans onStop (section 3 de la fiche). */
    @Override
    protected void onStop() {
        super.onStop();
        started = false;
        if (requestListener != null) requestListener.remove();
        if (offerListener != null) offerListener.remove();
    }

    private void onDataChanged(DocumentSnapshot changed, FirebaseFirestoreException error) {
        if (isFinishing()) return;
        if (error != null || changed == null || !changed.exists()) {
            Log.w(TAG, "Offre illisible", error);
            boolean offline = error == null && changed != null && changed.getMetadata().isFromCache();
            showMessage(offline ? R.string.negotiation_error_network : R.string.negotiation_error_unavailable);
            finish();
            return;
        }
        if (request == null || offer == null) return; // on attend les deux documents

        showOffer();
        updateButtons();
        if (!busy && !unavailableShown && !OfferDecision.isAvailable(request, offer)) {
            unavailableShown = true;
            showMessage(R.string.negotiation_error_unavailable);
        }
    }

    private void showOffer() {
        driverName = offer.getString("driverNom");
        vehicle = offer.getString("vehicule");
        offerPrice = number(offer, "prix");
        departure = request.getString("depart");
        destination = request.getString("destination");
        distanceKm = number(request, "distanceKm");

        String date = getString(R.string.vehicle_default_date);
        String time = getString(R.string.vehicle_default_time);
        Timestamp when = request.getTimestamp("dateHeure");
        if (when != null) {
            date = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(when.toDate());
            time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(when.toDate());
        }
        StringBuilder options = new StringBuilder();
        if (request.get("options") instanceof List) {
            for (Object option : (List<?>) request.get("options")) {
                if (options.length() > 0) options.append(", ");
                options.append(option);
            }
        }
        display(number(offer, "driverNote"), number(request, "prixPropose"), date, time, options.toString());
    }

    private static float number(DocumentSnapshot document, String field) {
        Double value = document.getDouble(field);
        return value == null ? 0f : value.floatValue();
    }

    /** La photo est enregistrée en Base64 dans le profil du chauffeur ; sinon l'icône reste affichée. */
    private void loadDriverPhoto() {
        FirebaseFirestore.getInstance().collection("users").document(driverId).get()
                .addOnSuccessListener(this, profile -> {
                    String photo = profile.getString("photo");
                    if (photo == null || photo.isEmpty()) return;
                    try {
                        byte[] bytes = Base64.decode(photo, Base64.DEFAULT);
                        Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                        if (bitmap == null) return;
                        ivDriverPhoto.setPadding(0, 0, 0, 0);
                        ivDriverPhoto.setImageBitmap(bitmap);
                    } catch (IllegalArgumentException e) {
                        Log.w(TAG, "Photo illisible", e);
                    }
                });
    }

    // ------------------------------------------------------------------ Affichage

    private void display(float rating, float passengerPrice, String date, String time, String options) {
        tvDriverName.setText(driverName);
        ratingDriver.setRating(rating);
        tvDriverRating.setText(getString(R.string.profile_rating_value, rating));
        tvVehicle.setText(vehicle);

        // Prix de l'offre comparé au prix du passager
        tvOfferPrice.setText(getString(R.string.price_format, VehicleChoiceActivity.formatPrice(offerPrice)));
        float difference = offerPrice - passengerPrice;
        if (difference > 0) {
            tvPriceCompare.setText(getString(R.string.negotiation_price_higher,
                    VehicleChoiceActivity.formatPrice(passengerPrice), VehicleChoiceActivity.formatPrice(difference)));
            tvPriceCompare.setTextColor(ContextCompat.getColor(this, R.color.accent));
        } else {
            tvPriceCompare.setText(getString(R.string.negotiation_price_equal,
                    VehicleChoiceActivity.formatPrice(passengerPrice)));
            tvPriceCompare.setTextColor(ContextCompat.getColor(this, R.color.success));
        }

        // Trajet
        tvRoute.setText(getString(R.string.vehicle_route_format, departure, destination));
        tvDateTime.setText(getString(R.string.negotiation_datetime_format, date, time));
        tvDistance.setText(getString(R.string.negotiation_distance_format,
                VehicleChoiceActivity.formatPrice(distanceKm)));
        rowDistance.setVisibility(distanceKm > 0 ? View.VISIBLE : View.GONE);
        tvOptions.setText(options == null || options.isEmpty() ? getString(R.string.offer_none_options) : options);
    }

    /** Progression pendant un chargement ; boutons actifs seulement si l'offre attend une réponse. */
    private void updateButtons() {
        boolean loaded = isDemo() || (request != null && offer != null);
        boolean waiting = busy || !loaded;
        pbNegotiation.setVisibility(waiting ? View.VISIBLE : View.GONE);
        btnAccept.setVisibility(waiting ? View.INVISIBLE : View.VISIBLE);
        btnRefuse.setVisibility(waiting ? View.INVISIBLE : View.VISIBLE);

        boolean available = isDemo() || (loaded && OfferDecision.isAvailable(request, offer));
        btnAccept.setEnabled(available);
        btnRefuse.setEnabled(available);
    }

    private void showMessage(@StringRes int message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    // ------------------------------------------------------------------ Actions

    /** Demande confirmation avant d'accepter l'offre. */
    private void showAcceptDialog() {
        // Valeur exacte de Firestore : si elle change pendant la confirmation, la transaction échoue
        Double exactPrice = isDemo() ? null : offer.getDouble("prix");
        double confirmedPrice = exactPrice == null ? offerPrice : exactPrice;
        new AlertDialog.Builder(this)
                .setTitle(R.string.negotiation_dialog_title)
                .setMessage(getString(R.string.negotiation_dialog_message,
                        driverName, VehicleChoiceActivity.formatPrice((float) confirmedPrice)))
                .setPositiveButton(R.string.negotiation_accept, (dialog, which) -> acceptOffer(confirmedPrice))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void acceptOffer(double confirmedPrice) {
        if (isDemo()) {
            openTracking(null);
            return;
        }
        if (busy) return;
        setBusy(true);
        OfferDecision.accept(requestId, driverId, confirmedPrice)
                .addOnSuccessListener(rideId -> {
                    acceptedRideId = rideId;
                    if (started) openTracking(rideId); // sinon : au retour, dans onStart
                })
                .addOnFailureListener(this::showDecisionError);
    }

    /** Refuse l'offre et revient à la liste des offres (DriverOffersActivity). */
    private void refuseOffer() {
        if (isDemo()) {
            closeRefused();
            return;
        }
        if (busy) return;
        setBusy(true);
        OfferDecision.refuse(requestId, driverId)
                .addOnSuccessListener(result -> closeRefused())
                .addOnFailureListener(this::showDecisionError);
    }

    private void closeRefused() {
        if (isDestroyed()) return;
        showMessage(R.string.negotiation_refused);
        finish();
    }

    private void showDecisionError(Exception e) {
        Log.w(TAG, "Réponse à l'offre impossible", e);
        if (isDestroyed()) return;
        setBusy(false);
        FirebaseFirestoreException.Code code = e instanceof FirebaseFirestoreException
                ? ((FirebaseFirestoreException) e).getCode() : null;
        boolean unavailable = code == FirebaseFirestoreException.Code.NOT_FOUND
                || code == FirebaseFirestoreException.Code.PERMISSION_DENIED;
        if (unavailable) unavailableShown = true;
        showMessage(unavailable ? R.string.negotiation_error_unavailable : R.string.negotiation_error_network);
    }

    private void setBusy(boolean isBusy) {
        busy = isBusy;
        updateButtons();
    }

    // ------------------------------------------------------------------ Navigation

    /** Ouvre le suivi en direct de la course créée. */
    private void openTracking(String rideId) {
        if (isDestroyed()) return;
        Toast.makeText(this, getString(R.string.negotiation_accepted, driverName), Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(this, LiveTrackingActivity.class);
        intent.putExtra(Constants.EXTRA_RIDE_ID, rideId);

        // PROVISOIRE : la fiche ne prévoit que rideId. LiveTrackingActivity lit encore ces données ;
        // à retirer quand elle lira la course dans Firestore.
        intent.putExtra(LiveTrackingActivity.EXTRA_OTHER_NAME, driverName);
        intent.putExtra(LiveTrackingActivity.EXTRA_FINAL_PRICE, offerPrice);
        intent.putExtra(LiveTrackingActivity.EXTRA_DESTINATION, destination);
        intent.putExtra(LiveTrackingActivity.EXTRA_DISTANCE_KM, distanceKm);
        intent.putExtra(Constants.EXTRA_USERNAME, getIntent().getStringExtra(Constants.EXTRA_USERNAME));
        intent.putExtra(Constants.EXTRA_ROLE, getIntent().getStringExtra(Constants.EXTRA_ROLE));
        startActivity(intent);
        finish(); // la course est confirmée : on ne revient pas à la négociation
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) { // flèche retour de la Toolbar
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ------------------------------------------------------------------ PROVISOIRE : offre fictive

    /** Vrai tant que DriverOffersActivity n'envoie pas requestId et driverId : rien n'est alors enregistré. */
    private boolean isDemo() {
        return requestId == null || driverId == null;
    }

    private void showDemoOffer() {
        Intent intent = getIntent();
        Ride ride = Ride.fromIntent(intent);
        driverName = intent.getStringExtra(EXTRA_DRIVER_NAME);
        vehicle = ride.vehicleType;
        offerPrice = intent.getFloatExtra(EXTRA_FINAL_PRICE, ride.proposedPrice);
        departure = ride.departure;
        destination = ride.destination;
        distanceKm = ride.distanceKm;
        display(intent.getFloatExtra(EXTRA_DRIVER_RATING, 0f), ride.proposedPrice, ride.date, ride.time, ride.options);
        updateButtons();
    }
}
