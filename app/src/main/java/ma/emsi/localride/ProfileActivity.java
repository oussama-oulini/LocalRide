package ma.emsi.localride;

import android.os.Bundle;
import android.view.View;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class ProfileActivity extends AppCompatActivity {

    private String userRole = "ROLE_PASSENGER";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_profile);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.profile_root), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        TextView tvProfileRole = findViewById(R.id.tvProfileRole);
        TextInputEditText etName = findViewById(R.id.etProfileName);
        TextInputEditText etEmail = findViewById(R.id.etProfileEmail);
        TextInputEditText etPhone = findViewById(R.id.etProfilePhone);
        TextInputEditText etCity = findViewById(R.id.etProfileCity);
        TextInputEditText etCountry = findViewById(R.id.etProfileCountry);
        View llDriverVehicle = findViewById(R.id.llProfileDriverVehicle);
        RadioGroup rgVehicle = findViewById(R.id.rgProfileVehicle);
        RadioButton rbCar = findViewById(R.id.rbProfileCar);
        RadioButton rbMoto = findViewById(R.id.rbProfileMoto);
        MaterialButton btnSave = findViewById(R.id.btnSaveProfile);
        MaterialButton btnBack = findViewById(R.id.btnBackProfile);

        FirebaseAuth auth = FirebaseAuth.getInstance();
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        String uid = auth.getCurrentUser() != null ? auth.getCurrentUser().getUid() : "";

        if (!uid.isEmpty()) {
            db.collection("users").document(uid).get().addOnSuccessListener(doc -> {
                if (!doc.exists()) return;
                userRole = doc.getString("role") != null ? doc.getString("role") : "ROLE_PASSENGER";
                etName.setText(doc.getString("name"));
                etEmail.setText(doc.getString("email"));
                etPhone.setText(doc.getString("phone"));
                etCity.setText(doc.getString("city") != null ? doc.getString("city") : "Marrakech");
                etCountry.setText(doc.getString("country") != null ? doc.getString("country") : "Morocco");

                if ("ROLE_DRIVER".equals(userRole)) {
                    tvProfileRole.setText("Driver Profile");
                    llDriverVehicle.setVisibility(View.VISIBLE);
                    String vType = doc.getString("vehicleType");
                    if ("Moto".equalsIgnoreCase(vType)) {
                        rbMoto.setChecked(true);
                    } else {
                        rbCar.setChecked(true);
                    }
                } else {
                    tvProfileRole.setText("Passenger Profile");
                }
            });
        }

        btnSave.setOnClickListener(v -> {
            if (uid.isEmpty()) return;
            Map<String, Object> updates = new HashMap<>();
            updates.put("name", etName.getText() != null ? etName.getText().toString().trim() : "");
            updates.put("phone", etPhone.getText() != null ? etPhone.getText().toString().trim() : "");
            updates.put("city", etCity.getText() != null ? etCity.getText().toString().trim() : "Marrakech");
            updates.put("country", etCountry.getText() != null ? etCountry.getText().toString().trim() : "Morocco");

            if ("ROLE_DRIVER".equals(userRole)) {
                String vType = (rgVehicle.getCheckedRadioButtonId() == R.id.rbProfileMoto) ? "Moto" : "Car";
                updates.put("vehicleType", vType);
            }

            db.collection("users").document(uid).update(updates)
                    .addOnSuccessListener(unused -> {
                        Toast.makeText(this, "Profile updated!", Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Could not update profile.", Toast.LENGTH_SHORT).show());
        });

        btnBack.setOnClickListener(v -> finish());
    }
}
