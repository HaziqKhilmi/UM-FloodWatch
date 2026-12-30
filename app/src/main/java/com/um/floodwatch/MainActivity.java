package com.um.floodwatch;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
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
        watchForAlerts();

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(bars.left, 0, bars.right, 0);
            return insets;
        });

        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        nav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            int currentTab = nav.getSelectedItemId();

            if (itemId == R.id.nav_report) {
                startActivity(new Intent(this, ReportFloodActivity.class));
                if (currentTab == R.id.nav_alerts) {
                    // Alerts -> Report: slide left to right
                    overridePendingTransition(R.anim.slide_in_left_report_to_map, R.anim.slide_out_right_report_to_map);
                }
                return true;
            } else if (itemId == R.id.nav_map) {
                startActivity(new Intent(this, FloodMapActivity.class));
                if (currentTab == R.id.nav_alerts) {
                    // Alerts -> Map: slide left to right
                    overridePendingTransition(R.anim.slide_in_left_report_to_map, R.anim.slide_out_right_report_to_map);
                }
                return true;
            }
            show(screenFor(itemId));
            return true;
        });

        if (savedInstanceState == null) {
            show(screenFor(R.id.nav_home));
        }
    }

    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        int tabId = intent.getIntExtra("selected_tab", R.id.nav_home);
        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        nav.setSelectedItemId(tabId);
    }

    private com.google.firebase.firestore.ListenerRegistration alertListener;

    /** Shows a local notification for each new alert while the app is running. */
    private void watchForAlerts() {
        android.app.NotificationManager manager = getSystemService(android.app.NotificationManager.class);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(new android.app.NotificationChannel(
                    "alerts", "Flood alerts", android.app.NotificationManager.IMPORTANCE_HIGH));
        }
        boolean[] firstLoad = {true};
        alertListener = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                .collection("notifications").addSnapshotListener((snapshot, error) -> {
                    if (snapshot == null) return;
                    if (firstLoad[0]) { // do not repeat old alerts
                        firstLoad[0] = false;
                        return;
                    }
                    for (com.google.firebase.firestore.DocumentChange change : snapshot.getDocumentChanges()) {
                        if (change.getType() != com.google.firebase.firestore.DocumentChange.Type.ADDED) continue;
                        String message = change.getDocument().getString("message");
                        if (message == null || change.getDocument().getString("title") == null) continue;
                        manager.notify(change.getDocument().getId().hashCode(),
                                new androidx.core.app.NotificationCompat.Builder(this, "alerts")
                                        .setSmallIcon(R.drawable.ic_alerts)
                                        .setContentTitle(change.getDocument().getString("title"))
                                        .setContentText(message)
                                        .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
                                        .setAutoCancel(true)
                                        .build());
                    }
                });
    }

    @Override
    protected void onDestroy() {
        if (alertListener != null) alertListener.remove();
        super.onDestroy();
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