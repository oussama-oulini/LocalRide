/*
 * Projet : LocalRide
 * Fichier : VehicleChoiceActivity.java
 * Description : Choix du véhicule, des options et du prix (SeekBar 70 % à 150 %), publication dans Firestore
 * Responsable(s) :
 * - Safouane NAIM
 */
package ma.emsi.localride;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.GeoPoint;
import com.google.firebase.firestore.Source;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class VehicleChoiceActivity extends AppCompatActivity {

    private static final String TAG = "VehicleChoiceActivity";

    // Clés des données reçues de RideRequestActivity (et transmises à DriverOffersActivity)
    public static final String EXTRA_DEPARTURE = Ride.EXTRA_DEPARTURE;
    public static final String EXTRA_DESTINATION = Ride.EXTRA_DESTINATION;
    public static final String EXTRA_DISTANCE_KM = Ride.EXTRA_DISTANCE_KM;
    public static final String EXTRA_PASSENGERS = Ride.EXTRA_PASSENGERS;
    public static final String EXTRA_DATE = Ride.EXTRA_DATE;
    public static final String EXTRA_TIME = Ride.EXTRA_TIME;

    private static final String STATE_SELECTED = "state_selected";
    private static final String STATE_PROGRESS = "state_progress";
    private static final String STATE_OPTIONS = "state_options";

    private ListView lvVehicles;
    private TextView tvRoute, tvTripDetails;
    private CheckBox cbAirConditioning, cbLuggage, cbChildSeat, cbPets;
    private SeekBar sbPrice;
    private TextView tvPercent, tvReferencePrice, tvProposedPrice, tvPriceHint;
    private Button btnPublish;
    private ProgressBar pbPublish;

    private VehicleAdapter adapter;
    private final List<Vehicle> vehicles = new ArrayList<>();

    // Détails du trajet
    private String departure, destination, date, time;
    private float distanceKm;
    private int passengers;
    private GeoPoint departurePoint, destinationPoint;

    // Publication
    private boolean publishing, started;
    private Intent pendingOffers; // demande publiée pendant que l'écran était en arrière-plan

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_vehicle_choice);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        readTripDetails();
        initViews();
        initVehicleList();
        showTripDetails();
        initListeners();

        int selected = defaultSelection();
        if (savedInstanceState != null) { // rotation de l'écran
            selected = savedInstanceState.getInt(STATE_SELECTED, selected);
            sbPrice.setProgress(savedInstanceState.getInt(STATE_PROGRESS, sbPrice.getProgress()));
            boolean[] options = savedInstanceState.getBooleanArray(STATE_OPTIONS);
            CheckBox[] boxes = optionCheckBoxes();
            if (options != null && options.length == boxes.length) {
                for (int i = 0; i < boxes.length; i++) boxes[i].setChecked(options[i]);
            }
        }
        adapter.setSelectedPosition(adapter.isEnabled(selected) ? selected : defaultSelection());
        refreshPrices();
    }

    /** Lit les données reçues (avec valeurs par défaut pour tester l'écran seul). */
    private void readTripDetails() {
        Intent intent = getIntent();
        departure = intent.getStringExtra(EXTRA_DEPARTURE);
        destination = intent.getStringExtra(EXTRA_DESTINATION);
        date = intent.getStringExtra(EXTRA_DATE);
        time = intent.getStringExtra(EXTRA_TIME);
        distanceKm = readFloatExtra(intent, EXTRA_DISTANCE_KM, 4.5f);
        passengers = Math.round(readFloatExtra(intent, EXTRA_PASSENGERS, 1f));

        if (departure == null || departure.isEmpty()) departure = "Guéliz";
        if (destination == null || destination.isEmpty()) destination = "Jemaa el-Fna";
        if (date == null || date.isEmpty()) date = getString(R.string.vehicle_default_date);
        if (time == null || time.isEmpty()) time = getString(R.string.vehicle_default_time);
        if (distanceKm <= 0) distanceKm = 4.5f;
        if (passengers < 1) passengers = 1;

        departurePoint = readPoint(intent, Constants.EXTRA_DEPARTURE_LAT, Constants.EXTRA_DEPARTURE_LNG, departure);
        destinationPoint = readPoint(intent, Constants.EXTRA_DESTINATION_LAT, Constants.EXTRA_DESTINATION_LNG, destination);
    }

    private static GeoPoint readPoint(Intent intent, String latKey, String lngKey, String place) {
        if (intent.hasExtra(latKey) && intent.hasExtra(lngKey)) {
            return new GeoPoint(intent.getDoubleExtra(latKey, 0), intent.getDoubleExtra(lngKey, 0));
        }
        return testPoint(place);
    }

    /** DONNÉES DE TEST (positions approximatives), tant que RideRequestActivity n'envoie pas les coordonnées. */
    private static GeoPoint testPoint(String place) {
        switch (place) {
            case "Jemaa el-Fna": return new GeoPoint(31.6258, -7.9891);
            case "Gare Marrakech": return new GeoPoint(31.6306, -8.0169);
            case "Menara Mall": return new GeoPoint(31.6050, -8.0100);
            case "Marrakech Medina": return new GeoPoint(31.6295, -7.9811);
            case "Aéroport Marrakech": return new GeoPoint(31.6069, -8.0363);
            default: return new GeoPoint(31.6340, -8.0100); // Guéliz
        }
    }

    /** Accepte un nombre envoyé en int, float, double ou String (selon l'écran appelant). */
    private static float readFloatExtra(Intent intent, String key, float defaultValue) {
        Bundle extras = intent.getExtras();
        if (extras == null || !extras.containsKey(key)) return defaultValue;
        Object value = extras.get(key);
        if (value instanceof Number) return ((Number) value).floatValue();
        if (value instanceof String) {
            try {
                return Float.parseFloat(((String) value).trim().replace(',', '.'));
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    private void initViews() {
        lvVehicles = findViewById(R.id.lvVehicles);
        btnPublish = findViewById(R.id.btnPublish);
        pbPublish = findViewById(R.id.pbPublish);

        // En-tête (résumé du trajet) et pied (options + prix) de la ListView
        LayoutInflater inflater = getLayoutInflater();
        View header = inflater.inflate(R.layout.header_vehicle_choice, lvVehicles, false);
        View footer = inflater.inflate(R.layout.footer_vehicle_choice, lvVehicles, false);
        lvVehicles.addHeaderView(header, null, false);
        lvVehicles.addFooterView(footer, null, false);

        tvRoute = header.findViewById(R.id.tvRoute);
        tvTripDetails = header.findViewById(R.id.tvTripDetails);

        cbAirConditioning = footer.findViewById(R.id.cbAirConditioning);
        cbLuggage = footer.findViewById(R.id.cbLuggage);
        cbChildSeat = footer.findViewById(R.id.cbChildSeat);
        cbPets = footer.findViewById(R.id.cbPets);
        sbPrice = footer.findViewById(R.id.sbPrice);
        tvPercent = footer.findViewById(R.id.tvPercent);
        tvReferencePrice = footer.findViewById(R.id.tvReferencePrice);
        tvProposedPrice = footer.findViewById(R.id.tvProposedPrice);
        tvPriceHint = footer.findViewById(R.id.tvPriceHint);

        // Progression 0..80 => 70 %..150 % du prix de référence
        sbPrice.setMax(PriceCalculator.MAX_PERCENT - PriceCalculator.MIN_PERCENT);
        sbPrice.setProgress(100 - PriceCalculator.MIN_PERCENT);
    }

    /** Les 5 types de véhicule : nom, description, places, icône, prise en charge, prix/km, minimum. */
    private void initVehicleList() {
        String[] names = getResources().getStringArray(R.array.vehicle_types); // Moto, Économique, Confort, Taxi, Van
        vehicles.add(new Vehicle(names[0], getString(R.string.vehicle_desc_moto),
                1, R.drawable.ic_vehicle_moto, 4f, 2.5f, 10f));
        vehicles.add(new Vehicle(names[1], getString(R.string.vehicle_desc_eco),
                4, R.drawable.ic_vehicle_car, 7f, 3.5f, 15f));
        vehicles.add(new Vehicle(names[2], getString(R.string.vehicle_desc_comfort),
                4, R.drawable.ic_vehicle_car, 12f, 5f, 25f));
        vehicles.add(new Vehicle(names[3], getString(R.string.vehicle_desc_taxi),
                3, R.drawable.ic_vehicle_taxi, 7f, 4f, 12f));
        vehicles.add(new Vehicle(names[4], getString(R.string.vehicle_desc_van),
                7, R.drawable.ic_vehicle_van, 15f, 6f, 35f));

        adapter = new VehicleAdapter(this, vehicles);
        adapter.setPassengerCount(passengers);
        lvVehicles.setAdapter(adapter);
    }

    private void showTripDetails() {
        tvRoute.setText(getString(R.string.vehicle_route_format, departure, destination));
        String passengersText = getResources().getQuantityString(R.plurals.vehicle_passengers, passengers, passengers);
        tvTripDetails.setText(getString(R.string.vehicle_trip_details,
                formatPrice(distanceKm), passengersText, date, time));
    }

    private void initListeners() {
        // Sélection d'un véhicule (les lignes désactivées ne sont pas cliquables)
        lvVehicles.setOnItemClickListener((parent, view, position, id) -> {
            int index = position - lvVehicles.getHeaderViewsCount();
            if (index < 0 || index >= vehicles.size() || !adapter.isEnabled(index)) return;
            adapter.setSelectedPosition(index);
            refreshPrices();
        });

        // Chaque option modifie le prix de référence
        CompoundButton.OnCheckedChangeListener optionListener = (button, isChecked) -> refreshPrices();
        cbAirConditioning.setOnCheckedChangeListener(optionListener);
        cbLuggage.setOnCheckedChangeListener(optionListener);
        cbChildSeat.setOnCheckedChangeListener(optionListener);
        cbPets.setOnCheckedChangeListener(optionListener);

        sbPrice.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                refreshPrices();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) { }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) { }
        });

        btnPublish.setOnClickListener(v -> publishRequest());
    }

    /** Économique si possible, sinon le premier véhicule assez grand. */
    private int defaultSelection() {
        if (adapter.isEnabled(1)) return 1;
        for (int i = 0; i < vehicles.size(); i++) {
            if (adapter.isEnabled(i)) return i;
        }
        return -1;
    }

    // ------------------------------------------------------------------ Calcul du prix

    private int optionsTotal() {
        int total = 0;
        if (cbAirConditioning.isChecked()) total += PriceCalculator.AIR_CONDITIONING;
        if (cbLuggage.isChecked()) total += PriceCalculator.LUGGAGE;
        if (cbChildSeat.isChecked()) total += PriceCalculator.CHILD_SEAT;
        if (cbPets.isChecked()) total += PriceCalculator.PETS;
        return total;
    }

    private int currentPercent() {
        return PriceCalculator.MIN_PERCENT + sbPrice.getProgress();
    }

    /** Recalcule tous les prix puis rafraîchit la liste et le résumé (appelé à chaque changement). */
    private void refreshPrices() {
        int percent = currentPercent();
        for (Vehicle item : vehicles) {
            item.referencePrice = PriceCalculator.referencePrice(item, distanceKm, passengers, optionsTotal());
        }
        adapter.setPricePercent(percent);
        adapter.notifyDataSetChanged();

        tvPercent.setText(getString(R.string.vehicle_percent_format, percent));

        Vehicle selected = getSelectedVehicle();
        if (selected == null) {
            tvReferencePrice.setText(R.string.vehicle_unavailable);
            tvProposedPrice.setText(R.string.vehicle_unavailable);
            tvPriceHint.setText(R.string.vehicle_none_available);
            btnPublish.setEnabled(false);
            return;
        }

        tvReferencePrice.setText(getString(R.string.price_format, formatPrice(selected.referencePrice)));
        tvProposedPrice.setText(getString(R.string.price_format, formatPrice(adapter.getProposedPrice(selected))));

        int hintRes, colorRes;
        if (percent < 90) {
            hintRes = R.string.vehicle_hint_low;
            colorRes = R.color.error;
        } else if (percent > 110) {
            hintRes = R.string.vehicle_hint_high;
            colorRes = R.color.success;
        } else {
            hintRes = R.string.vehicle_hint_fair;
            colorRes = R.color.text_secondary;
        }
        tvPriceHint.setText(hintRes);
        tvPriceHint.setTextColor(ContextCompat.getColor(this, colorRes));
        btnPublish.setEnabled(true);
    }

    private Vehicle getSelectedVehicle() {
        int position = adapter.getSelectedPosition();
        if (position < 0 || position >= vehicles.size() || !adapter.isEnabled(position)) return null;
        return vehicles.get(position);
    }

    private CheckBox[] optionCheckBoxes() {
        return new CheckBox[]{cbAirConditioning, cbLuggage, cbChildSeat, cbPets};
    }

    /** Noms des options cochées (liste vide si aucune). */
    private List<String> selectedOptions() {
        List<String> options = new ArrayList<>();
        for (CheckBox cb : optionCheckBoxes()) {
            if (cb.isChecked()) options.add(cb.getText().toString());
        }
        return options;
    }

    // ------------------------------------------------------------------ Publication dans Firestore

    /** Lit le profil du passager (nom et note), puis crée la demande dans rideRequests. */
    private void publishRequest() {
        if (publishing) return;
        Vehicle vehicle = getSelectedVehicle();
        if (vehicle == null) {
            Toast.makeText(this, R.string.vehicle_none_available, Toast.LENGTH_SHORT).show();
            return;
        }
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Toast.makeText(this, R.string.vehicle_error_refused, Toast.LENGTH_LONG).show();
            return;
        }

        // Le choix est figé maintenant : l'utilisateur peut encore toucher l'écran pendant l'envoi
        float referencePrice = vehicle.referencePrice;
        List<String> options = selectedOptions();
        Ride ride = new Ride(departure, destination, distanceKm, passengers, date, time,
                vehicle.name, TextUtils.join(", ", options), adapter.getProposedPrice(vehicle));

        setPublishing(true);
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        // Source.SERVER échoue sans Internet : sinon Firestore attendrait la connexion et publierait plus tard
        db.collection("users").document(user.getUid()).get(Source.SERVER)
                .onSuccessTask(profile -> db.collection("rideRequests")
                        .add(requestData(user.getUid(), profile, ride, options, referencePrice)))
                .addOnSuccessListener(document -> openOffers(offersIntent(document.getId(), ride)))
                .addOnFailureListener(this::showPublishError);
    }

    /** Champs de rideRequests/{requestId}, selon la section 5 de la fiche de conception. */
    private Map<String, Object> requestData(String uid, DocumentSnapshot profile, Ride ride,
                                            List<String> options, float referencePrice) {
        Map<String, Object> points = new HashMap<>();
        points.put("depart", departurePoint);
        points.put("destination", destinationPoint);

        Map<String, Object> data = new HashMap<>();
        data.put("passengerId", uid);
        data.put("passengerNom", profile.getString("prenom") + " " + profile.getString("nom"));
        data.put("passengerNote", profile.getDouble("note"));
        data.put("depart", ride.departure);
        data.put("destination", ride.destination);
        data.put("coordonnees", points);
        data.put("distanceKm", Math.round(ride.distanceKm * 100) / 100.0);
        data.put("nbPassagers", ride.passengers);
        data.put("dateHeure", departureTimestamp());
        data.put("typeVehicule", ride.vehicleType);
        data.put("options", options);
        data.put("prixReference", Math.round(referencePrice));
        data.put("prixPropose", Math.round(ride.proposedPrice));
        data.put("statut", "ouverte");
        return data;
    }

    /** « 27/12/2026 » + « 18:30 » => date Firestore ; maintenant si la date n'est pas fournie. */
    private Timestamp departureTimestamp() {
        try {
            Date parsed = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).parse(date + " " + time);
            if (parsed != null) return new Timestamp(parsed);
        } catch (ParseException e) {
            Log.w(TAG, "Date non fournie : départ immédiat");
        }
        return Timestamp.now();
    }

    private void showPublishError(Exception e) {
        Log.w(TAG, "Publication impossible", e);
        if (isDestroyed()) return;
        setPublishing(false);
        boolean refused = e instanceof FirebaseFirestoreException
                && ((FirebaseFirestoreException) e).getCode() == FirebaseFirestoreException.Code.PERMISSION_DENIED;
        Toast.makeText(this, refused ? R.string.vehicle_error_refused : R.string.vehicle_error_network,
                Toast.LENGTH_LONG).show();
    }

    private void setPublishing(boolean isPublishing) {
        publishing = isPublishing;
        btnPublish.setVisibility(isPublishing ? View.INVISIBLE : View.VISIBLE);
        pbPublish.setVisibility(isPublishing ? View.VISIBLE : View.GONE);
    }

    // ------------------------------------------------------------------ Navigation

    private Intent offersIntent(String requestId, Ride ride) {
        Intent intent = new Intent(this, DriverOffersActivity.class);
        intent.putExtra(Constants.EXTRA_REQUEST_ID, requestId);

        // PROVISOIRE : la fiche ne prévoit que requestId. DriverOffersActivity lit encore ces données
        // fictives ; à retirer quand elle lira la demande dans Firestore.
        ride.putExtras(intent);
        intent.putExtra(Constants.EXTRA_USERNAME, getIntent().getStringExtra(Constants.EXTRA_USERNAME));
        intent.putExtra(Constants.EXTRA_ROLE, getIntent().getStringExtra(Constants.EXTRA_ROLE));
        return intent;
    }

    /** Ouvre les offres, ou attend le retour de l'utilisateur si l'application est en arrière-plan. */
    private void openOffers(Intent intent) {
        if (isDestroyed()) return;
        if (!started) {
            pendingOffers = intent;
            return;
        }
        pendingOffers = null;
        setPublishing(false);
        Toast.makeText(this, getString(R.string.vehicle_published,
                formatPrice(intent.getFloatExtra(Constants.EXTRA_PASSENGER_PRICE, 0f))), Toast.LENGTH_SHORT).show();
        startActivity(intent);
    }

    @Override
    protected void onStart() {
        super.onStart();
        started = true;
        if (pendingOffers != null) openOffers(pendingOffers);
    }

    @Override
    protected void onStop() {
        super.onStop();
        started = false;
    }

    /** 45.0 -> "45" ; 4.5 -> "4.5" */
    static String formatPrice(float value) {
        if (value == Math.floor(value)) {
            return String.format(Locale.US, "%d", (int) value);
        }
        return String.format(Locale.US, "%.1f", value);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) { // flèche retour de la Toolbar
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_SELECTED, adapter.getSelectedPosition());
        outState.putInt(STATE_PROGRESS, sbPrice.getProgress());
        CheckBox[] boxes = optionCheckBoxes();
        boolean[] options = new boolean[boxes.length];
        for (int i = 0; i < boxes.length; i++) options[i] = boxes[i].isChecked();
        outState.putBooleanArray(STATE_OPTIONS, options);
    }
}
