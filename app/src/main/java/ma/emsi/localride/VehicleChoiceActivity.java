/*
 * Projet : LocalRide
 * Fichier : VehicleChoiceActivity.java
 * Description : Choix du type de véhicule, des options et du prix proposé (SeekBar 70 % à 150 %)
 * Responsable(s) :
 * - Safouane NAIM
 */
package ma.emsi.localride;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ListView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class VehicleChoiceActivity extends AppCompatActivity {

    // Clés des données reçues de RideRequestActivity (et transmises à DriverOffersActivity)
    public static final String EXTRA_DEPARTURE = "departure";
    public static final String EXTRA_DESTINATION = "destination";
    public static final String EXTRA_DISTANCE_KM = "distanceKm";       // float
    public static final String EXTRA_PASSENGERS = "passengers";         // int
    public static final String EXTRA_DATE = "date";
    public static final String EXTRA_TIME = "time";
    public static final String EXTRA_REFERENCE_PRICE = "referencePrice"; // float

    // Barème des options (MAD)
    private static final float PRICE_AIR_CONDITIONING = 5f;
    private static final float PRICE_LUGGAGE = 5f;
    private static final float PRICE_CHILD_SEAT = 10f;
    private static final float PRICE_PETS = 10f;
    /** Supplément par passager au-delà du premier (MAD). */
    private static final float PRICE_EXTRA_PASSENGER = 3f;

    // SeekBar : progression 0..80 => 70 %..150 % du prix de référence
    private static final int MIN_PERCENT = 70;
    private static final int MAX_PERCENT = 150;

    private static final String STATE_SELECTED = "state_selected";
    private static final String STATE_PROGRESS = "state_progress";
    private static final String STATE_OPTIONS = "state_options";

    private ListView lvVehicles;
    private TextView tvRoute, tvTripDetails;
    private CheckBox cbAirConditioning, cbLuggage, cbChildSeat, cbPets;
    private SeekBar sbPrice;
    private TextView tvPercent, tvReferencePrice, tvProposedPrice, tvPriceHint;
    private Button btnPublish;

    private VehicleAdapter adapter;
    private final List<VehicleAdapter.VehicleItem> vehicles = new ArrayList<>();

    // Détails du trajet
    private String departure, destination, date, time;
    private float distanceKm;
    private int passengers;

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

        sbPrice.setMax(MAX_PERCENT - MIN_PERCENT);
        sbPrice.setProgress(100 - MIN_PERCENT);
    }

    /** Les 5 types de véhicule : nom, description, places, icône, prise en charge, prix/km, minimum. */
    private void initVehicleList() {
        String[] names = getResources().getStringArray(R.array.vehicle_types); // Moto, Économique, Confort, Taxi, Van
        vehicles.add(new VehicleAdapter.VehicleItem(names[0], getString(R.string.vehicle_desc_moto),
                1, R.drawable.ic_vehicle_moto, 4f, 2.5f, 10f));
        vehicles.add(new VehicleAdapter.VehicleItem(names[1], getString(R.string.vehicle_desc_eco),
                4, R.drawable.ic_vehicle_car, 7f, 3.5f, 15f));
        vehicles.add(new VehicleAdapter.VehicleItem(names[2], getString(R.string.vehicle_desc_comfort),
                4, R.drawable.ic_vehicle_car, 12f, 5f, 25f));
        vehicles.add(new VehicleAdapter.VehicleItem(names[3], getString(R.string.vehicle_desc_taxi),
                3, R.drawable.ic_vehicle_taxi, 7f, 4f, 12f));
        vehicles.add(new VehicleAdapter.VehicleItem(names[4], getString(R.string.vehicle_desc_van),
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

    private float optionsTotal() {
        float total = 0f;
        if (cbAirConditioning.isChecked()) total += PRICE_AIR_CONDITIONING;
        if (cbLuggage.isChecked()) total += PRICE_LUGGAGE;
        if (cbChildSeat.isChecked()) total += PRICE_CHILD_SEAT;
        if (cbPets.isChecked()) total += PRICE_PETS;
        return total;
    }

    /** Prix de référence = max(minimum, prise en charge + km × prix/km) + passagers + options. */
    private float computeReferencePrice(VehicleAdapter.VehicleItem item) {
        float trip = Math.max(item.minFare, item.baseFare + distanceKm * item.pricePerKm);
        float extraPassengers = (passengers - 1) * PRICE_EXTRA_PASSENGER;
        return Math.round(trip + extraPassengers + optionsTotal());
    }

    private int currentPercent() {
        return MIN_PERCENT + sbPrice.getProgress();
    }

    /** Recalcule tous les prix puis rafraîchit la liste et le résumé (appelé à chaque changement). */
    private void refreshPrices() {
        int percent = currentPercent();
        for (VehicleAdapter.VehicleItem item : vehicles) {
            item.referencePrice = computeReferencePrice(item);
        }
        adapter.setPricePercent(percent);
        adapter.notifyDataSetChanged();

        tvPercent.setText(getString(R.string.vehicle_percent_format, percent));

        VehicleAdapter.VehicleItem selected = getSelectedVehicle();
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

    private VehicleAdapter.VehicleItem getSelectedVehicle() {
        int position = adapter.getSelectedPosition();
        if (position < 0 || position >= vehicles.size() || !adapter.isEnabled(position)) return null;
        return vehicles.get(position);
    }

    private CheckBox[] optionCheckBoxes() {
        return new CheckBox[]{cbAirConditioning, cbLuggage, cbChildSeat, cbPets};
    }

    /** Options cochées séparées par des virgules (chaîne vide si aucune). */
    private String selectedOptions() {
        List<String> options = new ArrayList<>();
        for (CheckBox cb : optionCheckBoxes()) {
            if (cb.isChecked()) options.add(cb.getText().toString());
        }
        return TextUtils.join(", ", options);
    }

    // ------------------------------------------------------------------ Navigation

    /** Envoie la demande (trajet, véhicule, options, prix proposé) à DriverOffersActivity. */
    private void publishRequest() {
        VehicleAdapter.VehicleItem vehicle = getSelectedVehicle();
        if (vehicle == null) {
            Toast.makeText(this, R.string.vehicle_none_available, Toast.LENGTH_SHORT).show();
            return;
        }
        float proposedPrice = adapter.getProposedPrice(vehicle);

        Intent intent = new Intent(this, DriverOffersActivity.class);
        // Détails du trajet
        intent.putExtra(EXTRA_DEPARTURE, departure);
        intent.putExtra(EXTRA_DESTINATION, destination);
        intent.putExtra(EXTRA_DISTANCE_KM, distanceKm);
        intent.putExtra(EXTRA_PASSENGERS, passengers);
        intent.putExtra(EXTRA_DATE, date);
        intent.putExtra(EXTRA_TIME, time);
        intent.putExtra(Constants.EXTRA_ROUTE, getString(R.string.vehicle_route_format, departure, destination));
        // Véhicule, options et prix
        intent.putExtra(Constants.EXTRA_VEHICLE_TYPE, vehicle.name);
        intent.putExtra(Constants.EXTRA_OPTIONS, selectedOptions());
        intent.putExtra(Constants.EXTRA_PASSENGER_PRICE, proposedPrice);
        intent.putExtra(EXTRA_REFERENCE_PRICE, vehicle.referencePrice);
        // Utilisateur connecté (transmis tel quel)
        intent.putExtra(Constants.EXTRA_USERNAME, getIntent().getStringExtra(Constants.EXTRA_USERNAME));
        intent.putExtra(Constants.EXTRA_ROLE, getIntent().getStringExtra(Constants.EXTRA_ROLE));

        Toast.makeText(this, getString(R.string.vehicle_published, formatPrice(proposedPrice)),
                Toast.LENGTH_SHORT).show();
        startActivity(intent);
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
