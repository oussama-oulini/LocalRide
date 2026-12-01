/*
 * Projet : LocalRide
 * Fichier : VehicleAdapter.java
 * Description : ArrayAdapter personnalisé de la liste des types de véhicule (VehicleChoiceActivity)
 * Responsable(s) :
 * - Safouane NAIM
 */
package ma.emsi.localride;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.util.List;

public class VehicleAdapter extends ArrayAdapter<VehicleAdapter.VehicleItem> {

    /** Un type de véhicule et son barème (prise en charge + prix au km). */
    public static class VehicleItem {
        public final String name;
        public final String description;
        public final int seats;
        @DrawableRes public final int iconRes;
        public final float baseFare;   // MAD
        public final float pricePerKm; // MAD / km
        public final float minFare;    // MAD

        /** Prix de référence calculé par VehicleChoiceActivity (distance, passagers, options). */
        public float referencePrice;

        public VehicleItem(String name, String description, int seats, @DrawableRes int iconRes,
                           float baseFare, float pricePerKm, float minFare) {
            this.name = name;
            this.description = description;
            this.seats = seats;
            this.iconRes = iconRes;
            this.baseFare = baseFare;
            this.pricePerKm = pricePerKm;
            this.minFare = minFare;
        }
    }

    /** Références des vues d'une ligne (évite les findViewById répétés). */
    private static class ViewHolder {
        ImageView ivIcon;
        TextView tvName, tvDescription, tvSeats, tvPrice, tvReference;
        RadioButton rbSelected;
    }

    private final LayoutInflater inflater;
    private int passengerCount = 1;
    private int pricePercent = 100;
    private int selectedPosition = -1;

    public VehicleAdapter(@NonNull Context context, @NonNull List<VehicleItem> vehicles) {
        super(context, 0, vehicles);
        inflater = LayoutInflater.from(context);
    }

    public void setPassengerCount(int passengerCount) {
        this.passengerCount = passengerCount;
    }

    public void setPricePercent(int pricePercent) {
        this.pricePercent = pricePercent;
    }

    public void setSelectedPosition(int selectedPosition) {
        this.selectedPosition = selectedPosition;
    }

    public int getSelectedPosition() {
        return selectedPosition;
    }

    /** Prix proposé = prix de référence × pourcentage choisi avec la SeekBar (arrondi au dirham). */
    public float getProposedPrice(VehicleItem item) {
        return Math.round(item.referencePrice * pricePercent / 100f);
    }

    // Un véhicule trop petit pour le nombre de passagers n'est pas sélectionnable
    @Override
    public boolean areAllItemsEnabled() {
        return false;
    }

    @Override
    public boolean isEnabled(int position) {
        VehicleItem item = getItem(position);
        return item != null && item.seats >= passengerCount;
    }

    @NonNull
    @Override
    public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_vehicle, parent, false);
            holder = new ViewHolder();
            holder.ivIcon = convertView.findViewById(R.id.ivVehicleIcon);
            holder.tvName = convertView.findViewById(R.id.tvVehicleName);
            holder.tvDescription = convertView.findViewById(R.id.tvVehicleDescription);
            holder.tvSeats = convertView.findViewById(R.id.tvVehicleSeats);
            holder.tvPrice = convertView.findViewById(R.id.tvVehiclePrice);
            holder.tvReference = convertView.findViewById(R.id.tvVehicleReference);
            holder.rbSelected = convertView.findViewById(R.id.rbVehicleSelected);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        VehicleItem item = getItem(position);
        if (item == null) return convertView;

        Context context = getContext();
        boolean enabled = isEnabled(position);
        boolean selected = enabled && position == selectedPosition;

        holder.ivIcon.setImageResource(item.iconRes);
        holder.tvName.setText(item.name);
        holder.tvDescription.setText(item.description);

        if (enabled) {
            holder.tvSeats.setText(context.getResources()
                    .getQuantityString(R.plurals.vehicle_seats, item.seats, item.seats));
            holder.tvSeats.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
            holder.tvPrice.setText(context.getString(R.string.price_format,
                    VehicleChoiceActivity.formatPrice(getProposedPrice(item))));
            holder.tvReference.setText(context.getString(R.string.vehicle_reference_short,
                    VehicleChoiceActivity.formatPrice(item.referencePrice)));
            holder.tvReference.setVisibility(View.VISIBLE);
        } else {
            holder.tvSeats.setText(context.getResources()
                    .getQuantityString(R.plurals.vehicle_too_small, item.seats, item.seats));
            holder.tvSeats.setTextColor(ContextCompat.getColor(context, R.color.error));
            holder.tvPrice.setText(R.string.vehicle_unavailable);
            holder.tvReference.setVisibility(View.GONE);
        }

        holder.rbSelected.setChecked(selected);
        holder.rbSelected.setEnabled(enabled);
        convertView.setBackgroundResource(selected ? R.drawable.shape_card_selected : R.drawable.shape_card);
        convertView.setAlpha(enabled ? 1f : 0.5f);

        return convertView;
    }
}
