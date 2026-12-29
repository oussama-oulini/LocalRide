package ma.emsi.localride;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.util.Arrays;

public class DriverNavigationActivity extends AppCompatActivity {

    private MapView mapDriverNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Configuration.getInstance().load(getApplicationContext(),
                PreferenceManager.getDefaultSharedPreferences(getApplicationContext()));
        Configuration.getInstance().setUserAgentValue(getPackageName());

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_driver_navigation);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.driver_nav_root), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        String rideId = getIntent().getStringExtra("ride_id");
        String passenger = getIntent().getStringExtra("passenger");
        String pickup = getIntent().getStringExtra("pickup");
        String destination = getIntent().getStringExtra("destination");
        int price = getIntent().getIntExtra("price", 20);
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        TextView tvNavDetails = findViewById(R.id.tvNavDetails);
        tvNavDetails.setText(passenger + " • " + price + " MAD\n" + pickup + " -> " + destination);

        mapDriverNav = findViewById(R.id.mapDriverNav);
        mapDriverNav.setTileSource(TileSourceFactory.MAPNIK);
        mapDriverNav.setMultiTouchControls(true);

        GeoPoint driverPoint = new GeoPoint(31.6378, -8.0465);
        GeoPoint pickupPoint = new GeoPoint(31.6340, -8.0100);

        mapDriverNav.getController().setZoom(13.5);
        mapDriverNav.getController().setCenter(pickupPoint);

        Polyline line = new Polyline();
        line.setPoints(Arrays.asList(driverPoint, pickupPoint));
        line.getOutlinePaint().setColor(Color.parseColor("#1E88E5"));
        line.getOutlinePaint().setStrokeWidth(8f);
        mapDriverNav.getOverlays().add(line);

        Marker passengerMarker = new Marker(mapDriverNav);
        passengerMarker.setPosition(pickupPoint);
        passengerMarker.setTitle("Passenger: " + passenger);
        mapDriverNav.getOverlays().add(passengerMarker);

        MaterialButton btnShowQr = findViewById(R.id.btnShowQr);
        String expectedToken = "LOCALRIDE:" + (rideId != null ? rideId : "RIDE-101") + ":" + price;
        btnShowQr.setOnClickListener(v -> {
            if (rideId != null) {
                db.collection("rides").document(rideId).update("status", "ARRIVED");
            }
            try {
                BarcodeEncoder encoder = new BarcodeEncoder();
                Bitmap qrBitmap = encoder.encodeBitmap(expectedToken, BarcodeFormat.QR_CODE, 600, 600);
                ImageView ivQr = new ImageView(this);
                ivQr.setImageBitmap(qrBitmap);
                ivQr.setPadding(32, 32, 32, 32);

                AlertDialog qrDialog = new AlertDialog.Builder(this)
                        .setTitle("Driver Verification QR")
                        .setMessage("Show this QR code to " + passenger)
                        .setView(ivQr)
                        .setPositiveButton("Done", null)
                        .show();

                if (rideId != null) {
                    db.collection("rides").document(rideId)
                            .addSnapshotListener((doc, err) -> {
                                if (doc != null && Boolean.TRUE.equals(doc.getBoolean("qrVerified"))
                                        && !isFinishing() && qrDialog.isShowing()) {
                                    qrDialog.dismiss();
                                    new AlertDialog.Builder(this)
                                            .setTitle("✅ Passenger Verified")
                                            .setMessage("This is the right passenger (" + passenger + "). You can start the ride!")
                                            .setPositiveButton("OK", null)
                                            .show();
                                }
                            });
                }
            } catch (Exception e) {
                Toast.makeText(this, "Could not generate QR code", Toast.LENGTH_SHORT).show();
            }
        });

        MaterialButton btnCompleteRide = findViewById(R.id.btnCompleteRide);
        btnCompleteRide.setOnClickListener(v -> {
            if (rideId != null) {
                db.collection("rides").document(rideId).update("status", "COMPLETED");
            }
            Toast.makeText(this, "Ride completed! Earned " + price + " MAD", Toast.LENGTH_LONG).show();
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapDriverNav != null) mapDriverNav.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapDriverNav != null) mapDriverNav.onPause();
    }
}
