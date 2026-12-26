package com.um.floodwatch;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import android.util.Patterns;
import android.widget.EditText;
import android.widget.Toast;
import android.view.View;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class RegisterActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        EditText name = findViewById(R.id.full_name);
        EditText email = findViewById(R.id.email);
        EditText password = findViewById(R.id.password);
        EditText confirm = findViewById(R.id.confirm_password);

        findViewById(R.id.register_button).setOnClickListener(v -> {
            if (text(name).isEmpty()) {
                name.setError(getString(R.string.error_required));
            } else if (!Patterns.EMAIL_ADDRESS.matcher(text(email)).matches()) {
                email.setError(getString(R.string.error_email));
            } else if (password.length() < 6) {
                password.setError(getString(R.string.error_password));
            } else if (!password.getText().toString().equals(confirm.getText().toString())) {
                confirm.setError(getString(R.string.error_match));
            } else {
                register(v, text(name), text(email), password.getText().toString());
            }
        });
        findViewById(R.id.to_login).setOnClickListener(v -> finish());
    }

    private String text(EditText field) {
        return field.getText().toString().trim();
    }

    private void register(View button, String name, String email, String password) {
        button.setEnabled(false);
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> saveProfile(button, result.getUser(), name, email))
                .addOnFailureListener(e -> fail(button, e));
    }

    private void saveProfile(View button, FirebaseUser user, String name, String email) {
        Map<String, Object> profile = new HashMap<>();
        profile.put("fullName", name);
        profile.put("email", email);
        profile.put("role", "regular");
        profile.put("createdAt", FieldValue.serverTimestamp());

        FirebaseFirestore.getInstance().collection("users").document(user.getUid()).set(profile)
                .addOnSuccessListener(unused -> {
                    getSharedPreferences("auth", MODE_PRIVATE).edit()
                            .putBoolean("remember", true).apply();
                    AuthRouter.openDashboard(this);
                })
                .addOnFailureListener(e -> {
                    user.delete(); // do not keep an account without a profile
                    fail(button, e);
                });
    }

    private void fail(View button, Exception e) {
        button.setEnabled(true);
        Toast.makeText(this, e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
    }
}
