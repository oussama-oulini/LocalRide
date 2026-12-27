/*
 * Projet : LocalRide
 * Fichier : RideRequestActivity.java
 * Description : Saisie du trajet et de l’horaire avec calcul de distance fictif
 * Responsable(s) :
 * - Oussama OULINI
 */
package ma.emsi.localride;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.util.Calendar;
import java.util.Locale;

public class RideRequestActivity extends AppCompatActivity {

    private static final String STATE_YEAR = "state_year";
    private static final String STATE_MONTH = "state_month";
    private static final String STATE_DAY = "state_day";
    private static final String STATE_HOUR = "state_hour";
    private static final String STATE_MINUTE = "state_minute";

    private Spinner spDestination, spPassengerCount;
    private TextView tvDistance;
    private Button btnDate, btnTime, btnSearchVehicle;
    private final Calendar departureDateTime = Calendar.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ride_request);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        spDestination = findViewById(R.id.spDestination);
        spPassengerCount = findViewById(R.id.spPassengerCount);
        tvDistance = findViewById(R.id.tvDistance);
        btnDate = findViewById(R.id.btnDate);
        btnTime = findViewById(R.id.btnTime);
        btnSearchVehicle = findViewById(R.id.btnSearchVehicle);

        if (savedInstanceState != null) {
            departureDateTime.set(
                    savedInstanceState.getInt(STATE_YEAR),
                    savedInstanceState.getInt(STATE_MONTH),
                    savedInstanceState.getInt(STATE_DAY),
                    savedInstanceState.getInt(STATE_HOUR),
                    savedInstanceState.getInt(STATE_MINUTE));
        }

        ArrayAdapter<String> destinations = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item,
                MockRideData.destinationsFrom(MockRideData.DEFAULT_DEPARTURE));
        destinations.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spDestination.setAdapter(destinations);

        ArrayAdapter<String> passengers = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item,
                new String[]{"1 passager", "2 passagers", "3 passagers", "4 passagers"});
        passengers.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spPassengerCount.setAdapter(passengers);

        btnDate.setText(formatDate());
        btnTime.setText(formatTime());
        spDestination.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                updateDistance();
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) {
                tvDistance.setText(R.string.request_error_destination);
            }
        });
        btnDate.setOnClickListener(v -> showDatePicker());
        btnTime.setOnClickListener(v -> showTimePicker());
        btnSearchVehicle.setOnClickListener(v -> searchVehicle());
        updateDistance();
    }

    private void updateDistance() {
        Object selected = spDestination.getSelectedItem();
        if (selected == null) return;
        float distance = MockRideData.distanceBetween(
                MockRideData.DEFAULT_DEPARTURE, selected.toString());
        tvDistance.setText(getString(R.string.request_distance_format,
                String.format(Locale.US, "%.1f", distance)));
    }

    private void showDatePicker() {
        new DatePickerDialog(this, (picker, year, month, day) -> {
            departureDateTime.set(Calendar.YEAR, year);
            departureDateTime.set(Calendar.MONTH, month);
            departureDateTime.set(Calendar.DAY_OF_MONTH, day);
            btnDate.setText(formatDate());
        }, departureDateTime.get(Calendar.YEAR), departureDateTime.get(Calendar.MONTH),
                departureDateTime.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void showTimePicker() {
        new TimePickerDialog(this, (picker, hour, minute) -> {
            departureDateTime.set(Calendar.HOUR_OF_DAY, hour);
            departureDateTime.set(Calendar.MINUTE, minute);
            btnTime.setText(formatTime());
        }, departureDateTime.get(Calendar.HOUR_OF_DAY), departureDateTime.get(Calendar.MINUTE),
                android.text.format.DateFormat.is24HourFormat(this)).show();
    }

    private String formatDate() {
        return String.format(Locale.getDefault(), "%02d/%02d/%04d",
                departureDateTime.get(Calendar.DAY_OF_MONTH),
                departureDateTime.get(Calendar.MONTH) + 1,
                departureDateTime.get(Calendar.YEAR));
    }

    private String formatTime() {
        return String.format(Locale.getDefault(), "%02d:%02d",
                departureDateTime.get(Calendar.HOUR_OF_DAY),
                departureDateTime.get(Calendar.MINUTE));
    }

    private void searchVehicle() {
        Object selectedDestination = spDestination.getSelectedItem();
        if (selectedDestination == null) {
            Toast.makeText(this, R.string.request_error_destination, Toast.LENGTH_SHORT).show();
            return;
        }
        String destination = selectedDestination.toString();
        float distanceKm = MockRideData.distanceBetween(MockRideData.DEFAULT_DEPARTURE, destination);
        int passengerCount = spPassengerCount.getSelectedItemPosition() + 1;
        Ride ride = new Ride(MockRideData.DEFAULT_DEPARTURE, destination, distanceKm, passengerCount,
                formatDate(), formatTime(), null, null, 0f);

        Intent intent = new Intent(this, VehicleChoiceActivity.class);
        ride.putExtras(intent);
        intent.putExtra(Constants.EXTRA_DEPARTURE_LAT, MockRideData.latitudeOf(ride.departure));
        intent.putExtra(Constants.EXTRA_DEPARTURE_LNG, MockRideData.longitudeOf(ride.departure));
        intent.putExtra(Constants.EXTRA_DESTINATION_LAT, MockRideData.latitudeOf(ride.destination));
        intent.putExtra(Constants.EXTRA_DESTINATION_LNG, MockRideData.longitudeOf(ride.destination));
        intent.putExtra(Constants.EXTRA_USERNAME, getIntent().getStringExtra(Constants.EXTRA_USERNAME));
        intent.putExtra(Constants.EXTRA_ROLE, getIntent().getStringExtra(Constants.EXTRA_ROLE));
        intent.putExtra(Constants.EXTRA_EMAIL, getIntent().getStringExtra(Constants.EXTRA_EMAIL));
        startActivity(intent);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_YEAR, departureDateTime.get(Calendar.YEAR));
        outState.putInt(STATE_MONTH, departureDateTime.get(Calendar.MONTH));
        outState.putInt(STATE_DAY, departureDateTime.get(Calendar.DAY_OF_MONTH));
        outState.putInt(STATE_HOUR, departureDateTime.get(Calendar.HOUR_OF_DAY));
        outState.putInt(STATE_MINUTE, departureDateTime.get(Calendar.MINUTE));
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
