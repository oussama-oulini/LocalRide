/*
 * Projet : LocalRide
 * Fichier : DriverOffersActivity.java
 * Description : Offres des chauffeurs en temps réel, accès au détail et annulation de la demande
 * Responsable(s) :
 * - Oussama OULINI
 */
package ma.emsi.localride;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;

public class DriverOffersActivity extends AppCompatActivity {

    private static final String TAG = "DriverOffersActivity";

    private TextView tvRoute, tvEmpty;
    private Button btnCancel;
    private ArrayAdapter<Offer> adapter;

    // Firestore
    private String requestId;
    private DocumentReference requestRef;
    private ListenerRegistration requestListener, offersListener;

    private boolean started, cancelling;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_driver_offers);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        tvRoute = findViewById(R.id.tvOfferRoute);
        tvEmpty = findViewById(R.id.tvOffersEmpty);
        btnCancel = findViewById(R.id.btnCancelRequest);
        btnCancel.setOnClickListener(v -> showCancelDialog());
        initOfferList();

        requestId = getIntent().getStringExtra(Constants.EXTRA_REQUEST_ID);
        if (requestId == null || requestId.isEmpty()) {
            showMessage(R.string.offers_error_load);
            finish();
            return;
        }
        requestRef = FirebaseFirestore.getInstance().collection("rideRequests").document(requestId);
    }

    private void initOfferList() {
        ListView listView = findViewById(R.id.lvDriverOffers);
        tvEmpty.setText(R.string.offers_loading);
        listView.setEmptyView(tvEmpty);
        adapter = new ArrayAdapter<Offer>(this, 0, new ArrayList<>()) {
            @NonNull
            @Override
            public View getView(int position, View convertView, @NonNull ViewGroup parent) {
                View row = convertView != null ? convertView
                        : LayoutInflater.from(getContext())
                        .inflate(R.layout.item_driver_offer, parent, false);
                Offer offer = getItem(position);
                if (offer == null) return row;

                ((TextView) row.findViewById(R.id.tvDriverName)).setText(offer.driverName);
                ((RatingBar) row.findViewById(R.id.ratingDriver)).setRating(offer.rating);
                ((TextView) row.findViewById(R.id.tvVehicle)).setText(offer.vehicle);
                ((TextView) row.findViewById(R.id.tvOfferPrice)).setText(
                        getString(R.string.offers_price, VehicleChoiceActivity.formatPrice(offer.price)));
                return row;
            }
        };
        listView.setAdapter(adapter);
        listView.setOnItemClickListener((parent, view, position, id) -> {
            Offer offer = adapter.getItem(position);
            if (offer != null && !cancelling) openOffer(offer);
        });
    }

    // ------------------------------------------------------------------ Lecture en temps réel

    @Override
    protected void onStart() {
        super.onStart();
        started = true;
        requestListener = requestRef.addSnapshotListener(this::onRequestChanged);
        offersListener = requestRef.collection("offers").addSnapshotListener(this::onOffersChanged);
    }

    /** Les écouteurs sont retirés dans onStop (section 3 de la fiche). */
    @Override
    protected void onStop() {
        super.onStop();
        started = false;
        if (requestListener != null) requestListener.remove();
        if (offersListener != null) offersListener.remove();
    }

    private void onRequestChanged(DocumentSnapshot request, FirebaseFirestoreException error) {
        if (isFinishing()) return;
        if (error != null || request == null) {
            Log.w(TAG, "Demande illisible", error);
            showLoadError();
            return;
        }
        if (!request.exists()) {
            // Hors connexion, une demande absente du cache existe peut-être sur le serveur
            if (!request.getMetadata().isFromCache()) showLoadError();
            return;
        }

        String status = request.getString("statut");
        if ("annulee".equals(status)) {
            showMessage(R.string.offers_cancelled);
            openHome();
            return;
        }
        if ("acceptee".equals(status)) { // retour depuis le suivi : la demande est terminée
            openHome();
            return;
        }
        Double price = request.getDouble("prixPropose");
        tvRoute.setText(getString(R.string.offers_summary,
                request.getString("depart"), request.getString("destination"),
                VehicleChoiceActivity.formatPrice(price == null ? 0f : price.floatValue())));
    }

    private void onOffersChanged(QuerySnapshot documents, FirebaseFirestoreException error) {
        if (isFinishing()) return;
        if (error != null || documents == null) {
            Log.w(TAG, "Offres illisibles", error);
            showLoadError();
            return;
        }
        List<Offer> offers = new ArrayList<>();
        for (DocumentSnapshot document : documents) offers.add(Offer.fromDocument(document));
        tvEmpty.setText(R.string.offers_empty);
        adapter.setNotifyOnChange(false); // un seul rafraîchissement, après addAll
        adapter.clear();
        adapter.addAll(Offer.awaitingAnswer(offers));
        adapter.notifyDataSetChanged();
    }

    private void showLoadError() {
        adapter.clear();
        adapter.notifyDataSetChanged();
        tvEmpty.setText(R.string.offers_error_load);
    }

    private void showMessage(@StringRes int message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    // ------------------------------------------------------------------ Actions

    /** NegotiationActivity relit la demande et l'offre dans Firestore : les identifiants suffisent. */
    private void openOffer(Offer offer) {
        Intent intent = new Intent(this, NegotiationActivity.class);
        intent.putExtra(Constants.EXTRA_REQUEST_ID, requestId);
        intent.putExtra(Constants.EXTRA_DRIVER_ID, offer.driverId);
        putUserExtras(intent);
        startActivity(intent);
    }

    private void showCancelDialog() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.offers_cancel_title)
                .setMessage(R.string.offers_cancel_message)
                .setPositiveButton(R.string.offers_cancel, (dialog, which) -> cancelRequest())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    /** La transaction échoue sans Internet, ou si la demande a été acceptée entre-temps. */
    private void cancelRequest() {
        if (cancelling) return;
        setCancelling(true);
        FirebaseFirestore.getInstance().runTransaction(transaction -> {
            if (!"ouverte".equals(transaction.get(requestRef).getString("statut"))) {
                throw new FirebaseFirestoreException("Demande fermée", FirebaseFirestoreException.Code.NOT_FOUND);
            }
            transaction.update(requestRef, "statut", "annulee");
            return null;
        }).addOnSuccessListener(result -> {
            // Écran en arrière-plan ou déjà fermé par l'écouteur : rien à faire ici
            if (!started || isFinishing()) return;
            showMessage(R.string.offers_cancelled);
            openHome();
        }).addOnFailureListener(this::showCancelError);
    }

    private void showCancelError(Exception e) {
        Log.w(TAG, "Annulation impossible", e);
        if (isFinishing() || isDestroyed()) return;
        setCancelling(false);
        FirebaseFirestoreException.Code code = e instanceof FirebaseFirestoreException
                ? ((FirebaseFirestoreException) e).getCode() : null;
        boolean closed = code == FirebaseFirestoreException.Code.NOT_FOUND
                || code == FirebaseFirestoreException.Code.PERMISSION_DENIED;
        showMessage(closed ? R.string.offers_error_closed : R.string.negotiation_error_network);
    }

    private void setCancelling(boolean isCancelling) {
        cancelling = isCancelling;
        btnCancel.setEnabled(!isCancelling);
    }

    // ------------------------------------------------------------------ Navigation

    private void openHome() {
        Intent intent = new Intent(this, HomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        putUserExtras(intent);
        startActivity(intent);
        finish();
    }

    private void putUserExtras(Intent intent) {
        intent.putExtra(Constants.EXTRA_USERNAME, getIntent().getStringExtra(Constants.EXTRA_USERNAME));
        intent.putExtra(Constants.EXTRA_ROLE, getIntent().getStringExtra(Constants.EXTRA_ROLE));
        intent.putExtra(Constants.EXTRA_EMAIL, getIntent().getStringExtra(Constants.EXTRA_EMAIL));
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
