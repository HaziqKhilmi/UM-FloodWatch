package com.um.floodwatch;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;
import android.widget.TextView;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ListenerRegistration;
import androidx.appcompat.app.AlertDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import org.json.JSONObject;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Scanner;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class HomeFragment extends Fragment {

    public HomeFragment() {
        super(R.layout.fragment_home);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        loadWeather(view);
        loadGreeting(view);
        listenForUpdates(view);
        view.findViewById(R.id.bell_button).setOnClickListener(v -> {
            BottomNavigationView nav = requireActivity().findViewById(R.id.bottom_nav);
            nav.setSelectedItemId(R.id.nav_alerts);
        });
        view.findViewById(R.id.report_button).setOnClickListener(v -> {
            BottomNavigationView nav = requireActivity().findViewById(R.id.bottom_nav);
            nav.setSelectedItemId(R.id.nav_report);
        });
        view.findViewById(R.id.account_button).setOnClickListener(v -> showAccount());

        // Let the photo run behind the status bar, but keep the content below it
        View scroll = view.findViewById(R.id.home_scroll);
        ViewCompat.setOnApplyWindowInsetsListener(scroll, (s, insets) -> {
            s.setPadding(0, insets.getInsets(WindowInsetsCompat.Type.systemBars()).top, 0, 0);
            return insets;
        });
        ViewCompat.requestApplyInsets(scroll);
    }

    private void loadGreeting(View view) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) return;
        FirebaseFirestore.getInstance().collection("users").document(user.getUid()).get()
                .addOnSuccessListener(doc -> {
                    String name = doc.getString("fullName");
                    if (name != null && !name.trim().isEmpty()) {
                        setText(view, R.id.greeting, "Hi, " + name.trim().split("\\s+")[0]);
                    }
                });
    }

    private void showAccount() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Account")
                .setMessage(user == null ? "Not signed in" : user.getEmail())
                .setNegativeButton("Close", null)
                .setPositiveButton("Log out", (d, which) -> AuthRouter.logOut(requireActivity()))
                .show();
        if (user != null) {
            FirebaseFirestore.getInstance().collection("users").document(user.getUid()).get()
                    .addOnSuccessListener(doc -> {
                        String name = doc.getString("fullName");
                        if (name != null) dialog.setMessage(name + "\n" + user.getEmail());
                    });
        }
    }

    private final java.util.List<ListenerRegistration> listeners = new java.util.ArrayList<>();

    private void listenForUpdates(View view) {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        listeners.add(db.collection("floodReports").whereEqualTo("status", "Verified")
                .addSnapshotListener((snapshot, error) -> {
                    if (snapshot == null) return;
                    view.findViewById(R.id.incident_badge)
                            .setVisibility(snapshot.isEmpty() ? View.GONE : View.VISIBLE);
                    view.findViewById(R.id.incident_body)
                            .setVisibility(snapshot.isEmpty() ? View.GONE : View.VISIBLE);
                    TextView title = view.findViewById(R.id.incident_title);
                    title.setTextColor(snapshot.isEmpty() ? 0xFFAEBBCD : 0xFFFFFFFF);
                    if (snapshot.isEmpty()) {
                        setText(view, R.id.incident_title, "No verified incidents");
                        setText(view, R.id.incident_body, "");
                        return;
                    }
                    DocumentSnapshot latest = snapshot.getDocuments().get(0);
                    for (DocumentSnapshot doc : snapshot.getDocuments()) {
                        if (verified(doc).after(verified(latest))) latest = doc;
                    }
                    setText(view, R.id.incident_badge, latest.getString("adminSeverity") + " · Verified");
                    setText(view, R.id.incident_title, latest.getString("locationName"));
                    setText(view, R.id.incident_body, latest.getString("description"));
                }));
        listeners.add(db.collection("notifications").addSnapshotListener((snapshot, error) -> {
            if (snapshot == null) return;
            java.util.List<DocumentSnapshot> alerts =
                    AlertsFragment.newestFirst(snapshot.getDocuments());
            int visible = alerts.isEmpty() ? View.GONE : View.VISIBLE;
            view.findViewById(R.id.bell_dot).setVisibility(visible);
            view.findViewById(R.id.alert_body).setVisibility(visible);
            setText(view, R.id.alert_text, alerts.isEmpty() ? "No active alerts"
                    : alerts.get(0).getString("title"));
            if (!alerts.isEmpty()) {
                setText(view, R.id.alert_body, alerts.get(0).getString("message"));
            }
        }));
    }

    private static java.util.Date verified(DocumentSnapshot doc) {
        java.util.Date date = doc.getDate("verifiedAt",
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
        return date == null ? new java.util.Date(0) : date;
    }

    @Override
    public void onDestroyView() {
        for (ListenerRegistration listener : listeners) listener.remove();
        listeners.clear();
        super.onDestroyView();
    }

    // FW-09: UM campus weather from Open-Meteo (no API key needed)
    private static final String WEATHER_URL = "https://api.open-meteo.com/v1/forecast"
            + "?latitude=3.1209&longitude=101.6538&timezone=auto&forecast_hours=4"
            + "&current=temperature_2m,relative_humidity_2m,wind_speed_10m,weather_code"
            + "&hourly=temperature_2m,precipitation_probability,weather_code";

    private void loadWeather(View view) {
        Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(WEATHER_URL).openConnection();
                c.setConnectTimeout(8000);
                c.setReadTimeout(8000);
                try (InputStream in = c.getInputStream();
                     Scanner s = new Scanner(in, "UTF-8").useDelimiter("\\A")) {
                    JSONObject json = new JSONObject(s.next());
                    main.post(() -> showWeather(view, json));
                }
            } catch (Exception e) {
                main.post(() -> setText(view, R.id.condition, "Weather unavailable"));
            }
        }).start();
    }

    private void showWeather(View view, JSONObject json) {
        try {
            JSONObject now = json.getJSONObject("current");
            JSONObject hourly = json.getJSONObject("hourly");
            int code = now.getInt("weather_code");
            setText(view, R.id.temp, Math.round(now.getDouble("temperature_2m")) + "");
            setText(view, R.id.condition, label(code));
            setIcon(view, R.id.big_icon, code);
            setText(view, R.id.rain, hourly.getJSONArray("precipitation_probability").getInt(0) + "%");
            setText(view, R.id.wind, Math.round(now.getDouble("wind_speed_10m")) + " km/h");
            setText(view, R.id.humidity, now.getInt("relative_humidity_2m") + "%");
            int[] times = {R.id.t0, R.id.t1, R.id.t2, R.id.t3};
            int[] icons = {R.id.c0, R.id.c1, R.id.c2, R.id.c3};
            int[] temps = {R.id.h0, R.id.h1, R.id.h2, R.id.h3};
            for (int i = 0; i < times.length; i++) {
                String time = hourly.getJSONArray("time").getString(i).substring(11, 16);
                setText(view, times[i], i == 0 ? "Now" : time);
                setIcon(view, icons[i], hourly.getJSONArray("weather_code").getInt(i));
                setText(view, temps[i], Math.round(hourly.getJSONArray("temperature_2m").getDouble(i)) + "°");
            }
        } catch (Exception e) {
            setText(view, R.id.condition, "Weather unavailable");
        }
    }

    private static void setText(View view, int id, String value) {
        ((TextView) view.findViewById(id)).setText(value);
    }

    private static void setIcon(View view, int id, int code) {
        int icon = code >= 51 ? R.drawable.ic_w_rain
                : code >= 2 ? R.drawable.ic_w_cloud : R.drawable.ic_w_sun;
        ((ImageView) view.findViewById(id)).setImageResource(icon);
    }

    private static String label(int code) {
        if (code >= 95) return "Thunderstorm";
        if (code >= 80) return "Rain showers";
        if (code >= 51) return "Rain";
        if (code >= 45) return "Fog";
        if (code >= 2) return "Cloudy";
        return "Clear";
    }
}
