package com.um.floodwatch;

import android.content.Intent;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Admin home: Dashboard, Map, Verify and Alerts tabs. */
public class AdminDashboardActivity extends AppCompatActivity {

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final List<DocumentSnapshot> reports = new ArrayList<>();
    private GoogleMap map;
    private String filter = "All";
    private String editingId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this, SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT));
        setContentView(R.layout.activity_admin_dashboard);
        View header = findViewById(R.id.header_row);
        int pad = header.getPaddingLeft();
        ViewCompat.setOnApplyWindowInsetsListener(header, (v, insets) -> {
            v.setPadding(pad, pad + insets.getInsets(WindowInsetsCompat.Type.systemBars()).top, pad, pad);
            return insets;
        });

        BottomNavigationView nav = findViewById(R.id.admin_nav);
        nav.setOnItemSelectedListener(item -> {
            int[] tabs = {R.id.tab_dashboard, R.id.tab_map, R.id.tab_verify, R.id.tab_alerts};
            int[] pages = {R.id.page_dashboard, R.id.page_map, R.id.page_verify, R.id.page_alerts};
            for (int i = 0; i < tabs.length; i++) {
                findViewById(pages[i]).setVisibility(item.getItemId() == tabs[i] ? View.VISIBLE : View.GONE);
            }
            return true;
        });
        View.OnClickListener toAlerts = v -> nav.setSelectedItemId(R.id.tab_alerts);
        findViewById(R.id.bell_button).setOnClickListener(toAlerts);
        findViewById(R.id.broadcast_button).setOnClickListener(toAlerts);
        findViewById(R.id.account_button).setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle("Admin account")
                .setMessage(FirebaseAuth.getInstance().getCurrentUser() == null ? ""
                        : FirebaseAuth.getInstance().getCurrentUser().getEmail())
                .setNegativeButton("Close", null)
                .setPositiveButton("Log out", (d, w) -> AuthRouter.logOut(this))
                .show());
        findViewById(R.id.send_button).setOnClickListener(v -> sendAlert());
        findViewById(R.id.cancel_button).setOnClickListener(v -> resetForm());

        int[] filters = {R.id.filter_all, R.id.filter_pending, R.id.filter_verified, R.id.filter_resolved};
        for (int id : filters) {
            findViewById(id).setOnClickListener(v -> {
                filter = ((Button) v).getText().toString();
                drawPins();
            });
        }
        SupportMapFragment fragment = (SupportMapFragment)
                getSupportFragmentManager().findFragmentById(R.id.admin_map);
        fragment.getMapAsync(googleMap -> {
            map = googleMap;
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(3.1209, 101.6538), 15));
            map.setOnInfoWindowClickListener(marker -> review((String) marker.getTag()));
            drawPins();
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        db.collection("floodReports").addSnapshotListener(this, (snapshot, error) -> {
            if (snapshot == null) {
                if (error != null) toast(error.getLocalizedMessage());
                return;
            }
            reports.clear();
            reports.addAll(snapshot.getDocuments());
            showReports();
        });
        db.collection("notifications").addSnapshotListener(this, (snapshot, error) -> {
            if (snapshot != null) showAlerts(new ArrayList<>(snapshot.getDocuments()));
        });
    }

    private void showReports() {
        ViewGroup dash = findViewById(R.id.dash_queue);
        ViewGroup queue = findViewById(R.id.verify_queue);
        dash.removeAllViews();
        queue.removeAllViews();
        int pending = 0;
        int active = 0;
        for (DocumentSnapshot doc : reports) {
            if ("Verified".equals(doc.getString("status"))) active++;
            if (!"Pending".equals(doc.getString("status"))) continue;
            pending++;
            addReport(queue, doc);
            if (pending <= 2) addReport(dash, doc);
        }
        // Verified reports stay reachable so they can be resolved
        for (DocumentSnapshot doc : reports) {
            if ("Verified".equals(doc.getString("status"))) addReport(queue, doc);
        }
        setText(R.id.count_pending, String.valueOf(pending));
        setText(R.id.count_active, String.valueOf(active));
        setText(R.id.verify_title, "Student submissions (" + pending + " pending)");
        drawPins();
    }

    private void addReport(ViewGroup parent, DocumentSnapshot doc) {
        boolean isPending = "Pending".equals(doc.getString("status"));
        View card = addCard(parent, doc.getString("locationName"), doc.getString("userSeverity")
                + " · " + doc.getString("status") + "\n" + doc.getString("description"),
                isPending ? "Verify" : "Resolve", isPending ? "Reject" : null,
                () -> review(doc.getId()), () -> confirmReject(doc));
        card.setOnClickListener(v -> review(doc.getId()));
        try {
            String photo = doc.getString("imageBase64");
            if (photo != null && !photo.isEmpty()) {
                byte[] bytes = Base64.decode(photo, Base64.DEFAULT);
                ImageView image = card.findViewById(R.id.item_photo);
                image.setImageBitmap(BitmapFactory.decodeByteArray(bytes, 0, bytes.length));
                image.setVisibility(View.VISIBLE);
            }
        } catch (IllegalArgumentException ignored) {
            // unreadable photo: show the card without it
        }
    }

    private View addCard(ViewGroup parent, String title, String body, String primary,
                         String secondary, Runnable onPrimary, Runnable onSecondary) {
        View card = getLayoutInflater().inflate(R.layout.item_admin, parent, false);
        card.findViewById(R.id.item_photo).setVisibility(View.GONE);
        ((TextView) card.findViewById(R.id.item_title)).setText(title);
        ((TextView) card.findViewById(R.id.item_body)).setText(body);
        Button first = card.findViewById(R.id.item_primary);
        first.setText(primary);
        first.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                Color.parseColor("Verify".equals(primary) ? "#15803D" : "#123B63")));
        first.setOnClickListener(v -> onPrimary.run());
        Button second = card.findViewById(R.id.item_secondary);
        second.setText(secondary);
        second.setVisibility(secondary == null ? View.GONE : View.VISIBLE);
        second.setOnClickListener(v -> onSecondary.run());
        parent.addView(card);
        return card;
    }

    private void review(String reportId) {
        startActivity(new Intent(this, AdminReviewActivity.class).putExtra("reportId", reportId));
    }

    private void confirmReject(DocumentSnapshot doc) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Reject this report?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Reject", (d, w) -> {
                    WriteBatch batch = db.batch();
                    batch.update(doc.getReference(), "status", "Rejected");
                    Map<String, Object> log = new HashMap<>();
                    log.put("reportId", doc.getId());
                    log.put("adminId", FirebaseAuth.getInstance().getUid());
                    log.put("action", "Rejected");
                    log.put("previousStatus", "Pending");
                    log.put("newStatus", "Rejected");
                    log.put("timestamp", FieldValue.serverTimestamp());
                    batch.set(db.collection("incidentLogs").document(), log);
                    batch.commit().addOnFailureListener(e -> toast(e.getLocalizedMessage()));
                })
                .show();
    }

    private void drawPins() {
        if (map == null) return;
        map.clear();
        for (DocumentSnapshot doc : reports) {
            String status = doc.getString("status");
            Double lat = doc.getDouble("latitude");
            Double lng = doc.getDouble("longitude");
            if (lat == null || lng == null || "Rejected".equals(status)) continue;
            if (!"All".equalsIgnoreCase(filter) && !filter.equalsIgnoreCase(status)) continue;
            float colour = "Pending".equals(status) ? BitmapDescriptorFactory.HUE_ORANGE
                    : "Verified".equals(status) ? BitmapDescriptorFactory.HUE_RED
                    : BitmapDescriptorFactory.HUE_AZURE;
            Marker marker = map.addMarker(new MarkerOptions().position(new LatLng(lat, lng))
                    .title(doc.getString("locationName")).snippet(status + " (tap to open)")
                    .icon(BitmapDescriptorFactory.defaultMarker(colour)));
            if (marker != null) marker.setTag(doc.getId());
        }
    }

    private void showAlerts(List<DocumentSnapshot> alerts) {
        alerts.sort((a, b) -> Long.compare(time(b), time(a)));
        ViewGroup list = findViewById(R.id.alert_list);
        list.removeAllViews();
        int live = 0;
        String latest = "None yet";
        for (DocumentSnapshot doc : alerts) {
            if (Boolean.FALSE.equals(doc.getBoolean("active"))) continue;
            String title = doc.getString("title");
            String message = doc.getString("message");
            if (live == 0) latest = title + "\n" + message;
            live++;
            addCard(list, title, message, "Edit", "Clear", () -> {
                editingId = doc.getId();
                setText(R.id.form_title, "Edit alert");
                setText(R.id.alert_title, title);
                setText(R.id.alert_message, message);
                findViewById(R.id.page_alerts).scrollTo(0, 0);
            }, () -> doc.getReference().update("active", false)
                    .addOnFailureListener(e -> toast(e.getLocalizedMessage())));
        }
        setText(R.id.count_alerts, String.valueOf(live));
        setText(R.id.latest_alert, latest);
    }

    private static long time(DocumentSnapshot doc) {
        java.util.Date date = doc.getDate("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
        return date == null ? 0 : date.getTime();
    }

    private void sendAlert() {
        String title = ((EditText) findViewById(R.id.alert_title)).getText().toString().trim();
        String message = ((EditText) findViewById(R.id.alert_message)).getText().toString().trim();
        if (title.isEmpty() || message.isEmpty()) {
            toast("Enter a title and a message");
            return;
        }
        Map<String, Object> alert = new HashMap<>();
        alert.put("title", title);
        alert.put("message", message);
        alert.put("active", true);
        if (editingId == null) {
            alert.put("createdAt", FieldValue.serverTimestamp());
            alert.put("targetUsers", "all");
        }
        com.google.android.gms.tasks.Task<Void> task = editingId == null
                ? db.collection("notifications").document().set(alert)
                : db.collection("notifications").document(editingId).update(alert);
        task.addOnFailureListener(e -> toast(e.getLocalizedMessage()));
        toast(editingId == null ? "Alert sent" : "Alert updated");
        resetForm();
    }

    private void resetForm() {
        editingId = null;
        setText(R.id.form_title, "New official alert");
        setText(R.id.alert_title, "");
        setText(R.id.alert_message, "");
    }

    private void setText(int id, String value) {
        ((TextView) findViewById(id)).setText(value);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
