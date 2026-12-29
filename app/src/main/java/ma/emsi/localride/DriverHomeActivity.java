package ma.emsi.localride;

import android.content.Intent;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

public class DriverHomeActivity extends AppCompatActivity {

    private MapView mapDriverHome;
    private LinearLayout llRequestsContainer;
    private ListenerRegistration ridesListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Configuration.getInstance().load(getApplicationContext(),
                PreferenceManager.getDefaultSharedPreferences(getApplicationContext()));
        Configuration.getInstance().setUserAgentValue(getPackageName());

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_driver_home);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.driver_home_root), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        DrawerLayout drawerLayout = findViewById(R.id.drawer_layout_driver);
        findViewById(R.id.btnDriverMenu).setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));
        findViewById(R.id.navDriverCardHome).setOnClickListener(v -> drawerLayout.closeDrawers());
        findViewById(R.id.navDriverCardHistory).setOnClickListener(v -> {
            drawerLayout.closeDrawers();
            startActivity(new Intent(DriverHomeActivity.this, RideHistoryActivity.class));
        });
        findViewById(R.id.navDriverCardProfile).setOnClickListener(v -> {
            drawerLayout.closeDrawers();
            startActivity(new Intent(DriverHomeActivity.this, ProfileActivity.class));
        });
        findViewById(R.id.navDriverBtnSignOut).setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            startActivity(new Intent(DriverHomeActivity.this, MainActivity.class));
            finish();
        });

        mapDriverHome = findViewById(R.id.mapDriverHome);
        mapDriverHome.setTileSource(TileSourceFactory.MAPNIK);
        mapDriverHome.setMultiTouchControls(true);

        GeoPoint massira = new GeoPoint(31.6378, -8.0465);
        mapDriverHome.getController().setZoom(14.0);
        mapDriverHome.getController().setCenter(massira);

        Marker driverMarker = new Marker(mapDriverHome);
        driverMarker.setPosition(massira);
        driverMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        driverMarker.setTitle("Your Location (Driver)");
        mapDriverHome.getOverlays().add(driverMarker);

        llRequestsContainer = findViewById(R.id.llRequestsContainer);
        SwitchMaterial switchOnline = findViewById(R.id.switchOnline);
        TextView tvRequestsHeader = findViewById(R.id.tvRequestsHeader);

        switchOnline.setOnCheckedChangeListener((buttonView, isChecked) -> {
            switchOnline.setText(isChecked ? "Online" : "Offline");
            llRequestsContainer.setVisibility(isChecked ? View.VISIBLE : View.GONE);
            tvRequestsHeader.setText(isChecked ? "Nearby Ride Requests" : "You are Offline");
        });

        View svRequests = findViewById(R.id.svRequests);
        TextView tvToggleRequests = findViewById(R.id.tvToggleRequests);
        final boolean[] isExpanded = {false};
        findViewById(R.id.llRequestsHeader).setOnClickListener(v -> {
            isExpanded[0] = !isExpanded[0];
            android.view.ViewGroup.LayoutParams lp = svRequests.getLayoutParams();
            float density = getResources().getDisplayMetrics().density;
            lp.height = (int) ((isExpanded[0] ? 360 : 180) * density);
            svRequests.setLayoutParams(lp);
            tvToggleRequests.setText(isExpanded[0] ? "▼ Collapse" : "▲ Expand");
        });

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        String uid = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getUid()
                : "";

        if (!uid.isEmpty()) {
            db.collection("users").document(uid).get().addOnSuccessListener(userDoc -> {
                String driverVehicle = userDoc.getString("vehicleType");
                String driverCity = userDoc.getString("city");
                listenForRides(db, driverVehicle, driverCity);
            }).addOnFailureListener(e -> listenForRides(db, null, null));
        } else {
            listenForRides(db, null, null);
        }
    }

    private void listenForRides(FirebaseFirestore db, String driverVehicle, String driverCity) {
        ridesListener = db.collection("rides")
                .whereEqualTo("status", "SEARCHING")
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null || snapshots == null || isFinishing()) return;
                    llRequestsContainer.removeAllViews();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        String rideId = doc.getId();
                        String pickup = doc.getString("pickup");
                        String destination = doc.getString("destination");
                        String vehicle = doc.getString("vehicle");
                        Double dist = doc.getDouble("distanceKm");
                        Long priceLong = doc.getLong("price");

                        String effectiveDriverVehicle = (driverVehicle != null && !driverVehicle.isEmpty()) ? driverVehicle : "Car";
                        boolean isMotoRide = vehicle != null && vehicle.toLowerCase().contains("moto");
                        if ("Moto".equalsIgnoreCase(effectiveDriverVehicle) && !isMotoRide) continue;
                        if (!"Moto".equalsIgnoreCase(effectiveDriverVehicle) && isMotoRide) continue;
                        if (driverCity != null && !driverCity.isEmpty()) {
                            String p = pickup != null ? pickup.toLowerCase() : "";
                            String d = destination != null ? destination.toLowerCase() : "";
                            String c = driverCity.toLowerCase();
                            if (!p.contains(c) && !d.contains(c) && !p.contains("current") && !p.matches(".*\\d+\\.\\d+.*")) {
                                continue;
                            }
                        }

                        addRideRequest(
                                rideId,
                                "Passenger",
                                pickup != null ? pickup : "Pickup",
                                destination != null ? destination : "Destination",
                                vehicle != null ? vehicle : "Standard Car",
                                dist != null ? dist : 1.0,
                                priceLong != null ? priceLong.intValue() : 20
                        );
                    }
                });
    }

    private void addRideRequest(String rideId, String passenger, String pickup, String destination,
                                String vehicle, double distanceKm, int offeredPrice) {
        MaterialCardView card = new MaterialCardView(this);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 0, 16);
        card.setLayoutParams(params);

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);
        inner.setPadding(24, 20, 24, 20);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(passenger + " • " + offeredPrice + " MAD (" + String.format("%.1f km", distanceKm) + ")");
        tvTitle.setTextSize(16f);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);

        TextView tvRoute = new TextView(this);
        tvRoute.setText(vehicle + " | " + pickup + " -> " + destination);
        tvRoute.setPadding(0, 4, 0, 12);

        MaterialButton btnView = new MaterialButton(this);
        btnView.setText("View & Send Offer");
        btnView.setOnClickListener(v -> {
            Intent intent = new Intent(DriverHomeActivity.this, DriverOfferDetailActivity.class);
            intent.putExtra("ride_id", rideId);
            intent.putExtra("passenger", passenger);
            intent.putExtra("pickup", pickup);
            intent.putExtra("destination", destination);
            intent.putExtra("vehicle", vehicle);
            intent.putExtra("distance_km", distanceKm);
            intent.putExtra("price", offeredPrice);
            startActivity(intent);
        });

        inner.addView(tvTitle);
        inner.addView(tvRoute);
        inner.addView(btnView);
        card.addView(inner);
        llRequestsContainer.addView(card);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapDriverHome != null) mapDriverHome.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapDriverHome != null) mapDriverHome.onPause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (ridesListener != null) {
            ridesListener.remove();
        }
    }
}
