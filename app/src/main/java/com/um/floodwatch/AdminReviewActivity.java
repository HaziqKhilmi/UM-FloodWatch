package com.um.floodwatch;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;
import java.util.HashMap;
import java.util.Map;

/** FW-19: inspect one report, then verify, reject or resolve it. */
public class AdminReviewActivity extends AppCompatActivity {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private DocumentReference report;
    private String currentStatus;
    private String location;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_review);
        String id = getIntent().getStringExtra("reportId");
        if (id == null) {
            finish();
            return;
        }
        report = db.collection("floodReports").document(id);
        report.get().addOnSuccessListener(this::show).addOnFailureListener(this::fail);

        findViewById(R.id.verify_button).setOnClickListener(v -> save("Verified"));
        findViewById(R.id.reject_button).setOnClickListener(v -> save("Rejected"));
        findViewById(R.id.resolve_button).setOnClickListener(v -> save("Resolved"));
    }

    private void show(DocumentSnapshot doc) {
        currentStatus = doc.getString("status");
        location = doc.getString("locationName");
        ((TextView) findViewById(R.id.review_location)).setText(location);
        String ai = doc.getString("aiSeverity");
        Double sure = doc.getDouble("aiConfidence");
        String aiLine = ai == null || ai.isEmpty() ? "not available"
                : ai + (sure == null ? "" : " (" + Math.round(sure * 100) + "%)");
        ((TextView) findViewById(R.id.review_details)).setText("Status: " + currentStatus
                + "\nReported severity: " + doc.getString("userSeverity")
                + "\nAI estimate: " + aiLine
                + "\nDescription: " + doc.getString("description"));

        String photo = doc.getString("imageBase64");
        if (photo != null && !photo.isEmpty()) {
            try {
                byte[] bytes = Base64.decode(photo, Base64.DEFAULT);
                Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                ((ImageView) findViewById(R.id.review_photo)).setImageBitmap(bitmap);
            } catch (IllegalArgumentException e) {
                Toast.makeText(this, "Photo could not be read", Toast.LENGTH_SHORT).show();
            }
        }

        String severity = doc.getString("adminSeverity");
        if (severity == null || severity.isEmpty()) severity = doc.getString("userSeverity");
        int[] options = {R.id.sev_low, R.id.sev_moderate, R.id.sev_severe};
        for (int option : options) {
            RadioButton button = findViewById(option);
            if (button.getText().toString().equalsIgnoreCase(severity)) button.setChecked(true);
        }

        if ("Pending".equals(currentStatus)) {
            findViewById(R.id.verify_button).setVisibility(View.VISIBLE);
            findViewById(R.id.reject_button).setVisibility(View.VISIBLE);
        } else if ("Verified".equals(currentStatus)) {
            findViewById(R.id.resolve_button).setVisibility(View.VISIBLE);
        } else {
            // Closed report: view only
            for (int option : options) findViewById(option).setEnabled(false);
        }
    }

    private void save(String newStatus) {
        RadioGroup group = findViewById(R.id.severity_group);
        RadioButton chosen = findViewById(group.getCheckedRadioButtonId());
        if (chosen == null) {
            Toast.makeText(this, "Choose the final severity", Toast.LENGTH_SHORT).show();
            return;
        }
        String severity = chosen.getText().toString();

        WriteBatch batch = db.batch();
        Map<String, Object> changes = new HashMap<>();
        changes.put("status", newStatus);
        changes.put("adminSeverity", severity);
        if ("Verified".equals(newStatus)) changes.put("verifiedAt", FieldValue.serverTimestamp());
        batch.update(report, changes);

        Map<String, Object> log = new HashMap<>();
        log.put("reportId", report.getId());
        log.put("adminId", FirebaseAuth.getInstance().getUid());
        log.put("action", newStatus);
        log.put("previousStatus", currentStatus);
        log.put("newStatus", newStatus);
        log.put("timestamp", FieldValue.serverTimestamp());
        batch.set(db.collection("incidentLogs").document(), log);

        // Only verified incidents become alerts
        if ("Verified".equals(newStatus)) {
            Map<String, Object> alert = new HashMap<>();
            alert.put("reportId", report.getId());
            alert.put("title", severity + " flooding verified");
            alert.put("message", location);
            alert.put("severity", severity);
            alert.put("createdAt", FieldValue.serverTimestamp());
            alert.put("targetUsers", "all");
            batch.set(db.collection("notifications").document(), alert);
        }

        batch.commit().addOnSuccessListener(unused -> {
            Toast.makeText(this, "Report " + newStatus.toLowerCase(), Toast.LENGTH_SHORT).show();
            finish();
        }).addOnFailureListener(this::fail);
    }

    private void fail(Exception e) {
        Toast.makeText(this, e.getLocalizedMessage(), Toast.LENGTH_LONG).show();
    }
}
