/*
 * Projet : LocalRide
 * Fichier : RideMapView.java
 * Description : Carte OpenStreetMap (osmdroid, gratuite et sans clé) : trajet, destination et position du chauffeur
 * Responsable(s) :
 * - Youness BOUSWIR
 */
package ma.emsi.localride;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.MotionEvent;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import com.google.firebase.firestore.GeoPoint;

import org.osmdroid.config.Configuration;
import org.osmdroid.config.IConfigurationProvider;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.views.CustomZoomButtonsController;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class RideMapView extends MapView {

    private static final org.osmdroid.util.GeoPoint MARRAKECH = new org.osmdroid.util.GeoPoint(31.6295, -8.0000);
    private static final double CITY_ZOOM = 13;
    private static final double CLOSEST_ZOOM = 16;
    private static final int BORDER_DP = 40;
    private static final double JUMP_M = 2000; // première position GPS périmée, puis la vraie

    private GeoPoint start, end;
    private Marker driverMarker; // null tant que la position est inconnue

    public RideMapView(Context context, AttributeSet attrs) {
        super(configure(context), attrs);
        setTileSource(TileSourceFactory.MAPNIK);
        setMultiTouchControls(true);
        getZoomController().setVisibility(CustomZoomButtonsController.Visibility.NEVER); // zoom avec les doigts
        getController().setZoom(CITY_ZOOM);
        getController().setCenter(MARRAKECH);
    }

    /** À faire avant de créer la carte : OpenStreetMap exige que l'application s'identifie. */
    private static Context configure(Context context) {
        IConfigurationProvider configuration = Configuration.getInstance();
        configuration.setUserAgentValue(context.getPackageName());
        File folder = new File(context.getCacheDir(), "osmdroid"); // aucun accès au stockage partagé
        configuration.setOsmdroidBasePath(folder);
        configuration.setOsmdroidTileCache(new File(folder, "tiles"));
        return context;
    }

    /** La carte est dans un ScrollView : pendant un geste sur la carte, la page ne défile pas. */
    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            getParent().requestDisallowInterceptTouchEvent(true);
        }
        return super.dispatchTouchEvent(event);
    }

    /** Affiche le trajet (ligne droite) une seule fois. */
    public void showRoute(GeoPoint start, GeoPoint end) {
        if (start.equals(this.start) && end.equals(this.end)) return;
        this.start = start;
        this.end = end;
        getOverlays().clear();

        Polyline line = new Polyline(this);
        line.addPoint(toMap(start));
        line.addPoint(toMap(end));
        line.getOutlinePaint().setColor(ContextCompat.getColor(getContext(), R.color.primary));
        line.setInfoWindow(null);
        getOverlays().add(line);
        getOverlays().add(marker(start, R.drawable.ic_map_start, R.string.map_start, Marker.ANCHOR_CENTER));
        getOverlays().add(marker(end, R.drawable.ic_map_destination, R.string.map_destination, Marker.ANCHOR_BOTTOM));
        if (driverMarker != null) getOverlays().add(driverMarker);
        fitAll();
    }

    /** Déplace le chauffeur ; la carte n'est recadrée qu'au début ou après un grand saut, pour ne pas gêner l'utilisateur. */
    public void showDriver(GeoPoint position) {
        if (position == null) return;
        if (driverMarker == null) {
            driverMarker = marker(position, R.drawable.ic_map_driver, R.string.map_driver, Marker.ANCHOR_CENTER);
            getOverlays().add(driverMarker);
            fitAll();
        } else {
            boolean jumped = driverMarker.getPosition().distanceToAsDouble(toMap(position)) > JUMP_M;
            driverMarker.setPosition(toMap(position));
            if (jumped) fitAll();
        }
        invalidate();
    }

    private Marker marker(GeoPoint position, @DrawableRes int icon, @StringRes int title, float verticalAnchor) {
        Drawable drawable = ContextCompat.getDrawable(getContext(), icon);
        Marker marker = new Marker(this);
        marker.setPosition(toMap(position));
        marker.setIcon(drawable);
        marker.setAnchor(Marker.ANCHOR_CENTER, verticalAnchor);
        marker.setTitle(getContext().getString(title));
        return marker;
    }

    /** Cadre le trajet et le chauffeur, une fois la taille de la carte connue. */
    private void fitAll() {
        List<org.osmdroid.util.GeoPoint> points = new ArrayList<>();
        if (start != null) points.add(toMap(start));
        if (end != null) points.add(toMap(end));
        if (driverMarker != null) points.add(driverMarker.getPosition());
        int border = Math.round(BORDER_DP * getResources().getDisplayMetrics().density);
        post(() -> {
            if (points.size() == 1) {
                getController().setZoom(CLOSEST_ZOOM);
                getController().setCenter(points.get(0));
            } else {
                zoomToBoundingBox(BoundingBox.fromGeoPoints(points), false, border, CLOSEST_ZOOM, null);
            }
        });
    }

    private static org.osmdroid.util.GeoPoint toMap(GeoPoint point) {
        return new org.osmdroid.util.GeoPoint(point.getLatitude(), point.getLongitude());
    }
}
