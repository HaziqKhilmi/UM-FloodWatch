package com.um.floodwatch;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

public class IncidentDetailsActivity extends AppCompatActivity {

    private ImageView imgFloodPhoto;
    private TextView tvSeverityBadge, tvStatusBadge, tvLocation, tvCoordinates, tvDescription;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_incident_details);

        imgFloodPhoto = findViewById(R.id.imgFloodPhoto);
        tvSeverityBadge = findViewById(R.id.tvSeverityBadge);
        tvStatusBadge = findViewById(R.id.tvStatusBadge);
        tvLocation = findViewById(R.id.tvLocation);
        tvCoordinates = findViewById(R.id.tvCoordinates);
        tvDescription = findViewById(R.id.tvDescription);
        Button btnBack = findViewById(R.id.btnBack);

        Intent intent = getIntent();
        String location = intent.getStringExtra("locationName");
        String description = intent.getStringExtra("description");
        String status = intent.getStringExtra("status");
        String userSeverity = intent.getStringExtra("userSeverity");
        String aiSeverity = intent.getStringExtra("aiSeverity");
        String adminSeverity = intent.getStringExtra("adminSeverity");
        String imageBase64 = intent.getStringExtra("imageBase64");
        double lat = intent.getDoubleExtra("latitude", 0.0);
        double lng = intent.getDoubleExtra("longitude", 0.0);

        // Priority: adminSeverity -> aiSeverity -> userSeverity
        String displaySeverity = pickSeverity(adminSeverity, aiSeverity, userSeverity);
        tvSeverityBadge.setText("Severity: " + displaySeverity);
        if (displaySeverity.equalsIgnoreCase("Severe") || displaySeverity.equalsIgnoreCase("High")) {
            tvSeverityBadge.setBackgroundColor(ContextCompat.getColor(this, R.color.severity_red));
        } else if (displaySeverity.equalsIgnoreCase("Moderate") || displaySeverity.equalsIgnoreCase("Medium")) {
            tvSeverityBadge.setBackgroundColor(ContextCompat.getColor(this, R.color.severity_amber));
        } else {
            tvSeverityBadge.setBackgroundColor(ContextCompat.getColor(this, R.color.um_blue));
        }

        // Status badge
        String displayStatus = (status != null && !status.isEmpty()) ? status : "Pending";
        tvStatusBadge.setText("Status: " + displayStatus);
        if (displayStatus.equalsIgnoreCase("Verified") || displayStatus.equalsIgnoreCase("Resolved")) {
            tvStatusBadge.setBackgroundColor(ContextCompat.getColor(this, R.color.status_green));
        } else if (displayStatus.equalsIgnoreCase("Rejected")) {
            tvStatusBadge.setBackgroundColor(ContextCompat.getColor(this, R.color.severity_red));
        } else {
            tvStatusBadge.setBackgroundColor(ContextCompat.getColor(this, R.color.um_blue));
        }

        tvLocation.setText(location != null ? location : "Unknown location");
        tvCoordinates.setText(lat + ", " + lng);
        tvDescription.setText(description != null ? description : "No description provided.");

        // Decode Base64 photo
        Bitmap bitmap = base64ToBitmap(imageBase64);
        if (bitmap != null) {
            imgFloodPhoto.setImageBitmap(bitmap);
        }

        btnBack.setOnClickListener(v -> finish());
    }

    private String pickSeverity(String admin, String ai, String user) {
        if (admin != null && !admin.isEmpty()) return admin;
        if (ai != null && !ai.isEmpty()) return ai;
        if (user != null && !user.isEmpty()) return user;
        return "Unknown";
    }

    private Bitmap base64ToBitmap(String base64Str) {
        if (base64Str == null || base64Str.isEmpty()) return null;
        try {
            byte[] decodedBytes = Base64.decode(base64Str, Base64.DEFAULT);
            return BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}