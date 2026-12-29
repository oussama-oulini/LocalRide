package ma.emsi.localride;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.HashMap;
import java.util.Map;

public class DriverOfferDetailActivity extends AppCompatActivity {

    private int offerPrice;
    private FirebaseFirestore db;
    private ListenerRegistration rideListener;
    private String rideId;
    private String driverId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_driver_offer_detail);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.driver_offer_detail_root), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = FirebaseFirestore.getInstance();
        driverId = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getUid()
                : "driver_1";

        rideId = getIntent().getStringExtra("ride_id");
        String passenger = getIntent().getStringExtra("passenger");
        String pickup = getIntent().getStringExtra("pickup");
        String destination = getIntent().getStringExtra("destination");
        String vehicle = getIntent().getStringExtra("vehicle");
        double distanceKm = getIntent().getDoubleExtra("distance_km", 4.0);
        offerPrice = getIntent().getIntExtra("price", 20);

        TextView tvPassengerTitle = findViewById(R.id.tvPassengerTitle);
        TextView tvOfferRoute = findViewById(R.id.tvOfferRoute);
        TextView tvDriverOfferPrice = findViewById(R.id.tvDriverOfferPrice);

        tvPassengerTitle.setText("Request from " + passenger);
        tvOfferRoute.setText(vehicle + " • " + String.format("%.1f km", distanceKm)
                + "\nPickup: " + pickup + "\nDestination: " + destination);
        tvDriverOfferPrice.setText(offerPrice + " MAD");

        findViewById(R.id.btnDriverDecrease).setOnClickListener(v -> {
            if (offerPrice > 5) {
                offerPrice -= 2;
                tvDriverOfferPrice.setText(offerPrice + " MAD");
            }
        });

        findViewById(R.id.btnDriverIncrease).setOnClickListener(v -> {
            offerPrice += 2;
            tvDriverOfferPrice.setText(offerPrice + " MAD");
        });

        MaterialButton btnSendOffer = findViewById(R.id.btnSendOffer);
        LinearLayout llWaitingPassenger = findViewById(R.id.llWaitingPassenger);
        MaterialButton btnCancelOffer = findViewById(R.id.btnCancelOffer);

        btnSendOffer.setOnClickListener(v -> {
            if (rideId == null) return;
            btnSendOffer.setEnabled(false);
            findViewById(R.id.btnDriverDecrease).setEnabled(false);
            findViewById(R.id.btnDriverIncrease).setEnabled(false);
            llWaitingPassenger.setVisibility(View.VISIBLE);

            String driverEmail = FirebaseAuth.getInstance().getCurrentUser() != null
                    ? FirebaseAuth.getInstance().getCurrentUser().getEmail()
                    : "Driver";
            Map<String, Object> offer = new HashMap<>();
            offer.put("driverId", driverId);
            offer.put("driverName", driverEmail);
            offer.put("price", offerPrice);
            offer.put("createdAt", System.currentTimeMillis());

            db.collection("rides").document(rideId)
                    .collection("offers").document(driverId)
                    .set(offer)
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Failed to send offer: " + e.getMessage(), Toast.LENGTH_SHORT).show());

            rideListener = db.collection("rides").document(rideId)
                    .addSnapshotListener((doc, error) -> {
                        if (error != null || doc == null || !doc.exists() || isFinishing()) return;
                        String status = doc.getString("status");
                        String acceptedDriver = doc.getString("acceptedDriverId");
                        if ("ACCEPTED".equals(status) && driverId.equals(acceptedDriver)) {
                            Intent intent = new Intent(DriverOfferDetailActivity.this, DriverNavigationActivity.class);
                            intent.putExtra("ride_id", rideId);
                            intent.putExtra("passenger", passenger);
                            intent.putExtra("pickup", pickup);
                            intent.putExtra("destination", destination);
                            intent.putExtra("price", offerPrice);
                            startActivity(intent);
                            finish();
                        } else if ("CANCELLED".equals(status)) {
                            Toast.makeText(this, "Passenger cancelled the ride", Toast.LENGTH_SHORT).show();
                            finish();
                        }
                    });
        });

        btnCancelOffer.setOnClickListener(v -> {
            if (rideId != null) {
                db.collection("rides").document(rideId)
                        .collection("offers").document(driverId).delete();
            }
            finish();
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (rideListener != null) {
            rideListener.remove();
        }
    }
}
