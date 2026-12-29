package com.um.floodwatch;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this,
                androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT));
        setContentView(R.layout.activity_main);

        // FW-21: allow notifications and join the "all" topic for console test pushes
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        com.google.firebase.messaging.FirebaseMessaging.getInstance().subscribeToTopic("all");

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, 0, bars.right, 0);
            return insets;
        });

        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        nav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_report) {
                startActivity(new Intent(this, ReportFloodActivity.class));
                return true;
            } else if (itemId == R.id.nav_map) {
                startActivity(new Intent(this, FloodMapActivity.class));
                return true;
            }
            show(screenFor(itemId));
            return true;
        });

        if (savedInstanceState == null) {
            show(screenFor(R.id.nav_home));
        }
    }

    private Fragment screenFor(int itemId) {
        if (itemId == R.id.nav_map) return PlaceholderFragment.newInstance(R.string.nav_map);
        if (itemId == R.id.nav_report) return PlaceholderFragment.newInstance(R.string.nav_report);
        if (itemId == R.id.nav_alerts) return new AlertsFragment();
        return new HomeFragment();
    }

    private void show(Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }
}
