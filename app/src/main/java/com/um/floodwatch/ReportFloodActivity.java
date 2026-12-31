package com.um.floodwatch;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.os.Build;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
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
import java.io.File;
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
    private String aiSeverity = "";
    private double aiConfidence = 0.0;
    // GPS was removed, so every report uses the UM campus centre
    private final double latitude = 3.1209;
    private final double longitude = 101.6538;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    // Camera launcher: the camera app writes the full-size photo to our file
    private final ActivityResultLauncher<Uri> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), saved -> {
                if (saved) {
                    showPhoto(cameraPhotoUri());
                }
            });

    // Camera permission launcher
    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    openCamera();
                } else {
                    Toast.makeText(this, "Camera permission required to take photos", Toast.LENGTH_SHORT).show();
                }
            });

    // Gallery launcher
    private final ActivityResultLauncher<String> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    showPhoto(uri);
                }
            });

    // Gallery permission launcher
    private final ActivityResultLauncher<String[]> galleryPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), results -> {
                // Android 14+ may grant "selected photos" only, which is enough
                if (results.containsValue(true)) {
                    galleryLauncher.launch("image/*");
                } else {
                    Toast.makeText(this, "Gallery access is required to upload a photo", Toast.LENGTH_SHORT).show();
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
        MaterialButton btnSubmitReport = findViewById(R.id.btnSubmitReport);

        // Click Listeners
        btnTakePhoto.setOnClickListener(v -> checkCameraPermissionAndLaunch());

        btnChooseGallery.setOnClickListener(v -> checkGalleryPermissionAndLaunch());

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
            openCamera();
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private Uri cameraPhotoUri() {
        File file = new File(getCacheDir(), "flood_photo.jpg");
        return FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
    }

    private void openCamera() {
        try {
            cameraLauncher.launch(cameraPhotoUri());
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No camera app found", Toast.LENGTH_SHORT).show();
        }
    }

    private void checkGalleryPermissionAndLaunch() {
        String[] permissions;
        if (Build.VERSION.SDK_INT >= 34) {
            permissions = new String[]{Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED};
        } else if (Build.VERSION.SDK_INT >= 33) {
            permissions = new String[]{Manifest.permission.READ_MEDIA_IMAGES};
        } else {
            permissions = new String[]{Manifest.permission.READ_EXTERNAL_STORAGE};
        }

        for (String permission : permissions) {
            if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
                galleryLauncher.launch("image/*");
                return;
            }
        }
        galleryPermissionLauncher.launch(permissions);
    }

    private void showPhoto(Uri uri) {
        try {
            Bitmap bitmap = loadDownsampledBitmap(uri, 1024, 1024);
            if (bitmap == null) {
                Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show();
                return;
            }
            selectedBitmap = rotateUpright(bitmap, uri);
            findViewById(R.id.layoutAiEstimate).setVisibility(View.GONE);
            runAi(selectedBitmap);
            imagePreview.setImageBitmap(selectedBitmap);
            imagePreview.setPadding(0, 0, 0, 0);
            imagePreview.setImageTintList(null);
        } catch (IOException | SecurityException e) {
            Toast.makeText(this, "Failed to load image", Toast.LENGTH_SHORT).show();
        }
    }

    // Phone cameras often save photos sideways and note the angle in EXIF
    private Bitmap rotateUpright(Bitmap bitmap, Uri uri) throws IOException {
        try (InputStream is = getContentResolver().openInputStream(uri)) {
            int orientation = new ExifInterface(is).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            int degrees = orientation == ExifInterface.ORIENTATION_ROTATE_90 ? 90
                    : orientation == ExifInterface.ORIENTATION_ROTATE_180 ? 180
                    : orientation == ExifInterface.ORIENTATION_ROTATE_270 ? 270 : 0;
            if (degrees == 0) return bitmap;
            Matrix matrix = new Matrix();
            matrix.postRotate(degrees);
            return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        }
    }

    private void runAi(Bitmap photo) {
        aiSeverity = "";
        aiConfidence = 0.0;
        executor.execute(() -> {
            try {
                FloodClassifier.Result result = FloodClassifier.classify(this, photo);
                runOnUiThread(() -> {
                    if (photo != selectedBitmap) return; // a newer photo was chosen
                    aiSeverity = result.severity;
                    aiConfidence = result.confidence;
                    TextView badge = findViewById(R.id.tvAiConfidenceBadge);
                    badge.setText(String.format(Locale.getDefault(), "%s (%.0f%% confidence)",
                            result.severity.equals("None") ? "No flood seen" : result.severity,
                            result.confidence * 100));
                    findViewById(R.id.layoutAiEstimate).setVisibility(View.VISIBLE);
                });
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this,
                        "AI estimate unavailable", Toast.LENGTH_SHORT).show());
            }
        });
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
                report.put("aiSeverity", aiSeverity);
                report.put("aiConfidence", aiConfidence);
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