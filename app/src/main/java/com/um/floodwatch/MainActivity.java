package com.um.floodwatch;

import android.os.Bundle;
import android.content.Intent;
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
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // The bottom bar handles its own bottom inset.
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, bars.top, bars.right, 0);
            return insets;
        });

        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        nav.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_map) {
                startActivity(new Intent(this, FloodMapActivity.class));
                return true;
            }
            show(screenFor(item.getItemId()));
            return true;
        });

        if (savedInstanceState == null) {
            show(screenFor(R.id.nav_home));
        }
    }

    private Fragment screenFor(int itemId) {
        if (itemId == R.id.nav_map) return PlaceholderFragment.newInstance(R.string.nav_map);
        if (itemId == R.id.nav_report) return PlaceholderFragment.newInstance(R.string.nav_report);
        if (itemId == R.id.nav_alerts) return PlaceholderFragment.newInstance(R.string.nav_alerts);
        return PlaceholderFragment.newInstance(R.string.nav_home);
    }

    private void show(Fragment fragment) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }
}
