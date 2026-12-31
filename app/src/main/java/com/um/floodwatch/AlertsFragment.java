package com.um.floodwatch;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.format.DateUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** FR4.3: campus alerts plus the status of the user's own reports. */
public class AlertsFragment extends Fragment {

    private static final class Item {
        String key, title, message, place, body, reportId;
        int icon, colour;
        long time;
        boolean mine;
    }

    private final List<Item> campus = new ArrayList<>();
    private final List<Item> mine = new ArrayList<>();
    private final List<ListenerRegistration> listeners = new ArrayList<>();
    private Set<String> read;
    private SharedPreferences prefs;
    private int tab;
    private String query = "";

    public AlertsFragment() {
        super(R.layout.fragment_alerts);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            v.setPadding(0, insets.getInsets(WindowInsetsCompat.Type.systemBars()).top, 0, 0);
            return insets;
        });
        ViewCompat.requestApplyInsets(view);

        String uid = FirebaseAuth.getInstance().getUid();
        prefs = requireContext().getSharedPreferences("alerts_read_" + uid, Context.MODE_PRIVATE);
        read = new HashSet<>(prefs.getStringSet("read", new HashSet<>()));

        ((TabLayout) view.findViewById(R.id.alerts_tabs)).addOnTabSelectedListener(
                new TabLayout.OnTabSelectedListener() {
                    @Override public void onTabSelected(TabLayout.Tab selected) {
                        tab = selected.getPosition();
                        render();
                    }
                    @Override public void onTabUnselected(TabLayout.Tab t) { }
                    @Override public void onTabReselected(TabLayout.Tab t) { }
                });
        ((EditText) view.findViewById(R.id.alerts_search)).addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                query = s.toString().trim().toLowerCase(Locale.ROOT);
                render();
            }
        });
        view.findViewById(R.id.mark_read).setOnClickListener(v -> {
            for (Item item : campus) read.add(item.key);
            for (Item item : mine) read.add(item.key);
            saveRead();
            render();
        });

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        listeners.add(db.collection("notifications").addSnapshotListener((snapshot, error) -> {
            if (snapshot == null) return;
            campus.clear();
            for (DocumentSnapshot doc : newestFirst(snapshot.getDocuments())) {
                boolean verified = doc.getString("reportId") != null;
                Item alert = item(doc.getId(), doc.getString("title"), doc.getString("message"),
                        date(doc, "createdAt"),
                        verified ? R.drawable.ic_al_drop : R.drawable.ic_al_horn,
                        verified ? "#F87171" : "#FBBF24", false);
                alert.place = verified ? alert.message : "Campus alert";
                alert.body = verified ? "" : alert.message;
                alert.reportId = doc.getString("reportId");
                campus.add(alert);
            }
            render();
        }));
        if (uid == null) return;
        listeners.add(db.collection("floodReports").whereEqualTo("userId", uid)
                .addSnapshotListener((snapshot, error) -> {
                    if (snapshot == null) return;
                    mine.clear();
                    for (DocumentSnapshot doc : snapshot.getDocuments()) mine.add(fromReport(doc));
                    render();
                }));
    }

    private Item fromReport(DocumentSnapshot doc) {
        String status = String.valueOf(doc.getString("status"));
        String place = doc.getString("locationName");
        String title = "Report received";
        String note = "Pending review";
        String colour = "#60A5FA";
        int icon = R.drawable.ic_al_sent;
        if (status.equals("Verified")) {
            title = "Your report was verified";
            note = "Added to live map";
            colour = "#2DD4BF";
            icon = R.drawable.ic_al_verified;
        } else if (status.equals("Resolved")) {
            title = "Flood cleared";
            note = "Marked resolved";
            colour = "#4ADE80";
            icon = R.drawable.ic_al_done;
        } else if (status.equals("Rejected")) {
            title = "Report declined";
            note = "Not accepted by admin";
            colour = "#FB7185";
            icon = R.drawable.ic_al_declined;
        }
        long time = date(doc, "Verified".equals(status) ? "verifiedAt" : "createdAt");
        Item report = item(doc.getId() + status, title, place + " · " + note, time, icon, colour, true);
        report.place = place;
        String description = doc.getString("description");
        report.body = (description == null ? "" : description + "\n\n") + "Status: " + note;
        return report;
    }

    private static Item item(String key, String title, String message, long time,
                             int icon, String colour, boolean mine) {
        Item item = new Item();
        item.key = key;
        item.title = title;
        item.message = message;
        item.time = time;
        item.icon = icon;
        item.colour = Color.parseColor(colour);
        item.mine = mine;
        return item;
    }

    private void render() {
        View view = getView();
        if (view == null) return;
        List<Item> all = new ArrayList<>(campus);
        all.addAll(mine);
        all.sort((a, b) -> Long.compare(b.time, a.time));

        LinearLayout list = view.findViewById(R.id.alerts_list);
        list.removeAllViews();
        int unread = 0;
        for (Item item : all) {
            boolean isNew = !read.contains(item.key);
            if (isNew) unread++;
            if ((tab == 1 && item.mine) || (tab == 2 && !item.mine)) continue;
            if (!(item.title + " " + item.message).toLowerCase(Locale.ROOT).contains(query)) continue;

            View card = getLayoutInflater().inflate(R.layout.item_alert, list, false);
            ImageView icon = card.findViewById(R.id.alert_icon);
            icon.setImageResource(item.icon);
            icon.setImageTintList(ColorStateList.valueOf(item.colour));
            ((TextView) card.findViewById(R.id.alert_title)).setText(item.title);
            ((TextView) card.findViewById(R.id.alert_message)).setText(item.message);
            ((TextView) card.findViewById(R.id.alert_time)).setText(ago(item.time));
            card.findViewById(R.id.alert_dot).setVisibility(isNew ? View.VISIBLE : View.GONE);
            card.setOnClickListener(v -> open(item));
            list.addView(card);
        }
        ((TextView) view.findViewById(R.id.unread_count)).setText(unread == 0 ? "" : String.valueOf(unread));
        TextView empty = view.findViewById(R.id.alerts_empty);
        empty.setText("Nothing here yet");
        empty.setVisibility(list.getChildCount() == 0 ? View.VISIBLE : View.GONE);
    }

    private void open(Item item) {
        BottomSheetDialog sheet = new BottomSheetDialog(requireContext());
        View content = getLayoutInflater().inflate(R.layout.sheet_alert, null);
        ImageView icon = content.findViewById(R.id.sheet_icon);
        icon.setImageResource(item.icon);
        icon.setImageTintList(ColorStateList.valueOf(item.colour));
        ((TextView) content.findViewById(R.id.sheet_title)).setText(item.title);
        ((TextView) content.findViewById(R.id.sheet_subtitle)).setText(item.place);
        ((TextView) content.findViewById(R.id.sheet_time)).setText(ago(item.time));
        TextView body = content.findViewById(R.id.sheet_body);
        body.setText(item.body);
        content.findViewById(R.id.sheet_close).setOnClickListener(v -> sheet.dismiss());

        // Verified alerts show the description from the original report
        if (item.reportId != null) {
            body.setText("Loading details…");
            FirebaseFirestore.getInstance().collection("floodReports").document(item.reportId).get()
                    .addOnSuccessListener(doc -> {
                        String description = doc.getString("description");
                        body.setText(description == null ? "No further details." : description);
                    })
                    .addOnFailureListener(e -> body.setText("Details could not be loaded."));
        }

        sheet.setContentView(content);
        // let the rounded corners show
        ((View) content.getParent()).setBackgroundColor(Color.TRANSPARENT);
        sheet.show();
        read.add(item.key);
        saveRead();
        render();
    }

    private void saveRead() {
        prefs.edit().putStringSet("read", new HashSet<>(read)).apply();
    }

    private static String ago(long time) {
        return time == 0 ? "" : DateUtils.getRelativeTimeSpanString(time).toString();
    }

    private static long date(DocumentSnapshot doc, String field) {
        Date date = doc.getDate(field, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE);
        return date == null ? 0 : date.getTime();
    }

    /** Alerts the admin has not cleared, newest first. */
    static List<DocumentSnapshot> newestFirst(List<DocumentSnapshot> all) {
        List<DocumentSnapshot> active = new ArrayList<>();
        for (DocumentSnapshot doc : all) {
            if (Boolean.FALSE.equals(doc.getBoolean("active"))) continue;
            if (doc.getString("title") == null || doc.getString("message") == null) continue;
            active.add(doc);
        }
        active.sort((a, b) -> Long.compare(date(b, "createdAt"), date(a, "createdAt")));
        return active;
    }

    @Override
    public void onDestroyView() {
        for (ListenerRegistration listener : listeners) listener.remove();
        listeners.clear();
        super.onDestroyView();
    }
}
