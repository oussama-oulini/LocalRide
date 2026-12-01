package ma.emsi.localride;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.RatingBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

public class DriverOffersActivity extends AppCompatActivity {

    private static class DriverOffer {
        final String name;
        final float rating;
        final String vehicle;
        final String price;

        DriverOffer(String name, float rating, String vehicle, String price) {
            this.name = name;
            this.rating = rating;
            this.vehicle = vehicle;
            this.price = price;
        }
    }

    private final DriverOffer[] offers = {
            new DriverOffer("Youssef El Amrani", 4.8f, "Économique", "45 MAD"),
            new DriverOffer("Amine Benali", 4.6f, "Confort", "52 MAD"),
            new DriverOffer("Karim Mansouri", 4.9f, "Taxi", "48 MAD")
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_driver_offers);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        ListView listView = findViewById(R.id.lvDriverOffers);
        listView.setAdapter(new BaseAdapter() {
            @Override
            public int getCount() {
                return offers.length;
            }

            @Override
            public DriverOffer getItem(int position) {
                return offers[position];
            }

            @Override
            public long getItemId(int position) {
                return position;
            }

            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                if (convertView == null) {
                    convertView = LayoutInflater.from(parent.getContext())
                            .inflate(R.layout.item_driver_offer, parent, false);
                }

                DriverOffer offer = getItem(position);
                TextView name = convertView.findViewById(R.id.tvDriverName);
                RatingBar rating = convertView.findViewById(R.id.ratingDriver);
                TextView vehicle = convertView.findViewById(R.id.tvVehicle);
                TextView price = convertView.findViewById(R.id.tvOfferPrice);

                name.setText(offer.name);
                rating.setRating(offer.rating);
                vehicle.setText(offer.vehicle);
                price.setText(offer.price);
                return convertView;
            }
        });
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
