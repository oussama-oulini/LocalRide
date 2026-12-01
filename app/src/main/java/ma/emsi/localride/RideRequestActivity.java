package ma.emsi.localride;

import android.os.Bundle;
import android.view.MenuItem;
import android.widget.ArrayAdapter;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

public class RideRequestActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ride_request);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        Spinner destination = findViewById(R.id.spDestination);
        ArrayAdapter<String> destinations = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item,
                new String[]{
                        "Jemaa el-Fna",
                        "Gare Marrakech",
                        "Menara Mall",
                        "Marrakech Medina",
                        "Aéroport Marrakech"
                });
        destinations.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        destination.setAdapter(destinations);

        Spinner passengerCount = findViewById(R.id.spPassengerCount);
        ArrayAdapter<String> passengers = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item,
                new String[]{"1 passager", "2 passagers", "3 passagers", "4 passagers"});
        passengers.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        passengerCount.setAdapter(passengers);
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
