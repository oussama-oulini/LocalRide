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
import android.view.MenuItem;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.util.Locale;

public class CounterOfferActivity extends AppCompatActivity {

    private TextView tvRoute, tvVehicle, tvOptions, tvPassengerPrice, tvMinPrice;
    private RatingBar ratingPassenger;
    private EditText etOfferPrice;
    private Button btnPlus5, btnPlus10, btnPlus20, btnSendOffer;

    /** Prix proposé par le passager : l'offre doit être égale ou supérieure. */
    private float passengerPrice;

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
        showRequestDetails(savedInstanceState == null);
        initListeners();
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
    }

    /** Lit les données reçues (avec valeurs par défaut pour tester l'écran seul) et les affiche. */
    private void showRequestDetails(boolean prefillPrice) {
        Intent intent = getIntent();
        String route = intent.getStringExtra(Constants.EXTRA_ROUTE);
        String vehicle = intent.getStringExtra(Constants.EXTRA_VEHICLE_TYPE);
        String options = intent.getStringExtra(Constants.EXTRA_OPTIONS);
        passengerPrice = intent.getFloatExtra(Constants.EXTRA_PASSENGER_PRICE, 45f);
        float rating = intent.getFloatExtra(Constants.EXTRA_PASSENGER_RATING, 4.6f);

        if (route == null) route = "Guéliz → Jemaa el-Fna";
        if (vehicle == null) vehicle = "Économique";
        if (options == null || options.isEmpty()) options = getString(R.string.offer_none_options);

        tvRoute.setText(route);
        tvVehicle.setText(vehicle);
        tvOptions.setText(options);
        tvPassengerPrice.setText(getString(R.string.price_format, formatPrice(passengerPrice)));
        tvMinPrice.setText(getString(R.string.offer_min_price, formatPrice(passengerPrice)));
        ratingPassenger.setRating(rating);

        if (prefillPrice) { // on ne remplace pas la saisie après une rotation d'écran
            etOfferPrice.setText(formatPrice(passengerPrice));
            etOfferPrice.setSelection(etOfferPrice.getText().length());
        }
    }

    private void initListeners() {
        btnPlus5.setOnClickListener(v -> addToPrice(5f));
        btnPlus10.setOnClickListener(v -> addToPrice(10f));
        btnPlus20.setOnClickListener(v -> addToPrice(20f));
        btnSendOffer.setOnClickListener(v -> sendOffer());
    }

    /** Ajoute un montant au prix saisi (ou au prix du passager si le champ est vide / invalide). */
    private void addToPrice(float amount) {
        Float current = parsePrice(etOfferPrice.getText().toString());
        float base = (current != null) ? current : passengerPrice;
        etOfferPrice.setText(formatPrice(base + amount));
        etOfferPrice.setSelection(etOfferPrice.getText().length());
        etOfferPrice.setError(null);
    }

    /** Valide le prix, affiche une confirmation puis retourne à la liste des demandes. */
    private void sendOffer() {
        String text = etOfferPrice.getText().toString().trim();
        if (text.isEmpty()) {
            etOfferPrice.setError(getString(R.string.offer_error_empty));
            etOfferPrice.requestFocus();
            return;
        }
        Float price = parsePrice(text);
        if (price == null) {
            etOfferPrice.setError(getString(R.string.offer_error_invalid));
            etOfferPrice.requestFocus();
            return;
        }
        if (price < passengerPrice) {
            etOfferPrice.setError(getString(R.string.offer_error_low, formatPrice(passengerPrice)));
            etOfferPrice.requestFocus();
            return;
        }

        Toast.makeText(this, getString(R.string.offer_sent, formatPrice(price)), Toast.LENGTH_LONG).show();

        Intent intent = new Intent(this, DriverRequestsActivity.class);
        intent.putExtra(Constants.EXTRA_OFFER_PRICE, price);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    /** Convertit un texte en prix ; retourne null si le texte n'est pas un nombre positif. */
    private Float parsePrice(String text) {
        try {
            float value = Float.parseFloat(text.trim().replace(',', '.'));
            return value > 0 ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 45.0 -> "45" ; 45.5 -> "45.5" */
    private String formatPrice(float price) {
        if (price == Math.floor(price)) {
            return String.format(Locale.US, "%d", (int) price);
        }
        return String.format(Locale.US, "%.1f", price);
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
