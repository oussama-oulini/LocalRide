package ma.emsi.localride;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Filter;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;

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
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HomeActivity extends AppCompatActivity {

    private static final int LOCATION_PERMISSION_REQUEST = 1001;
    private MapView mapHome;
    private Marker userMarker;
    private Marker destMarker;
    private Polyline routeOverlay;

    private GeoPoint currentPoint = new GeoPoint(31.6340, -8.0100);
    private GeoPoint destPoint = null;
    private double routeDistanceKm = 0.0;
    private String currentAddress = "Current Location";

    private final ExecutorService executor = Executors.newFixedThreadPool(2);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;
    private ArrayAdapter<String> placeAdapter;
    private final List<GeoPoint> placePoints = new ArrayList<>();
    private boolean isSelectingPlace = false;
    private LocationManager locationManager;

    private final LocationListener locationListener = new LocationListener() {
        @Override
        public void onLocationChanged(@NonNull Location location) {
            currentPoint = new GeoPoint(location.getLatitude(), location.getLongitude());
            currentAddress = String.format("%.4f, %.4f", location.getLatitude(), location.getLongitude());
            if (userMarker != null && mapHome != null) {
                userMarker.setPosition(currentPoint);
                if (destPoint == null) {
                    mapHome.getController().animateTo(currentPoint);
                }
                mapHome.invalidate();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Configuration.getInstance().load(getApplicationContext(),
                PreferenceManager.getDefaultSharedPreferences(getApplicationContext()));
        Configuration.getInstance().setUserAgentValue(getPackageName());

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_home);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.home_root), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        DrawerLayout drawerLayout = findViewById(R.id.drawer_layout_home);
        MaterialToolbar toolbar = findViewById(R.id.toolbarHome);
        toolbar.setNavigationOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));
        findViewById(R.id.navCardHome).setOnClickListener(v -> drawerLayout.closeDrawers());
        findViewById(R.id.navCardHistory).setOnClickListener(v -> {
            drawerLayout.closeDrawers();
            startActivity(new Intent(HomeActivity.this, RideHistoryActivity.class));
        });
        findViewById(R.id.navCardProfile).setOnClickListener(v -> {
            drawerLayout.closeDrawers();
            startActivity(new Intent(HomeActivity.this, ProfileActivity.class));
        });
        findViewById(R.id.navBtnSignOut).setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            startActivity(new Intent(HomeActivity.this, MainActivity.class));
            finish();
        });

        mapHome = findViewById(R.id.mapHome);
        mapHome.setTileSource(TileSourceFactory.MAPNIK);
        mapHome.setMultiTouchControls(true);
        mapHome.getController().setZoom(15.0);
        mapHome.getController().setCenter(currentPoint);

        userMarker = new Marker(mapHome);
        userMarker.setPosition(currentPoint);
        userMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        userMarker.setTitle("Your Current Location");
        mapHome.getOverlays().add(userMarker);

        requestLocationUpdates();

        AutoCompleteTextView actvDestination = findViewById(R.id.actvDestination);
        placeAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_dropdown_item_1line, new ArrayList<>()) {
            @NonNull
            @Override
            public Filter getFilter() {
                return new Filter() {
                    @Override
                    protected FilterResults performFiltering(CharSequence constraint) {
                        FilterResults results = new FilterResults();
                        results.count = getCount();
                        return results;
                    }

                    @Override
                    protected void publishResults(CharSequence constraint, FilterResults results) {
                        notifyDataSetChanged();
                    }
                };
            }
        };
        actvDestination.setAdapter(placeAdapter);

        actvDestination.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < placePoints.size()) {
                isSelectingPlace = true;
                destPoint = placePoints.get(position);
                actvDestination.dismissDropDown();
                android.view.inputmethod.InputMethodManager imm =
                        (android.view.inputmethod.InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.hideSoftInputFromWindow(actvDestination.getWindowToken(), 0);
                }
                fetchRealRoadRoute(currentPoint, destPoint);
            }
        });

        actvDestination.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (isSelectingPlace) {
                    isSelectingPlace = false;
                    return;
                }
                if (searchRunnable != null) {
                    mainHandler.removeCallbacks(searchRunnable);
                }
                String query = s.toString().trim();
                if (query.length() < 2) {
                    destPoint = null;
                    return;
                }
                searchRunnable = () -> searchPlacesOnline(query, actvDestination);
                mainHandler.postDelayed(searchRunnable, 200);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        MaterialButton btnRequestRide = findViewById(R.id.btnRequestRide);
        btnRequestRide.setOnClickListener(v -> {
            String destination = actvDestination.getText().toString().trim();
            if (destination.isEmpty()) {
                Toast.makeText(this, "Please enter a destination", Toast.LENGTH_SHORT).show();
                return;
            }
            if (destPoint == null) {
                Toast.makeText(this, "Please select a place from the suggestions", Toast.LENGTH_SHORT).show();
                return;
            }

            Intent intent = new Intent(HomeActivity.this, RideOptionsActivity.class);
            intent.putExtra("pickup", currentAddress);
            intent.putExtra("pickup_lat", currentPoint.getLatitude());
            intent.putExtra("pickup_lon", currentPoint.getLongitude());
            intent.putExtra("destination", destination);
            intent.putExtra("dest_lat", destPoint.getLatitude());
            intent.putExtra("dest_lon", destPoint.getLongitude());
            intent.putExtra("distance_km", routeDistanceKm > 0 ? routeDistanceKm
                    : currentPoint.distanceToAsDouble(destPoint) / 1000.0);
            startActivity(intent);
        });
    }

    private void searchPlacesOnline(String query, AutoCompleteTextView actv) {
        executor.execute(() -> {
            List<String> names = new ArrayList<>();
            List<GeoPoint> points = new ArrayList<>();
            try {
                String encoded = URLEncoder.encode(query, "UTF-8");
                double lon = currentPoint.getLongitude();
                double lat = currentPoint.getLatitude();
                URL url = new URL("https://photon.komoot.io/api/?q=" + encoded
                        + "&lat=" + lat + "&lon=" + lon + "&limit=6");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestProperty("User-Agent", getPackageName());
                conn.setConnectTimeout(4000);
                conn.setReadTimeout(4000);

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                reader.close();

                JSONObject root = new JSONObject(sb.toString());
                JSONArray features = root.getJSONArray("features");
                for (int i = 0; i < features.length(); i++) {
                    JSONObject feature = features.getJSONObject(i);
                    JSONObject props = feature.getJSONObject("properties");
                    JSONArray coords = feature.getJSONObject("geometry").getJSONArray("coordinates");

                    String name = props.optString("name", "");
                    String city = props.optString("city", props.optString("state", ""));
                    String country = props.optString("country", "");
                    StringBuilder label = new StringBuilder();
                    if (!name.isEmpty()) label.append(name);
                    if (!city.isEmpty()) {
                        if (label.length() > 0) label.append(", ");
                        label.append(city);
                    }
                    if (!country.isEmpty()) {
                        if (label.length() > 0) label.append(", ");
                        label.append(country);
                    }
                    if (label.length() > 0) {
                        names.add(label.toString());
                        points.add(new GeoPoint(coords.getDouble(1), coords.getDouble(0)));
                    }
                }
            } catch (Exception ignored) {
            }

            mainHandler.post(() -> {
                if (!names.isEmpty() && !isFinishing()) {
                    placePoints.clear();
                    placePoints.addAll(points);
                    placeAdapter.clear();
                    placeAdapter.addAll(names);
                    placeAdapter.notifyDataSetChanged();
                    actv.showDropDown();
                }
            });
        });
    }

    private void fetchRealRoadRoute(GeoPoint start, GeoPoint end) {
        executor.execute(() -> {
            List<GeoPoint> routePoints = new ArrayList<>();
            double distKm = start.distanceToAsDouble(end) / 1000.0;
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
                    JSONObject route = routes.getJSONObject(0);
                    distKm = route.getDouble("distance") / 1000.0;
                    JSONArray coords = route.getJSONObject("geometry").getJSONArray("coordinates");
                    for (int i = 0; i < coords.length(); i++) {
                        JSONArray pt = coords.getJSONArray(i);
                        routePoints.add(new GeoPoint(pt.getDouble(1), pt.getDouble(0)));
                    }
                }
            } catch (Exception ignored) {
                routePoints.add(start);
                routePoints.add(end);
            }

            final double finalDistKm = distKm;
            mainHandler.post(() -> {
                if (isFinishing()) return;
                routeDistanceKm = finalDistKm;

                if (destMarker != null) mapHome.getOverlays().remove(destMarker);
                if (routeOverlay != null) mapHome.getOverlays().remove(routeOverlay);

                routeOverlay = new Polyline();
                routeOverlay.setPoints(routePoints);
                routeOverlay.getOutlinePaint().setColor(Color.parseColor("#1E88E5"));
                routeOverlay.getOutlinePaint().setStrokeWidth(8f);
                mapHome.getOverlays().add(routeOverlay);

                destMarker = new Marker(mapHome);
                destMarker.setPosition(end);
                destMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
                destMarker.setTitle(String.format("Destination (%.1f km)", finalDistKm));
                mapHome.getOverlays().add(destMarker);

                android.widget.TextView tvDist = findViewById(R.id.tvDistanceInfo);
                if (tvDist != null) {
                    tvDist.setText(String.format("📍 Distance: %.1f km", finalDistKm));
                    tvDist.setVisibility(android.view.View.VISIBLE);
                }

                mapHome.getController().animateTo(end);
                mapHome.invalidate();
            });
        });
    }

    private void requestLocationUpdates() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    LOCATION_PERMISSION_REQUEST);
            return;
        }
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        if (locationManager != null) {
            Location lastKnown = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (lastKnown == null) {
                lastKnown = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            }
            if (lastKnown != null) {
                locationListener.onLocationChanged(lastKnown);
            }
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 3000, 5, locationListener);
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 3000, 5, locationListener);
            }
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            requestLocationUpdates();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapHome != null) mapHome.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapHome != null) mapHome.onPause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (locationManager != null) {
            locationManager.removeUpdates(locationListener);
        }
        executor.shutdownNow();
    }
}
