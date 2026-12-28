/*
 * Projet : LocalRide
 * Fichier : DriverLocation.java
 * Description : Position GPS réelle du chauffeur (LocationManager d'Android, sans service payant) et autorisation
 * Responsable(s) :
 * - Youness BOUSWIR
 */
package ma.emsi.localride;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationListenerCompat;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;

import com.google.firebase.firestore.GeoPoint;

/**
 * À créer dans onCreate, puis appeler enable() quand la course est ouverte.
 * Le GPS ne fonctionne que si l'écran est visible : il est coupé dans onStop.
 */
public class DriverLocation implements DefaultLifecycleObserver {

    public interface Listener {
        void onLocation(GeoPoint position);

        /** Autorisation refusée, GPS coupé ou pas encore de signal ; onLocation peut encore arriver ensuite. */
        void onUnavailable();
    }

    private static final String TAG = "DriverLocation";
    private static final long INTERVAL_MS = 5000;
    private static final float MIN_DISTANCE_M = 10f;     // immobile : aucune écriture Firestore inutile
    private static final long FIRST_FIX_TIMEOUT_MS = 15000;
    private static final long GPS_PRIORITY_MS = 20000;   // après une position GPS, le réseau (imprécis) est ignoré

    private final AppCompatActivity activity;
    private final Listener listener;
    private final LocationManager manager;
    private final ActivityResultLauncher<String[]> permissionLauncher;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable timeout;
    private final LocationListenerCompat updates = this::onLocationChanged;

    private boolean asked, enabled, running;
    private long lastGpsMs = -GPS_PRIORITY_MS;

    /** alreadyAsked : vrai si l'autorisation a été demandée avant une rotation de l'écran. */
    public DriverLocation(AppCompatActivity activity, boolean alreadyAsked, Listener listener) {
        this.activity = activity;
        this.asked = alreadyAsked;
        this.listener = listener;
        timeout = listener::onUnavailable;
        manager = (LocationManager) activity.getSystemService(Context.LOCATION_SERVICE);
        permissionLauncher = activity.registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                    if (enabled) startOrReport();
                });
        activity.getLifecycle().addObserver(this);
    }

    public boolean wasAsked() {
        return asked;
    }

    public void enable() {
        if (enabled) return;
        enabled = true;
        if (hasPermission() || asked) {
            startOrReport();
        } else {
            asked = true;
            permissionLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
        }
    }

    public void disable() {
        enabled = false;
        stop();
    }

    @Override
    public void onStart(@NonNull LifecycleOwner owner) {
        if (enabled && hasPermission()) startOrReport(); // l'autorisation a pu être donnée dans les réglages
    }

    @Override
    public void onStop(@NonNull LifecycleOwner owner) {
        stop();
    }

    private boolean isGranted(String permission) {
        return ContextCompat.checkSelfPermission(activity, permission) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasPermission() {
        return isGranted(Manifest.permission.ACCESS_FINE_LOCATION)
                || isGranted(Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    private void startOrReport() {
        if (running || !activity.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.STARTED)) return;
        boolean gps = isGranted(Manifest.permission.ACCESS_FINE_LOCATION) && request(LocationManager.GPS_PROVIDER);
        boolean network = hasPermission() && request(LocationManager.NETWORK_PROVIDER);
        running = gps || network;
        if (running) handler.postDelayed(timeout, FIRST_FIX_TIMEOUT_MS);
        else listener.onUnavailable();
    }

    /** Vrai si le fournisseur existe et est activé ; désactivé, il reste écouté au cas où il serait rallumé. */
    private boolean request(String provider) {
        if (!manager.getAllProviders().contains(provider)) return false;
        try {
            manager.requestLocationUpdates(provider, INTERVAL_MS, MIN_DISTANCE_M, updates, Looper.getMainLooper());
            return manager.isProviderEnabled(provider);
        } catch (SecurityException e) {
            Log.w(TAG, "Position refusée", e);
            return false;
        }
    }

    private void stop() {
        running = false;
        handler.removeCallbacks(timeout);
        manager.removeUpdates(updates);
    }

    private void onLocationChanged(Location location) {
        long now = SystemClock.elapsedRealtime();
        if (LocationManager.GPS_PROVIDER.equals(location.getProvider())) lastGpsMs = now;
        else if (now - lastGpsMs < GPS_PRIORITY_MS) return;
        handler.removeCallbacks(timeout);
        listener.onLocation(new GeoPoint(location.getLatitude(), location.getLongitude()));
    }
}
