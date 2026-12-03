/*
 * Projet : LocalRide
 * Fichier : NegotiationActivity.java
 * Description : Détail de l'offre d'un chauffeur, acceptation (AlertDialog) ou refus par le passager
 * Responsable(s) :
 * - Safouane NAIM
 */
package ma.emsi.localride;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.RatingBar;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

public class NegotiationActivity extends AppCompatActivity {

    // Clés des données reçues de DriverOffersActivity (et transmises à LiveTrackingActivity)
    public static final String EXTRA_DRIVER_NAME = "driverName";
    public static final String EXTRA_DRIVER_RATING = "driverRating";   // float
    public static final String EXTRA_DRIVER_PHOTO = "driverPhoto";     // int (ressource drawable), optionnel
    public static final String EXTRA_VEHICLE_MODEL = "vehicleModel";   // optionnel (ex : "Dacia Logan grise")
    public static final String EXTRA_FINAL_PRICE = "finalPrice";       // float

    private ImageView ivDriverPhoto;
    private TextView tvDriverName, tvDriverRating, tvVehicle, tvOfferPrice, tvPriceCompare;
    private TextView tvRoute, tvDateTime, tvDistance, tvOptions;
    private TableRow rowDistance;
    private RatingBar ratingDriver;
    private Button btnAccept, btnRefuse;

    // Données de l'offre
    private String driverName, vehicle, departure, destination, route;
    private float offerPrice, passengerPrice, distanceKm;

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
        showOfferDetails();
        initListeners();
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
    }

    /** Lit les données reçues (avec valeurs par défaut pour tester l'écran seul) et les affiche. */
    private void showOfferDetails() {
        Intent intent = getIntent();
        driverName = intent.getStringExtra(EXTRA_DRIVER_NAME);
        float rating = intent.getFloatExtra(EXTRA_DRIVER_RATING, 4.7f);
        int photoRes = intent.getIntExtra(EXTRA_DRIVER_PHOTO, 0);
        vehicle = intent.getStringExtra(Constants.EXTRA_VEHICLE_TYPE);
        String model = intent.getStringExtra(EXTRA_VEHICLE_MODEL);
        passengerPrice = intent.getFloatExtra(Constants.EXTRA_PASSENGER_PRICE, 0f);
        offerPrice = intent.getFloatExtra(Constants.EXTRA_OFFER_PRICE, 0f);

        // Résumé du trajet
        departure = intent.getStringExtra(VehicleChoiceActivity.EXTRA_DEPARTURE);
        destination = intent.getStringExtra(VehicleChoiceActivity.EXTRA_DESTINATION);
        route = intent.getStringExtra(Constants.EXTRA_ROUTE);
        String date = intent.getStringExtra(VehicleChoiceActivity.EXTRA_DATE);
        String time = intent.getStringExtra(VehicleChoiceActivity.EXTRA_TIME);
        distanceKm = intent.getFloatExtra(VehicleChoiceActivity.EXTRA_DISTANCE_KM, 0f);
        String options = intent.getStringExtra(Constants.EXTRA_OPTIONS);

        if (driverName == null || driverName.isEmpty()) driverName = "Karim Benali";
        if (vehicle == null || vehicle.isEmpty()) vehicle = "Économique";
        if (destination == null || destination.isEmpty()) destination = "Jemaa el-Fna";
        if (departure == null || departure.isEmpty()) departure = "Guéliz";
        if (route == null || route.isEmpty()) {
            route = getString(R.string.vehicle_route_format, departure, destination);
        }
        if (date == null || date.isEmpty()) date = getString(R.string.vehicle_default_date);
        if (time == null || time.isEmpty()) time = getString(R.string.vehicle_default_time);
        if (options == null || options.isEmpty()) options = getString(R.string.offer_none_options);
        if (passengerPrice <= 0) passengerPrice = 45f;
        // Règle métier : l'offre du chauffeur est égale ou supérieure au prix proposé par le passager
        if (offerPrice < passengerPrice) offerPrice = passengerPrice;

        // Chauffeur
        ivDriverPhoto.setImageResource(photoRes != 0 ? photoRes : R.drawable.ic_person);
        tvDriverName.setText(driverName);
        ratingDriver.setRating(rating);
        tvDriverRating.setText(getString(R.string.profile_rating_value, rating));
        tvVehicle.setText(model == null || model.isEmpty()
                ? vehicle
                : getString(R.string.negotiation_vehicle_format, vehicle, model));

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
        tvRoute.setText(route);
        tvDateTime.setText(getString(R.string.negotiation_datetime_format, date, time));
        if (distanceKm > 0) {
            tvDistance.setText(getString(R.string.negotiation_distance_format,
                    VehicleChoiceActivity.formatPrice(distanceKm)));
        } else {
            rowDistance.setVisibility(View.GONE);
        }
        tvOptions.setText(options);
    }

    private void initListeners() {
        btnAccept.setOnClickListener(v -> showAcceptDialog());
        btnRefuse.setOnClickListener(v -> refuseOffer());
    }

    // ------------------------------------------------------------------ Actions

    /** Demande confirmation avant d'accepter l'offre. */
    private void showAcceptDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.negotiation_dialog_title)
                .setMessage(getString(R.string.negotiation_dialog_message,
                        driverName, VehicleChoiceActivity.formatPrice(offerPrice)))
                .setPositiveButton(R.string.negotiation_accept, (dialog, which) -> acceptOffer())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /** Ouvre le suivi en direct avec le chauffeur, le prix final et la destination. */
    private void acceptOffer() {
        Toast.makeText(this, getString(R.string.negotiation_accepted, driverName), Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(this, LiveTrackingActivity.class);
        intent.putExtra(LiveTrackingActivity.EXTRA_OTHER_NAME, driverName);
        intent.putExtra(EXTRA_FINAL_PRICE, offerPrice);
        intent.putExtra(VehicleChoiceActivity.EXTRA_DESTINATION, destination);
        intent.putExtra(VehicleChoiceActivity.EXTRA_DEPARTURE, departure);
        intent.putExtra(LiveTrackingActivity.EXTRA_DISTANCE_KM, distanceKm);
        intent.putExtra(Constants.EXTRA_VEHICLE_TYPE, vehicle);
        // Utilisateur connecté (transmis tel quel)
        intent.putExtra(Constants.EXTRA_USERNAME, getIntent().getStringExtra(Constants.EXTRA_USERNAME));
        intent.putExtra(Constants.EXTRA_ROLE, getIntent().getStringExtra(Constants.EXTRA_ROLE));
        intent.putExtra(Constants.EXTRA_EMAIL, getIntent().getStringExtra(Constants.EXTRA_EMAIL));
        startActivity(intent);
        finish(); // la course est confirmée : on ne revient pas à la négociation
    }

    /** Refuse l'offre et revient à la liste des offres (DriverOffersActivity). */
    private void refuseOffer() {
        Toast.makeText(this, R.string.negotiation_refused, Toast.LENGTH_SHORT).show();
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
