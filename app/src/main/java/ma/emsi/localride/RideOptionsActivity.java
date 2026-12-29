package ma.emsi.localride;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RideOptionsActivity extends AppCompatActivity {

    private int currentPrice;
    private String selectedVehicle = "Standard Car";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_ride_options);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.ride_options_root), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        TextInputEditText etPickup = findViewById(R.id.etPickup);
        TextInputEditText etDestination = findViewById(R.id.etDestination);
        TextView tvPrice = findViewById(R.id.tvPrice);
        MaterialCardView cardMoto = findViewById(R.id.cardMoto);
        MaterialCardView cardStandard = findViewById(R.id.cardStandard);
        MaterialCardView cardComfort = findViewById(R.id.cardComfort);
        TextView tvMotoPrice = findViewById(R.id.tvMotoPrice);
        TextView tvStandardPrice = findViewById(R.id.tvStandardPrice);
        TextView tvComfortPrice = findViewById(R.id.tvComfortPrice);

        String pickup = getIntent().getStringExtra("pickup");
        String destination = getIntent().getStringExtra("destination");
        double distanceKm = getIntent().getDoubleExtra("distance_km", 5.0);

        etPickup.setText(pickup != null ? pickup : "Current Location");
        etDestination.setText(destination != null ? destination : "");

        int motoPrice = Math.max(10, (int) Math.round(distanceKm * 2.5));
        int standardPrice = Math.max(15, (int) Math.round(distanceKm * 4.5));
        int comfortPrice = Math.max(25, (int) Math.round(distanceKm * 6.5));

        boolean isIntercity = distanceKm > 30.0;
        if (isIntercity) {
            cardMoto.setAlpha(0.5f);
            tvMotoPrice.setText(String.format("Not available for intercity rides (%.0f km)", distanceKm));
        } else {
            tvMotoPrice.setText(String.format("Suggested: %d MAD (%.1f km)", motoPrice, distanceKm));
        }
        tvStandardPrice.setText(String.format("Suggested: %d MAD (%.1f km)", standardPrice, distanceKm));
        tvComfortPrice.setText(String.format("Suggested: %d MAD (%.1f km)", comfortPrice, distanceKm));

        currentPrice = standardPrice;
        tvPrice.setText(currentPrice + " MAD");

        int selectedColor = ContextCompat.getColor(this, R.color.orange_primary);
        int defaultColor = ContextCompat.getColor(this, R.color.border);

        Runnable updateCardSelection = () -> {
            cardMoto.setStrokeColor("Moto".equals(selectedVehicle) ? selectedColor : defaultColor);
            cardMoto.setStrokeWidth("Moto".equals(selectedVehicle) ? 6 : 2);
            cardStandard.setStrokeColor("Standard Car".equals(selectedVehicle) ? selectedColor : defaultColor);
            cardStandard.setStrokeWidth("Standard Car".equals(selectedVehicle) ? 6 : 2);
            cardComfort.setStrokeColor("Comfort Car".equals(selectedVehicle) ? selectedColor : defaultColor);
            cardComfort.setStrokeWidth("Comfort Car".equals(selectedVehicle) ? 6 : 2);
        };

        cardMoto.setOnClickListener(v -> {
            if (isIntercity) {
                Toast.makeText(this, "Moto is not available for intercity rides (> 30 km)", Toast.LENGTH_SHORT).show();
                return;
            }
            selectedVehicle = "Moto";
            currentPrice = motoPrice;
            tvPrice.setText(currentPrice + " MAD");
            updateCardSelection.run();
        });

        cardStandard.setOnClickListener(v -> {
            selectedVehicle = "Standard Car";
            currentPrice = standardPrice;
            tvPrice.setText(currentPrice + " MAD");
            updateCardSelection.run();
        });

        cardComfort.setOnClickListener(v -> {
            selectedVehicle = "Comfort Car";
            currentPrice = comfortPrice;
            tvPrice.setText(currentPrice + " MAD");
            updateCardSelection.run();
        });

        MaterialButton btnDecrease = findViewById(R.id.btnDecreasePrice);
        MaterialButton btnIncrease = findViewById(R.id.btnIncreasePrice);
        MaterialButton btnFindDrivers = findViewById(R.id.btnFindDrivers);

        btnDecrease.setOnClickListener(v -> {
            if (currentPrice > 5) {
                currentPrice -= 2;
                tvPrice.setText(currentPrice + " MAD");
            }
        });

        btnIncrease.setOnClickListener(v -> {
            currentPrice += 2;
            tvPrice.setText(currentPrice + " MAD");
        });

        btnFindDrivers.setOnClickListener(v -> {
            String finalPickup = etPickup.getText() != null ? etPickup.getText().toString().trim() : "";
            String finalDest = etDestination.getText() != null ? etDestination.getText().toString().trim() : "";
            if (finalPickup.isEmpty() || finalDest.isEmpty()) {
                Toast.makeText(this, "Please enter both pickup and destination", Toast.LENGTH_SHORT).show();
                return;
            }

            btnFindDrivers.setEnabled(false);
            String uid = FirebaseAuth.getInstance().getCurrentUser() != null
                    ? FirebaseAuth.getInstance().getCurrentUser().getUid()
                    : "anonymous";
            double pickupLat = getIntent().getDoubleExtra("pickup_lat", 31.6340);
            double pickupLon = getIntent().getDoubleExtra("pickup_lon", -8.0100);
            double destLat = getIntent().getDoubleExtra("dest_lat", 31.6295);
            double destLon = getIntent().getDoubleExtra("dest_lon", -7.9811);

            Map<String, Object> ride = new HashMap<>();
            ride.put("passengerId", uid);
            ride.put("pickup", finalPickup);
            ride.put("pickupLat", pickupLat);
            ride.put("pickupLon", pickupLon);
            ride.put("destination", finalDest);
            ride.put("destLat", destLat);
            ride.put("destLon", destLon);
            ride.put("distanceKm", distanceKm);
            ride.put("vehicle", selectedVehicle);
            ride.put("price", currentPrice);
            ride.put("status", "SEARCHING");
            ride.put("createdAt", System.currentTimeMillis());

            FirebaseFirestore.getInstance().collection("rides")
                    .add(ride)
                    .addOnSuccessListener(docRef -> {
                        Intent intent = new Intent(RideOptionsActivity.this, DriverOffersActivity.class);
                        intent.putExtra("ride_id", docRef.getId());
                        intent.putExtra("pickup", finalPickup);
                        intent.putExtra("pickup_lat", pickupLat);
                        intent.putExtra("pickup_lon", pickupLon);
                        intent.putExtra("destination", finalDest);
                        intent.putExtra("vehicle", selectedVehicle);
                        intent.putExtra("price", currentPrice);
                        startActivity(intent);
                        btnFindDrivers.setEnabled(true);
                    })
                    .addOnFailureListener(e -> {
                        btnFindDrivers.setEnabled(true);
                        Toast.makeText(this, "Failed to create ride: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
        });
    }
}
