/*
 * Projet : LocalRide
 * Fichier : VehicleVerification.java
 * Description : Vérification du véhicule : QR code affiché par le chauffeur, scanné par le passager (ZXing)
 * Responsable(s) :
 * - Safouane NAIM
 */
package ma.emsi.localride;

import android.graphics.Bitmap;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.android.Intents;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanIntentResult;
import com.journeyapps.barcodescanner.ScanOptions;

/**
 * Gère un bouton de l'écran de suivi. À créer dans onCreate :
 * new VehicleVerification(this, findViewById(R.id.btnVerifyVehicle), rideId, isDriver);
 * Le QR code contient l'identifiant de la course. Le résultat est le champ vehiculeVerifie de rides/{rideId}.
 */
public class VehicleVerification implements DefaultLifecycleObserver {

    private static final String TAG = "VehicleVerification";
    private static final int QR_SIZE_PX = 800;

    private final AppCompatActivity activity;
    private final Button button;
    private final String rideId;
    private final boolean isDriver;
    private final ActivityResultLauncher<ScanOptions> scanner;

    private DocumentReference rideRef;
    private ListenerRegistration listener;
    private AlertDialog qrDialog;

    public VehicleVerification(AppCompatActivity activity, Button button, String rideId, boolean isDriver) {
        this.activity = activity;
        this.button = button;
        this.rideId = rideId;
        this.isDriver = isDriver;
        scanner = activity.registerForActivityResult(new ScanContract(), this::onScanResult);

        if (rideId == null) { // course fictive : rien à vérifier
            button.setVisibility(View.GONE);
            return;
        }
        rideRef = FirebaseFirestore.getInstance().collection("rides").document(rideId);
        showState(false);
        button.setOnClickListener(v -> {
            if (isDriver) showQrCode();
            else openScanner();
        });
        activity.getLifecycle().addObserver(this);
    }

    // ------------------------------------------------------------------ État en temps réel

    @Override
    public void onStart(@NonNull LifecycleOwner owner) {
        listener = rideRef.addSnapshotListener((ride, error) -> {
            if (error != null || ride == null) {
                Log.w(TAG, "Course illisible", error);
                return;
            }
            showState(Boolean.TRUE.equals(ride.getBoolean("vehiculeVerifie")));
        });
    }

    @Override
    public void onStop(@NonNull LifecycleOwner owner) {
        if (listener != null) listener.remove();
    }

    @Override
    public void onDestroy(@NonNull LifecycleOwner owner) {
        if (qrDialog != null) qrDialog.dismiss();
    }

    private void showState(boolean verified) {
        button.setEnabled(!verified);
        if (verified) {
            button.setText(R.string.qr_verified);
            if (qrDialog != null) qrDialog.dismiss(); // le passager vient de scanner
        } else {
            button.setText(isDriver ? R.string.qr_show : R.string.qr_scan);
        }
    }

    // ------------------------------------------------------------------ Chauffeur

    private void showQrCode() {
        try {
            Bitmap qrCode = new BarcodeEncoder().encodeBitmap(rideId, BarcodeFormat.QR_CODE, QR_SIZE_PX, QR_SIZE_PX);
            ImageView image = new ImageView(activity);
            image.setId(R.id.ivQrCode);
            image.setAdjustViewBounds(true);
            image.setContentDescription(activity.getString(R.string.qr_show));
            image.setImageBitmap(qrCode);
            qrDialog = new AlertDialog.Builder(activity)
                    .setTitle(R.string.qr_dialog_title)
                    .setMessage(R.string.qr_dialog_message)
                    .setView(image)
                    .setPositiveButton(R.string.ok, null)
                    .show();
        } catch (WriterException e) {
            Log.w(TAG, "QR code impossible à créer", e);
            showMessage(R.string.qr_error_create);
        }
    }

    // ------------------------------------------------------------------ Passager

    /** ZXing demande lui-même l'autorisation d'utiliser la caméra. */
    private void openScanner() {
        scanner.launch(new ScanOptions()
                .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                .setPrompt(activity.getString(R.string.qr_prompt))
                .setBeepEnabled(false)
                .setOrientationLocked(false));
    }

    private void onScanResult(ScanIntentResult result) {
        if (result.getContents() != null) {
            checkScannedCode(result.getContents());
        } else if (result.getOriginalIntent() != null
                && result.getOriginalIntent().hasExtra(Intents.Scan.MISSING_CAMERA_PERMISSION)) {
            showMessage(R.string.qr_error_camera);
        } // sinon : le passager a fermé le scanner
    }

    /** Le code doit être celui de cette course ; une transaction échoue tout de suite sans Internet. */
    void checkScannedCode(String code) {
        if (!rideId.equals(code)) {
            showMessage(R.string.qr_error_wrong);
            return;
        }
        button.setEnabled(false);
        FirebaseFirestore.getInstance()
                .runTransaction(transaction -> transaction.update(rideRef, "vehiculeVerifie", true))
                .addOnSuccessListener(result -> showMessage(R.string.qr_success))
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Vérification non enregistrée", e);
                    button.setEnabled(true);
                    showMessage(R.string.qr_error_save);
                });
    }

    private void showMessage(@StringRes int message) {
        Toast.makeText(activity.getApplicationContext(), message, Toast.LENGTH_LONG).show();
    }
}
