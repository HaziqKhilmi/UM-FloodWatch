package com.um.floodwatch;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import java.util.HashMap;
import java.util.Map;
import com.google.android.material.bottomnavigation.BottomNavigationView;
public class FloodMapActivity extends AppCompatActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private FirebaseFirestore db;
    // Stores Firestore document data by marker ID so clicks open IncidentDetailsActivity
    private final Map<String, QueryDocumentSnapshot> markerReportMap = new HashMap<>();

    // Default center: Universiti Malaya (UM) Campus
    private static final LatLng UM_CENTER = new LatLng(3.1209, 101.6538);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_flood_map);
        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        nav.setSelectedItemId(R.id.nav_map);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_map) {
                return true; // Already on the Map screen
            }
            if (id == R.id.nav_report) {
                startActivity(new Intent(this, ReportFloodActivity.class));
                finish();
                // Map -> Report: slide right to left
                overridePendingTransition(R.anim.slide_in_right_report_to_alerts, R.anim.slide_out_left_report_to_alerts);
                return true;
            }
            Intent intent = new Intent(this, MainActivity.class);
            intent.putExtra("selected_tab", id);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
            if (id == R.id.nav_alerts) {
                // Map -> Alerts: slide right to left
                overridePendingTransition(R.anim.slide_in_right_report_to_alerts, R.anim.slide_out_left_report_to_alerts);
            } else {
                // Map -> Home: slide left to right
                overridePendingTransition(R.anim.slide_in_left_report_to_map, R.anim.slide_out_right_report_to_map);
            }
            return true;
        });
        // ----------------------

        db = FirebaseFirestore.getInstance();

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.mapFragment);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(UM_CENTER, 14f));

        loadFloodReportsFromFirestore();

        mMap.setOnMarkerClickListener(marker -> {
            QueryDocumentSnapshot doc = markerReportMap.get(marker.getId());
            if (doc != null) {
                openIncidentDetails(doc);
                return true;
            }
            return false;
        });
    }

    private void loadFloodReportsFromFirestore() {
        db.collection("floodReports")
                .get()
                .addOnSuccessListener(querySnapshots -> {
                    mMap.clear();
                    markerReportMap.clear();

                    for (QueryDocumentSnapshot doc : querySnapshots) {
                        Double lat = doc.getDouble("latitude");
                        Double lng = doc.getDouble("longitude");
                        if (lat == null || lng == null) continue;

                        String locationName = doc.getString("locationName");
                        String status = doc.getString("status");

                        if ("Rejected".equalsIgnoreCase(status)) {
                            continue;
                        }

                        LatLng pos = new LatLng(lat, lng);
                        Marker marker = mMap.addMarker(new MarkerOptions()
                                .position(pos)
                                .title(locationName != null ? locationName : "Flood Report")
                                .snippet("Status: " + (status != null ? status : "Pending")));

                        if (marker != null) {
                            markerReportMap.put(marker.getId(), doc);
                        }
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to load reports: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }

    private void openIncidentDetails(QueryDocumentSnapshot doc) {
        Intent intent = new Intent(this, IncidentDetailsActivity.class);
        intent.putExtra("locationName", doc.getString("locationName"));
        intent.putExtra("description", doc.getString("description"));
        intent.putExtra("status", doc.getString("status"));
        intent.putExtra("userSeverity", doc.getString("userSeverity"));
        intent.putExtra("aiSeverity", doc.getString("aiSeverity"));
        intent.putExtra("adminSeverity", doc.getString("adminSeverity"));
        intent.putExtra("imageBase64", doc.getString("imageBase64"));

        Double lat = doc.getDouble("latitude");
        Double lng = doc.getDouble("longitude");
        intent.putExtra("latitude", lat != null ? lat : 0.0);
        intent.putExtra("longitude", lng != null ? lng : 0.0);

        startActivity(intent);
    }
}