package com.um.floodwatch;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;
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
        view.findViewById(R.id.bell_button).setOnClickListener(v -> {
            BottomNavigationView nav = requireActivity().findViewById(R.id.bottom_nav);
            nav.setSelectedItemId(R.id.nav_alerts);
        });
        view.findViewById(R.id.report_button).setOnClickListener(v -> {
            BottomNavigationView nav = requireActivity().findViewById(R.id.bottom_nav);
            nav.setSelectedItemId(R.id.nav_report);
        });
        view.findViewById(R.id.logout_button).setOnClickListener(v -> {
            // FW-07: also sign out of Firebase
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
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
            setText(view, R.id.temp, Math.round(now.getDouble("temperature_2m")) + "°C");
            setText(view, R.id.condition, icon(code) + " " + label(code));
            setText(view, R.id.details, "☂ Rain: " + hourly.getJSONArray("precipitation_probability").getInt(0)
                    + "%   💨 " + Math.round(now.getDouble("wind_speed_10m")) + " km/h   💧 "
                    + now.getInt("relative_humidity_2m") + "%");
            int[] ids = {R.id.h0, R.id.h1, R.id.h2, R.id.h3};
            for (int i = 0; i < ids.length; i++) {
                String time = hourly.getJSONArray("time").getString(i).substring(11, 16);
                setText(view, ids[i], (i == 0 ? "Now" : time) + "\n"
                        + icon(hourly.getJSONArray("weather_code").getInt(i)) + "\n"
                        + Math.round(hourly.getJSONArray("temperature_2m").getDouble(i)) + "°");
            }
        } catch (Exception e) {
            setText(view, R.id.condition, "Weather unavailable");
        }
    }

    private static void setText(View view, int id, String value) {
        ((TextView) view.findViewById(id)).setText(value);
    }

    private static String icon(int code) {
        if (code >= 95) return "⛈️";
        if (code >= 51) return "🌧️";
        if (code >= 2) return "☁️";
        return "☀️";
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
