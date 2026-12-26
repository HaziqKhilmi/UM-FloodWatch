package com.um.floodwatch;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import android.util.Patterns;
import android.widget.EditText;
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
                openHome(); // FW-07: sign in with Firebase first
            }
        });
        findViewById(R.id.to_register).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private String text(EditText field) {
        return field.getText().toString().trim();
    }

    private void openHome() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}
