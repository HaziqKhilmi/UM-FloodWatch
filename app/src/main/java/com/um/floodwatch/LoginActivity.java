package com.um.floodwatch;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import android.util.Patterns;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import android.view.View;
import com.google.firebase.auth.FirebaseAuth;
import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;

public class LoginActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // White status bar icons on the photo
        EdgeToEdge.enable(this, SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT));
        setContentView(R.layout.activity_login);
        EditText email = findViewById(R.id.email);
        EditText password = findViewById(R.id.password);

        findViewById(R.id.login_button).setOnClickListener(v -> {
            if (!Patterns.EMAIL_ADDRESS.matcher(text(email)).matches()) {
                email.setError(getString(R.string.error_email));
            } else if (password.length() < 6) {
                password.setError(getString(R.string.error_password));
            } else {
                signIn(v, text(email), password.getText().toString());
            }
        });
        findViewById(R.id.to_register).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private String text(EditText field) {
        return field.getText().toString().trim();
    }

    private void signIn(View button, String email, String password) {
        button.setEnabled(false);
        TextView error = findViewById(R.id.login_error);
        error.setVisibility(View.GONE);
        boolean remember = ((CheckBox) findViewById(R.id.remember_me)).isChecked();
        FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    getSharedPreferences("auth", MODE_PRIVATE).edit()
                            .putBoolean("remember", remember).apply();
                    AuthRouter.openDashboard(this);
                })
                .addOnFailureListener(e -> {
                    button.setEnabled(true);
                    boolean wrongLogin = e instanceof FirebaseAuthInvalidCredentialsException
                            || e instanceof FirebaseAuthInvalidUserException;
                    error.setText(wrongLogin ? "Incorrect username or password"
                            : e.getLocalizedMessage());
                    error.setVisibility(View.VISIBLE);
                });
    }
}
