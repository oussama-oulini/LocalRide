package ma.emsi.localride;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class RideHistoryActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 48, 48, 48);
        setContentView(root);

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left + 48, systemBars.top + 48, systemBars.right + 48, systemBars.bottom + 48);
            return insets;
        });

        TextView tvTitle = new TextView(this);
        tvTitle.setText("Ride History");
        tvTitle.setTextSize(24f);
        tvTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTitle.setPadding(0, 0, 0, 32);
        root.addView(tvTitle);

        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        com.google.android.material.button.MaterialButton btnBack =
                new com.google.android.material.button.MaterialButton(this);
        btnBack.setText("Back");
        btnBack.setOnClickListener(v -> finish());
        root.addView(btnBack);

        String uid = FirebaseAuth.getInstance().getCurrentUser() != null
                ? FirebaseAuth.getInstance().getCurrentUser().getUid()
                : "";
        if (uid.isEmpty()) return;

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("users").document(uid).get().addOnSuccessListener(userDoc -> {
            String role = userDoc.getString("role");
            String field = "ROLE_DRIVER".equals(role) ? "acceptedDriverId" : "passengerId";

            db.collection("rides").whereEqualTo(field, uid).get()
                    .addOnSuccessListener(snapshots -> {
                        list.removeAllViews();
                        if (snapshots.isEmpty()) {
                            TextView empty = new TextView(this);
                            empty.setText("No rides yet.");
                            list.addView(empty);
                            return;
                        }
                        for (DocumentSnapshot doc : snapshots.getDocuments()) {
                            MaterialCardView card = new MaterialCardView(this);
                            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT,
                                    LinearLayout.LayoutParams.WRAP_CONTENT);
                            cp.setMargins(0, 0, 0, 24);
                            card.setLayoutParams(cp);
                            card.setRadius(24f);
                            card.setCardElevation(6f);

                            LinearLayout cardBody = new LinearLayout(this);
                            cardBody.setOrientation(LinearLayout.VERTICAL);
                            cardBody.setPadding(36, 28, 36, 28);

                            String pickup = doc.getString("pickup");
                            String dest = doc.getString("destination");
                            String vehicle = doc.getString("vehicle");
                            String status = doc.getString("status");
                            Long price = doc.getLong("agreedPrice") != null
                                    ? doc.getLong("agreedPrice")
                                    : doc.getLong("price");
                            String emoji = (vehicle != null && vehicle.toLowerCase().contains("moto")) ? "🏍️" : "🚗";

                            TextView tvHeader = new TextView(this);
                            tvHeader.setText(emoji + " " + (vehicle != null ? vehicle : "Ride") + "  •  " + (price != null ? price : 0) + " MAD");
                            tvHeader.setTextSize(17f);
                            tvHeader.setTypeface(null, android.graphics.Typeface.BOLD);
                            tvHeader.setTextColor(0xFF1F2937);

                            TextView tvRoute = new TextView(this);
                            tvRoute.setText("From: " + pickup + "\nTo: " + dest);
                            tvRoute.setTextSize(14f);
                            tvRoute.setPadding(0, 10, 0, 10);
                            tvRoute.setTextColor(0xFF4B5563);

                            TextView tvStatus = new TextView(this);
                            tvStatus.setText(status != null ? status : "UNKNOWN");
                            tvStatus.setTextSize(13f);
                            tvStatus.setTypeface(null, android.graphics.Typeface.BOLD);
                            tvStatus.setTextColor("COMPLETED".equals(status) ? 0xFF10B981 : 0xFFFF6B00);

                            cardBody.addView(tvHeader);
                            cardBody.addView(tvRoute);
                            cardBody.addView(tvStatus);
                            card.addView(cardBody);
                            list.addView(card);
                        }
                    });
        });
    }
}
