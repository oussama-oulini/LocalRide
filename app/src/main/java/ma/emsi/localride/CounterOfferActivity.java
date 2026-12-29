/*
 * Projet : LocalRide
 * Fichier : CounterOfferActivity.java
 * Description : Détail d'une demande de passager et envoi d'une offre de prix par le chauffeur
 * Responsable(s) :
 * - Kharas Nouamane
 */
package ma.emsi.localride;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.lifecycle.ViewModelProvider;

import com.google.firebase.firestore.DocumentSnapshot;

import java.util.List;

public class CounterOfferActivity extends AppCompatActivity {

    private TextView tvRoute, tvVehicle, tvOptions, tvPassengerPrice, tvMinPrice;
    private RatingBar ratingPassenger;
    private EditText etOfferPrice;
    private Button btnPlus5, btnPlus10, btnPlus20, btnSendOffer;
    private ProgressBar pbSendOffer;

    private OfferSender sender;
    /** null : demande fictive de DriverRequestsActivity, rien n'est écrit dans Firestore. */
    private String requestId;

    /** Prix proposé par le passager : l'offre doit être égale ou supérieure. */
    private double passengerPrice;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_counter_offer);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        initViews();
        initListeners();

        sender = new ViewModelProvider(this).get(OfferSender.class);
        requestId = getIntent().getStringExtra(Constants.EXTRA_REQUEST_ID);
        if (requestId == null) {
            showDemoRequest();
        } else {
            sender.getRequest().observe(this, this::showRequest);
            sender.getState().observe(this, this::showState);
            sender.load(requestId);
        }
    }

    private void initViews() {
        tvRoute = findViewById(R.id.tvRoute);
        tvVehicle = findViewById(R.id.tvVehicle);
        tvOptions = findViewById(R.id.tvOptions);
        tvPassengerPrice = findViewById(R.id.tvPassengerPrice);
        tvMinPrice = findViewById(R.id.tvMinPrice);
        ratingPassenger = findViewById(R.id.ratingPassenger);
        etOfferPrice = findViewById(R.id.etOfferPrice);
        btnPlus5 = findViewById(R.id.btnPlus5);
        btnPlus10 = findViewById(R.id.btnPlus10);
        btnPlus20 = findViewById(R.id.btnPlus20);
        btnSendOffer = findViewById(R.id.btnSendOffer);
        pbSendOffer = findViewById(R.id.pbSendOffer);
    }

    /** Demande fictive : données reçues, avec valeurs par défaut pour tester l'écran seul. */
    private void showDemoRequest() {
        Intent intent = getIntent();
        String route = intent.getStringExtra(Constants.EXTRA_ROUTE);
        String vehicle = intent.getStringExtra(Constants.EXTRA_VEHICLE_TYPE);
        if (route == null) route = "Guéliz → Jemaa el-Fna";
        if (vehicle == null) vehicle = "Économique";
        display(route, vehicle, intent.getStringExtra(Constants.EXTRA_OPTIONS),
                intent.getFloatExtra(Constants.EXTRA_PASSENGER_PRICE, 45f),
                intent.getFloatExtra(Constants.EXTRA_PASSENGER_RATING, 4.6f));
    }

    /** Demande réelle lue dans rideRequests/{requestId}. */
    private void showRequest(DocumentSnapshot request) {
        String route = getString(R.string.vehicle_route_format,
                request.getString("depart"), request.getString("destination"));
        Object options = request.get("options");
        display(route, request.getString("typeVehicule"),
                options instanceof List ? TextUtils.join(", ", (List<?>) options) : null,
                number(request, "prixPropose"), (float) number(request, "passengerNote"));
        setBusy(sender.getState().getValue() == OfferSender.State.SENDING);
    }

    private static double number(DocumentSnapshot document, String field) {
        Double value = document.getDouble(field);
        return value == null ? 0 : value;
    }

    private void display(String route, String vehicle, String options, double price, float rating) {
        passengerPrice = price;
        tvRoute.setText(route);
        tvVehicle.setText(vehicle);
        tvOptions.setText(options == null || options.isEmpty() ? getString(R.string.offer_none_options) : options);
        tvPassengerPrice.setText(getString(R.string.price_format, OfferPrice.format(price)));
        tvMinPrice.setText(getString(R.string.offer_min_price, OfferPrice.format(price)));
        ratingPassenger.setRating(rating);

        if (etOfferPrice.length() == 0) showPrice(price); // après une rotation, la saisie est restaurée
    }

    private void showPrice(double price) {
        etOfferPrice.setText(OfferPrice.format(price));
        etOfferPrice.setSelection(etOfferPrice.length());
    }

    private void initListeners() {
        btnPlus5.setOnClickListener(v -> addToPrice(5));
        btnPlus10.setOnClickListener(v -> addToPrice(10));
        btnPlus20.setOnClickListener(v -> addToPrice(20));
        btnSendOffer.setOnClickListener(v -> sendOffer());
    }

    /** Ajoute un montant au prix saisi (ou au prix du passager si le champ est vide / invalide). */
    private void addToPrice(double amount) {
        Double current = OfferPrice.parse(etOfferPrice.getText().toString());
        showPrice((current != null ? current : passengerPrice) + amount);
        etOfferPrice.setError(null);
    }

    /** Valide le prix puis envoie l'offre. */
    private void sendOffer() {
        String text = etOfferPrice.getText().toString().trim();
        if (text.isEmpty()) {
            showPriceError(getString(R.string.offer_error_empty));
            return;
        }
        Double price = OfferPrice.parse(text);
        if (price == null) {
            showPriceError(getString(R.string.offer_error_invalid));
            return;
        }
        if (!OfferPrice.isAllowed(price, passengerPrice)) {
            showPriceError(getString(R.string.offer_error_low, OfferPrice.format(passengerPrice)));
            return;
        }

        if (requestId == null) finishDemo(price);
        else sender.send(price);
    }

    private void showPriceError(String message) {
        etOfferPrice.setError(message);
        etOfferPrice.requestFocus();
    }

    /** Demande fictive : DriverRequestsActivity simule l'acceptation à partir du prix reçu. */
    private void finishDemo(double price) {
        showSent(price);
        Intent intent = new Intent(this, DriverRequestsActivity.class);
        intent.putExtra(Constants.EXTRA_OFFER_PRICE, (float) price);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    // ------------------------------------------------------------------ Résultat de l'envoi

    private void showState(OfferSender.State state) {
        setBusy(state == OfferSender.State.SENDING || sender.getRequest().getValue() == null);
        switch (state) {
            case IDLE:
            case SENDING:
                return;
            case SENT: // sans EXTRA_OFFER_PRICE : c'est au passager d'accepter l'offre
                showSent(sender.getSentPrice());
                finish();
                return;
            case ERROR_LOAD:
                showMessage(R.string.offer_error_network);
                finish();
                return;
            case ERROR_CLOSED:
                showMessage(R.string.offer_error_closed);
                finish();
                return;
            case ERROR_PRICE:
                showPriceError(getString(R.string.offer_error_low, OfferPrice.format(passengerPrice)));
                break;
            case ERROR_REFUSED:
                showMessage(R.string.offer_error_refused);
                break;
            default:
                showMessage(R.string.offer_error_network);
                break;
        }
        sender.errorShown();
    }

    /** Affiche la progression et bloque la saisie pendant un appel à Firestore. */
    private void setBusy(boolean busy) {
        pbSendOffer.setVisibility(busy ? View.VISIBLE : View.GONE);
        btnSendOffer.setVisibility(busy ? View.INVISIBLE : View.VISIBLE);
        etOfferPrice.setEnabled(!busy);
        btnPlus5.setEnabled(!busy);
        btnPlus10.setEnabled(!busy);
        btnPlus20.setEnabled(!busy);
    }

    private void showSent(double price) {
        Toast.makeText(this, getString(R.string.offer_sent, OfferPrice.format(price)), Toast.LENGTH_LONG).show();
    }

    private void showMessage(@StringRes int message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) { // flèche retour de la Toolbar
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
