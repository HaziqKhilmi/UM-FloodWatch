package com.um.floodwatch;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

/** Placeholder. Member 6 builds the real admin screens (FW-19). */
public class AdminDashboardActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);
        findViewById(R.id.admin_logout).setOnClickListener(v -> AuthRouter.logOut(this));
    }
}
