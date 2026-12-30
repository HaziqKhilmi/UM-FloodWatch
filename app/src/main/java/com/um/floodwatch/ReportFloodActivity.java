package com.um.floodwatch;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ReportFloodActivity extends AppCompatActivity {

    private ImageView imagePreview;
    private EditText etLocation;
    private AutoCompleteTextView spinnerSeverity;
    private EditText etDescription;
    private ProgressBar progressBar;

    private Bitmap selectedBitmap = null;
    private double latitude = 3.1209;  // Default UM Campus coordinates
    private double longitude = 101.6538;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    // Camera launcher
    private final ActivityResultLauncher<Void> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap != null) {
                    selectedBitmap = bitmap;
                    imagePreview.setImageBitmap(bitmap);
                    imagePreview.setPadding(0, 0, 0, 0);
                    imagePreview.setImageTintList(null);
                }
            });

    // Camera permission launcher
    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    cameraLauncher.launch(null);
                } else {
                    Toast.makeText(this, "Camera permission required to take photos", Toast.LENGTH_SHORT).show();
                }
            });

    // Gallery launcher
    private final ActivityResultLauncher<String> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    try {
                        selectedBitmap = loadDownsampledBitmap(uri, 1024, 1024);
                        if (selectedBitmap != null) {
                            imagePreview.setImageBitmap(selectedBitmap);
                            imagePreview.setPadding(0, 0, 0, 0);
                            imagePreview.setImageTintList(null);
                        }
                    } catch (IOException e) {
                        Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show();
                    }
                }
            });

    // Location permission launcher
    private final ActivityResultLauncher<String> locationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    fetchCurrentLocation();
                } else {
                    Toast.makeText(this, "Location permission denied. Using default UM Campus GPS.", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_report_flood);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
            return insets;
        });

        // Bottom Navigation Bar setup
        BottomNavigationView nav = findViewById(R.id.bottom_nav);
        nav.setSelectedItemId(R.id.nav_report);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_report) {
                return true; // Already on the Report screen
            }
            if (id == R.id.nav_map) {
                startActivity(new Intent(this, FloodMapActivity.class));
                finish();
                overridePendingTransition(R.anim.slide_in_left_report_to_map, R.anim.slide_out_right_report_to_map);
                return true;
            }
            Intent intent = new Intent(this, MainActivity.class);
            intent.putExtra("selected_tab", id);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
            if (id == R.id.nav_alerts) {
                overridePendingTransition(R.anim.slide_in_right_report_to_alerts, R.anim.slide_out_left_report_to_alerts);
            } else {
                overridePendingTransition(R.anim.slide_in_left_report_to_map, R.anim.slide_out_right_report_to_map);
            }
            return true;
        });

        // Initialize UI Views
        imagePreview = findViewById(R.id.imagePreview);
        etLocation = findViewById(R.id.etLocation);
        spinnerSeverity = findViewById(R.id.spinnerSeverity);
        etDescription = findViewById(R.id.etDescription);
        progressBar = findViewById(R.id.progressBar);

        MaterialButton btnTakePhoto = findViewById(R.id.btnTakePhoto);
        MaterialButton btnChooseGallery = findViewById(R.id.btnChooseGallery);
        MaterialButton btnUseGps = findViewById(R.id.btnUseGps);
        MaterialButton btnSubmitReport = findViewById(R.id.btnSubmitReport);

        // Click Listeners
        btnTakePhoto.setOnClickListener(v -> checkCameraPermissionAndLaunch());

        btnChooseGallery.setOnClickListener(v -> galleryLauncher.launch("image/*"));

        btnUseGps.setOnClickListener(v -> requestLocationAndFetch());

        btnSubmitReport.setOnClickListener(v -> submitReport());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }

    private Bitmap loadDownsampledBitmap(Uri uri, int reqWidth, int reqHeight) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream is = getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(is, null, options);
        }

        options.inSampleSize = calculateInSampleSize(options, reqWidth, reqHeight);
        options.inJustDecodeBounds = false;

        try (InputStream is = getContentResolver().openInputStream(uri)) {
            return BitmapFactory.decodeStream(is, null, options);
        }
    }

    private static int calculateInSampleSize(BitmapFactory.Options options, int reqWidth, int reqHeight) {
        final int height = options.outHeight;
        final int width = options.outWidth;
        int inSampleSize = 1;

        if (height > reqHeight || width > reqWidth) {
            final int halfHeight = height / 2;
            final int halfWidth = width / 2;
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        return inSampleSize;
    }

    private void checkCameraPermissionAndLaunch() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            cameraLauncher.launch(null);
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void requestLocationAndFetch() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fetchCurrentLocation();
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }

    private void fetchCurrentLocation() {
        try {
            LocationManager locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            if (locationManager != null) {
                Location lastLocation = null;
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    lastLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                }
                if (lastLocation == null && ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    lastLocation = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                }
                if (lastLocation != null) {
                    latitude = lastLocation.getLatitude();
                    longitude = lastLocation.getLongitude();
                    Toast.makeText(this, String.format(Locale.getDefault(), "GPS captured: %.4f, %.4f", latitude, longitude), Toast.LENGTH_SHORT).show();
                    return;
                }
            }
        } catch (Exception e) {
            // Fall back to default location
        }
        Toast.makeText(this, String.format(Locale.getDefault(), "Location set to UM Campus (%.4f, %.4f)", latitude, longitude), Toast.LENGTH_SHORT).show();
    }

    public static String bitmapToBase64(Bitmap bitmap) {
        int maxWidth = 600;
        int newHeight = (int) (bitmap.getHeight() * (maxWidth / (double) bitmap.getWidth()));
        Bitmap resized = Bitmap.createScaledBitmap(bitmap, maxWidth, newHeight, true);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        resized.compress(Bitmap.CompressFormat.JPEG, 60, baos);
        return Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP);
    }

    private void submitReport() {
        String rawLocation = etLocation.getText() != null ? etLocation.getText().toString().trim() : "";
        String rawSeverity = spinnerSeverity.getText() != null ? spinnerSeverity.getText().toString().trim() : "";
        String rawDescription = etDescription.getText() != null ? etDescription.getText().toString().trim() : "";

        // Normalize user severity string if long option was selected (e.g., "Moderate visible flooding" -> "Moderate")
        String severity = rawSeverity;
        if (severity.toLowerCase(Locale.ROOT).contains("low")) {
            severity = "Low";
        } else if (severity.toLowerCase(Locale.ROOT).contains("moderate")) {
            severity = "Moderate";
        } else if (severity.toLowerCase(Locale.ROOT).contains("severe")) {
            severity = "Severe";
        }

        if (selectedBitmap == null) {
            Toast.makeText(this, "Please attach a flood photo", Toast.LENGTH_SHORT).show();
            return;
        }

        if (rawLocation.isEmpty()) {
            etLocation.setError("Location is required");
            return;
        }

        if (severity.isEmpty()) {
            spinnerSeverity.setError("Severity is required");
            return;
        }

        if (rawDescription.isEmpty()) {
            etDescription.setError("Description is required");
            return;
        }

        progressBar.setVisibility(View.VISIBLE);

        final String finalLocationName = rawLocation;
        final String finalUserSeverity = severity;
        final String finalDescription = rawDescription;

        executor.execute(() -> {
            String imageBase64 = bitmapToBase64(selectedBitmap);

            runOnUiThread(() -> {
                FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
                String userId = (currentUser != null) ? currentUser.getUid() : "anonymous_user";

                Map<String, Object> report = new HashMap<>();
                report.put("userId", userId);
                report.put("description", finalDescription);
                report.put("imageBase64", imageBase64);
                report.put("latitude", latitude);       // double (e.g., 3.1209)
                report.put("longitude", longitude);     // double (e.g., 101.6538)
                report.put("locationName", finalLocationName);
                report.put("userSeverity", finalUserSeverity); // "Low", "Moderate", or "Severe"
                report.put("aiSeverity", "");
                report.put("aiConfidence", 0.0);
                report.put("adminSeverity", "");
                report.put("status", "Pending");
                report.put("createdAt", FieldValue.serverTimestamp());
                report.put("verifiedAt", null);

                FirebaseFirestore.getInstance().collection("floodReports")
                        .add(report)
                        .addOnSuccessListener(docRef -> {
                            progressBar.setVisibility(View.GONE);
                            Toast.makeText(ReportFloodActivity.this, "Report submitted!", Toast.LENGTH_SHORT).show();
                            finish();
                        })
                        .addOnFailureListener(e -> {
                            progressBar.setVisibility(View.GONE);
                            Toast.makeText(ReportFloodActivity.this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        });
            });
        });
    }
}