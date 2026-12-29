package ma.emsi.localride;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.register_root), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        FirebaseAuth auth = FirebaseAuth.getInstance();
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        MaterialCardView cardPassenger = findViewById(R.id.cardSignupPassenger);
        MaterialCardView cardDriver = findViewById(R.id.cardSignupDriver);
        View llDriverExtra = findViewById(R.id.llDriverExtra);
        android.widget.RadioGroup rgDriverVehicle = findViewById(R.id.rgDriverVehicle);
        TextInputEditText etDriverCity = findViewById(R.id.etDriverCity);
        final boolean[] isDriverSelected = {false};
        int selectedColor = ContextCompat.getColor(this, R.color.orange_primary);
        int defaultColor = ContextCompat.getColor(this, R.color.border);

        cardPassenger.setOnClickListener(v -> {
            isDriverSelected[0] = false;
            llDriverExtra.setVisibility(View.GONE);
            cardPassenger.setStrokeColor(selectedColor);
            cardPassenger.setStrokeWidth(6);
            cardDriver.setStrokeColor(defaultColor);
            cardDriver.setStrokeWidth(2);
        });
        cardDriver.setOnClickListener(v -> {
            isDriverSelected[0] = true;
            llDriverExtra.setVisibility(View.VISIBLE);
            cardDriver.setStrokeColor(selectedColor);
            cardDriver.setStrokeWidth(6);
            cardPassenger.setStrokeColor(defaultColor);
            cardPassenger.setStrokeWidth(2);
        });
        TextInputEditText etFullName = findViewById(R.id.etFullName);
        TextInputEditText etRegEmail = findViewById(R.id.etRegEmail);
        TextInputEditText etPhone = findViewById(R.id.etPhone);
        TextInputEditText etRegPassword = findViewById(R.id.etRegPassword);
        MaterialButton btnRegister = findViewById(R.id.btnRegister);
        ProgressBar pbRegister = findViewById(R.id.pbRegister);
        MaterialButton btnBackToLogin = findViewById(R.id.btnBackToLogin);

        btnRegister.setOnClickListener(v -> {
            String name = etFullName.getText() != null ? etFullName.getText().toString().trim() : "";
            String email = etRegEmail.getText() != null ? etRegEmail.getText().toString().trim() : "";
            String phone = etPhone.getText() != null ? etPhone.getText().toString().trim() : "";
            String password = etRegPassword.getText() != null ? etRegPassword.getText().toString().trim() : "";

            if (name.isEmpty() || email.isEmpty() || phone.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please fill in all fields.", Toast.LENGTH_SHORT).show();
                return;
            }
            if (password.length() < 6) {
                Toast.makeText(this, "Password must be at least 6 characters.", Toast.LENGTH_SHORT).show();
                return;
            }

            boolean isDriver = isDriverSelected[0];
            String role = isDriver ? "ROLE_DRIVER" : "ROLE_PASSENGER";

            btnRegister.setEnabled(false);
            btnRegister.setText("");
            pbRegister.setVisibility(View.VISIBLE);

            auth.createUserWithEmailAndPassword(email, password)
                    .addOnSuccessListener(result -> {
                        String uid = result.getUser().getUid();
                        Map<String, Object> user = new HashMap<>();
                        user.put("name", name);
                        user.put("email", email);
                        user.put("phone", phone);
                        user.put("role", role);
                        if (isDriver) {
                            String vType = (rgDriverVehicle.getCheckedRadioButtonId() == R.id.rbDriverMoto) ? "Moto" : "Car";
                            String city = etDriverCity.getText() != null ? etDriverCity.getText().toString().trim() : "Marrakech";
                            user.put("vehicleType", vType);
                            user.put("city", city.isEmpty() ? "Marrakech" : city);
                        }

                        db.collection("users").document(uid).set(user)
                                .addOnSuccessListener(unused -> {
                                    Toast.makeText(this, "Welcome to LocalRide, " + name + "!", Toast.LENGTH_SHORT).show();
                                    Class<?> target = isDriver ? DriverHomeActivity.class : HomeActivity.class;
                                    Intent intent = new Intent(RegisterActivity.this, target);
                                    intent.putExtra("user_email", email);
                                    startActivity(intent);
                                    finishAffinity();
                                })
                                .addOnFailureListener(e -> {
                                    btnRegister.setEnabled(true);
                                    btnRegister.setText("Register");
                                    pbRegister.setVisibility(View.GONE);
                                    Toast.makeText(this, "Could not complete registration. Please try again.", Toast.LENGTH_LONG).show();
                                });
                    })
                    .addOnFailureListener(e -> {
                        btnRegister.setEnabled(true);
                        btnRegister.setText("Register");
                        pbRegister.setVisibility(View.GONE);
                        String msg = "Unable to create account. Check your internet connection.";
                        if (e instanceof FirebaseAuthUserCollisionException) {
                            msg = "This email is already registered. Try signing in.";
                        } else if (e instanceof FirebaseAuthWeakPasswordException) {
                            msg = "Password is too weak. Use at least 6 characters.";
                        } else if (e instanceof FirebaseAuthInvalidCredentialsException) {
                            msg = "Please enter a valid email address.";
                        }
                        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
                    });
        });

        btnBackToLogin.setOnClickListener(v -> finish());
    }
}
