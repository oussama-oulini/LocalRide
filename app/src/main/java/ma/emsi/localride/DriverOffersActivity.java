package ma.emsi.localride;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.HashMap;
import java.util.Map;

public class DriverOffersActivity extends AppCompatActivity {

    private LinearLayout llOffersContainer;
    private ProgressBar progressSearching;
    private TextView tvSearchingTitle;
    private FirebaseFirestore db;
    private ListenerRegistration offersListener;
    private String rideId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_driver_offers);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.driver_offers_root), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        db = FirebaseFirestore.getInstance();
        rideId = getIntent().getStringExtra("ride_id");
        String pickup = getIntent().getStringExtra("pickup");
        String destination = getIntent().getStringExtra("destination");
        String vehicle = getIntent().getStringExtra("vehicle");
        int price = getIntent().getIntExtra("price", 25);

        tvSearchingTitle = findViewById(R.id.tvSearchingTitle);
        TextView tvRouteSummary = findViewById(R.id.tvRouteSummary);
        progressSearching = findViewById(R.id.progressSearching);
        llOffersContainer = findViewById(R.id.llOffersContainer);
        MaterialButton btnCancelSearch = findViewById(R.id.btnCancelSearch);

        tvRouteSummary.setText(pickup + " -> " + destination + " | " + vehicle + " | Your offer: " + price + " MAD");

        btnCancelSearch.setOnClickListener(v -> {
            if (rideId != null) {
                db.collection("rides").document(rideId).update("status", "CANCELLED");
            }
            finish();
        });

        if (rideId != null) {
            offersListener = db.collection("rides").document(rideId)
                    .collection("offers")
                    .addSnapshotListener((snapshots, error) -> {
                        if (error != null || snapshots == null || isFinishing()) return;
                        llOffersContainer.removeAllViews();
                        if (snapshots.isEmpty()) {
                            tvSearchingTitle.setText("Waiting for driver offers...");
                            progressSearching.setVisibility(View.VISIBLE);
                            return;
                        }
                        for (DocumentSnapshot doc : snapshots.getDocuments()) {
                            String driverId = doc.getString("driverId");
                            String driverName = doc.getString("driverName");
                            Long offerPriceLong = doc.getLong("price");
                            int offerPrice = offerPriceLong != null ? offerPriceLong.intValue() : price;
                            addDriverOffer(driverId, driverName != null ? driverName : "Driver",
                                    vehicle + " • Live offer", offerPrice);
                        }
                    });
        }
    }

    private void addDriverOffer(String driverId, String driverName, String details, int offerPrice) {
        if (isFinishing() || isDestroyed()) return;
        tvSearchingTitle.setText("Driver Offers");
        progressSearching.setVisibility(View.GONE);

        MaterialCardView card = new MaterialCardView(this);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardParams.setMargins(0, 0, 0, 24);
        card.setLayoutParams(cardParams);

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(32, 24, 32, 24);

        TextView tvName = new TextView(this);
        tvName.setText(driverName + " — " + offerPrice + " MAD");
        tvName.setTextSize(17f);
        tvName.setTypeface(null, android.graphics.Typeface.BOLD);

        TextView tvDetails = new TextView(this);
        tvDetails.setText(details);
        tvDetails.setPadding(0, 6, 0, 16);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);

        MaterialButton btnAccept = new MaterialButton(this);
        btnAccept.setText("Accept");
        btnAccept.setOnClickListener(v -> {
            String qrToken = "LOCALRIDE:" + rideId + ":" + offerPrice;
            Map<String, Object> updates = new HashMap<>();
            updates.put("status", "ACCEPTED");
            updates.put("acceptedDriverId", driverId);
            updates.put("driverName", driverName);
            updates.put("agreedPrice", offerPrice);
            updates.put("qrToken", qrToken);

            db.collection("rides").document(rideId).update(updates)
                    .addOnSuccessListener(unused -> {
                        Intent intent = new Intent(DriverOffersActivity.this, RideTrackingActivity.class);
                        intent.putExtra("ride_id", rideId);
                        intent.putExtra("driver_name", driverName);
                        intent.putExtra("pickup", getIntent().getStringExtra("pickup"));
                        intent.putExtra("pickup_lat", getIntent().getDoubleExtra("pickup_lat", 31.6340));
                        intent.putExtra("pickup_lon", getIntent().getDoubleExtra("pickup_lon", -8.0100));
                        intent.putExtra("destination", getIntent().getStringExtra("destination"));
                        intent.putExtra("vehicle", getIntent().getStringExtra("vehicle"));
                        intent.putExtra("price", offerPrice);
                        startActivity(intent);
                        finish();
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Error accepting offer: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        });

        MaterialButton btnDecline = new MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle);
        btnDecline.setText("Decline");
        LinearLayout.LayoutParams declineParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        declineParams.setMarginStart(16);
        btnDecline.setLayoutParams(declineParams);
        btnDecline.setOnClickListener(v -> llOffersContainer.removeView(card));

        actions.addView(btnAccept);
        actions.addView(btnDecline);
        inner.addView(tvName);
        inner.addView(tvDetails);
        inner.addView(actions);
        card.addView(inner);
        llOffersContainer.addView(card);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (offersListener != null) {
            offersListener.remove();
        }
    }
}
