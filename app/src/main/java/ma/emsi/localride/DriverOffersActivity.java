/*
 * Projet : LocalRide
 * Fichier : DriverOffersActivity.java
 * Description : Liste fictive des offres et accès au détail de chaque chauffeur
 * Responsable(s) :
 * - Oussama OULINI
 */
package ma.emsi.localride;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ListView;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import java.util.List;
import java.util.Locale;

public class DriverOffersActivity extends AppCompatActivity {

    private Ride ride;
    private List<Offer> offers;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_driver_offers);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        ride = Ride.fromIntent(getIntent());
        offers = MockRideData.sampleOffers(ride);

        TextView route = findViewById(R.id.tvOfferRoute);
        route.setText(getString(R.string.offers_summary,
                ride.departure, ride.destination,
                VehicleChoiceActivity.formatPrice(ride.proposedPrice)));

        ListView listView = findViewById(R.id.lvDriverOffers);
        TextView emptyView = findViewById(R.id.tvOffersEmpty);
        listView.setEmptyView(emptyView);
        listView.setAdapter(new ArrayAdapter<Offer>(this, 0, offers) {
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
                ((TextView) row.findViewById(R.id.tvVehicle)).setText(offer.vehicleType);
                ((TextView) row.findViewById(R.id.tvOfferPrice)).setText(
                        getString(R.string.offers_price, VehicleChoiceActivity.formatPrice(offer.price)));
                ((android.widget.ImageView) row.findViewById(R.id.ivDriverPhoto))
                        .setImageResource(offer.photoRes);
                return row;
            }
        });
        listView.setOnItemClickListener((parent, view, position, id) ->
                openOffer(offers.get(position)));

        Button cancel = findViewById(R.id.btnCancelRequest);
        cancel.setOnClickListener(v -> showCancelDialog());
    }

    private void openOffer(Offer offer) {
        Intent intent = new Intent(this, NegotiationActivity.class);
        intent.putExtra(NegotiationActivity.EXTRA_DRIVER_NAME, offer.driverName);
        intent.putExtra(NegotiationActivity.EXTRA_DRIVER_RATING, offer.rating);
        intent.putExtra(NegotiationActivity.EXTRA_DRIVER_PHOTO, offer.photoRes);
        intent.putExtra(NegotiationActivity.EXTRA_FINAL_PRICE, offer.price);
        intent.putExtra(Constants.EXTRA_OFFER_PRICE, offer.price);
        ride.putExtras(intent);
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

    private void cancelRequest() {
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
