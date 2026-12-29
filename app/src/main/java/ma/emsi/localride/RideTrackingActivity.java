package ma.emsi.localride;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;
import android.provider.MediaStore;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

import org.json.JSONArray;
import org.json.JSONObject;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RideTrackingActivity extends AppCompatActivity {

    private static final int CAMERA_PERMISSION_REQUEST = 1002;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private MapView mapTracking;

    private String expectedQrToken;

    private final ActivityResultLauncher<ScanOptions> qrScannerLauncher = registerForActivityResult(
            new ScanContract(),
            result -> {
                if (result.getContents() != null) {
                    if (expectedQrToken != null && expectedQrToken.equals(result.getContents().trim())) {
                        String rideId = getIntent().getStringExtra("ride_id");
                        if (rideId != null) {
                            com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                    .collection("rides").document(rideId)
                                    .update("qrVerified", true);
                        }
                        Toast.makeText(this, "Driver verified! Enjoy your ride.", Toast.LENGTH_LONG).show();
                    } else {
                        new AlertDialog.Builder(this)
                                .setTitle("Invalid QR Code")
                                .setMessage("This QR code does not match your driver's ride token.")
                                .setPositiveButton("OK", null)
                                .show();
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Configuration.getInstance().load(getApplicationContext(),
                PreferenceManager.getDefaultSharedPreferences(getApplicationContext()));
        Configuration.getInstance().setUserAgentValue(getPackageName());

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_ride_tracking);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.ride_tracking_root), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        String rideId = getIntent().getStringExtra("ride_id");
        String driverName = getIntent().getStringExtra("driver_name");
        String pickup = getIntent().getStringExtra("pickup");
        double pickupLat = getIntent().getDoubleExtra("pickup_lat", 31.6340);
        double pickupLon = getIntent().getDoubleExtra("pickup_lon", -8.0100);
        String destination = getIntent().getStringExtra("destination");
        String vehicle = getIntent().getStringExtra("vehicle");
        int price = getIntent().getIntExtra("price", 25);
        expectedQrToken = "LOCALRIDE:" + (rideId != null ? rideId : "RIDE-101") + ":" + price;

        TextView tvTrackingStatus = findViewById(R.id.tvTrackingStatus);
        TextView tvDriverInfo = findViewById(R.id.tvDriverInfo);
        TextView tvRideDetails = findViewById(R.id.tvRideDetails);
        MaterialButton btnScanQr = findViewById(R.id.btnScanQr);
        MaterialButton btnCancelRide = findViewById(R.id.btnCancelRide);

        tvDriverInfo.setText((driverName != null ? driverName : "Driver") + " — " + price + " MAD");
        tvRideDetails.setText((vehicle != null ? vehicle : "Car") + " • " + pickup + " -> " + destination);

        mapTracking = findViewById(R.id.mapTracking);
        mapTracking.setTileSource(TileSourceFactory.MAPNIK);
        mapTracking.setMultiTouchControls(true);

        GeoPoint pickupPoint = new GeoPoint(pickupLat, pickupLon);
        // Driver starts in Massira, Marrakech
        GeoPoint driverStart = new GeoPoint(31.6378, -8.0465);
        GeoPoint midView = new GeoPoint((pickupLat + driverStart.getLatitude()) / 2.0,
                (pickupLon + driverStart.getLongitude()) / 2.0);

        mapTracking.getController().setZoom(13.5);
        mapTracking.getController().setCenter(midView);

        // Route line (track) between driver and passenger
        Polyline routeLine = new Polyline();
        routeLine.setPoints(Arrays.asList(driverStart, pickupPoint));
        routeLine.getOutlinePaint().setColor(Color.parseColor("#1E88E5"));
        routeLine.getOutlinePaint().setStrokeWidth(9f);
        mapTracking.getOverlays().add(routeLine);

        // Passenger human icon
        Marker passengerMarker = new Marker(mapTracking);
        passengerMarker.setPosition(pickupPoint);
        passengerMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        passengerMarker.setTitle("You (" + pickup + ")");
        passengerMarker.setIcon(ContextCompat.getDrawable(this, android.R.drawable.ic_menu_myplaces));
        mapTracking.getOverlays().add(passengerMarker);

        // Driver vehicle icon (Moto vs Car)
        Marker driverMarker = new Marker(mapTracking);
        driverMarker.setPosition(driverStart);
        driverMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        driverMarker.setTitle(driverName != null ? driverName : "Driver");
        int vehicleIcon = "Moto".equalsIgnoreCase(vehicle)
                ? android.R.drawable.ic_menu_send
                : android.R.drawable.ic_menu_directions;
        driverMarker.setIcon(ContextCompat.getDrawable(this, vehicleIcon));
        mapTracking.getOverlays().add(driverMarker);

        // Fetch real road route from OSRM and animate driver along it
        fetchDriverRoute(driverStart, pickupPoint, routeLine, driverMarker, tvTrackingStatus, btnScanQr);

        if (rideId != null) {
            com.google.firebase.firestore.FirebaseFirestore.getInstance()
                    .collection("rides").document(rideId)
                    .addSnapshotListener((doc, err) -> {
                        if (doc != null && "COMPLETED".equals(doc.getString("status")) && !isFinishing()) {
                            Toast.makeText(this, "Ride completed! Thank you for riding with LocalRide.", Toast.LENGTH_LONG).show();
                            Intent intent = new Intent(RideTrackingActivity.this, HomeActivity.class);
                            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(intent);
                            finish();
                        }
                    });
        }

        btnScanQr.setOnClickListener(v -> openCameraForQr());

        btnCancelRide.setOnClickListener(v ->
                new AlertDialog.Builder(this)
                        .setTitle("Cancel Ride")
                        .setMessage("Are you sure you want to cancel this ride?")
                        .setPositiveButton("Yes, Cancel", (d, w) -> {
                            Intent intent = new Intent(RideTrackingActivity.this, HomeActivity.class);
                            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(intent);
                            finish();
                        })
                        .setNegativeButton("No", null)
                        .show());
    }

    private void fetchDriverRoute(GeoPoint start, GeoPoint end, Polyline routeLine,
                                  Marker driverMarker, TextView tvStatus, MaterialButton btnScanQr) {
        executor.execute(() -> {
            List<GeoPoint> routePoints = new ArrayList<>();
            try {
                String urlStr = "https://router.project-osrm.org/route/v1/driving/"
                        + start.getLongitude() + "," + start.getLatitude() + ";"
                        + end.getLongitude() + "," + end.getLatitude()
                        + "?overview=full&geometries=geojson";
                HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
                conn.setRequestProperty("User-Agent", getPackageName());
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                reader.close();

                JSONObject json = new JSONObject(sb.toString());
                JSONArray routes = json.getJSONArray("routes");
                if (routes.length() > 0) {
                    JSONArray coords = routes.getJSONObject(0)
                            .getJSONObject("geometry")
                            .getJSONArray("coordinates");
                    for (int i = 0; i < coords.length(); i++) {
                        JSONArray pt = coords.getJSONArray(i);
                        routePoints.add(new GeoPoint(pt.getDouble(1), pt.getDouble(0)));
                    }
                }
            } catch (Exception ignored) {
            }

            if (routePoints.isEmpty()) {
                routePoints.add(start);
                routePoints.add(end);
            }

            handler.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                routeLine.setPoints(routePoints);
                mapTracking.getController().animateTo(end);
                mapTracking.invalidate();

                int midIdx = routePoints.size() / 2;
                handler.postDelayed(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    tvStatus.setText("Driver is 1 min away...");
                    driverMarker.setPosition(routePoints.get(midIdx));
                    routeLine.setPoints(routePoints.subList(midIdx, routePoints.size()));
                    mapTracking.invalidate();
                }, 3000);

                handler.postDelayed(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    tvStatus.setText("Driver has arrived at pickup!");
                    driverMarker.setPosition(end);
                    routeLine.setPoints(Arrays.asList(end, end));
                    btnScanQr.setVisibility(View.VISIBLE);
                    mapTracking.invalidate();
                }, 6000);
            });
        });
    }

    private void openCameraForQr() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA},
                    CAMERA_PERMISSION_REQUEST);
            return;
        }
        ScanOptions options = new ScanOptions();
        options.setPrompt("Scan your driver's QR code");
        options.setBeepEnabled(true);
        options.setOrientationLocked(true);
        qrScannerLauncher.launch(options);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_REQUEST && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            openCameraForQr();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapTracking != null) mapTracking.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapTracking != null) mapTracking.onPause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        executor.shutdownNow();
    }
}
