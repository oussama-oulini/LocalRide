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
        NavigationView navView = findViewById(R.id.navViewDriver);
        findViewById(R.id.btnDriverMenu).setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));
        navView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_logout) {
                FirebaseAuth.getInstance().signOut();
                startActivity(new Intent(DriverHomeActivity.this, MainActivity.class));
                finish();
            } else if (id == R.id.nav_history) {
                Toast.makeText(this, "Driver Ride History coming soon", Toast.LENGTH_SHORT).show();
            } else if (id == R.id.nav_profile) {
                String email = FirebaseAuth.getInstance().getCurrentUser() != null
                        ? FirebaseAuth.getInstance().getCurrentUser().getEmail()
                        : "Driver";
                Toast.makeText(this, "Signed in as " + email, Toast.LENGTH_SHORT).show();
            }
            drawerLayout.closeDrawers();
            return true;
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

        FirebaseFirestore db = FirebaseFirestore.getInstance();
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
