package com.um.floodwatch;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import android.util.Patterns;
import android.widget.EditText;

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
                openHome(); // FW-07: create the account and users/{userId}
            }
        });
        findViewById(R.id.to_login).setOnClickListener(v -> finish());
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
